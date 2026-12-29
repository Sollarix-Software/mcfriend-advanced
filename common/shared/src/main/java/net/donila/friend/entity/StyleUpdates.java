package net.donila.friend.entity;

import net.minecraft.server.level.ServerPlayer;

final class StyleUpdates {
    private StyleUpdates() {}

    static boolean apply(ServerPlayer player, String name, int skin) {
        if (!StyleSync.editable(Companions.connected(player), player.isAlive(), player.isSpectator())) return false;
        if (!StyleSync.update(player.serverLevel().getServer(), player.getUUID(),
                CompanionStyle.companion(player), name, skin)) return false;
        CompanionStyle.send(player);
        return true;
    }
}
