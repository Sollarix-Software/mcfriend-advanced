package net.donila.friend.entity;

import net.minecraft.server.level.ServerPlayer;

final class StyleUpdates {
    private StyleUpdates() {}

    static boolean apply(ServerPlayer player, String name, int skin, int options) {
        if (!StyleSync.editable(Companions.connected(player), player.isAlive(), player.isSpectator())) return false;
        if (!StyleSync.update(player.getUUID(),
                CompanionStyle.companion(player), name, skin, options)) return false;
        CompanionStyle.send(player);
        return true;
    }
}
