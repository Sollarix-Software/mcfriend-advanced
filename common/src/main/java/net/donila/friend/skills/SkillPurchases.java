package net.donila.friend.skills;

import java.util.List;

/** Purchase requirements shared by the client skill trees and the server request handler. */
public final class SkillPurchases {
    private record Node(String id, int tier, String previous) {}

    private static final List<Node> FIGHT = List.of(
        new Node("м1", 1, null), new Node("м2", 2, "м1"), new Node("м3", 3, "м2"),
        new Node("м4", 4, "м3"), new Node("м5", 5, "м4"),
        new Node("б1", 1, null), new Node("б2", 2, "б1"), new Node("б3", 3, "б2"), new Node("б4", 4, "б3"),
        new Node("лук", 2, null), new Node("скелеты", 3, null), new Node("крипер", 4, null),
        new Node("размах", 2, "м1"), new Node("щит", 3, null), new Node("прыжок", 4, null)
    );

    private static final List<Node> MINE = List.of(
        new Node("к1", 1, null), new Node("к2", 2, "к1"), new Node("к3", 3, "к2"),
        new Node("к4", 4, "к3"), new Node("к5", 5, "к4"), new Node("сам", 3, "к3"),
        new Node("удача1", 3, null), new Node("удача2", 4, "удача1"),
        new Node("удача3", 5, "удача2"), new Node("находки", 4, null)
    );

    private SkillPurchases() {}

    static boolean buy(String branch, String id) {
        return switch (branch) {
            case "fight" -> OpenSkills.fight() && reachable(branch, id, FIGHT, FightProgress.NEED) && FightProgress.take2(id);
            case "mine" -> OpenSkills.mine() && reachable(branch, id, MINE, MineProgress.NEED) && MineProgress.take2(id);
            case OpenSkills.GARDEN, OpenSkills.HERD -> {
                List<String> nodes = BranchPerks.orderly(branch);
                int index = nodes.indexOf(id);
                yield index >= 0 && BranchPoints.opensBranch(branch)
                    && BranchPoints.take2(branch, id, index == 0 ? null : nodes.get(index - 1));
            }
            case "borya" -> BoryaSkills.bit(id) == 0 && BoryaSkills.homeSkillIndex(id) < 0 && BoryaProgress.take2(id);
            default -> false;
        };
    }

    public static boolean fightReachable(String id) {
        return reachable("fight", id, FIGHT, FightProgress.NEED);
    }

    public static boolean mineReachable(String id) {
        return reachable("mine", id, MINE, MineProgress.NEED);
    }

    private static boolean reachable(String branch, String id, List<Node> nodes, int[] required) {
        Node node = nodes.stream().filter(entry -> entry.id.equals(id)).findFirst().orElse(null);
        if (node == null || OpenSkills.opens(branch, id)
                || node.previous != null && !OpenSkills.opens(branch, node.previous)) return false;
        for (int tier = 1; tier < node.tier; tier++) {
            int unlocked = 0;
            for (Node entry : nodes) {
                if (entry.tier <= tier && OpenSkills.opens(branch, entry.id)) unlocked++;
            }
            if (unlocked < required[tier - 1]) return false;
        }
        return true;
    }
}
