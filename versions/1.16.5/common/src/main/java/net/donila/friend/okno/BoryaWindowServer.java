package net.donila.friend.okno;

import net.donila.friend.platform.Platform;
import net.minecraft.nbt.NbtCompound;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.server.world.ServerWorld;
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

    static void tick(int time, Iterable<ServerPlayerEntity> players,
            java.util.function.BiConsumer<ServerPlayerEntity, net.donila.friend.net.CustomPayload> send) {
        if (time % 5 != 0) return;
        // Share immutable packets only within this tick. World deltas belong to each viewer.
        java.util.Map<BoryaEntity, BoryaWindowFigure> figures = new java.util.IdentityHashMap<>();
        java.util.Map<BoryaEntity, BoryaWindowBeings.Scene> beings = new java.util.IdentityHashMap<>();
        java.util.Map<BoryaEntity, BoryaWindowState> states = new java.util.IdentityHashMap<>();
        for (ServerPlayerEntity player : players) {
            if (!(player.currentScreenHandler instanceof BoryaWindow)) continue;
            BoryaWindow window = (BoryaWindow) player.currentScreenHandler;
            if (!window.canUse(player)) continue;
            BoryaEntity who = window.whose();
            if (who == null) continue;
            BoryaWindowWorld delta = WorldAroundBorya.what(window.sent, who);
            if (delta != null) send.accept(player, delta);
            send.accept(player, figures.computeIfAbsent(who, BoryaWindowFigure::from));
            send.accept(player, beings.computeIfAbsent(who, BoryaWindowBeings::nearby).visibleTo(window.sent));
            if (time % 10 == 0) send.accept(player, states.computeIfAbsent(who, BoryaWindowState::from));
        }
    }

    public static BoryaEntity whose(ServerPlayerEntity player) {
        ServerWorld world3 = player.getServerWorld();
        BoryaEntity there = null;
        double best = Double.MAX_VALUE;
        for (Entity e : world3.getEntitiesByType(ModEntities.BORYA, b -> b.isAlive())) {
            BoryaEntity b = (BoryaEntity) e;
            double d = player.squaredDistanceTo(b);
            if (d < best) {
                best = d;
                there = b;
            }
        }
        return there;
    }

    static void opens2(ServerPlayerEntity player) {
        BoryaEntity borya = whose(player);
        if (borya != null && BoryaBag.may(player) && BoryaBag.canEdit(player, borya)) {
            BoryaBag.opens2(player, borya);
            return;
        }
        if (borya == null) {
            player.sendMessage(new LiteralText(PlayerLanguage.tr(player, "Бори в этом мире нет")), true);
            return;
        }
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, your, who2) -> new BoryaWindow(id, your, borya), new LiteralText(PlayerLanguage.tr(player, "Боря"))));
        Platform.get().sendToPlayer(player, BoryaWindowState.from(borya));
        NbtCompound snapshot = new NbtCompound();
        snapshot.put("entries", borya.bubble().historySnapshot());
        Platform.get().sendToPlayer(player, new SpeechHistoryPacket(snapshot));
        Platform.get().sendToPlayer(player, BoryaWindowFigure.from(borya));
        if (player.currentScreenHandler instanceof BoryaWindow) {
            BoryaWindow window = (BoryaWindow) player.currentScreenHandler;
            BoryaWindowWorld terrain = WorldAroundBorya.what(window.sent, borya);
            if (terrain != null) Platform.get().sendToPlayer(player, terrain);
            Platform.get().sendToPlayer(player, BoryaWindowBeings.from(borya, window.sent));
        }
    }
}