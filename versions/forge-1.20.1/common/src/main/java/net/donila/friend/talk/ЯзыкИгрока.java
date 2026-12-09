package net.donila.friend.talk;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.platform.Network;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Язык игрока для сервера: клиент присылает его при входе в мир и при каждой смене.
 *
 * <p>Язык хранится на каждого игрока отдельно (по UUID), общего «языка сервера» нет. Пока клиент ничего
 * не прислал, берётся язык из данных клиента, которые игра шлёт при входе, а если и их нет — русский.
 * При выходе игрока запись убирается. Так в одном мире, в том числе по сети с гостями, у каждого свой язык.
 *
 * <p>Реплики Бори этим классом не переводятся: их текст идёт всем игрокам рядом сразу на всех языках с переводом
 * (см. {@link Bubble}). Здесь язык нужен там, где сервер сам пишет игроку: названия окон, ответы команд.
 */
public record ЯзыкИгрока(String язык) implements Network.Payload {
    public static final ResourceLocation ID = McFriend.id("player_language");
    private static final int МАКСИМУМ = 32;
    private static final String ПО_УМОЛЧАНИЮ = "ru_ru";
    private static final Map<UUID, String> ЯЗЫКИ = new ConcurrentHashMap<>();

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.язык, МАКСИМУМ);
    }

    public static ЯзыкИгрока read(FriendlyByteBuf buf) {
        return new ЯзыкИгрока(buf.readUtf(МАКСИМУМ));
    }

    public static void register() {
        Platform.get().network().c2s(new Network.Type<>(ЯзыкИгрока.class, ID, ЯзыкИгрока::read));
        Platform.get().network().onServer(ЯзыкИгрока.class, (пакет, context) -> context.execute(() -> запомнить(context.player(), пакет.язык())));
        Platform.get().events().playerJoin((игрок, сервер) -> запомнить(игрок, игрок.getLanguage()));
        Platform.get().events().playerDisconnect((игрок, сервер) -> забыть(игрок.getUUID()));
    }

    private static void запомнить(ServerPlayer игрок, String язык) {
        if (игрок != null) {
            запомнить(игрок.getUUID(), игрок.getGameProfile().getName(), язык);
        }
    }

    static void запомнить(UUID игрок, String имя, String язык) {
        if (игрок == null || язык == null || язык.isBlank()) {
            return;
        }

        if (!Язык.validLocale(язык)) {
            // Не похоже на локаль: прежний язык игрока остаётся, в память ничего не пишется.
            return;
        }

        String новый = язык.trim().toLowerCase(Locale.ROOT);
        String был = ЯЗЫКИ.put(игрок, новый);
        if (!новый.equals(был)) {
            McFriend.LOGGER.info("Боря: язык игрока {} — {}", имя, новый);
        }
    }

    /** Забыть игрока (он вышел). */
    static void забыть(UUID игрок) {
        ЯЗЫКИ.remove(игрок);
    }

    /** Код языка игрока; для неизвестного игрока и не-игрока — русский. */
    public static String код(Player игрок) {
        return игрок == null ? ПО_УМОЛЧАНИЮ : код(игрок.getUUID());
    }

    public static String код(UUID игрок) {
        String код = игрок == null ? null : ЯЗЫКИ.get(игрок);
        return код == null ? ПО_УМОЛЧАНИЮ : код;
    }

    public static boolean английский(Player игрок) {
        return Язык.английский(код(игрок));
    }

    public static boolean английский(UUID игрок) {
        return Язык.английский(код(игрок));
    }

    /** Строка интерфейса на языке этого игрока. */
    public static String т(Player игрок, String русский) {
        return Язык.translate(код(игрок), русский);
    }
}
