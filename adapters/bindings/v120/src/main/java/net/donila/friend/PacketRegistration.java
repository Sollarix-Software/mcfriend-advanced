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
        Platform.get().network().s2c(new Network.Type<>(CraftingTableShow.class, CraftingTableShow.ID, CraftingTableShow::read));
        Platform.get().network().c2s(new Network.Type<>(PlacedAsk.class, PlacedAsk.ID, PlacedAsk::read));
        Platform.get().network().s2c(new Network.Type<>(PlacedMarks.class, PlacedMarks.ID, PlacedMarks::read));
        Platform.get().network().s2c(new Network.Type<>(HomeZones.class, HomeZones.ID, HomeZones::read));
        Platform.get().network().onServer(PlacedAsk.class, handler);
    }

    static void afterWindow() {
        net.donila.friend.skills.HomeSkillNetwork.register();
        Platform.get().events().serverStopped(server -> net.donila.friend.debug.ActionLog.close(false));
        Platform.get().network().s2c(new Network.Type<>(BoryaBeds.class, BoryaBeds.ID, BoryaBeds::read));
    }

    static void skills() {
        Platform.get().network().s2c(new Network.Type<>(MineWindow.class, MineWindow.ID, MineWindow::read));
        SkillSync.register();
        net.donila.friend.skills.FriendshipNetwork.register();
        net.donila.friend.skills.FriendshipMind.register();
        net.donila.friend.task.CraftingOrderRequest.register();
        // Forge 1.20.1 numbers messages in declaration order: new ones go last, so the old ones keep their index.
        TrackPayload.KIND.s2c();
    }
}
