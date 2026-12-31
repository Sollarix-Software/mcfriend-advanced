package net.donila.friend.talk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import net.donila.friend.face.Trick;
import java.util.regex.Matcher;
import net.donila.friend.McFriend;

/** The native layer supplies the registry and key codec. Source order is shared by every translation. */
final class LineCatalog<K> extends LineGrammar {
    private static final List<String> TOPICS = Arrays.asList(
        "thought", "iron_ask", "iron_thanks", "iron_thanks_unasked", "furnace_where", "furnace_show",
        "furnace_anywhere", "furnace_placed", "furnace_stone_ask", "furnace_stone_thanks", "furnace_stone_few",
        "furnace_wait", "furnace_give_ingots", "furnace_give_ore", "furnace_give_fuel", "furnace_fuel_taken",
        "furnace_returned", "furnace_refuse", "furnace_wood_refuse", "hunger_fetch_refuse_furnace",
        "furnace_broken", "mine_ore_keep", "iron_made", "wood_chest_taken", "walled_shelter", "walled_warn",
        "walled_leave", "push_water", "push_refuse", "push_wood_refuse", "gift_valuable",
        "hunger_fetch_refuse_push", "hunger_fetch_follow_give", "hunger_fetch_follow_empty", "sun", "moon",
        "delight_tomatoes", "delight_tomato_ready", "delight_delivered", "delight_rice", "delight_onion",
        "delight_pie", "delight_feast", "delight_pot", "delight_wild", "delight_stew", "delight_soup",
        "delight_meal", "exposure_blink", "exposure_after", "exposure_displayed", "exposure_pose",
        "exposure_shutter", "dynamic_tree_planted", "wildlife_spotted", "wildlife_danger", "za_night_work",
        "za_blood", "za_crowd", "weather2_storm", "weather2_tornado", "weather2_shelter", "season_spring",
        "season_summer", "season_autumn", "season_winter", "season_dry", "season_wet", "season_low_supplies",
        "season_low_wood", "player_hit_first", "player_hit_warning", "player_hit_refuse", "inventory_overflow",
        "relation_first", "relation_known", "relation_warm", "relation_close", "relation_wary", "relation_distrust",
        "build_offer", "repair_offer", "tan_player_thirst", "tan_player_hot", "tan_player_cold",
        "tan_ambient_hot", "tan_ambient_cold", "adastra_no_oxygen", "adastra_climate", "create_moving",
        "combat_roll_notice", "season_low_food", "patpat_admire", "emotecraft_notice", "securitycraft_trap",
        "fog_encounter", "patpat_enough", "handlight_torch", "pingwheel_ack", "pingwheel_enough",
        "pingwheel_refuse", "pingwheel_ore", "friendship_food", "friendship_torch", "friendship_creeper",
        "friendship_lava", "friendship_cliff", "friendship_loot_saved", "friendship_loot_return",
        "friendship_loot_chest", "friendship_loot_bag", "friendship_loot_partial", "friendship_gift",
        "friendship_purr", "friendship_careful", "friendship_apology", "friendship_treat", "dynamic_tree_falls",
        "dynamic_tree_blocked", "carry_pickup", "carry_safe", "music", "music_creepy", "music_special",
        "potion_heal", "potion_harm", "potion_poison", "potion_slow", "potion_invisibility", "potion_good",
        "stare_yes", "stare_no", "stare", "boom", "lightning", "lightning_hid", "lightning_bed", "fuse",
        "fuse_after", "tnt_placed", "water_before", "water_in", "water_out", "home_start", "home_almost",
        "home_done", "rain_start", "rain_run", "rain_hid", "rain_home", "rain_none", "rain_wait", "rain_end",
        "snow", "goodnight", "bed_villager", "bed_villager_other", "bed_follow_up", "tired", "tired_wait",
        "no_strength", "refuse_order", "woke_faint", "woke_by_you", "sleep_day", "no_bed", "no_home",
        "sleep_rain", "woke_hit", "water_weak", "bed_broken", "bed_wet", "bed_wet_tired", "sleep_storm",
        "faint_fall", "bed_taken", "bed_yield", "follow_me", "follow_release", "follow_mine_stop",
        "follow_mine_home", "follow_mine_out", "tired_follow", "hit_back", "angry_refuse", "walled_refuse",
        "walled_wood_refuse", "hunger_mine_refuse", "hunger_mine_wood_refuse", "hunger_give_own", "hunger_hunt",
        "hunger_got", "hunger_raw", "hunger_lazy_ask", "hunger_hunt_fail", "hunger_animal_water",
        "hunger_meat_water", "hunger_cant_reach_cow", "hunger_cant_reach_pig", "hunger_cant_reach_sheep",
        "hunger_cant_reach_chicken", "hunger_spotted", "hunger_around_empty", "hunger_go_home",
        "hunger_came_to_you", "hunger_escaped", "hunger_fetch_ok", "hunger_fetch_rain", "hunger_fetch_tired",
        "hunger_fetch_underground", "hunger_fetch_give", "hunger_fetch_none", "hunger_fetch_eat_own",
        "hunger_fetch_found_you", "hunger_fetch_full", "hunger_fetch_refuse_hit", "hunger_fetch_refuse_wall",
        "hunger_fetch_refuse_loot", "hunger_follow_grumble", "hunger_you_eat", "hunger_long_waited",
        "hunger_village_house", "hunger_golden_given", "hunger_golden_eaten", "hunger_unasked_thanks",
        "hunger_unasked_plenty", "hunger_golden_instead", "hit_back_missed", "left_behind", "bed_new",
        "bed_changed_way", "bed_changed_here", "bed_unreachable", "bed_go", "morning", "woke_tired", "woke_wet",
        "bed_double", "bed_carry", "bed_carry_follow", "wood_start", "wood_no_axe", "wood_axe_got",
        "wood_thanks_more", "wood_by_hand", "wood_other_kind", "wood_ask_yours", "wood_ask_yes", "wood_ask_no",
        "wood_give", "wood_apple", "wood_in_chest", "wood_from_chest", "wood_met_give", "wood_search_far",
        "wood_none", "wood_axe_broke", "wood_tired_refuse", "wood_tired_stop", "wood_rested_give",
        "wood_rain_refuse", "wood_rain_stop", "wood_rain_hide", "wood_rain_shelter_give", "wood_rain_near_give",
        "wood_night", "wood_help_offer", "wood_help_start", "wood_help_give", "wood_angry", "wood_bag_full",
        "wood_already", "wood_resume", "wood_enough", "wood_help_already", "wood_give_again", "wood_toss_from",
        "wood_toss_level", "wood_come_down", "wood_bag_free", "wood_more_chest", "wood_ran_out",
        "wood_axe_too_good", "wood_help_wait", "wood_help_no_trees", "wood_help_far", "wood_help_ran_off",
        "wood_help_follow_give", "wood_help_follow_empty", "walled_why", "walled_break", "foe_seen",
        "foe_to_you", "foe_behind", "foe_home", "foe_safe", "foe_warn", "foe_cheer", "foe_hurt", "foe_pillar",
        "foe_in_house", "foe_burrow", "foe_creeper", "foe_no_sleep", "foe_refuse", "foe_escort",
        "foe_escort_no", "foe_escort_yes", "foe_escort_home", "foe_arrows", "foe_escort_wrong",
        "foe_escort_talk", "foe_escort_morning", "foe_with_you", "foe_escort_again", "foe_escort_left",
        "fight_start", "fight_help", "fight_won", "fight_quit", "fight_sorry", "fight_gear_got",
        "fight_gear_too_good", "fight_gear_ask", "fight_gear_fists", "fight_gear_broke", "foe_with_you_again",
        "foe_escort_self", "foe_burrow_self", "foe_burrow_here", "foe_burrow_still", "foe_burrow_dontgo",
        "foe_burrow_out", "foe_box", "fight_gear_more", "fight_arrows_out", "fight_dodge", "fight_shield_arrow",
        "fight_creeper_hop", "fight_creeper_safe", "fight_creeper_hurt", "fight_creeper_pit", "shovel_too_good",
        "fish_in", "blocks_go", "blocks_dig_near", "blocks_thanks", "blocks_spot_moved", "blocks_ran_off",
        "blocks_too_many", "blocks_ask", "sapling_go", "grove_go", "farm_help", "farm_need", "breed_help",
        "breed_need", "garden_unlock", "herd_unlock", "garden_perk", "herd_perk", "gift_sapling",
        "gift_sapling_many", "tools_axe_myself", "tools_axe_forest", "tools_thanks", "tools_no_trees",
        "tools_made", "tools_go", "table_where", "table_show", "table_anywhere", "table_placed", "stone_go",
        "stone_dig_near", "stone_ran_off", "stone_ask", "stone_thanks", "stone_pickaxe_here", "stone_made",
        "mine_ore_opened", "mine_ore_seen", "mine_heard_scared", "mine_heard_brave", "mine_ore_return",
        "mine_danger_signs", "mine_lush_first", "mine_berries_ask", "mine_berries_ate", "mine_dripstone_first",
        "mine_first_meet_recall", "mine_ask_along", "mine_ask_yes", "mine_ask_no", "ask_mine_day",
        "ask_mine_day_yes", "ask_mine_day_no", "ask_fight_night", "ask_bed_wanted", "follow_long_way",
        "follow_run_long", "mine_mineshaft_first", "mine_cart_chest", "mine_web_stuck", "mine_rails",
        "mine_spawner_spiders", "mine_dungeon_after", "mine_dungeon_spawner", "mine_spawner_broken",
        "mine_spawner_torch", "mine_stronghold_first", "mine_library", "mine_end_portal_room",
        "mine_silverfish", "mine_end_portal_open", "mine_ancient_city_first", "mine_shrieker", "mine_warden",
        "mine_trial_first", "mine_trial_start", "mine_breeze_first", "mine_vault_open", "mine_ruined_portal",
        "mine_nether_portal_lit", "mine_deep_dark_first", "mine_geode_first", "mine_geode_play",
        "mine_fossil_first", "mine_canyon_first", "mine_canyon_lava", "mine_huge_cave_first",
        "mine_slime_first", "mine_nether_return", "mine_end_dragon_won", "inv_go_unload", "inv_follow_full",
        "inv_drop", "inv_follow_unload", "go_home", "go_home_angry", "go_home_tired", "first_meet", "on_fire",
        "hurt_cactus", "hurt_magma", "hurt_fall", "hurt_drown", "hurt_freeze", "hurt_berry_bush",
        "hurt_suffocate", "hurt_starve", "mine_first_iron", "mine_first_lapis", "mine_first_gold",
        "mine_first_redstone", "mine_first_diamond", "mine_first_emerald", "mine_pickaxe_learned",
        "mine_first_coal", "mine_ore_give", "mine_solo_go", "mine_solo_rain", "mine_solo_guest",
        "mine_solo_with_you", "mine_old_pickaxe_worn", "mine_old_pickaxe_broke", "mine_pickaxe_ask",
        "mine_pickaxe_broke", "mine_ore_cant_pickaxe", "mine_ore_lava_behind", "mine_ore_lava_near",
        "mine_tired_stop", "mine_exhausted_home", "sleep_no_bed_near_you", "sleep_bed_you_placed",
        "sleep_woke_alone_far", "sleep_woke_you_near", "sleep_woke_you_here"
    );

