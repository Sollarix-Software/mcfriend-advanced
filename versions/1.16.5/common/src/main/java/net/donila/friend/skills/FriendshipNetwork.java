package net.donila.friend.skills;

/** The legacy home packet already carries the complete friendship record. */
public final class FriendshipNetwork {
    private FriendshipNetwork() {}

    public static boolean unlocked() { return HomeSkillNetwork.learned(BoryaSkills.FRIENDSHIP_UNLOCK); }
    public static int earned() { return FriendshipProgress.earned(); }
    public static int points() { return FriendshipProgress.points(); }
}
