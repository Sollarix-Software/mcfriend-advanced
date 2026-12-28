package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BuildingProgress;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.client.skills.Branches.*;
import net.donila.friend.skills.FriendshipRules;
import net.donila.friend.skills.FriendshipProgress;

@ClientOnly
final class BranchCatalog {
    private BranchCatalog() {}

    static final Set<String> BUGGED2 = Set.of("шахта", "добыча");
    static final String BUGGED = "Пока очень забаговано";
    static final int BUGGED_COLOR = 16733525;
    private static final String[] MATERIAL = new String[]{"Деревянные", "Каменные и золотые", "Железные", "Алмазные", "Незеритовые"};
    private static final String[] THAN = new String[]{"деревянными", "каменными и золотыми", "железными", "алмазными", "незеритовыми"};

    private static final String[] TOOLS = {"wooden", "stone", "iron", "diamond", "netherite"};

    static Branch borya(boolean recovery) {
        List<Node> node = new ArrayList<>();
        for (int i = 0; i < TOOLS.length; i++) {
            String material = TOOLS[i];
            node.add(new Node("и" + (i + 1), 0, i + 1, Kind.MAY, Branches.icon(material + "_axe"),
                -1.0F, -2.0F, -11.0F, 13.0F,
                List.of(new Fan(Branches.icon(material + "_shovel"), -38.0F), new Fan(Branches.icon(material + "_hoe"), 38.0F)),
                true, Sign.NOTHING, MATERIAL[i] + " инструменты", "Работает " + THAN[i] + " инструментами."));
        }
        node.add(node("бой", 1, 1, "iron_sword",
            "Бой", "Учится драться. Открывает ветку боя."));
        node.add(node("шахта", 1, 2, "lantern",
            "Шахта", "Ходит с тобой в шахту."));
        node.add(node("добыча", 1, 4, "crafting_table",
            "Добыча", "Сам делает себе вещи."));
        node.add(node(BoryaSkills.BED, 2, 1, "wooden_hoe",
            "Грядки", "Боря помогает на грядках. Открывает ветку садовничества."));
        node.add(node(BoryaSkills.BEAST, 2, 3, "wheat",
            "Звери", "Боря разводит и стрижёт зверей. Открывает ветку животноводства."));
        if (recovery) {
            node.add(recoveryNode(BoryaSkills.FIRST_AID, 2, "ghast_tear"));
            node.add(recoveryNode(BoryaSkills.RETURN_ITEMS, 3, "recovery_compass"));
        }
        node.add(node(BoryaSkills.BAG_II, 3, 1, "chest",
            "Мешок II", "Уровень II — 18 обычных ячеек вместо 9."));
        if (recovery) {
            node.add(recoveryNode(BoryaSkills.FIRST_AID, 2, "ghast_tear"));
            node.add(recoveryNode(BoryaSkills.RETURN_ITEMS, 3, "recovery_compass"));
        }
        node.add(node(BoryaSkills.BAG_III, 3, 4, "barrel",
            "Мешок III", "Уровень III — 27 обычных ячеек вместо 18."));
        node.add(node(BoryaSkills.BUILD_UNLOCK, 1, 5, "brick",
            "Строительство", "Открывает ветку строительства. Боря чинит разрывы в заборах дома до 2 блоков."));
        node.add(friendshipNode(BoryaSkills.FRIENDSHIP_UNLOCK, 3, 5, "campfire"));
        if (!recovery) {
            for (int column = 2; column <= 3; column++) {
                node.add(new Node("?3" + column, 3, column, Kind.EMPTY, Branches.icon(null),
                    0, 0, 0, 0, List.of(), true, Sign.NOTHING, "", ""));
            }
        }
        return new Branch(
            "borya",
            "Боря",
            McFriend.id("textures/gui/skills/branch_borya.png"),
            List.copyOf(node),
            List.of("Инструменты", "Ловкость", "Выносливость", "Мешок"),
            Set.of()
        );
    }

    static Branch tacz() {
        return new Branch("tacz", "TaCZ",
            McFriend.id("textures/gui/skills/branch_borya.png"),
            List.of(taczNode(BoryaSkills.TACZ_SINGLE, 1, "crossbow"),
                taczNode(BoryaSkills.TACZ_RELOAD, 2, "iron_nugget"),
                taczNode(BoryaSkills.TACZ_SEQUENCE, 3, "redstone")),
            List.of("", "TaCZ", "", ""), Set.of());
    }

    static Branch friendship() {
        return new Branch(FriendshipProgress.BRANCH, "Дружба",
            McFriend.id("textures/gui/skills/branch_borya.png"),
            List.of(
                friendshipNode(FriendshipRules.SHARE_SUPPLIES, 0, 1, "bread"),
                friendshipNode(FriendshipRules.DANGER_SENSE, 0, 2, "spyglass"),
                friendshipNode(FriendshipRules.DONT_GET_LOST, 1, 2, "compass"),
                friendshipNode(FriendshipRules.QUICK_RECONCILE, 0, 3, "golden_apple"),
                friendshipNode(FriendshipRules.CAMP_REST, 1, 3, "campfire"),
                friendshipNode(FriendshipRules.SHOULDER_TO_SHOULDER, 0, 4, "shield"),
                friendshipNode(FriendshipRules.HOUSEHOLD_HELP, 1, 4, "coal"),
                friendshipNode(FriendshipRules.LOOT_GUARD, 0, 5, "chest"),
                friendshipNode(FriendshipRules.WALK_GIFTS, 1, 5, "poppy")
            ),
            List.of("В походе", "Рядом и дома", "", ""), Set.of());
    }

    static Branch building() {
        return new Branch(BuildingProgress.BRANCH, "Строительство",
            McFriend.id("textures/gui/skills/branch_borya.png"),
            List.of(node(BoryaSkills.BUILD_I, 1, 2, "oak_fence",
            "Строительство I", "Предлагает заполнить разрывы в заборах дома, до 4 блоков."),
                node(BoryaSkills.BUILD_II, 1, 3, "bricks",
            "Строительство II", "Чинит разрывы до 8 блоков и предлагает продолжение стены на 3 блока.")),
            List.of("", "Строительство", "", ""), Set.of());
    }

    private static Node taczNode(String id, int column, String icon) {
        return new Node(id, 1, column, Kind.MAY, Branches.icon(icon), -1.0F, -2.0F, -11.0F,
            13.0F, List.of(), true, Sign.NOTHING, "mcfriend.tacz.skill." + id, "mcfriend.tacz.skill." + id + ".desc");
    }

    private static Node friendshipNode(String id, int row, int column, String icon) {
        return new Node(id, row, column, Kind.MAY, Branches.icon(icon), -1.0F, -2.0F, -11.0F,
            13.0F, List.of(), true, Sign.NOTHING, "mcfriend.friendship.skill." + id, "mcfriend.friendship.skill." + id + ".desc");
    }

    private static Node recoveryNode(String id, int column, String icon) {
        return new Node(id, 3, column, Kind.MAY, Branches.icon(icon), -1.0F, -2.0F, -11.0F,
            13.0F, List.of(), true, Sign.NOTHING, "mcfriend.recovery.skill." + id, "mcfriend.recovery.skill." + id + ".desc");
    }

    private static Node node(String id, int row, int column, String icon, String name, String description) {
        return new Node(id, row, column, Kind.MAY, Branches.icon(icon), -1.0F, -2.0F, -11.0F,
            13.0F, List.of(), true, Sign.NOTHING, name, description);
    }
}