    final Map<K, List<Lines.SpokenLine>> lines = new LinkedHashMap<>();
    final Map<K, String> labels = new LinkedHashMap<>();
    final Map<K, Integer> priorities = new LinkedHashMap<>();
    final Map<K, Integer> gazes = new LinkedHashMap<>();
    final Map<K, String> voices = new LinkedHashMap<>();
    final Map<K, String> openings = new LinkedHashMap<>();
    final Map<K, K> groups = new LinkedHashMap<>();
    final Set<K> feared = new HashSet<>();
    final Set<K> veins = new HashSet<>();
    final Map<K, Double> distances = new LinkedHashMap<>();
    final Set<K> topics = new LinkedHashSet<>();
    private final Function<String, K> key;
    private final Function<K, String> path;
    private final Function<K, String> namespace;
    private int deferred;

    LineCatalog(Function<String, K> key, Function<K, String> path, Function<K, String> namespace) {
        this.key = key;
        this.path = path;
        this.namespace = namespace;
        for (String topic : TOPICS) topics.add(key.apply(topic));
    }

    static <K> Set<K> gifts(Function<String, K> id) {
        Set<K> all = new LinkedHashSet<>();
        for (String tool : Arrays.asList("pickaxe", "axe", "shovel", "hoe")) {
            for (String response : Arrays.asList("thanks", "spare", "third", "better_spare", "better_main")) {
                all.add(id.apply("gift_" + tool + "_" + response));
            }
        }
        for (String special : Arrays.asList("gift_axe_too_good", "gift_hoe_too_good", "gift_pickaxe_too_good",
            "gift_rod", "gift_busy", "gift_worn", "gift_full", "gift_many")) {
            all.add(id.apply(special));
        }
        return Collections.unmodifiableSet(all);
    }

