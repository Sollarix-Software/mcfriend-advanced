package net.donila.friend.skills;

/** Order matters: an already learned skill takes precedence over an empty balance. */
final class PurchaseDenial {
    private PurchaseDenial() {}

    static String reason(boolean eligible, String branch, String id) {
        if (!eligible) return "mcfriend.skill.denied.player";
        if (OpenSkills.opens(branch, id)) return "mcfriend.skill.denied.learned";
        if (points(branch) == 0) return "mcfriend.skill.denied.points";
        return "mcfriend.skill.denied.locked";
    }

    private static int points(String branch) {
        switch (branch) {
            case OpenSkills.BORYA: return BoryaProgress.points();
            case OpenSkills.FIGHT: return FightProgress.points();
            case OpenSkills.MINE: return MineProgress.points();
            case BuildingProgress.BRANCH: return BuildingProgress.points();
            case FriendshipRules.BRANCH: return FriendshipProgress.points();
            case OpenSkills.GARDEN:
            case OpenSkills.HERD: return BranchPoints.points(branch);
            default: return -1;
        }
    }
}
