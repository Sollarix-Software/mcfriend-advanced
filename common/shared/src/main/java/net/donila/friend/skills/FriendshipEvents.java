package net.donila.friend.skills;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.player.Player;

public final class FriendshipEvents {
    private FriendshipEvents() {}

    public static boolean active(String id, BoryaEntity who, Player player) {
        return FriendshipCare.active(id, who, new FriendshipMind.FriendshipView(player));
    }

    public static boolean addXp(BoryaEntity who, Player owner, int amount, String source, int cooldown) {
        return FriendshipCare.award(who, new FriendshipMind.FriendshipView(owner), amount, source, cooldown);
    }

    public static void grantNight(BoryaEntity who, Player owner) {
        FriendshipCare.grantNight(who, new FriendshipMind.FriendshipView(owner));
    }
}
