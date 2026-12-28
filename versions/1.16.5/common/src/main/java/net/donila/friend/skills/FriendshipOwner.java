package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;

/** В общем режиме используем владельца дома или ближайшего игрока. */

public final class FriendshipOwner {
    private FriendshipOwner() {}

    public static UUID ownerId(BoryaEntity who) {
        return FriendshipCare.ownerId(who);
    }

    static UUID nearestId(BoryaEntity who, double range) {
        PlayerEntity player = who.getEntityWorld().getClosestPlayer(who, range);
        return player == null ? null : player.getUuid();
    }

    public static PlayerEntity owner(BoryaEntity who) {
        UUID id = ownerId(who);
        return id == null ? null : who.getEntityWorld().getPlayerByUuid(id);
    }

    public static boolean isOwner(BoryaEntity who, PlayerEntity player) {
        return who != null && player != null && FriendshipCare.eligible(ownerId(who), player.getUuid(),
            player.isAlive(), player.isSpectator(), player.getEntityWorld() == who.getEntityWorld());
    }

    public static boolean perkFor(BoryaEntity who, PlayerEntity player) {
        return isOwner(who, player) && !who.refusesHelp(player);
    }
}
