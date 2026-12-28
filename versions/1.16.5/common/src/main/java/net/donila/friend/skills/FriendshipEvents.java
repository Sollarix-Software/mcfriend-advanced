package net.donila.friend.skills;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class FriendshipEvents {
    private FriendshipEvents() {}

    public static boolean active(String id, BoryaEntity who, PlayerEntity player) {
        return FriendshipCare.active(id, who, new FriendshipMind.FriendshipView(player));
    }

    public static boolean addXp(BoryaEntity who, PlayerEntity owner, int amount, String source, int cooldown) {
        return FriendshipCare.award(who, new FriendshipMind.FriendshipView(owner), amount, source, cooldown);
    }

    public static void grantNight(BoryaEntity who, PlayerEntity owner) {
        FriendshipCare.grantNight(who, new FriendshipMind.FriendshipView(owner));
    }
}
