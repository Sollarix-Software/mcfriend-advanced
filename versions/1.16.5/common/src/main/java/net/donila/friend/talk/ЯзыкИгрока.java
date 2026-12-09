package net.donila.friend.talk;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.donila.friend.net.CustomPayload;
import net.donila.friend.net.PacketCodec;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Язык игрока для сервера: клиент присылает его при входе в мир и при каждой смене.
 *
 * <p>Язык хранится на каждого игрока отдельно (по UUID), общего «языка сервера» нет. Пока клиент ничего
 * не прислал, берётся русский: в 1.16.5 сервер язык из данных клиента не хранит. При выходе игрока запись убирается. Так в одном мире, в том числе по сети с гостями, у каждого свой язык.
 *
 * <p>Реплики Бори этим классом не переводятся: их текст идёт всем игрокам рядом сразу на всех языках с переводом
 * (см. {@link Bubble}). Здесь язык нужен там, где сервер сам пишет игроку: названия окон, ответы команд.
 */
public record ЯзыкИгрока(String язык) implements CustomPayload {
    public static final CustomPayload.Id<ЯзыкИгрока> TYPE = new CustomPayload.Id<ЯзыкИгрока>(McFriend.id("player_language"));
    public static final PacketCodec<PacketByteBuf, ЯзыкИгрока> CODEC = CustomPayload.codecOf(ЯзыкИгрока::write, ЯзыкИгрока::read);
    private static final int МАКСИМУМ = 32;
    private static final String ПО_УМОЛЧАНИЮ = "ru_ru";
    private static final Map<UUID, String> ЯЗЫКИ = new ConcurrentHashMap<>();

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    private void write(PacketByteBuf buf) {
        buf.writeString(this.язык, МАКСИМУМ);
    }

    private static ЯзыкИгрока read(PacketByteBuf buf) {
        return new ЯзыкИгрока(buf.readString(МАКСИМУМ));
    }

    public static void register() {
        Platform.get().network().c2s(TYPE, CODEC);
        Platform.get().network().onServer(TYPE, (пакет, context) -> context.server().execute(() -> запомнить(context.player(), пакет.язык())));
        Platform.get().events().playerDisconnect((игрок, сервер) -> забыть(игрок.getUuid()));
    }

    private static void запомнить(ServerPlayerEntity игрок, String язык) {
        if (игрок != null) {
            запомнить(игрок.getUuid(), игрок.getGameProfile().getName(), язык);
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
    public static String код(PlayerEntity игрок) {
        return игрок == null ? ПО_УМОЛЧАНИЮ : код(игрок.getUuid());
    }

    public static String код(UUID игрок) {
        String код = игрок == null ? null : ЯЗЫКИ.get(игрок);
        return код == null ? ПО_УМОЛЧАНИЮ : код;
    }

    public static boolean английский(PlayerEntity игрок) {
        return Язык.английский(код(игрок));
    }

    public static boolean английский(UUID игрок) {
        return Язык.английский(код(игрок));
    }

    /** Строка интерфейса на языке этого игрока. */
    public static String т(PlayerEntity игрок, String русский) {
        return Язык.translate(код(игрок), русский);
    }
}
