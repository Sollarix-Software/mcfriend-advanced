package net.donila.friend.glow;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;

final class BoryaQuips {
    private static final long CALM_AFTER = 20L * 60L * 5L;
    private static final Map<UUID, Habit> HABITS = new HashMap<>();
    private static final String[] SCARED = {
        "Аа! Я свечусь! Выключи!",
        "Нет-нет-нет. Меня теперь все видят!",
        "Ой. Ой-ой. Зачем я такой яркий?",
        "Эй! Я как лампа! Это плохо!",
        "Свечение?! Я не просил!",
        "Меня видно даже из-за стены. Мне страшно.",
        "Так. Я светюсь. Капец.",
        "Не надо так! Я же прятался!"
    };
    private static final String[] USED_TO_IT = {
        "Опять подсветка. Ну давай, ищи.",
        "Снова свечусь. Привык уже.",
        "Ладно, включай. Я тут, никуда не делся.",
        "О, опять лампа. Ну ищи, раз так хочется.",
        "Я уже даже не пугаюсь. Свети, свети.",
        "Я тебе что, маяк?",
        "Ну свечусь и свечусь. Красиво же."
    };
    private static final String[] FOUND = {
        "Да я и не терялся так то.",
        "Нашёл? А я тут стоял.",
        "Ну вот он я. Сюрприз.",
        "Искал-искал. А я рядом был.",
        "Всё, нашёл. Можно я больше не буду светиться?",
        "Я никуда не пропадал. Это ты отвернулся.",
        "Да я здесь. Честно. Весь этот поиск.",
        "Нашёлся сам, между прочим. Ты просто смотрел."
    };

    private BoryaQuips() {
    }

    static void forget(UUID id) { HABITS.remove(id); }
    static void clear() { HABITS.clear(); }

    static void glow(SearchPlayer player, BoryaEntity borya) {
        long now = player.time();
        Habit habit = HABITS.get(player.id());
        int times = 1;
        if (habit != null && now - habit.last < CALM_AFTER) {
            times = habit.times + 1;
        }
        HABITS.put(player.id(), new Habit(times, now));
        say(borya, times >= 3 ? USED_TO_IT : SCARED);
    }

    static void found(BoryaEntity borya) {
        say(borya, FOUND);
    }

    private static void say(BoryaEntity borya, String[] lines) {
        borya.bubble().say2(lines[borya.getRandom().nextInt(lines.length)]);
    }

    private record Habit(int times, long last) {
    }
}
