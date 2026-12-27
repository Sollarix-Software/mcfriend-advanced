package net.donila.friend.skills;

import java.util.List;

/**
 * Проверки сервера для запросов окна навыков от клиента выделенного сервера.
 *
 * <p>Окна боя и шахты решают, что можно купить, по своим таблицам узлов, а {@link FightProgress#take2}
 * и {@link MineProgress#take2} проверяют только очки. Клиенту сервер не верит, поэтому ниже та же
 * доступность, что в окнах: стенки ступеней ({@code NEED}) и предыдущий узел в ряду.
 */
final class SkillRules {
    /** Узел дерева: ступень и узел, без которого его не взять (null, если такого нет). */
    private record Node(String id, int tier, String previous) {
    }

    /** Повторяет FightScreen.NODE: ряды мечей и брони связаны, ряды 2 и 3 нет, размах требует м1. */
    private static final List<Node> FIGHT = List.of(
        new Node("м1", 1, null), new Node("м2", 2, "м1"), new Node("м3", 3, "м2"), new Node("м4", 4, "м3"), new Node("м5", 5, "м4"),
        new Node("б1", 1, null), new Node("б2", 2, "б1"), new Node("б3", 3, "б2"), new Node("б4", 4, "б3"),
        new Node("лук", 2, null), new Node("скелеты", 3, null), new Node("крипер", 4, null),
        new Node("размах", 2, "м1"), new Node("щит", 3, null), new Node("прыжок", 4, null)
    );
    /** Повторяет MineScreen.NODE: кирки и удача связаны по ряду, «сам» требует к3, «находки» идут за «сам». */
    private static final List<Node> MINE = List.of(
        new Node("к1", 1, null), new Node("к2", 2, "к1"), new Node("к3", 3, "к2"), new Node("к4", 4, "к3"), new Node("к5", 5, "к4"),
        new Node("сам", 3, "к3"), new Node("находки", 4, "сам"),
        new Node("удача1", 3, null), new Node("удача2", 4, "удача1"), new Node("удача3", 5, "удача2")
    );
    private SkillRules() {
    }

    static boolean buy(String branch, String id) {
        return switch (branch) {
            case OpenSkills.BORYA -> BoryaSkills.homeSkillIndex(id) >= 0
                && (BuildingProgress.upgrade(id) ? BuildingProgress.buy(id) : BoryaProgress.take2(id));
            case OpenSkills.FIGHT -> OpenSkills.fight() && reachable(FIGHT, FightProgress.NEED, branch, id) && FightProgress.take2(id);
            case OpenSkills.MINE -> OpenSkills.mine() && reachable(MINE, MineProgress.NEED, branch, id) && MineProgress.take2(id);
            case OpenSkills.GARDEN, OpenSkills.HERD -> BranchPoints.opensBranch(branch)
                && BranchPerks.orderly(branch).contains(id)
                && BranchPoints.take2(branch, id, ancestor(branch, id));
            default -> false;
        };
    }

    /** Как BranchScreen.ancestor: предыдущий перк ряда, если дальше по ряду ещё ничего не взято. */
    private static String ancestor(String branch, String id) {
        List<String> node = BranchPerks.orderly(branch);
        int at = node.indexOf(id);
        for (int i = at + 1; i < node.size(); i++) {
            if (OpenSkills.opens(branch, node.get(i))) {
                return null;
            }
        }

        return at > 0 ? node.get(at - 1) : null;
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
