package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.entity.player.Player;

/** В общем режиме используем владельца дома или ближайшего игрока. */
public final class FriendshipOwner {
    private FriendshipOwner() {
    }

    public static UUID ownerId(BoryaEntity borya) {
        if (borya == null) {
            return null;
        }
        if (borya.ownerId().isPresent()) return borya.ownerId().get();
        HomeMemory.Home home = borya.home().home();
        if (home != null && home.whose() != null) {
            return home.whose();
        }
        Player nearest = borya.level().getNearestPlayer(borya, 64.0);
        return nearest == null ? null : nearest.getUUID();
    }

    public static Player owner(BoryaEntity borya) {
        UUID id = ownerId(borya);
        if (id == null || borya == null) {
            return borya == null ? null : borya.level().getNearestPlayer(borya, 64.0);
        }
        Player player = borya.level().getPlayerByUUID(id);
        return player != null || borya.ownerId().isPresent() ? player : borya.level().getNearestPlayer(borya, 64.0);
    }

    public static boolean isOwner(BoryaEntity borya, Player player) {
        if (borya == null || player == null) {
            return false;
        }
        UUID owner = ownerId(borya);
        return owner == null || owner.equals(player.getUUID());
    }

    public static boolean perkFor(BoryaEntity borya, Player player) {
        return isOwner(borya, player) && player != null && !borya.refusesHelp(player);
    }
}
