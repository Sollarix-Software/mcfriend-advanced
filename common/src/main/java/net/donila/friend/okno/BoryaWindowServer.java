package net.donila.friend.okno;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.platform.Platform;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Task;
import net.donila.friend.task.BringBack;
import net.donila.friend.task.OtherWorld;
import net.donila.friend.task.Received;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Items;

public final class BoryaWindowServer {
    static final int OFTEN = 10;
    static final int WORLD = 5;

    private BoryaWindowServer() {
    }

    public static void register() {
        BoryaWindow.TYPE.getClass();
        Platform.get().network().c2s(BoryaWindowOpen.TYPE, BoryaWindowOpen.CODEC);
        Platform.get().network().s2c(BoryaWindowState.TYPE, BoryaWindowState.CODEC);
        Platform.get().network().s2c(SpeechHistoryPacket.TYPE, SpeechHistoryPacket.CODEC);
        Platform.get().network().s2c(BoryaWindowFigure.TYPE, BoryaWindowFigure.CODEC);
        Platform.get().network().s2c(BoryaWindowWorld.TYPE, BoryaWindowWorld.CODEC);
        Platform.get().network().s2c(BoryaWindowBeings.TYPE, BoryaWindowBeings.CODEC);
        Platform.get().network().onServer(BoryaWindowOpen.TYPE, (requestWord, context) -> context.server().execute(() -> opens2(context.player())));
        Platform.get().events().serverTickEnd(BoryaWindowServer::tick);
    }

    public static BoryaEntity whose(ServerPlayer player) {
        return select(new Viewer(player, Platform.get()::sendToPlayer));
    }

    static BoryaEntity select(Viewer viewer) {
        ServerPlayer player = viewer.player;
        return WindowSync.select(viewer, player.serverLevel(), player.server.getAllLevels(), true,
            OtherWorld::top, world -> world.getEntities(ModEntities.BORYA, b -> true), player::distanceToSqr);
    }

    static Set<Integer> inHand(BoryaEntity borya) {
        Set<Integer> occupiedTiles = new HashSet<>();
        int rightSide = BoryaSack.own2(borya.getMainHandItem());
        if (rightSide >= 0 && rightSide != 35) {
            occupiedTiles.add(rightSide);
        }

        Task task2 = borya.tasks().current();
        if (borya.getOffhandItem().is(Items.SHIELD) && !(task2 instanceof Received) && !(task2 instanceof BringBack)) {
            occupiedTiles.add(34);
        }

        return occupiedTiles;
    }

    static void opens2(ServerPlayer player) {
        WindowSync.open(new Viewer(player, Platform.get()::sendToPlayer));
    }

    static final class Viewer {
        final ServerPlayer player;
        final java.util.function.BiConsumer<ServerPlayer, net.minecraft.network.protocol.common.custom.CustomPacketPayload> output;

        Viewer(ServerPlayer player, java.util.function.BiConsumer<ServerPlayer, net.minecraft.network.protocol.common.custom.CustomPacketPayload> output) {
            this.player = player;
            this.output = output;
        }

        void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload packet) { output.accept(player, packet); }
        WorldAroundBorya.Sent sent(BoryaWindow window) { return window.world3; }
        boolean valid(BoryaWindow window) { return window.stillValid(player); }
        BoryaWindow window() {
            return player.containerMenu instanceof BoryaWindow ? (BoryaWindow)player.containerMenu : null;
        }
        void notFound() {
            player.displayClientMessage(Component.literal(PlayerLanguage.tr(player, "Бори в этом мире нет")), true);
        }
        void open(BoryaEntity borya) {
            player.openMenu(new SimpleMenuProvider((id, your, who2) -> new BoryaWindow(id, your, borya), borya.getName()));
        }
        void history(BoryaEntity borya) {
            CompoundTag snapshot = new CompoundTag();
            snapshot.put("entries", borya.bubble().historySnapshot());
            send(new SpeechHistoryPacket(snapshot));
        }
    }

    static void tick(MinecraftServer server) {
        WindowSync.tick(server.getTickCount(), server.getPlayerList().getPlayers(),
            player -> new Viewer(player, Platform.get()::sendToPlayer), 2, () -> {
            for (ServerLevel world3 : server.getAllLevels()) {
                for (BoryaEntity borya : world3.getEntities(ModEntities.BORYA, b -> b.isAlive())) {
                    if (borya.bag() instanceof BoryaSack sack) {
                        try (var scope = net.donila.friend.skills.WorldSkills.activate(borya)) {
                            sack.atTake(inHand(borya));
                        }
                    }
                }
            }

        });
    }
}
