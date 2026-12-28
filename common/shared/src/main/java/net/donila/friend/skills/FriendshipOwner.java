package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.player.Player;

/** В общем режиме используем владельца дома или ближайшего игрока. */

public final class FriendshipOwner {
    private FriendshipOwner() {}

    public static UUID ownerId(BoryaEntity who) {
        return FriendshipCare.ownerId(who);
    }

    static UUID nearestId(BoryaEntity who, double range) {
        Player player = who.level().getNearestPlayer(who, range);
        return player == null ? null : player.getUUID();
    }

    public static Player owner(BoryaEntity who) {
        UUID id = ownerId(who);
        return id == null ? null : who.level().getPlayerByUUID(id);
    }

    public static boolean isOwner(BoryaEntity who, Player player) {
        return who != null && player != null && FriendshipCare.eligible(ownerId(who), player.getUUID(),
            player.isAlive(), player.isSpectator(), player.level() == who.level());
    }

    public static boolean perkFor(BoryaEntity who, Player player) {
        return isOwner(who, player) && !who.refusesHelp(player);
    }
}