    static <K> Set<K> flowers(Function<String, K> flower, K various) {
        Set<K> all = new LinkedHashSet<>();
        for (String name : FLOWERS_USUALLY) all.add(flower.apply(name));
        for (String name : FLOWERS_SPECIAL) all.add(flower.apply(name));
        all.add(various);
        return Collections.unmodifiableSet(all);
    }

    void load(Iterable<K> entities, Set<K> flowers, Set<K> food, Set<K> gifts) {
        lines.clear();
        labels.clear();
        priorities.clear();
        gazes.clear();
        voices.clear();
        openings.clear();
        groups.clear();
        feared.clear();
        veins.clear();
        distances.clear();
        deferred = 0;
        for (K kind : entities) {
            String domain = namespace.apply(kind);
            String file = ("minecraft".equals(domain) ? "" : domain + "_") + path.apply(kind);
            List<String> source = Lines.readIt(file);
            if (source == null) continue;
            String group = Lines.group(source);
            if (group != null) groups.put(kind, key.apply(group));
            if (group == null || !Lines.number2(source).isEmpty()) {
                parse(kind, source, Lines.readTranslations(file));
            }
        }
        for (K group : new LinkedHashSet<>(groups.values())) {
            if (!loadFile(group)) McFriend.LOGGER.warn("Реплики: нет группы {}{}.md", FOLDER, path.apply(group));
        }
        // Pure aliases share the group identity. Species with their own lines also
        // inherit the shared pool, without leaking species-specific lines to siblings.
        groups.entrySet().removeIf(entry -> {
            List<Lines.SpokenLine> specific = lines.get(entry.getKey());
            if (specific == null) return false;
            specific.addAll(lines.getOrDefault(entry.getValue(), List.of()));
            return true;
        });
        for (K kind : topics) loadFile(kind);
        for (K kind : flowers) loadFile(kind);
        for (K kind : food) loadFile(kind);
        for (K kind : gifts) {
            if (!loadFile(kind)) McFriend.LOGGER.warn("Реплики: нет файла {}{}.md (инструменты)", FOLDER, path.apply(kind));
        }
        McFriend.LOGGER.info("Реплики: {} зверей, {} фраз; ещё {} ждут условий и пока молчат",
            new Object[]{lines.size(), lines.values().stream().mapToInt(List::size).sum(), deferred});
    }

