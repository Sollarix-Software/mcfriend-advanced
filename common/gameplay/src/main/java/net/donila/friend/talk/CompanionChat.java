package net.donila.friend.talk;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CompanionAi;
import net.donila.friend.mind.Llm;
import net.donila.friend.mind.Settings;
import net.donila.friend.entity.CompanionLooks;
import net.minecraft.server.MinecraftServer;

/** One request per companion. Recheck the live world and recipient after asynchronous completion. */
abstract class CompanionChat {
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

    static final class Recipient {
        final java.util.UUID id;
        Recipient(java.util.UUID id) { this.id = id; }
    }

    abstract java.util.UUID listener();
    abstract boolean connected();
    abstract BoryaEntity closest(double maxDistance);
    abstract boolean canAnswer(BoryaEntity borya, double maxDistance);
    abstract void deliver(BoryaEntity borya, String text);

    private static String question(BoryaEntity borya, String message) {
        java.util.regex.Matcher standard = ADDRESS.matcher(CompanionLooks.strip(message));
        if (standard.matches()) return standard.group(1);
        if (!borya.hasCustomName()) return null;
        String name = Pattern.quote(borya.getName().getString());
        java.util.regex.Matcher custom = Pattern.compile("^(?:@?" + name + "\\s*[,!:—-]\\s*|@" + name + "\\s+)(\\S.*)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS).matcher(CompanionLooks.strip(message));
        return custom.matches() ? custom.group(1) : null;
    }

    final void request(MinecraftServer server, String message) {
        Settings settings = Settings.get();
        double range = Math.min(24.0, settings.hearingRange);
        Object session = CompanionAi.session(server);
        if (session == null || !(range > 0) || !connected()) return;

        double maxDistance = range * range;
        BoryaEntity borya = closest(maxDistance);
        if (borya == null || borya.bubble().whose() instanceof Recipient) return;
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
                if (answer == null || CompanionLooks.strip(answer).isEmpty() || session != CompanionAi.session(server) || !provider.matches(current.forRequest())
                        || !connected() || !(current.hearingRange > 0)
                        || !canAnswer(borya, Math.min(maxDistance, current.hearingRange * current.hearingRange))) return;

                String text = CompanionLooks.strip(answer).replaceAll("\\s+", " ");
                int codePoints = text.codePointCount(0, text.length());
                if (codePoints > MAX_REPLY_CODE_POINTS) {
                    text = text.substring(0, text.offsetByCodePoints(0, MAX_REPLY_CODE_POINTS)) + "…";
                }
                borya.bubble().say2(text, "спокойно", new Recipient(listener()));
                deliver(borya, text);
            }));
    }
}
