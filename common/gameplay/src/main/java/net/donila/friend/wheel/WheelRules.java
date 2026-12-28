package net.donila.friend.wheel;

import java.util.List;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.wood.Request;

/** Common action IDs and server-side eligibility. The platform supplies time and available actions. */
public abstract class WheelRules {
    WheelRules() {}

    static final int CRAFTING_TABLE_RADIUS = 20;
    static final String[] HOME_RECOGNIZED = new String[]{
        "Ага, понял. Значит, тут наш дом.",
        "Запомнил. Теперь буду знать, куда всё таскать.",
        "О, наконец-то. Тут наш дом, ясно.",
        "Хорошо, запомнил. Дом тут.",
        "Ладно, понял. Буду считать это нашим домом."
    };
    static final String[] WALLLESS_HOME = new String[]{
        "Как так? Вообще что это значит? Тут же даже стен нет...",
        "Дом? А стены где? Ну... ладно, запомнил.",
        "Вообще что это значит... Верстак в поле — и это дом? Ладно, пусть будет.",
        "Как так-то, ни стен, ни крыши... Но раз ты сказал дом — значит дом.",
        "Серьёзно? Вот это — наш дом? Ну ок, буду носить сюда.",
        "Я стен не вижу, если честно. Но ладно, запомнил где верстак."
    };
    public static final String HOME_FOLDER = "Дом…";
    public static final String GO = "иди";
    public static final String NOT_MOVE = "не_ходи";
    public static final String HOME2 = "домой";
    public static final String BED = "кровать";
    public static final String WOKE_HIM = "разбудить";
    public static final String TREE = "дерево";
    public static final String FOOD = "еды";
    public static final String HELP_BED = "грядки";
    public static final String HELP_BEAST = "звери";
    public static final String CONDUCT = "провожу";
    public static final String NOT_CONDUCT = "не_провожу";
    public static final String MINE_I_WILL_GO = "шахта_пошли";
    public static final String MINE_NO = "шахта_нет";
    public static final String GIVING_ORE = "отдай_руду";
    public static final String IN_MINE = "в_шахту";
    public static final double WOKE_HIM_NEARBY = 4.0;
    public static final double BORYA_FAR = 128.0;
    public static final double HAND = 6.0;
    static final String SHOW_PLACE = "Сначала покажи место";
    public static final String CRAFTING_TABLE_SHOW = "верстак_покажу";
    public static final String CRAFTING_TABLE_WHERE_WANTED = "верстак_где_хочешь";
    public static final String FOR_NOW_SO = "снаряжение_пока";
    public static final String FOOD_NO = "еда_нет";
    public static final String THIS_YOU_DAT = "это_тебе";
    public static final String GRIP = "дрова_хватит";
    public static final String HAND2 = "дрова_руками";
    public static final String MAY = "дрова_можно";
    public static final String CANNOT = "дрова_нельзя";
    public static final String GIVING = "дрова_отдай";
    public static final String LET = "дрова_пусть";
    public static final String NOT_MUST = "дрова_не_надо";
    static final String IN_MINE_ALREADY = "Боря и так уже это делает";
    static final String IN_MINE_AFTER_RAIN = "Пойдёт после дождя";
    static final String IN_MINE_WOUNDED = "Боря ранен";
    static final String FOOD_ALREADY = "Боря и так уже это делает";
    static final String MINE_LOCKED = "Сначала выйдите из шахты";
    static final String FAR_OFF_FROM_HOME = "Сначала вернитесь к дому";
    static final long REQUEST_WORD_AFTER = 3600L;
    static final String DEEPER_IN_MINE = "Мы глубоко в шахте";
    static final String[] REQUEST_WORD_EARLY = new String[]{
        "Сначала сам хоть что-нибудь сделай",
        "Только пришёл, а уже просишь?",
        "Пару минут поиграй сам",
        "Начни сам, просьбы подождут",
        "Боря пока посмотрит, как ты сам",
        "Ты тут главный, вот и начни",
        "Руки есть? Вот и начни",
        "Сначала покажи, как ты умеешь",
        "Сначала докажи, что ты не лентяй",
        "Хоть пару минут без просьб",
        "Сначала ты, потом Боря"
    };

    public static String signature(long GRAIN, int which) {
        return REQUEST_WORD_EARLY[Math.floorMod(Long.hashCode(GRAIN) + which, REQUEST_WORD_EARLY.length)];
    }

