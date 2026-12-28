package net.donila.friend.skills;

import java.util.List;

/** Отдельные очки и прокачка веток «Садовничество» и «Животноводство». */
public final class BranchPoints {
    public static final int MAX_POINTS = 5;
    static final long COOLDOWN_TICK = 1200L;

    private BranchPoints() {
    }

    public static boolean own2(String branch) {
        return OpenSkills.GARDEN.equals(branch) || OpenSkills.HERD.equals(branch);
    }

    public static boolean opensBranch(String branch) {
        if (OpenSkills.GARDEN.equals(branch)) return OpenSkills.garden();
        return OpenSkills.HERD.equals(branch) && OpenSkills.husbandry();
    }

    public static int earned(String branch) {
        WorldSkills p = WorldSkills.get();
        int n = OpenSkills.GARDEN.equals(branch) ? p.earnedGarden :
            OpenSkills.HERD.equals(branch) ? p.earnedHerd : 0;
        return Math.max(0, Math.min(MAX_POINTS, n));
    }

    public static int points(String branch) {
        if (!own2(branch)) {
            return 0;
        }
        return Math.max(0, earned(branch) - OpenSkills.opensInBranch(branch));
    }

    /** Both the wheel and periodic reminders count only unlocked branches. */
    public static int spendableTotal() {
        return (BoryaProgress.existsOnPrepWhatSpend() ? BoryaProgress.points() : 0)
            + (FightProgress.existsOnPrepWhatSpend() ? FightProgress.points() : 0)
            + (MineProgress.existsOnPrepWhatSpend() ? MineProgress.points() : 0)
            + (existsOnPrepWhatSpend(OpenSkills.GARDEN) ? points(OpenSkills.GARDEN) : 0)
            + (existsOnPrepWhatSpend(OpenSkills.HERD) ? points(OpenSkills.HERD) : 0)
            + (BoryaSkills.learned(BoryaSkills.BUILD_UNLOCK) ? BuildingProgress.points() : 0)
            + (FriendshipProgress.unlocked() ? FriendshipProgress.points() : 0);
    }

    public static boolean existsWhatTake(String branch) {
        List<String> node = BranchPerks.orderly(branch);
        for (int i = 0; i < node.size(); i++) {
            String item = BranchPerks.prerequisite(branch, node.get(i));
            if (reachable(branch, node.get(i), item)) {
                return true;
            }
        }
        return false;
    }

    public static boolean existsOnPrepWhatSpend(String branch) {
        return opensBranch(branch) && points(branch) > 0 && existsWhatTake(branch);
    }

    public static boolean reachable(String branch, String id, String item) {
        if (!own2(branch) || OpenSkills.opens(branch, id)) {
            return false;
        }
        return item == null || item.isEmpty() || OpenSkills.opens(branch, item);
    }

    public static synchronized boolean take2(String branch, String id, String item) {
        if (!own2(branch) || points(branch) <= 0 || !reachable(branch, id, item)) {
            return false;
        }
        OpenSkills.opens2(branch, id);
        return true;
    }

    static synchronized boolean award(String branch, int howMany, long now2) {
        if (!own2(branch) || !opensBranch(branch) || howMany <= 0) return false;
        WorldSkills p = WorldSkills.get();
        int was = earned(branch);
        if (was >= MAX_POINTS) {
            return false;
        }

        long after = OpenSkills.GARDEN.equals(branch) ? p.pointsGardenAfter : p.pointsHerdAfter;
        if (now2 < after) {
            return false;
        }

        int became = was + Math.min(MAX_POINTS - was, howMany);
        if (OpenSkills.GARDEN.equals(branch)) {
            p.earnedGarden = became;
            p.pointsGardenAfter = now2 + COOLDOWN_TICK;
        } else {
            p.earnedHerd = became;
            p.pointsHerdAfter = now2 + COOLDOWN_TICK;
        }
        p.changed();

        return true;
    }

    public static synchronized void plusPoints(String branch, int howMany) {
        if (!own2(branch) || howMany <= 0) {
            return;
        }
        WorldSkills p = WorldSkills.get();
        int became = Math.min(MAX_POINTS, earned(branch) + howMany);
        if (OpenSkills.GARDEN.equals(branch)) {
            p.earnedGarden = became;
        } else {
            p.earnedHerd = became;
        }
        p.changed();
    }

    public static synchronized void setDownTier(String branch, int tier) {
        if (!own2(branch)) {
            return;
        }
        int goals2 = Math.max(0, Math.min(MAX_POINTS, tier));
        OpenSkills.closesBranch(branch);
        List<String> node = BranchPerks.orderly(branch);
        for (int i = 0; i < Math.min(goals2, node.size()); i++) {
            OpenSkills.opens2(branch, node.get(i));
        }
        WorldSkills p = WorldSkills.get();
        int needEarned = Math.max(earned(branch), goals2);
        int pok = Math.max(1, goals2);
        if (OpenSkills.GARDEN.equals(branch)) {
            p.earnedGarden = needEarned;
            p.tierGardenShow = pok;
        } else {
            p.earnedHerd = needEarned;
            p.tierHerdShow = pok;
        }
        p.changed();
    }

    enum Reaction { GARDEN_OPENS, HERD_OPENS, GARDEN_TIER, HERD_TIER, NONE }

    /** At most one celebration per tick, with unlocks before tier changes. */
    static synchronized Reaction nextReaction() {
        WorldSkills p = WorldSkills.get();
        Reaction reaction;
        if (OpenSkills.garden() && !p.reactionGardenOpens) {
            p.reactionGardenOpens = true;
            reaction = Reaction.GARDEN_OPENS;
        } else if (OpenSkills.husbandry() && !p.reactionHerdOpens) {
            p.reactionHerdOpens = true;
            reaction = Reaction.HERD_OPENS;
        } else {
            int garden = OpenSkills.opensInBranch(OpenSkills.GARDEN);
            int herd = OpenSkills.opensInBranch(OpenSkills.HERD);
            if (garden > p.reactionGardenTier) {
                p.reactionGardenTier = garden;
                reaction = Reaction.GARDEN_TIER;
            } else if (herd > p.reactionHerdTier) {
                p.reactionHerdTier = herd;
                reaction = Reaction.HERD_TIER;
            } else {
                return Reaction.NONE;
            }
        }
        p.changed();
        return reaction;
    }

    public static synchronized void reset(String branch) {
        if (!own2(branch)) {
            return;
        }
        OpenSkills.closesBranch(branch);
        WorldSkills p = WorldSkills.get();
        if (OpenSkills.GARDEN.equals(branch)) {
            p.earnedGarden = 0;
            p.tierGardenShow = null;
            p.pointsGardenAfter = 0L;
            p.reactionGardenTier = 0;
        } else {
            p.earnedHerd = 0;
            p.tierHerdShow = null;
            p.pointsHerdAfter = 0L;
            p.reactionHerdTier = 0;
        }
        p.changed();
    }
}
