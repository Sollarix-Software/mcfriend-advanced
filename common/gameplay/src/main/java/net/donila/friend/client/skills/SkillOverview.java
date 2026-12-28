package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.*;

/** Branch badges show overall progress. An open branch shows XP to the next point. */
@ClientOnly
final class SkillOverview {
    private SkillOverview() {}

    // The hub uses "friend" for its badge and the opened tree uses the persistent branch id.
    static boolean friendship(String id) {
        return "friend".equals(id) || FriendshipProgress.BRANCH.equals(id);
    }

    static boolean locked(String id) {
        if ("mine".equals(id)) {
            return !OpenSkills.mine();
        }
        if ("garden".equals(id)) {
            return !OpenSkills.garden();
        }
        if ("herd".equals(id)) {
            return !OpenSkills.husbandry();
        }
        if (BuildingProgress.BRANCH.equals(id)) {
            return !HomeSkillNetwork.learned(BoryaSkills.BUILD_UNLOCK);
        }
        if (friendship(id)) {
            return !FriendshipNetwork.unlocked();
        }
        return false;
    }

    static int levelN(SkillBranches.Branch in) {
        if (friendship(in.id())) return FriendshipNetwork.earned();
        if (BuildingProgress.BRANCH.equals(in.id())) return HomeSkillNetwork.buildingEarned();
        if ("fight".equals(in.id())) return FightProgress.levelN();
        if ("mine".equals(in.id())) return MineProgress.levelN();
        if ("borya".equals(in.id())) return BoryaProgress.earned();
        if ("garden".equals(in.id()) || "herd".equals(in.id())) return BranchPoints.earned(in.id());
        return 0;
    }

    static float experience(SkillBranches.Branch in) {
        if (friendship(in.id())) return FriendshipNetwork.earned() / (float)FriendshipRules.MAX_POINTS;
        if (BuildingProgress.BRANCH.equals(in.id())) return HomeSkillNetwork.buildingEarned() / (float)BuildingProgress.MAX_POINTS;
        if ("fight".equals(in.id())) return FightProgress.share2();
        if ("mine".equals(in.id())) return MineProgress.share2();
        if ("borya".equals(in.id())) return BoryaProgress.share2();
        if ("garden".equals(in.id()) || "herd".equals(in.id())) return (float)BranchPoints.earned(in.id()) / 5.0f;
        return 0.0f;
    }

    static int points(SkillBranches.Branch in) {
        return points(in.id());
    }

    static int points(String id) {
        if (friendship(id)) return FriendshipNetwork.points();
        if (BuildingProgress.BRANCH.equals(id)) return HomeSkillNetwork.buildingPoints();
        if ("fight".equals(id)) return FightProgress.points();
        if ("mine".equals(id)) return MineProgress.points();
        if ("borya".equals(id)) return HomeSkillNetwork.points(BoryaProgress.points());
        if ("garden".equals(id) || "herd".equals(id)) return BranchPoints.points(id);
        return 0;
    }
}
