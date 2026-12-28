package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Чистые правила ветки «Дружба»: очки, узлы, таблички и капы.
 * Без Minecraft, чтобы GitHub Actions мог проверить их обычным javac.
 */
public final class FriendshipRules {
    public static final String BRANCH = "friendship";
    public static final String UNLOCK = "friendship_unlock";
    public static final int MAX_POINTS = 9;
    public static final int DAILY_XP_CAP = 120;
    public static final int DAY_TICKS = 24000;
    public static final int[] XP_FOR_POINT = {60, 90, 120, 150, 190, 230, 280, 340, 400};
    public static final int TOTAL_XP = 1860;

    public static final String SHARE_SUPPLIES = "share_supplies";
    public static final String DANGER_SENSE = "danger_sense";
    public static final String DONT_GET_LOST = "dont_get_lost";
    public static final String QUICK_RECONCILE = "quick_reconcile";
    public static final String CAMP_REST = "camp_rest";
    public static final String SHOULDER_TO_SHOULDER = "shoulder_to_shoulder";
    public static final String HOUSEHOLD_HELP = "household_help";
    public static final String LOOT_GUARD = "loot_guard";
    public static final String WALK_GIFTS = "walk_gifts";

    public static final int XP_WALK = 15;
    public static final int XP_FEED = 10;
    public static final int XP_NIGHT = 20;
    public static final int XP_CAMPFIRE = 15;
    public static final int XP_FIGHT = 15;
    public static final int XP_CHORES = 10;
    public static final int XP_GIFT_OR_PEACE = 8;

    public static final int CD_WALK = 6000;
    public static final int CD_FEED = 6000;
    public static final int CD_CAMPFIRE = 12000;
    public static final int CD_FIGHT = 6000;
    public static final int CD_CHORES = 6000;
    public static final int CD_GIFT_OR_PEACE = 12000;

    public static final int GIFT_DAY_TICKS = 24000;
    public static final int RARE_GIFT_ACTIVE_TICKS = 120000;
    public static final int RARE_GIFT_CHANCE_PERCENT = 4;
    public static final int LOOT_GUARD_TICKS = 12000;
    public static final int FOLLOW_GIVE_UP = 1800;
    public static final int FOLLOW_BASE_GIVE_UP = 1200;
    public static final double CALL_RADIUS_BONUS = 1.5;
    public static final double FOLLOW_CATCHUP_BONUS = 1.18;
    public static final int HIT_FORGIVE_COOLDOWN = 600;
    public static final int APOLOGY_COOLDOWN = 6000;
    public static final int TREAT_COOLDOWN = 12000;

    public static final List<String> NODES = strings(
        SHARE_SUPPLIES, DANGER_SENSE, DONT_GET_LOST, QUICK_RECONCILE, CAMP_REST,
        SHOULDER_TO_SHOULDER, HOUSEHOLD_HELP, LOOT_GUARD, WALK_GIFTS
    );

    private static final Map<String, List<String>> PARENTS = parents();
    private static final Map<String, String> CATEGORY_WORDS = categoryWords();

    private FriendshipRules() {
    }

    public static int xpNeededForNext(int earned) {
        if (earned < 0 || earned >= MAX_POINTS) {
            return 0;
        }
        return XP_FOR_POINT[earned];
    }

    public static int totalXpFor(int points) {
        int n = Math.max(0, Math.min(MAX_POINTS, points));
        int sum = 0;
        for (int i = 0; i < n; i++) {
            sum += XP_FOR_POINT[i];
        }
        return sum;
    }

    public static int applyDailyCap(int alreadyToday, int incoming) {
        if (incoming <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(incoming, DAILY_XP_CAP - Math.max(0, alreadyToday)));
    }

    public static boolean reachable(String id, Set<String> learned, boolean unlocked) {
        if (!unlocked || id == null || learned.contains(id) || !NODES.contains(id)) {
            return false;
        }
        List<String> parents = alternatives(id);
        if (parents.isEmpty()) {
            return SHARE_SUPPLIES.equals(id);
        }
        for (String parent : parents) {
            if (learned.contains(parent)) {
                return true;
            }
        }
        return false;
    }

