package net.donila.friend.okno;

import static net.donila.friend.okno.TaskLine.*;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;

/** The server names tasks once. The item registry and stack-copy methods live in TaskLine. */
final class TaskLabels {
    private TaskLabels() {}

    private static final Map<String, TaskLine.Manner> DOES = Map.ofEntries(
        Map.entry("nothing to do", thing2("Ничего не делает", item("CLOCK"))),
        Map.entry("дома", thing2("Дома", item("OAK_DOOR"))),
        Map.entry("ходить за мной", thing2("Идёт за тобой", item("COMPASS"))),
        Map.entry("добыть дерево", thing2("Рубит дерево для тебя", item("OAK_LOG"))),
        Map.entry("Поесть", thing2("Ищет, что поесть", item("COOKED_BEEF"))),
        Map.entry("спать", thing2("Спит", item("RED_BED"))),
        Map.entry("нести кровать", thing2("Несёт кровать", item("RED_BED"))),
        Map.entry("дерётся", thing2("Дерётся", item("IRON_SWORD"))),
        Map.entry("враг атакует", thing2("Прячется от врага", item("SHIELD"))),
        Map.entry("страх", thing2("Боится", item("RABBIT_FOOT"))),
        Map.entry("грохот", thing2("Испугался грохота", item("GUNPOWDER"))),
        Map.entry("укрыться", thing2("Прячется от дождя", item("WATER_BUCKET"))),
        Map.entry("вылез из воды", thing2("Вылез из воды", item("LILY_PAD"))),
        Map.entry("цветок", inLeftSide("Рассматривает цветок")),
        Map.entry("получил", inLeftSide("Рассматривает подарок")),
        Map.entry("рыба", inLeftSide("Рассматривает рыбу")),
        Map.entry("отдаёт обратно", inLeftSide("Отдаёт тебе вещь")),
        Map.entry("поднимает, что ты бросил", new TaskLine.Manner("Подбирает, что ты бросил", TaskLine::throwName3, 0)),
        Map.entry("замурован", thing2("Выбирается из ловушки", item("IRON_PICKAXE"))),
        Map.entry("уступает", thing2("Уступает тебе место", item("OAK_PLANKS"))),
        Map.entry("ворчит на тебя", thing2("Ворчит на тебя", item("GOAT_HORN"))),
        Map.entry("сказать тебе", thing2("Хочет тебе что-то сказать", item("WRITABLE_BOOK"))),
        Map.entry("издали", thing2("Смотрит издали", item("SPYGLASS"))),
        Map.entry("разобрать стройку", thing2("Разбирает свою стройку", item("COBBLESTONE"))),
        Map.entry("копает себе землю", thing2("Копает себе землю", item("DIRT"))),
        Map.entry("рубит себе дерево", thing2("Рубит себе дерево", item("OAK_LOG"))),
        Map.entry("делает топор", makes("Делает топор", item("WOODEN_AXE"))),
        Map.entry("делает кирку", makes("Делает кирку", item("WOODEN_PICKAXE"))),
        Map.entry("делает лопату", makes("Делает лопату", item("WOODEN_SHOVEL"))),
        Map.entry("делает мотыгу", makes("Делает мотыгу", item("WOODEN_HOE"))),
        Map.entry("делает меч", makes("Делает меч", item("WOODEN_SWORD"))),
        Map.entry("идёт за камнем", thing2("Идёт за камнем", item("COBBLESTONE"))),
        Map.entry("копает себе камень", thing2("Копает себе камень", item("COBBLESTONE"))),
        Map.entry("просит булыжник", thing2("Просит булыжник", item("COBBLESTONE"))),
        Map.entry("берёт булыжник из сундука", thing2("Берёт булыжник из сундука", item("CHEST"))),
        Map.entry("берёт дерево из сундука", thing2("Берёт дерево из сундука", item("CHEST"))),
        Map.entry("кладёт дерево в сундук", thing2("Кладёт дерево в сундук", item("CHEST"))),
        Map.entry("берёт инструмент из сундука", thing2("Берёт инструмент из сундука", item("CHEST"))),
        Map.entry("ставит верстак", thing2("Ставит верстак", item("CRAFTING_TABLE"))),
        Map.entry("забирает свой верстак", thing2("Забирает свой верстак", item("CRAFTING_TABLE"))),
        Map.entry("делает себе вещи", thing2("Делает себе вещи", item("CRAFTING_TABLE"))),
        Map.entry("идёт за деревом", thing2("Идёт за деревом", item("OAK_LOG"))),
        Map.entry("просит дерево", thing2("Просит дерево", item("OAK_LOG"))),
        Map.entry("берёт железо из сундука", thing2("Берёт железо из сундука", item("CHEST"))),
        Map.entry("берёт топливо из сундука", thing2("Берёт топливо из сундука", item("CHEST"))),
        Map.entry("просит железо", thing2("Просит железо", item("IRON_INGOT"))),
        Map.entry("ставит печку", thing2("Ставит печку", item("FURNACE"))),
        Map.entry("плавит железо", thing2("Плавит железо", item("FURNACE"))),
        Map.entry("просит вернуть", thing2("Просит вернуть своё", item("FURNACE"))),
        Map.entry("подбирает своё у печки", thing2("Подбирает своё у печки", item("FURNACE"))),
        Map.entry("забирает свою печку", thing2("Забирает свою печку", item("FURNACE"))),
        Map.entry("делает нагрудник", makes("Делает нагрудник", item("IRON_CHESTPLATE"))),
        Map.entry("делает поножи", makes("Делает поножи", item("IRON_LEGGINGS"))),
        Map.entry("делает ботинки", makes("Делает ботинки", item("IRON_BOOTS"))),
        Map.entry("делает шлем", makes("Делает шлем", item("IRON_HELMET"))),
        Map.entry("делает щит", makes("Делает щит", item("SHIELD"))),
        Map.entry("берёт блоки из сундука", thing2("Берёт блоки из сундука", item("CHEST"))),
        Map.entry("кладёт лишние блоки в сундук", thing2("Кладёт лишние блоки в сундук", item("CHEST"))),
        Map.entry("собирает саженцы", thing2("Собирает саженцы", item("OAK_SAPLING"))),
        Map.entry("кладёт саженцы в сундук", thing2("Кладёт саженцы в сундук", item("CHEST"))),
        Map.entry("берёт саженцы из сундука", thing2("Берёт саженцы из сундука", item("CHEST"))),
        Map.entry("сажает рощу", thing2("Сажает рощу", item("OAK_SAPLING"))),
        Map.entry("идёт домой", thing2("Идёт домой", item("OAK_DOOR"))),
        Map.entry("домой пешком", thing2("Идёт домой пешком", item("COMPASS"))),
        Map.entry("ведёт домой", thing2("Ведёт тебя домой", item("COMPASS"))),
        Map.entry("добывает руду", thing2("Добывает руду", item("RAW_IRON"))),
        Map.entry("показывает руду", thing2("Показывает руду", item("RAW_IRON"))),
        Map.entry("подбирает твою руду", thing2("Подбирает руду", item("RAW_IRON"))),
        Map.entry("отдаёт твою руду", thing2("Отдаёт руду", item("RAW_IRON"))),
        Map.entry("отдаёт свою руду", thing2("Отдаёт руду", item("RAW_IRON"))),
        Map.entry("кладёт руду в сундук", thing2("Кладёт руду в сундук", item("CHEST"))),
        Map.entry("ждёт у входа", thing2("Ждёт тебя у входа", item("TORCH"))),
        Map.entry("в своей шахте", thing2("В своей шахте", item("IRON_PICKAXE"))),
        Map.entry("подготовка к шахте", thing2("Готовится к шахте", item("TORCH"))),
        Map.entry("обморок", special("В обмороке", LIGHTNING)),
        Map.entry("без сознания", special("Без сознания", HEART)),
        Map.entry("грустит о кирке хозяйки", withoutIcon("Грустит о кирке хозяйки")),
        Map.entry("ценное", withoutIcon("Ценное")),
        Map.entry("за подарком на ходу", withoutIcon("За подарком на ходу")),
        Map.entry("играет с кристаллами", withoutIcon("Играет с кристаллами")),
        Map.entry("инструмент", withoutIcon("Инструмент")),
        Map.entry("после сна в шахте", withoutIcon("После сна в шахте")),
        Map.entry("прислушивается", withoutIcon("Прислушивается")),
        Map.entry("просит кусочек", withoutIcon("Просит кусочек")),
        Map.entry("просится с тобой в шахту", withoutIcon("Просится с тобой в шахту")),
        Map.entry("просится в шахту", withoutIcon("Просится в шахту")),
        Map.entry("просится тренироваться", withoutIcon("Просится тренироваться")),
        Map.entry("разглядывает", withoutIcon("Разглядывает")),
        Map.entry("идёт разгрузиться", withoutIcon("Идёт разгрузиться")),
        Map.entry("кладёт лишнее в сундук", withoutIcon("Кладёт лишнее в сундук")),
        Map.entry("тушится", withoutIcon("Тушится")),
        Map.entry("учится копать", withoutIcon("Учится копать")),
        Map.entry("рвёт ягоды", withoutIcon("Рвёт ягоды")),
        Map.entry("помогает на грядках", thing2("Помогает на грядках", item("IRON_HOE"))),
        Map.entry("помогает разводить зверей", thing2("Помогает разводить зверей", item("WHEAT")))
    );
    private static final TaskLine.Manner COMMAND_ORDER = thing2("Выполняет приказ", item("MAP"));
    private static final TaskLine.Manner NOTHING = DOES.get("nothing to do");

    static TaskLine.Task from(BoryaEntity b) {
        String mining = b.ownMine().status();
        if (!mining.isEmpty()) {
            return new TaskLine.Task(mining, stack(item("IRON_PICKAXE")), WITHOUT);
        }
        net.donila.friend.task.Task task2 = b.tasks().current();
        TaskLine.Manner how = b.ordered() ? COMMAND_ORDER : (task2 == null ? NOTHING : DOES.get(task2.name()));
        if (how == null) {
            String name = task2.name();
            return new TaskLine.Task(name.isEmpty() ? NOTHING.lines() : Character.toUpperCase(name.charAt(0)) + name.substring(1), empty(), 0);
        } else {
            return new TaskLine.Task(how.lines(), how.icon().apply(b), how.special2());
        }
    }
}
