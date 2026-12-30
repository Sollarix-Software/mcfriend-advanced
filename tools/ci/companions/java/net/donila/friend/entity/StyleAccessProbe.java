package net.donila.friend.entity;

import net.minecraft.server.level.ServerPlayer;

/** Exercise the same import gate as a profile packet, including a stale LAN host flag. */
public final class StyleAccessProbe {
    private StyleAccessProbe() {}

    public static void denied(ServerPlayer player, BoryaEntity who) {
        var update = new CompanionStyle.Update("Visitor", 2, 3, EarStyle.SMALL);
        var server = player.serverLevel().getServer();
        if (StyleSync.update(server, player.getUUID(), false, who, update)
            || StyleSync.update(server, player.getUUID(), true, who, update)) {
            throw new IllegalStateException("profile import without ownership or second import");
        }
    }

    public static void sharedOwner(ServerPlayer player, BoryaEntity who) {
        var update = new CompanionStyle.Update("Ivy", 1, 8, EarStyle.CLASSIC);
        if (!StyleSync.update(player.serverLevel().getServer(), player.getUUID(), false, who, update)
            || !"Ivy".equals(who.getName().getString()) || who.baseSkin() != 1
            || !"white".equals(who.scarf()) || who.earStyle() != EarStyle.CLASSIC) {
            throw new IllegalStateException("shared manager profile import");
        }
        denied(player, who);
    }
}
