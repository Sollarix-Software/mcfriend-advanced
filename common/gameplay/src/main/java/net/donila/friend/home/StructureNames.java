package net.donila.friend.home;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** A single village feature used to encode the biome in the pool template. */
final class StructureNames {
    private final Map<String, String[]> names = new LinkedHashMap<>();
    private final Map<String, String> villages = new LinkedHashMap<>();

    StructureNames(boolean singleVillage) {
        put("pillager_outpost", "аванпост разбойников");
        put("mansion", "лесной особняк");
        put("jungle_pyramid", "храм в джунглях");
        put("desert_pyramid", "пирамида в пустыне");
        put("igloo", "иглу");
        put("swamp_hut", "хижина ведьмы");
        put("shipwreck", "затонувший корабль", "корабль");
        put("stronghold", "крепость");
        put("monument", "подводная крепость");
        put("fortress", "крепость Нижнего мира");
        put("bastion_remnant", "бастион");
        put("end_city", "город Края");
        put("mineshaft", "заброшенная шахта");
        put("ruined_portal", "разрушенный портал");

        if (singleVillage) {
            put("village", "деревня", "деревня");
            put("ocean_ruin", "подводные руины");
            put("buried_treasure", "сокровище");
            put("nether_fossil", "окаменелость Нижнего мира");
        } else {
            put("shipwreck_beached", "корабль на берегу", "корабль");
            put("ocean_ruin_cold", "подводные руины");
            put("ocean_ruin_warm", "подводные руины");
            put("ancient_city", "древний город");
            put("trail_ruins", "руины троп");
            put("trial_chambers", "испытательные палаты");
            put("mineshaft_mesa", "заброшенная шахта");
            put("ruined_portal_desert", "разрушенный портал");
            put("ruined_portal_jungle", "разрушенный портал");
            put("ruined_portal_swamp", "разрушенный портал");
            put("ruined_portal_mountain", "разрушенный портал");
            put("ruined_portal_ocean", "разрушенный портал");
            put("ruined_portal_nether", "разрушенный портал");
            put("nether_fossil", "окаменелость");
            put("buried_treasure", "клад");
        }
        village("plains", "деревня на равнине");
        village("desert", "деревня в пустыне");
        village("savanna", "деревня в саванне");
        village("snowy", "деревня в снегах");
        village("taiga", "деревня в тайге");
    }

    private void put(String key, String... marks) {
        names.put(key, marks);
    }

    private void village(String biome, String mark) {
        if (names.containsKey("village")) villages.put("village/" + biome + "/", mark);
        else put("village_" + biome, mark, "деревня");
    }

    Set<String> keys() { return new TreeSet<>(names.keySet()); }
    boolean knows(String path) { return names.containsKey(path); }

    Set<String> marks() {
        Set<String> result = new LinkedHashSet<>();
        for (String[] row : names.values()) Collections.addAll(result, row);
        result.addAll(villages.values());
        result.add(Structures.FOREIGN);
        result.add(Structures.CAVE);
        return result;
    }

    boolean village(String path) {
        String[] row = names.get(path);
        if (row == null) return false;
        for (String mark : row) if ("деревня".equals(mark)) return true;
        return false;
    }

    Structures.Building building(String path, String id, String part) {
        String[] row = names.get(path);
        if (row == null) return new Structures.Building(Structures.FOREIGN, null, id + " " + part);
        if ("village".equals(path)) {
            for (Map.Entry<String, String> variant : villages.entrySet()) {
                if (part.startsWith(variant.getKey())) return new Structures.Building(variant.getValue(), "деревня", part);
            }
        }
        return new Structures.Building(row[0], row.length > 1 ? row[1] : null, part);
    }

    static Set<String> marks(String mark, String group) {
        Set<String> labels = new LinkedHashSet<>();
        labels.add(mark);
        if (group != null) labels.add(group);
        return labels;
    }
}
