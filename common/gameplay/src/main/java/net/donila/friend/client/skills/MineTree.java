package net.donila.friend.client.skills;

import java.util.List;
import java.util.Set;
import net.donila.friend.client.skills.SkillTree.Fan;
import net.donila.friend.client.skills.SkillTree.Node;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.SkillPurchases;

@ClientOnly
final class MineTree {
    static final List<Node> NODE = List.of(
        pickaxe(
            "к1",
            1,
            "wooden_pickaxe",
            List.of(),
            "Деревянная кирка",
            "Старая кирка ведьмы так и лежала у Бори без дела. Боря посмотрел, как ты копаешь, и решил попробовать сам!",
            "Боря научится пользоваться деревянной киркой."
        ),
        pickaxe(
            "к2",
            2,
            "stone_pickaxe",
            List.of(new Fan("golden_pickaxe", -32.0F)),
            "Каменная и золотая кирка",
            "Каменная кирка крепче старой и берёт уже железо! Золотая копает быстрее всех, но ломается почти сразу.",
            "Боря научится пользоваться каменной и золотой киркой."
        ),
        pickaxe(
            "к3",
            3,
            "iron_pickaxe",
            List.of(),
            "Железная кирка",
            "Настоящая кирка шахтёра! С ней Боре по силам и золото, и алмазы. Главное, не кричать от радости на всю пещеру, когда увидишь эти самые алмазы.",
            "Боря научится пользоваться железной киркой."
        ),
        pickaxe(
            "к4",
            4,
            "diamond_pickaxe",
            List.of(),
            "Алмазная кирка",
            "Кирка из алмазов, чтобы добывать алмазы! Боря так и не понял, как это работает. Но копать ей одно удовольствие.",
            "Боря научится пользоваться алмазной киркой."
        ),
        pickaxe(
            "к5",
            5,
            "netherite_pickaxe",
            List.of(),
            "Незеритовая кирка",
            "Самая крепкая кирка на свете, её не берёт даже лава! Сам Боря такую никогда не скрафтит. Только если ты подаришь.",
            "Боря научится пользоваться незеритовой киркой."
        ),
        thing2(
            "сам",
            2,
            3,
            "lantern",
            "к3",
            "Сам ходит в шахту",
            "Боря больше не боится темноты! Теперь он сам ходит в шахту, когда ему нужна руда. Или когда ты очень попросишь.",
            "Боря научится ходить в шахту без тебя, сам или по твоей просьбе."
        ),
        thing2(
            "удача1",
            0,
            3,
            "rabbit_foot",
            "Удача I",
            "Зачарование «Удача» на Борю почему-то не работает. Но Боря кот, поэтому у него есть своя удача. Не спрашивай, как это работает.",
            "Боря научится иногда добывать с блока больше руды."
        ),
        thing2(
            "удача2",
            0,
            4,
            "rabbit_foot",
            "Удача II",
            "Удача Бори растёт! Руда будто сама просится к нему в лапы.",
            "Боря будет чаще добывать с блока больше руды."
        ),
        thing2(
            "удача3",
            0,
            5,
            "rabbit_foot",
            "Удача III",
            "Самый везучий кот во всей шахте! Руда у него выпадает двойной так часто, что Боря перестал удивляться.",
            "Боря будет ещё чаще добывать с блока больше руды."
        ),
        thing2(
            "находки",
            2,
            4,
            "enchanted_book",
            "Находки",
            "Все коты носят друзьям подарки. Только Боря вместо мышей тащит из шахты кое-что поинтереснее!",
            "Боря научится приносить из шахты находки: зачарованные книги, золотые яблоки и пластинки."
        )
    );
    private static final Set<Integer> WITHOUT_LINK_N = Set.of(3);

    static final SkillTree TREE = new SkillTree(NODE, WITHOUT_LINK_N, MineProgress.NEED,
        MineProgress::take, SkillPurchases::mineReachable);

    private MineTree() {}

    private static Node pickaxe(String id, int st, String icon, List<Fan> fan, String name, String joke, String give) {
        return new Node(3, id, 1, st, icon, false, -1, -2, -11.0F, 13.0F, fan, 32, null, name, joke, give);
    }

    private static Node thing2(String id, int row, int st, String icon, String name, String joke, String give) {
        return thing2(id, row, st, icon, null, name, joke, give);
    }

    private static Node thing2(String id, int row, int st, String icon, String need, String name, String joke, String give) {
        return new Node(3, id, row, st, icon, false, 0, 0, 0.0F, 13.0F, List.of(), 32, need, name, joke, give);
    }

    static boolean pickaxe(Node n) {
        return "к1".equals(n.id());
    }
}
