package net.donila.friend.client.skills;

import java.util.List;
import java.util.Set;
import net.donila.friend.client.skills.SkillTree.Fan;
import net.donila.friend.client.skills.SkillTree.Node;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.SkillPurchases;

@ClientOnly
final class FightTree {
    static final List<Node> NODE = List.of(
        sword(
            "м1",
            1,
            "wooden_sword",
            List.of(),
            "Деревянный меч",
            "Боря уже взрослый кот! Пора бы ему научиться пользоваться мечом! Пока игрушечным, но и им можно неплохо так отпинать врага!",
            "Боря научится пользоваться деревянным мечом."
        ),
        sword(
            "м2",
            2,
            "stone_sword",
            List.of(),
            "Каменный меч",
            "Деревянный был для тренировки. Каменный тяжелее и бьёт больнее. Пора драться по-взрослому!",
            "Боря научится пользоваться каменным мечом."
        ),
        sword(
            "м3",
            3,
            "iron_sword",
            List.of(new Fan("golden_sword", -32.0F)),
            "Железный и золотой меч",
            "Настоящее оружие! Железный надёжный, золотой красивый, но быстро ломается. Боря возьмёт тот, что найдётся.",
            "Боря научится пользоваться железным и золотым мечом."
        ),
        sword(
            "м4",
            4,
            "diamond_sword",
            List.of(),
            "Алмазный меч",
            "Острый, прочный и очень дорогой! Боря будет начищать его каждый вечер, чтобы блестел.",
            "Боря научится пользоваться алмазным мечом."
        ),
        sword(
            "м5",
            5,
            "netherite_sword",
            List.of(),
            "Незеритовый меч",
            "Самый крепкий меч на свете, его не берёт даже лава! Сам Боря такой никогда не скрафтит. Только если ты подаришь.",
            "Боря научится пользоваться незеритовым мечом."
        ),
        armor(
            "б1",
            1,
            "leather_chestplate",
            List.of(new Fan("chainmail_chestplate", 30.0F)),
            "Кожаная и кольчужная броня",
            "Первая броня Бори! Кожаная мягкая и тёплая, кольчужная звенит при каждом шаге. Уже не так страшно!",
            "Боря научится носить кожаную и кольчужную броню."
        ),
        armor(
            "б2",
            2,
            "iron_chestplate",
            List.of(new Fan("golden_chestplate", 30.0F)),
            "Железная и золотая броня",
            "Броня как у настоящего воина! Золотая, правда, больше для красоты.",
            "Боря научится носить железную и золотую броню."
        ),
        armor(
            "б3",
            3,
            "diamond_chestplate",
            List.of(),
            "Алмазная броня",
            "Крепкая и красивая! Мобам теперь придётся очень постараться, чтобы Боре было больно.",
            "Боря научится носить алмазную броню."
        ),
        armor(
            "б4",
            4,
            "netherite_chestplate",
            List.of(),
            "Незеритовая броня",
            "Самая прочная броня на свете! Сам Боря такую никогда не скрафтит. Только если ты подаришь.",
            "Боря научится носить незеритовую броню."
        ),
        new Node(
            0,
            "лук",
            2,
            2,
            "bow",
            false,
            -1,
            -1,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Лук",
            "Врага можно бить издалека и не подходить близко! Для Бори это просто мечта.",
            "Боря научится стрелять из лука."
        ),
        new Node(
            0,
            "скелеты",
            2,
            3,
            "skeleton",
            true,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Скелеты",
            "Скелеты целятся всю ночь, а попасть не могут. Боре их даже немного жалко.",
            "Боря научится уворачиваться от стрел."
        ),
        new Node(
            0,
            "крипер",
            2,
            4,
            "creeper",
            true,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Крипер",
            "Крипера Боря всё ещё боится. Зато придумал свою собственную технику, как победить его и не взорваться! Ну, или подсмотрел у кое-кого.",
            "Боря научится побеждать криперов."
        ),
        new Node(
            0,
            "размах",
            3,
            2,
            "sword_sweep",
            false,
            0,
            0,
            -11.0F,
            13.0F,
            List.of(),
            32,
            "м1",
            "Размашистый удар",
            "Зачем бить по одному, если можно всех сразу? Зомби, которые пришли толпой, сильно пожалеют!",
            "Боря научится бить с размаху, задевая всех мобов рядом."
        ),
        new Node(
            0,
            "щит",
            3,
            3,
            "shield",
            false,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Щит",
            "Стрелы и удары зомби теперь достаются щиту! А Боря за ним цел и невредим.",
            "Боря научится закрываться щитом."
        ),
        new Node(
            0,
            "прыжок",
            3,
            4,
            "sword_jump",
            false,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            48,
            null,
            "Удар в прыжке",
            "Секретная техника Бори! Подпрыгнуть, замахнуться и ударить сверху. Только никому не рассказывай!",
            "Боря научится бить в прыжке. Такой удар сильнее обычного."
        )
    );
    private static final Set<Integer> WITHOUT_LINK_N = Set.of(2, 3);

    static final SkillTree TREE = new SkillTree(NODE, WITHOUT_LINK_N, FightProgress.NEED,
        FightProgress::take, SkillPurchases::fightReachable);

    private FightTree() {}

    private static Node sword(String id, int st, String icon, List<Fan> fan, String name, String joke, String give) {
        return new Node(0, id, 0, st, icon, false, 0, 0, -11.0F, 13.0F, fan, 32, null, name, joke, give);
    }

    private static Node armor(String id, int st, String icon, List<Fan> fan, String name, String joke, String give) {
        return new Node(0, id, 1, st, icon, false, 0, 0, 0.0F, 13.0F, fan, 32, null, name, joke, give);
    }
}
