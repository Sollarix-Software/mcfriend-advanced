package net.donila.friend;

import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.task.CraftingOrderRequest;
import net.donila.friend.skills.FriendshipNetwork;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.HomeSkillNetwork;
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
        CraftingTableShow.KIND.s2c();
        PlacedAsk.KIND.c2s();
        PlacedMarks.KIND.s2c();
        HomeZones.KIND.s2c();
        PlacedAsk.KIND.onServer(handler);
    }

    static void afterWindow() {
        if (!PacketProtocol.ORDERS_LAST) CraftingOrderRequest.register();
        HomeSkillNetwork.register();
        Platform.get().events().serverStopped(server -> net.donila.friend.debug.ActionLog.close(false));
        if (!PacketProtocol.ORDERS_LAST) friendship();
        BoryaBeds.KIND.s2c();
        if (!PacketProtocol.ORDERS_LAST) TrackPayload.KIND.s2c();
    }

    static void skills() {
        MineWindow.KIND.s2c();
        SkillSync.register();
        if (PacketProtocol.ORDERS_LAST) {
            friendship();
            CraftingOrderRequest.register();
            TrackPayload.KIND.s2c();
        }
    }

    private static void friendship() {
        FriendshipNetwork.register();
        FriendshipMind.register();
    }
}
