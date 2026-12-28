package net.donila.friend.skills;

/** Layout is versioned. The same rules compute the wire masks and read the client view. */
public abstract class HomeSkillView {
    static volatile Values client;
    record Values(int learned, int reachable, int points, int buildingEarned) {}

    public enum Notice { TREE, TIER, LOCK, PICKAXE, WINDOW, RETURN }

    static void acknowledge(Notice kind, String branch, int tier, java.util.List<Integer> walls, java.util.List<String> nodes) {
        switch (kind) {
            case TREE: SkillPurchases.showTree(branch, walls, nodes); break;
            case TIER: SkillPurchases.showTier(branch, tier); break;
            case LOCK: FightProgress.lockBroke(OpenSkills.fight()); break;
            case PICKAXE:
                if (MineProgress.take(MineProgress.PICKAXE)) MineProgress.showPickaxe();
                break;
            case WINDOW: MineProgress.windowMineOpens(); break;
            case RETURN: MineProgress.inGame(); break;
        }
    }

    static boolean request(String branch, String id, boolean alive, boolean spectator) {
        if (!alive || spectator || id == null) return false;
        if (FriendshipRules.BRANCH.equals(branch)) return SkillPurchases.buyFriendship(id);
        if (OpenSkills.BORYA.equals(branch)) return SkillPurchases.buyHome(id);
        return SkillPurchases.buy(branch, id);
    }

    static String rejectedBranch(String branch, String id) {
        return OpenSkills.BORYA.equals(branch) && BuildingProgress.upgrade(id) ? BuildingProgress.BRANCH : branch;
    }

    static boolean affordable(String id, int index, int points) {
        int available = BuildingProgress.upgrade(id) ? buildingPoints() : points;
        return index >= 0 && reachable(id) && available > 0;
    }

    static final class Sent<S> {
        private final java.util.Map<java.util.UUID, S> previous = new java.util.HashMap<>();
        boolean update(java.util.UUID player, S state, boolean force) {
            S last = previous.put(player, state);
            return force || !state.equals(last);
        }
        void remove(java.util.UUID player) { previous.remove(player); }
        void clear() { previous.clear(); }
    }

    static Values capture() {
        int learned = 0;
        int reachable = 0;
        for (int i = 0; i < BoryaSkills.homeSkillCount(); i++) {
            String id = BoryaSkills.homeSkill(i);
            if (serverLearned(id)) learned |= 1 << i;
            if (serverReachable(id)) reachable |= 1 << i;
        }
        return new Values(learned, reachable, BoryaProgress.points(), BuildingProgress.earned());
    }

    private static boolean serverLearned(String id) {
        return BuildingProgress.upgrade(id) ? BuildingProgress.learned(id) : BoryaSkills.learned(id);
    }

    private static boolean serverReachable(String id) {
        return BuildingProgress.upgrade(id) ? BuildingProgress.reachable(id) : BoryaProgress.reachable(id);
    }

    public static int buildingEarned() {
        Values state = client;
        return state == null ? BuildingProgress.earned() : state.buildingEarned;
    }

    public static int buildingPoints() {
        Values state = client;
        if (state == null) {
            return BuildingProgress.points();
        }
        int spent = (has(state.learned, BoryaSkills.BUILD_I) ? 1 : 0)
            + (has(state.learned, BoryaSkills.BUILD_II) ? 1 : 0);
        return Math.max(0, state.buildingEarned - spent);
    }

    public static boolean learned(String id) {
        Values state = client;
        return state == null ? serverLearned(id) : has(state.learned, id);
    }

    public static boolean reachable(String id) {
        Values state = client;
        return state == null ? serverReachable(id) : has(state.reachable, id);
    }

    public static int points(int fallback) {
        Values state = client;
        return state == null ? fallback : state.points;
    }

    public static int slots() {
        if (learned(BoryaSkills.BAG_III)) return 27;
        return learned(BoryaSkills.BAG_II) ? 18 : 9;
    }

    private static boolean has(int mask, String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        return index >= 0 && (mask & (1 << index)) != 0;
    }
}
