package net.donila.friend;

import net.donila.friend.platform.Network;
import net.donila.friend.platform.Platform;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedAsk;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.task.CraftingTableShow;
import net.donila.friend.skills.MineWindow;
import net.donila.friend.skills.SkillSync;
import net.donila.friend.glow.TrackPayload;

/** Registration order is part of the numeric channel protocol on 1.20.1. */
final class PacketRegistration {
    private PacketRegistration() {}

    static void home(Network.Handler<PlacedAsk> handler) {
        Platform.get().network().s2c(CraftingTableShow.TYPE, CraftingTableShow.CODEC);
        Platform.get().network().c2s(PlacedAsk.TYPE, PlacedAsk.CODEC);
        Platform.get().network().s2c(PlacedMarks.TYPE, PlacedMarks.CODEC);
        Platform.get().network().s2c(HomeZones.TYPE, HomeZones.CODEC);
        Platform.get().network().onServer(PlacedAsk.TYPE, handler);
    }

    static void afterWindow() {
        net.donila.friend.task.CraftingOrderRequest.register();
        net.donila.friend.skills.HomeSkillNetwork.register();
        Platform.get().events().serverStopped(server -> net.donila.friend.debug.ActionLog.close(false));
        net.donila.friend.skills.FriendshipNetwork.register();
        net.donila.friend.skills.FriendshipMind.register();
        Platform.get().network().s2c(BoryaBeds.TYPE, BoryaBeds.CODEC);
        TrackPayload.KIND.s2c();
    }

    static void skills() {
        Platform.get().network().s2c(MineWindow.TYPE, MineWindow.CODEC);
        SkillSync.register();
    }
}
