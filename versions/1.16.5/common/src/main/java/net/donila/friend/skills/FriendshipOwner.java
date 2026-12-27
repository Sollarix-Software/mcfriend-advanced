package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.entity.player.PlayerEntity;

/** В общем режиме используем владельца дома или ближайшего игрока. */
public final class FriendshipOwner {
    private FriendshipOwner() {
    }

    public static UUID ownerId(BoryaEntity borya) {
        if (borya == null) {
            return null;
        }
        HomeMemory.Home home = borya.home().home();
        if (home != null && home.whose() != null) {
            return home.whose();
        }
        PlayerEntity nearest = borya.getEntityWorld().getClosestPlayer(borya, 64.0);
        return nearest == null ? null : nearest.getUuid();
    }

    public static PlayerEntity owner(BoryaEntity borya) {
        UUID id = ownerId(borya);
        if (id == null || borya == null) {
            return null;
        }
        PlayerEntity player = borya.getEntityWorld().getPlayerByUuid(id);
        return player;
    }

    public static boolean isOwner(BoryaEntity borya, PlayerEntity player) {
        if (borya == null || player == null) {
            return false;
        }
        UUID owner = ownerId(borya);
        return owner != null && owner.equals(player.getUuid()) && player.isAlive() && !player.isSpectator()
                && player.getEntityWorld() == borya.getEntityWorld();
    }

    public static boolean perkFor(BoryaEntity borya, PlayerEntity player) {
        return isOwner(borya, player) && player != null && !borya.refusesHelp(player);
    }
}
