package net.donila.friend.talk;

import java.util.Collections;
import java.util.Comparator;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.mind.Llm;
import net.donila.friend.mind.Settings;
import net.minecraft.text.LiteralText;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class BoryaChat {
    private static final Pattern ADDRESS = Pattern.compile(
        "^(?:@?(?:Боря|Borya)\\s*[,!:—-]\\s*|@(?:Боря|Borya)\\s+)(\\S.*)$",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS
    );
    private static final int MAX_REPLY_CODE_POINTS = 360;
    private static final String SYSTEM =
        "Ты Боря (Borya), любопытный компаньон игрока в Minecraft. Ответь прямо на его обращение, " +
        "разговорно и от своего лица. Ответь на языке обращения, без тегов, команд и разметки. " +
        "Use at most two short sentences and reply in the language of the player's message.";
    private static final Set<BoryaEntity> PENDING = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private BoryaChat() {
    }

    public static void onMessage(ServerPlayerEntity from, String message) {
        if (from.isSpectator()) return;
        MinecraftServer server = from.getServerWorld().getServer();
        if (server.isOnThread()) request(server, from, message);
        else server.execute(() -> request(server, from, message));
    }

    private static String question(BoryaEntity borya, String message) {
        java.util.regex.Matcher standard = ADDRESS.matcher(message.trim());
        if (standard.matches()) return standard.group(1);
        if (!borya.hasCustomName()) return null;
        String name = Pattern.quote(borya.getName().getString());
        java.util.regex.Matcher custom = Pattern.compile("^(?:@?" + name + "\\s*[,!:—-]\\s*|@" + name + "\\s+)(\\S.*)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS).matcher(message.trim());
        return custom.matches() ? custom.group(1) : null;
    }

    private static void request(MinecraftServer server, ServerPlayerEntity from, String message) {
        Settings settings = Settings.get();
        double range = Math.min(24.0, settings.hearingRange);
        if (!settings.chatEnabled || !(range > 0) || server.getPlayerManager().getPlayer(from.getUuid()) != from) return;

        double maxDistance = range * range;
        BoryaEntity borya = from.getServerWorld().getEntitiesByType(ModEntities.BORYA, candidate ->
                canAnswer(from, (BoryaEntity) candidate, maxDistance))
            .stream().map(BoryaEntity.class::cast).min(Comparator.comparingDouble(from::squaredDistanceTo)).orElse(null);
        if (borya == null || borya.bubble().my(BoryaChat.class)) return;
        String question = question(borya, message);
        if (question == null || !PENDING.add(borya)) return;

        Llm.Settings provider = settings.forRequest();
        CompletableFuture<String> response;
        try {
            response = Llm.ask(provider, SYSTEM, question);
        } catch (RejectedExecutionException full) {
            PENDING.remove(borya);
            return;
        }

        response.whenComplete((answer, failure) ->
            server.execute(() -> {
                PENDING.remove(borya);
                if (failure != null) {
                    McFriend.LOGGER.warn("Боря: модель не ответила на обращение в чате");
                    return;
                }
                Settings current = Settings.get();
                if (answer == null || answer.trim().isEmpty() || !current.chatEnabled || !provider.matches(current.forRequest())
                        || server.getPlayerManager().getPlayer(from.getUuid()) != from || !(current.hearingRange > 0)
                        || !canAnswer(from, borya, Math.min(maxDistance, current.hearingRange * current.hearingRange))) return;

                String text = answer.trim().replaceAll("\\s+", " ");
                int codePoints = text.codePointCount(0, text.length());
                if (codePoints > MAX_REPLY_CODE_POINTS) {
                    text = text.substring(0, text.offsetByCodePoints(0, MAX_REPLY_CODE_POINTS)) + "…";
                }
                borya.bubble().say2(text, "спокойно", BoryaChat.class);
                from.sendMessage(new LiteralText("<" + borya.getName().getString() + "> " + text), false);
            }));
    }

    private static boolean canAnswer(ServerPlayerEntity from, BoryaEntity borya, double maxDistance) {
        return from.isAlive() && !from.isSpectator() && borya.isAlive() && !borya.isSleeping() && !borya.inFaint()
            && borya.getEntityWorld() == from.getEntityWorld() && borya.squaredDistanceTo(from) <= maxDistance;
    }
}
