package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Client and server use the same tier thresholds and prerequisites. */
public final class SkillPurchases {
    /** Узел дерева: ступень и узел, без которого его не взять (null, если такого нет). */
    private record Node(String id, int tier, String previous) {
    }

    /** Повторяет FightTree.NODE, ряды мечей и брони связаны, ряды 2 и 3 нет, размах требует м1. */
    private static final List<Node> FIGHT = List.of(
        new Node("м1", 1, null), new Node("м2", 2, "м1"), new Node("м3", 3, "м2"), new Node("м4", 4, "м3"), new Node("м5", 5, "м4"),
        new Node("б1", 1, null), new Node("б2", 2, "б1"), new Node("б3", 3, "б2"), new Node("б4", 4, "б3"),
        new Node("лук", 2, null), new Node("скелеты", 3, null), new Node("крипер", 4, null),
        new Node("размах", 2, "м1"), new Node("щит", 3, null), new Node("прыжок", 4, null)
    );
    /** Повторяет MineTree.NODE, кирки и удача связаны по ряду, «сам» требует к3, «находки» доступны с четвёртой ступени. */
    private static final List<Node> MINE = List.of(
        new Node("к1", 1, null), new Node("к2", 2, "к1"), new Node("к3", 3, "к2"), new Node("к4", 4, "к3"), new Node("к5", 5, "к4"),
        new Node("сам", 3, "к3"), new Node("находки", 4, null),
        new Node("удача1", 3, null), new Node("удача2", 4, "удача1"), new Node("удача3", 5, "удача2")
    );
    private static final Set<String> TIER_BRANCHES = Set.of(
        OpenSkills.BORYA, OpenSkills.FIGHT, OpenSkills.MINE, OpenSkills.GARDEN, OpenSkills.HERD
    );

    private SkillPurchases() {
    }

    static boolean buyHome(String id) {
        return id != null && BoryaSkills.homeSkillIndex(id) >= 0
            && (BuildingProgress.upgrade(id) ? BuildingProgress.buy(id) : BoryaProgress.take2(id));
    }

    static boolean buyFriendship(String id) {
        return id != null && FriendshipRules.NODES.contains(id) && FriendshipProgress.buy(id);
    }

    static boolean buy(String branch, String id) {
        if (branch == null || id == null) return false;
        switch (branch) {
            case OpenSkills.BORYA:
                return BoryaSkills.bit(id) == 0 && BoryaSkills.homeSkillIndex(id) < 0 && BoryaProgress.take2(id);
            case OpenSkills.FIGHT:
                return OpenSkills.fight() && fightReachable(id) && FightProgress.take2(id);
            case OpenSkills.MINE:
                return OpenSkills.mine() && mineReachable(id) && MineProgress.take2(id);
            case OpenSkills.GARDEN:
            case OpenSkills.HERD:
                return BranchPoints.opensBranch(branch) && BranchPerks.orderly(branch).contains(id)
                    && BranchPoints.take2(branch, id, BranchPerks.prerequisite(branch, id));
            default:
                return false;
        }
    }

    public static boolean fightReachable(String id) {
        return reachable(FIGHT, FightProgress.NEED, OpenSkills.FIGHT, id);
    }

    static boolean hasMiningPurchase() {
        for (Node node : MINE) {
            if (MineProgress.costsPoint(node.id()) && mineReachable(node.id())) return true;
        }
        return false;
    }

    public static boolean mineReachable(String id) {
        return reachable(MINE, MineProgress.NEED, OpenSkills.MINE, id);
    }

    /** Окно показало игроку ступень ветки: только вперёд и не дальше настоящей ступени. */
    static boolean showTier(String branch, int tier) {
        if (!TIER_BRANCHES.contains(branch) || tier <= SkillTiers.show2(branch) || tier > SkillTiers.tier(branch)) {
            return false;
        }

        SkillTiers.show2(branch, tier);
        return true;
    }

    static boolean knownNode(String branch, String id) {
        return node(OpenSkills.FIGHT.equals(branch) ? FIGHT : MINE, id) != null;
    }

    static boolean knownWall(String branch, int wall) {
        int count = OpenSkills.FIGHT.equals(branch) ? FightProgress.NEED.length : MineProgress.NEED.length;
        return wall >= 1 && wall <= count;
    }

    /**
     * Окно боя или шахты показало стенки и узлы. Список только растёт, и в него попадает лишь то, что
     * окно и само туда кладёт: открытые стенки, доступные и взятые узлы.
     */
    static boolean showTree(String branch, List<Integer> walls, List<String> nodes) {
        boolean fight = OpenSkills.FIGHT.equals(branch);
        if (!fight && !OpenSkills.MINE.equals(branch)) {
            return false;
        }

        List<Node> tree = fight ? FIGHT : MINE;
        int[] need = fight ? FightProgress.NEED : MineProgress.NEED;
        List<Integer> oldWalls = fight ? FightProgress.showWall() : MineProgress.showWall();
        List<String> oldNodes = fight ? FightProgress.showNode() : MineProgress.showNode();
        Set<Integer> newWalls = new LinkedHashSet<>(oldWalls == null ? List.of() : oldWalls);
        Set<String> newNodes = new LinkedHashSet<>(oldNodes == null ? List.of() : oldNodes);
        for (int wall : walls) {
            if (knownWall(branch, wall) && wallOpens(tree, need, branch, wall)) {
                newWalls.add(wall);
            }
        }

        for (String id : nodes) {
            Node node = node(tree, id);
            if (node != null && (OpenSkills.opens(branch, id) || reachable(tree, need, branch, id))) {
                newNodes.add(id);
            }
        }

        if (oldWalls != null && oldNodes != null && newWalls.size() == oldWalls.size() && newNodes.size() == oldNodes.size()) {
            return false;
        }

        if (fight) {
            FightProgress.show2(new ArrayList<>(newWalls), new ArrayList<>(newNodes));
        } else {
            MineProgress.show2(new ArrayList<>(newWalls), new ArrayList<>(newNodes));
        }

        return true;
    }

    private static Node node(List<Node> tree, String id) {
        for (Node node : tree) {
            if (node.id().equals(id)) {
                return node;
            }
        }

        return null;
    }

    /** Как reachable в окнах боя и шахты. */
    private static boolean reachable(List<Node> tree, int[] need, String branch, String id) {
        Node node = node(tree, id);
        if (node == null || OpenSkills.opens(branch, id)) {
            return false;
        }

        for (int wall = 1; wall < node.tier(); wall++) {
            if (!wallOpens(tree, need, branch, wall)) {
                return false;
            }
        }

        return node.previous() == null || OpenSkills.opens(branch, node.previous());
    }

    /** Стенка после ступени {@code wall} открыта, когда на ступенях до неё взято не меньше NEED узлов. */
    private static boolean wallOpens(List<Node> tree, int[] need, String branch, int wall) {
        int taken = 0;
        for (Node node : tree) {
            if (node.tier() <= wall && OpenSkills.opens(branch, node.id())) {
                taken++;
            }
        }

        return taken >= need[wall - 1];
    }
}