    private boolean loadFile(K kind) {
        String file = path.apply(kind);
        List<String> source = Lines.readIt(file);
        if (source == null) return false;
        parse(kind, source, Lines.readTranslations(file));
        return true;
    }

    void parse(K kind, List<String> source, Map<String, List<String>> translations) {
        labels.put(kind, path.apply(kind));
        priorities.put(kind, 1);
        Map<String, List<String>> numbered = new LinkedHashMap<>();
        translations.forEach((language, rows) -> numbered.put(language, Lines.number2(rows)));
        int index = 0;
        for (String raw : source) {
            String row = raw.trim();
            String lower = row.toLowerCase(Locale.ROOT);
            if (row.startsWith("# ")) {
                labels.put(kind, row.substring(2).trim());
                continue;
            }
            if ("боится".equals(lower)) {
                feared.add(kind);
                continue;
            }
            if ("значок вена".equals(lower)) {
                veins.add(kind);
                continue;
            }
            Matcher distance = FROM_AFAR_LINES.matcher(lower);
            if (distance.matches()) {
                distances.put(kind, distance.group(1) == null ? FROM_AFAR_USUALLY : Double.parseDouble(distance.group(1)));
                continue;
            }
            Matcher priority = PRIORITY_LINES.matcher(lower);
            if (priority.matches()) {
                priorities.put(kind, Integer.parseInt(priority.group(1)));
                continue;
            }
            Matcher gaze = GAZE_LINES.matcher(lower);
            if (gaze.matches()) {
                String name = gaze.group(1).trim();
                Integer value = Lines.parseGaze(name);
                if (value != null) gazes.put(kind, value);
                else McFriend.LOGGER.warn("Реплики: у «{}» взгляд «{}» мод не знает — знает {}", new Object[]{kind, name, GAZE2.keySet()});
                continue;
            }
            Matcher voice = VOICE_LINES.matcher(lower);
            if (voice.matches()) {
                voice(kind, voice.group(1).trim());
                continue;
            }
            Matcher number = WITH_NUMBER.matcher(row);
            if (!number.matches()) continue;
            // Keep the index even for deferred entries. Translation rows use the original order.
            int position = index++;
            String text = number.group(1).trim();
            Lines.SpokenLine line = text.contains("(") ? null : Lines.line(text);
            if (line == null) deferred++;
            else if (!line.text().isEmpty()) {
                lines.computeIfAbsent(kind, ignored -> new ArrayList<>()).add(Lines.withTranslations(line, numbered, position));
            }
        }
    }

