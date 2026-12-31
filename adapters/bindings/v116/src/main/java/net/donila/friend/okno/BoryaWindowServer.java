package net.donila.friend.okno;

import net.donila.friend.platform.Platform;
import net.minecraft.nbt.NbtCompound;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.text.LiteralText;

public final class BoryaWindowServer {
    private BoryaWindowServer() {
    }

    public static void register() {
        Platform.get().network().c2s(BoryaWindowOpen.TYPE, BoryaWindowOpen.CODEC);
        Platform.get().network().s2c(BoryaWindowState.TYPE, BoryaWindowState.CODEC);
        Platform.get().network().s2c(SpeechHistoryPacket.TYPE, SpeechHistoryPacket.CODEC);
        Platform.get().network().s2c(BoryaWindowFigure.TYPE, BoryaWindowFigure.CODEC);
        Platform.get().network().s2c(BoryaWindowWorld.TYPE, BoryaWindowWorld.CODEC);
        Platform.get().network().s2c(BoryaWindowBeings.TYPE, BoryaWindowBeings.CODEC);
        Platform.get().events().serverTickEnd(server -> tick(server.getTicks(),
            server.getPlayerManager().getPlayerList(), Platform.get()::sendToPlayer));
        Platform.get().network().onServer(BoryaWindowOpen.TYPE, (requestWord, context) -> context.server().execute(() -> opens2(context.player())));
    }

    public static BoryaEntity whose(ServerPlayerEntity player) {
        return select(new Viewer(player, Platform.get()::sendToPlayer));
    }

    static BoryaEntity select(Viewer viewer) {
        ServerPlayerEntity player = viewer.player;
        return WindowSync.select(viewer, player.getServerWorld(), java.util.Collections.emptyList(), false,
            net.donila.friend.task.OtherWorld::top,
            world -> world.getEntitiesByType(ModEntities.BORYA, b -> true), player::squaredDistanceTo);
    }

    static void opens2(ServerPlayerEntity player) {
        if (!net.donila.friend.wheel.Wheel.guestProfile(player)) {
            WindowSync.open(new Viewer(player, Platform.get()::sendToPlayer));
        }
    }

    static final class Viewer {
        final ServerPlayerEntity player;
        final java.util.function.BiConsumer<ServerPlayerEntity, net.donila.friend.net.CustomPayload> output;

        Viewer(ServerPlayerEntity player, java.util.function.BiConsumer<ServerPlayerEntity, net.donila.friend.net.CustomPayload> output) {
            this.player = player;
            this.output = output;
        }

        void send(net.donila.friend.net.CustomPayload packet) { output.accept(player, packet); }
        WorldAroundBorya.Sent sent(BoryaWindow window) { return window.sent; }
        boolean mayWatch(BoryaEntity who) {
            return net.donila.friend.entity.SharedAccess.orders(who, player.getUuid())
                && !net.donila.friend.task.Pastimes.hidden(who, player);
        }
        boolean valid(BoryaWindow window) { return window.canUse(player); }
        BoryaWindow window() {
            return player.currentScreenHandler instanceof BoryaWindow ? (BoryaWindow)player.currentScreenHandler : null;
        }
        void notFound() {
            player.sendMessage(new LiteralText(PlayerLanguage.tr(player, "Бори в этом мире нет")), true);
        }
        void open(BoryaEntity borya) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, your, who2) -> new BoryaWindow(id, your, borya), new LiteralText(PlayerLanguage.tr(player, "Боря"))));
        }
        void history(BoryaEntity borya) {
            NbtCompound snapshot = new NbtCompound();
            snapshot.put("entries", borya.bubble().historyFor(player.getUuid()));
            net.donila.friend.entity.LivingSocial.profile(borya, player.getUuid(),
                new net.donila.friend.platform.CompanionTag(snapshot));
            send(new SpeechHistoryPacket(snapshot));
        }
    }

    static void tick(int time, Iterable<ServerPlayerEntity> players, java.util.function.BiConsumer<ServerPlayerEntity, net.donila.friend.net.CustomPayload> send) {
        WindowSync.tick(time, players, player -> new Viewer(player, send), 5, () -> {});
    }
}
