package net.donila.friend.talk;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Shared syntax for Russian source lines and their numbered translations. */
abstract class LineGrammar {
    static final Pattern MARK = Pattern.compile("\\[([^\\]]+)\\]");
    static final Pattern TAIL = Pattern.compile("\\s*\\[([^\\]]+)\\]\\s*$");
    static final String FOLDER = "assets/mcfriend/lines/";
    static final String TRANSLATED_FOLDER = "assets/mcfriend/lines_%s/";
    static final Map<String, String> ENGLISH_MARK = Map.of("где", "where", "вещь", "item", "руда", "ore", "кирка", "pickaxe");
    static final Pattern WITH_NUMBER = Pattern.compile("^\\d+\\.\\s*(.*)$");
    static final Pattern PRIORITY_LINES = Pattern.compile("^приоритет\\s+(-?\\d+)$");
    static final Pattern GAZE_LINES = Pattern.compile("^взгляд\\s+(.+)$");
    static final Pattern VOICE_LINES = Pattern.compile("^голос\\s+(.+)$");
    static final String THEN = ", потом ";
    static final Map<String, Integer> GAZE2 = Map.ofEntries(
        Map.entry("удивление", 6),
        Map.entry("прищур", 3),
        Map.entry("испуг", 5),
        Map.entry("обычный", 0),
        Map.entry("сильный прищур", 7),
        Map.entry("вопрос", 8),
        Map.entry("радость", 9),
        Map.entry("не испугался", 10),
        Map.entry("злость", 11),
        Map.entry("грусть", 12),
        Map.entry("обида", 13),
        Map.entry("недовольный", 14),
        Map.entry("настороженный", 15),
        Map.entry("страх", 16)
    );
    static final double YOU_DAT_LISTEN = 16.0;
    static final Pattern GROUP_LINES = Pattern.compile("^группа\\s+([a-z0-9_]+)$");
    static final Pattern FROM_AFAR_LINES = Pattern.compile("^издалека(?:\\s+(\\d+))?$");
    static final double FROM_AFAR_USUALLY = 16.0;
    public static final List<String> FLOWERS_USUALLY = List.of(
        "dandelion",
        "poppy",
        "blue_orchid",
        "allium",
        "azure_bluet",
        "red_tulip",
        "orange_tulip",
        "white_tulip",
        "pink_tulip",
        "oxeye_daisy",
        "cornflower",
        "lily_of_the_valley",
        "sunflower",
        "lilac",
        "peony",
        "rose_bush"
    );
    public static final List<String> FLOWERS_SPECIAL = List.of("wither_rose", "torchflower", "pitcher_plant");
    static final Pattern PAUSE = Pattern.compile("^пауза\\s+(\\d+(?:[.,]\\d+)?)$");
    static final Set<String> HABITS = Dialogue.HABITS;
    static final Set<String> SITUATION = Dialogue.situation();
    static final Set<String> CONDITION = Set.of(
        "нет других",
        "впервые",
        "уже видел",
        "один раз",
        "есть шерсть",
        "стриженая",
        "ручной",
        "дикий",
        "сидит",
        "не сидит",
        "с торговцем",
        "без торговца",
        "встречал торговца",
        "не встречал торговца",
        "первой",
        "летает",
        "висит",
        "в снегу",
        "не в снегу",
        "высоко",
        "полнолуние",
        "близко",
        "рядом",
        "видел",
        "у реки",
        "есть кровать",
        "нет кровати",
        "есть укрытие",
        "под крышей",
        "не под крышей",
        "нарочно",
        "случайно"
    );
    public static final String WHEEL = "колесом";
    public static final String SELF = "сам";
    public static final String BRISK = "бодрый";
    public static final String TIRED = "уставший";
    public static final String WITHOUT_STRENGTH_MARK = "без сил";
    public static final String LAY_DOWN_WITH_BY_YOU = "лёг с тобой";
    public static final String IN_FAINT = "в обмороке";
    public static final String HOME_FAR = "дом далеко";
    public static final String BED_NO = "кровати нет";
    public static final String OWN = "своя";
    public static final String YOUR = "твоя";
    public static final String TIE = "ничья";
    public static final List<String> ENERGY_MARK = List.of("энергия 0-3", "энергия 3-5", "энергия 5-7", "энергия 7-9", "энергия 9-10");
    public static final String IRON_NO = "железа нет";

    static final double HEIGHT = Math.sin(Math.toRadians(60.0));

    public static String markEnergy(double strength) {
        return strength < 3.0
            ? ENERGY_MARK.get(0)
            : (strength < 5.0 ? ENERGY_MARK.get(1) : (strength < 7.0 ? ENERGY_MARK.get(2) : (strength < 9.0 ? ENERGY_MARK.get(3) : ENERGY_MARK.get(4))));
    }
}