    static String wait(BoryaEntity borya) {
        return Wheel.waitAnswer(borya) ? "Сначала ответь Боре" : (borya.stockTree().showWait() ? SHOW_PLACE : "");
    }

    static boolean awaiting(BoryaEntity borya, Request request) {
        return borya.conduct() == BoryaEntity.SeeOff.ASKED
            || request != null && !request.question.isEmpty() && request.answer.isEmpty()
            || borya.gear().wait2()
            || borya.hunger().waitAnswer()
            || borya.mine().waitAnswer()
            || borya.stockTree().waitYourAnswer();
    }

    static String conduct(BoryaEntity borya) {
        if (borya.conduct() == BoryaEntity.SeeOff.ASKED || borya.mine().waitAnswer()) return "Сначала ответь Боре";
        return borya.conduct() == BoryaEntity.SeeOff.CONDUCT ? "Сначала проводи Борю" : "";
    }

    private static String unavailable(BoryaEntity borya, boolean mining) {
        if (borya.walled() != null) return "Боря замурован";
        if (borya.inFaint()) return "Боря в обмороке";
        if (borya.isSleeping()) return "Боря спит";
        if (borya.angry() && (mining || borya.angryRefusal())) return "Боря злится";
        return "";
    }

    public static String inMineCannot(BoryaEntity borya) {
        String conduct = conduct(borya);
        if (!conduct.isEmpty()) return conduct;
        if (borya.mine().locked()) return MINE_LOCKED;
        String reason = unavailable(borya, true);
        if (!reason.isEmpty()) return reason;
        if (borya.ownMine().inTrip()) return IN_MINE_ALREADY;
        if (!borya.existsPickaxe()) return "У Бори нет кирки";
        if (Tiredness.tired(borya)) return "Боря устал";
        return borya.getHealth() <= borya.getMaxHealth() / 2.0F ? IN_MINE_WOUNDED : "";
    }

    static void household(BoryaEntity borya, List<WheelShow.Answer> answer, String conduct, String wait) {
        String occupied = conduct.isEmpty() ? unavailable(borya, false) : conduct;
        if (occupied.isEmpty()) occupied = wait;
        String garden = OpenSkills.garden() ? occupied : "Открой навык «Грядки»";
        String animals = OpenSkills.husbandry() ? occupied : "Открой навык «Звери»";
        answer.add(new WheelShow.Answer(HELP_BED, "Поработай на грядках", garden.isEmpty(), garden, Wheel.ASKED));
        answer.add(new WheelShow.Answer(HELP_BEAST, "Покорми зверей", animals.isEmpty(), animals, Wheel.ASKED));
    }

    static WheelShow.Answer food2(BoryaEntity borya, String conduct, String wait) {
        String reason = foodRefusal(borya, conduct, wait);
        return new WheelShow.Answer(FOOD, "Найди еды", reason.isEmpty(), reason, Wheel.ASKED);
    }

    private static String foodRefusal(BoryaEntity borya, String conduct, String wait) {
        String early = Wheel.early(borya, 1);
        if (!early.isEmpty()) return early;
        if (!conduct.isEmpty()) return conduct;
        if (borya.mine().deeper(borya)) return DEEPER_IN_MINE;
        if (borya.mine().locked()) return MINE_LOCKED;
        String reason = unavailable(borya, false);
        if (!reason.isEmpty()) return reason;
        if ("дождь".equals(borya.foodRefusal())) return "Идёт дождь";
        if ("устал".equals(borya.foodRefusal())) return "Боря устал";
        return borya.foundFood() != null ? FOOD_ALREADY : wait;
    }

    static boolean homeQuestion(BoryaEntity borya, List<WheelShow.Answer> answer, long now) {
        HomeMemory.Question homeQuestion = borya.home().question(now);
        if (homeQuestion != HomeMemory.Question.NO) {
            boolean relocation = homeQuestion == HomeMemory.Question.MOVE_HOUSE;
            answer.add(new WheelShow.Answer("дом_да", relocation ? "Да, теперь живём тут" : "Насовсем, это наш дом", true, ""));
            answer.add(new WheelShow.Answer("дом_времянка", relocation ? "Нет, это времянка" : "Просто времянка", true, ""));
            return true;
        }
        return false;
    }
}
