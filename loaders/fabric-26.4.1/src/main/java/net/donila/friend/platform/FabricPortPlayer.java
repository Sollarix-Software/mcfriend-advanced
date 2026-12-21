package net.donila.friend.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class FabricPortPlayer {
    private FabricPortPlayer() {
    }

    public static void message(Player player, Component message, boolean overlay) {
        if (overlay) {
            player.sendOverlayMessage(message);
        } else {
            player.sendSystemMessage(message);
        }
    }
}