    public static String normalizeSign(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.replaceAll("§.", "").toLowerCase(Locale.ROOT);
        text = text.replace('ё', 'е');
        text = text.replaceAll("[\\p{Punct}]+", " ");
        return text.replaceAll("\\s+", " ").trim();
    }

    public static String categoryOfItem(String itemId) {
        if (itemId == null) {
            return "misc";
        }
        String id = itemId.toLowerCase(java.util.Locale.ROOT);
        if (id.contains("ore") || id.contains("ingot") || id.contains("raw_")) {
            return "ores";
        }
        if (id.contains("log") || id.contains("planks") || id.contains("wood")) {
            return "wood";
        }
        if (id.contains("stone") || id.contains("cobble") || id.contains("brick")) {
            return "stone";
        }
        if (id.contains("bread") || id.contains("cooked") || id.contains("apple") || id.contains("stew")) {
            return "food";
        }
        if (id.contains("seed") || id.contains("wheat") || id.contains("carrot") || id.contains("flower")) {
            return "crops";
        }
        if (id.contains("dirt") || id.contains("sand") || id.contains("gravel")) {
            return "dirt";
        }
        if (id.contains("coal") || id.contains("charcoal")) {
            return "fuel";
        }
        if (id.contains("bone") || id.contains("rotten") || id.contains("leather") || id.contains("feather")) {
            return "mobs";
        }
        return "misc";
    }

    /** Lower values win. A negative result means there is no matching label. */
    public static int labelRank(String category, String name, boolean exactFrame, String frameCategory,
                                String signText, String signCategory) {
        if (exactFrame) return 0;
        if (signText != null && exactItemName(signText, name)) return 1;
        if (category.equals(frameCategory)) return 2;
        if (category.equals(signCategory)) return 3;
        return "misc".equals(signCategory) ? 4 : -1;
    }

    public static String categoryOfSign(String raw) {
        String text = normalizeSign(raw);
        if (text.isEmpty()) {
            return null;
        }
        for (String token : text.split(" ")) {
            String category = CATEGORY_WORDS.get(token);
            if (category != null) {
                return category;
            }
        }
        return CATEGORY_WORDS.get(text);
    }

    public static boolean exactItemName(String sign, String localizedName) {
        String left = normalizeSign(sign);
        String right = normalizeSign(localizedName);
        return !left.isEmpty() && left.equals(right);
    }

    public static boolean unrecognizedPersonalSign(String raw) {
        String text = normalizeSign(raw);
        return !text.isEmpty() && categoryOfSign(raw) == null;
    }

    public static int giftTier(int karma, int learnedNodes, int rollPercent, boolean rareReady) {
        int roll = Math.floorMod(rollPercent, 100);
        if (rareReady && karma >= 85 && learnedNodes >= 7 && roll < RARE_GIFT_CHANCE_PERCENT) {
            return 3;
        }
        if (karma >= 75 && roll < 25) {
            return 2;
        }
        return 1;
    }

    public static boolean lootGuardAllowed(boolean graveOrCorpseActive) {
        return !graveOrCorpseActive;
    }

    public static int lootTier(String itemId, boolean enchanted) {
        if (itemId == null) {
            return 3;
        }
        String id = itemId.toLowerCase(Locale.ROOT);
        if (enchanted
            || id.contains("netherite")
            || id.contains("diamond")
            || id.contains("elytra")
            || id.contains("totem")
            || id.contains("shulker")
            || id.contains("beacon")
            || id.contains("trident")) {
            return 1;
        }
        if (id.contains("iron")
            || id.contains("gold")
            || id.contains("ore")
            || id.contains("ingot")
            || id.contains("potion")
            || id.contains("bread")
            || id.contains("cooked")
            || id.contains("apple")) {
            return 2;
        }
        return 3;
    }