    private void voice(K kind, String spec) {
        int split = spec.indexOf(THEN);
        String first = split < 0 ? null : spec.substring(0, split).trim();
        String main = split < 0 ? spec : spec.substring(split + THEN.length()).trim();
        if (Sounds.know(main) && (first == null || Sounds.know(first))) {
            voices.put(kind, main);
            if (first != null) openings.put(kind, first);
        } else {
            McFriend.LOGGER.warn("Реплики: у «{}» голос «{}» мод не знает", kind, spec);
        }
    }

    boolean withMark(K kind, Set<String> mark2) {
        for (Lines.SpokenLine r2 : lines.getOrDefault(kind, List.of())) {
            if (r2.condition().containsAll(mark2)) {
                return true;
            }
        }

        return false;
    }

    boolean withMark2(K kind, String mark) {
        for (Lines.SpokenLine r2 : lines.getOrDefault(kind, List.of())) {
            if (r2.condition().contains(mark)) {
                return true;
            }
        }

        return false;
    }

    List<Lines.Phrase> all(K kind) {
        List<Lines.Phrase> all = new ArrayList<>();
        for (Lines.SpokenLine line : lines.getOrDefault(kind, List.of())) all.add(withTake(line, kind));
        return all;
    }

    private Lines.Phrase withTake(Lines.SpokenLine chosen, K kind) {
        return Dialogue.phrase(chosen, gaze(kind), voice(kind), openings.get(kind), veins.contains(kind));
    }

    int gaze(K kind) {
        return gazes.getOrDefault(kind, Trick.NO);
    }

    private String voice(K kind) {
        return voices.getOrDefault(kind, "спокойно");
    }

    <E> Lines.Phrase about(K kind, E who, Encounters<K> memory, K trader, Dialogue<E> dialogue,
                           IntUnaryOperator random, Set<String> exists, Set<String> need) {
        Lines.SpokenLine chosen = dialogue.choose(lines.getOrDefault(kind, List.of()), kind, who, memory,
            trader, random, SITUATION, exists, need);
        return chosen == null ? new Lines.Phrase(List.of(), gaze(kind), voice(kind)) : withTake(chosen, kind);
    }
}