    public static boolean safeFurnaceFuel(String itemId, int chestCount) {
        if (itemId == null) {
            return false;
        }
        String id = itemId.toLowerCase(Locale.ROOT);
        if (id.contains("blaze") || id.contains("lava") || id.contains("sword") || id.contains("pickaxe")
            || id.contains("axe") || id.contains("shovel") || id.contains("hoe") || id.contains("door")
            || id.contains("chest") || id.contains("shulker") || id.contains("sapling")) {
            return false;
        }
        if (id.endsWith(":coal") || id.endsWith(":charcoal") || id.endsWith(":coal_block")
            || id.endsWith(":dried_kelp_block")) {
            return true;
        }
        return (id.endsWith(":stick") || id.contains("planks")) && chestCount >= 32;
    }

    public static boolean edibleShare(String itemId) {
        if (itemId == null) {
            return false;
        }
        String id = itemId.toLowerCase(Locale.ROOT);
        return !id.contains("rotten_flesh")
            && !id.contains("spider_eye")
            && !id.contains("poisonous_potato")
            && !id.contains("pufferfish");
    }

    public static List<String> nbtKeys() {
        return strings(
            "earnedFriendship",
            "friendshipXp",
            "friendshipDayXp",
            "friendshipDay",
            "lastGiftDay",
            "lastRareGiftDay"
        );
    }

    public static Map<String, Long> nbtDefaults() {
        Map<String, Long> defaults = new LinkedHashMap<>();
        defaults.put("earnedFriendship", 0L);
        defaults.put("friendshipXp", 0L);
        defaults.put("friendshipDayXp", 0L);
        defaults.put("friendshipDay", -1L);
        defaults.put("lastGiftDay", -1L);
        defaults.put("lastRareGiftDay", -1L);
        return defaults;
    }

    public static List<String> alternatives(String id) {
        return PARENTS.getOrDefault(id, strings());
    }

    public static List<String> missingParents(String id, Set<String> learned) {
        List<String> missing = new ArrayList<>();
        for (String parent : alternatives(id)) {
            if (!learned.contains(parent)) {
                missing.add(parent);
            }
        }
        return missing;
    }

    private static List<String> strings(String... items) {
        return java.util.Collections.unmodifiableList(java.util.Arrays.asList(items));
    }

    private static Map<String, List<String>> parents() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put(SHARE_SUPPLIES, strings());
        map.put(DANGER_SENSE, strings(SHARE_SUPPLIES));
        map.put(DONT_GET_LOST, strings(SHARE_SUPPLIES));
        map.put(QUICK_RECONCILE, strings(DANGER_SENSE, DONT_GET_LOST));
        map.put(CAMP_REST, strings(DANGER_SENSE, DONT_GET_LOST));
        map.put(SHOULDER_TO_SHOULDER, strings(QUICK_RECONCILE));
        map.put(HOUSEHOLD_HELP, strings(CAMP_REST));
        map.put(LOOT_GUARD, strings(SHOULDER_TO_SHOULDER));
        map.put(WALK_GIFTS, strings(HOUSEHOLD_HELP));
        return java.util.Collections.unmodifiableMap(map);
    }

    private static Map<String, String> categoryWords() {
        Map<String, String> words = new LinkedHashMap<>();
        put(words, "ores", "руда", "руды", "металл", "слитки", "ore", "ores", "ingots", "metals");
        put(words, "wood", "дерево", "лес", "бревна", "доски", "wood", "logs", "planks");
        put(words, "stone", "камень", "камни", "булыжник", "стройка", "stone", "cobble", "blocks");
        put(words, "food", "еда", "пища", "food");
        put(words, "crops", "урожай", "грядки", "семена", "растения", "цветы", "crops", "seeds", "plants", "farm");
        put(words, "dirt", "земля", "грунт", "песок", "гравий", "dirt", "sand", "gravel");
        put(words, "fuel", "топливо", "уголь", "fuel", "coal");
        put(words, "mobs", "мобы", "дроп", "лут", "mob", "drops", "loot");
        put(words, "misc", "разное", "прочее", "хлам", "misc", "other");
        return java.util.Collections.unmodifiableMap(words);
    }

    private static void put(Map<String, String> words, String category, String... keys) {
        for (String key : keys) {
            words.put(normalizeSign(key), category);
        }
    }
}
