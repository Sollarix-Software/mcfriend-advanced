package net.donila.friend.talk;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/** One typed vocabulary for the native registry keys. Groups reuse the exact key objects. */
final class LineTopics<K> {
    final K SUN, MOON, THOUGHT, CARRY_PICKUP, CARRY_SAFE, MUSIC, MUSIC_CREEPY, MUSIC_SPECIAL, POTION_HEAL,
        POTION_HARM, POTION_POISON, POTION_SLOW, POTION_INVISIBILITY, POTION_GOOD, STARE_YES, STARE_NO, STARED,
        FISH_IN_DOES, BLAST, LIGHTNING, HID2, BED, FUSE, AFTER_FUSE, TNT_PLACED, BEFORE_WATER, SPLASH_IN,
        CLIMBED_OUT, HOME_BEGAN, HOME_GO, HOME_ANGRY, HOME_WITHOUT_STRENGTH, FIRST_PHRASE, HOME_ALMOST, HOME_BECAME,
        RAIN_BEGAN, RAIN_RUN, RAIN_SHELTERED, RAIN_HOME, RAIN_NOWHERE, RAIN_WAIT, RAIN_ENDED, SNOW, CALM_NIGHTS,
        VILLAGER_IN_BED, VILLAGER_IN_FOREIGN, GETTING_UP_BEHIND_BY_YOU, TIRED2, WAIT_NIGHTS, WITHOUT_STRENGTH,
        NOT_I_WILL_GO, WAKE_UP, WOKE_HIM, SLEEP_DAY, NO_BED, NO_HOME, SLEEP_UNDER_RAIN, HIT_DREAM,
        IN_WATER_WITHOUT_STRENGTH, BED_BROKE, WET, WET_WITHOUT_STRENGTH, BED_OCCUPIED, YIELDS, GO_BEHIND_BY_YOU,
        BEHIND_ME_GRIP, GAVE_CHANGE_DUE, ANGRY, MINE_NOT_USEFUL, MINE_HOME, MINE_LEFT_PLACE, NOT_CAUGHT_UP, LAGGED,
        NEW_BED, BED_SHIFT_N_IN_PATH, BED_ALREADY_NOT_MY, BED_NOT_PASSED, GO_SLEEP, MORNING, NOT_SLEPT_WELL,
        ABOUT_WET_IN_SLEEP, DOUBLE, CARRY_BED, CARRY_A_YOU_CALLED, FIREWOOD_GO, FIREWOOD_NO_AXE, FIREWOOD_TAKE_AXE,
        FIREWOOD_THANKS_A_AXE, FIREWOOD_HAND, FIREWOOD_OTHER_SPECIES, FIREWOOD_MAY_YOUR, FIREWOOD_MAY,
        FIREWOOD_CANNOT, FIREWOOD_HOLD, FIREWOOD_APPLE, FIREWOOD_IN_CHEST, FIREWOOD_FROM_CHEST, FIREWOOD_AT_MET,
        FIREWOOD_SEARCH_FAR, FIREWOOD_NOT_FOUND, FIREWOOD_AXE_BROKE, FIREWOOD_WITHOUT_STRENGTH, FIREWOOD_TIRED,
        FIREWOOD_SLEPT_WELL, FIREWOOD_RAIN, FIREWOOD_RAIN_I_WILL_GO, FIREWOOD_HID, FIREWOOD_SHELTERED_HOLD,
        FIREWOOD_RAIN_HOLD, FIREWOOD_NIGHTS, FIREWOOD_HELP, FIREWOOD_TAKE_NEARBY, FIREWOOD_HELP_HOLD,
        FIREWOOD_ANGRY, FIREWOOD_NOT_LIFTS, FIREWOOD_ALREADY, FIREWOOD_ALREADY_HELP, FIREWOOD_GIVING_AGAIN,
        FIREWOOD_THROW_FROM_BELOW, FIREWOOD_THROW_FROM_HERE, FIREWOOD_DESCENT, FIREWOOD_PLACE_EXISTS,
        FIREWOOD_STILL_A_IN_CHEST, FIREWOOD_MORE_NO, FIREWOOD_NOT_CAN, FIREWOOD_WAIT_A_BIT, FIREWOOD_TREE_NO,
        FIREWOOD_FAR, FIREWOOD_YOU_BY_RUN, FIREWOOD_YOU_LEAVE, FIREWOOD_YOU_TOOK_AWAY, WALLED_WHY, WALLED_BREAKS,
        WALLED_ANGRY, WALLED_FIREWOOD_ANGRY, WALLED_SHELTERED, WALLED_WARNED, WALLED_LEAVE, WATER_PUSHED,
        WATER_ANGRY, WATER_FIREWOOD_ANGRY, VALUABLE, FIREWOOD_NOT_WILL_MANAGE, FIREWOOD_WILL_CHOP, FIREWOOD_GRIP,
        TIRED_BEHIND_BY_YOU, FALLS, STORM_DAY, FIGHT_NOTICED, FIGHT_TOWARD_YOU_DAT, FIGHT_BEHIND_BACK_N, FIGHT_HOME,
        FIGHT_ESCAPED, FIGHT_BEHIND_US, FIGHT_HOLD, FIGHT_WOUNDED, FIGHT_ON_PREP_PILLAR, FIGHT_IN_HOME,
        FIGHT_BURROW, FIGHT_CREEPER, FIGHT_NOT_LIE_DOWN, FIGHT_DANGEROUS, FIGHT_CONDUCT, FIGHT_NOT_CONDUCT,
        FIGHT_I_WILL_GO, FIGHT_STEPPED_TO, FIGHT_ARROW, FIGHT_NOT_THERE_TO, FIGHT_ALONG_ROAD, FIGHT_MORNING,
        FIGHT_WITH_BY_YOU, FIGHT_CONDUCT_AGAIN, FIGHT_FIGHT_HIM, FIGHT_HELP, FIGHT_VICTORY, FIGHT_THROW,
        FIGHT_SORRY, FIGHT_TAKE, FIGHT_NOT_CAN, SHOVEL_NOT_CAN, GIFT_ROD_N, GIFT_OCCUPIED, GIFT_ALMOST,
        GIFT_NOWHERE, GIFT_MANY, BLOCK_GO, BLOCK_NEARBY, BLOCK_THANKS, BLOCK_MOVE_HOUSE, BLOCK_BY_RUN, BLOCK_MANY,
        BLOCK_GIVE, SAPLING_GO, GROVE_GO, FARMING, FARMING_NO, HUSBANDRY, HUSBANDRY_NO, GARDEN_OPENS, HERD_OPENS,
        GARDEN_TIER, HERD_TIER, SAPLING_THANKS, SAPLING_MANY, TOOL_SHORT_SELF_AXE, TOOL_SHORT_AXE_IN_FOREST,
        TOOL_SHORT_THANKS, TOOL_SHORT_TREE_NO, TOOL_SHORT_MADE, TOOL_SHORT_GO, CRAFTING_TABLE_WHERE,
        CRAFTING_TABLE_SHOW, CRAFTING_TABLE_WHERE_WANTED, CRAFTING_TABLE_SET_DOWN, STONE_GO, STONE_NEARBY,
        STONE_BY_RUN, STONE_GIVE, STONE_THANKS, STONE_PICKAXE_THERE, STONE_MADE, IRON_GIVE, IRON_THANKS,
        IRON_WITHOUT_REQUEST_WORD, FURNACE_WHERE, FURNACE_SHOW, FURNACE_WHERE_WANTED, FURNACE_SET_DOWN,
        FURNACE_STONE_GIVE, FURNACE_STONE_THANKS, FURNACE_STONE_FEW, FURNACE_WAIT, FURNACE_RETURN_INGOT,
        FURNACE_RETURN_ORE, FURNACE_RETURN_FUEL, FURNACE_FUEL, FURNACE_RETURN, FURNACE_ANGRY,
        FURNACE_FIREWOOD_ANGRY, FOUND_ANGRY_FURNACE, FURNACE_BROKE, MINE_LEFT_BEHIND_ONESELF, IRON_MADE, INV_HOME,
        INV_PACKED, INV_TOSSED, INV_CAUGHT_UP, MINE_OPENED, MINE_NOTICED, MINE_LISTEN_AFRAID,
        MINE_LISTEN_NOT_AFRAID, MINE_GIVING, MINE_LANDMARK, MINE_LUSH, MINE_BERRY_WHAT, MINE_BERRY_ATE, MINE_KARST,
        MINE_RECALL, MINE_ASKED, MINE_I_WILL_GO, MINE_NOT_TAKE, MINE_DAY_ASKED, MINE_DAY_I_WILL_GO, MINE_DAY_NO,
        FIGHT_ASKED_NIGHTS, FIGHT_WANTED_BRAWL, LONG_PATH, LONG_RUN, MINE_ABANDONED, MINE_MINECART, MINE_SPIDER,
        MINE_RAILS, MINE_SPAWNER_SPIDER, MINE_DUNGEON, MINE_SPAWNER, MINE_SPAWNER_BROKE, MINE_TORCH, MINE_STRONG,
        MINE_LIBRARY, MINE_FRAME_BOX, MINE_SILVERFISH, MINE_PORTAL_EDGE, MINE_CITY, MINE_SCREAMER, MINE_WARDEN,
        MINE_HALL, MINE_TRIAL, MINE_BREEZE, MINE_STORAGE, MINE_RUINED_PORTAL, MINE_PORTAL_HELL, MINE_DARKNESS,
        MINE_GEODE, MINE_GEODE_PLAYS, MINE_BONES, MINE_CANYON, MINE_CANYON_LAVA, MINE_HUGE, MINE_SLIME, MINE_RETURN,
        MINE_DRAGON, BURNS, HURT_CACTUS, HURT_MAGMA, HURT_FALL, HURT_DROWN, HURT_FREEZE, HURT_BERRY_BUSH,
        HURT_SUFFOCATE, HURT_STARVE, MINE_LEARNED, MINE_FIRST_COAL, MINE_FIRST_IRON, MINE_FIRST_LAPIS,
        MINE_FIRST_GOLD, MINE_FIRST_RED, MINE_FIRST_DIAMOND, MINE_FIRST_EMERALD, MINE_FROM_GAVE_ORE,
        SELF_IN_MINE_GO, SELF_IN_MINE_AFTER_RAIN, SELF_IN_MINE_YOU_ARRIVED_HE, SELF_IN_MINE_I_WITH_BY_YOU,
        MINE_PICKAXE_CRACKLE, MINE_PICKAXE_OWNER_ALL, MINE_GIVE_PICKAXE, MINE_PICKAXE_ALL, MINE_NOT_TAKE2,
        MINE_LAVA_BEHIND, MINE_LAVA_BY, MINE_TIRED, MINE_WITHOUT_STRENGTH, DREAM_NO_SECOND, DREAM_YOU_SET_DOWN,
        DREAM_ONE_FAR, DREAM_YOU_NOT_FAR, DREAM_YOU_THERE, FIGHT_GIVE, FIGHT_FIST, FIGHT_BROKE, FIGHT_ARROW_NO,
        FIGHT_PAST, FIGHT_IN_SHIELD, FIGHT_CREEPER_BOUNCE, FIGHT_CREEPER_WHOLE, FIGHT_CREEPER_GRAZES,
        FIGHT_CREEPER_SHIELD, FIGHT_THROW2, FIGHT_WITH_BY_YOU_AGAIN, FIGHT_FAR_SELF, FIGHT_FROM_BURROW_HOME,
        FIGHT_I_THERE, FIGHT_HE_THERE, FIGHT_NOT_LEAVE, FIGHT_CLIMBED_OUT, FIGHT_BOX, FIGHT_OTHER, FLOWERS_VARIOUS,
        FOOD_ASKED, FOOD_REMINDED, FOOD_THANKS, FOOD_NOT_FOOD, FOOD_WELL_THEN_ALRIGHT, FOOD_DESCENTS, FOOD_ATE,
        FOOD_MY, FOOD_MY_THANKS, FOOD_MY_NO, MINES_ANGRY, MINES_FIREWOOD_ANGRY, FOOD_GIVES_OWN, FOOD_HUNT,
        FOOD_MINES, FOOD_RAW, FOOD_LAZY, FOOD_HUNT_NOT_LEFT_PLACE, FOOD_BEAST_IN_WATER, FOOD_MEAT_IN_WATER,
        FOOD_NOT_TOOK_OUT_COW, FOOD_NOT_TOOK_OUT_PIG, FOOD_NOT_TOOK_OUT_SHEEP, FOOD_NOT_TOOK_OUT_CHICKEN,
        FOOD_NOTICED, FOOD_GO_AROUND, FOOD_HOME, FOOD_ARRIVED_HE, FOOD_BY_RUN, FOUND_GO, FOUND_RAIN, FOUND_TIRED,
        FOUND_UNDER_GROUND, FOUND_HOLD, FOUND_NOTHING, FOUND_ATE, FOUND_FOUND_YOU_DAT, FOUND_FULL, FOUND_ANGRY_HIT,
        FOUND_ANGRY_WALL, FOUND_ANGRY_MINES, FOUND_ANGRY_WATER, FOUND_BEHIND_ME_HOLD, FOUND_BEHIND_ME_EMPTY,
        FOOD_GRUMBLE, FOOD_YOU_FOOD, FOOD_WAIT, FOOD_VILLAGER, FOOD_GOLD, FOOD_GOLD_ATE, FOOD_WITHOUT_REQUEST_WORD,
        FOOD_WITHOUT_REQUEST_WORD_MANY, FOOD_GOLD_IN_PLACE;
    final Set<K> FIREWOOD, GIFT, BLOCK, TOOL_SELF, STONE_SELF, IRON_SELF, INVENTORY, HURT, MINE_PLACE, MINE, FIGHT,
        FLOWERS, FOUND, FOOD;

    LineTopics(Function<String, K> id, boolean freezing) {
        SUN = id.apply("sun");
        MOON = id.apply("moon");
        THOUGHT = id.apply("thought");
        CARRY_PICKUP = id.apply("carry_pickup");
        CARRY_SAFE = id.apply("carry_safe");
        MUSIC = id.apply("music");
        MUSIC_CREEPY = id.apply("music_creepy");
        MUSIC_SPECIAL = id.apply("music_special");
        POTION_HEAL = id.apply("potion_heal");
        POTION_HARM = id.apply("potion_harm");
        POTION_POISON = id.apply("potion_poison");
        POTION_SLOW = id.apply("potion_slow");
        POTION_INVISIBILITY = id.apply("potion_invisibility");
        POTION_GOOD = id.apply("potion_good");
        STARE_YES = id.apply("stare_yes");
        STARE_NO = id.apply("stare_no");
        STARED = id.apply("stare");
        FISH_IN_DOES = id.apply("fish_in");
        BLAST = id.apply("boom");
        LIGHTNING = id.apply("lightning");
        HID2 = id.apply("lightning_hid");
        BED = id.apply("lightning_bed");
        FUSE = id.apply("fuse");
        AFTER_FUSE = id.apply("fuse_after");
        TNT_PLACED = id.apply("tnt_placed");
        BEFORE_WATER = id.apply("water_before");
        SPLASH_IN = id.apply("water_in");
        CLIMBED_OUT = id.apply("water_out");
        HOME_BEGAN = id.apply("home_start");
        HOME_GO = id.apply("go_home");
        HOME_ANGRY = id.apply("go_home_angry");
        HOME_WITHOUT_STRENGTH = id.apply("go_home_tired");
        FIRST_PHRASE = id.apply("first_meet");
        HOME_ALMOST = id.apply("home_almost");
        HOME_BECAME = id.apply("home_done");
        RAIN_BEGAN = id.apply("rain_start");
        RAIN_RUN = id.apply("rain_run");
        RAIN_SHELTERED = id.apply("rain_hid");
        RAIN_HOME = id.apply("rain_home");
        RAIN_NOWHERE = id.apply("rain_none");
        RAIN_WAIT = id.apply("rain_wait");
        RAIN_ENDED = id.apply("rain_end");
        SNOW = id.apply("snow");
        CALM_NIGHTS = id.apply("goodnight");
        VILLAGER_IN_BED = id.apply("bed_villager");
        VILLAGER_IN_FOREIGN = id.apply("bed_villager_other");
        GETTING_UP_BEHIND_BY_YOU = id.apply("bed_follow_up");
        TIRED2 = id.apply("tired");
        WAIT_NIGHTS = id.apply("tired_wait");
        WITHOUT_STRENGTH = id.apply("no_strength");
        NOT_I_WILL_GO = id.apply("refuse_order");
        WAKE_UP = id.apply("woke_faint");
        WOKE_HIM = id.apply("woke_by_you");
        SLEEP_DAY = id.apply("sleep_day");
        NO_BED = id.apply("no_bed");
        NO_HOME = id.apply("no_home");
        SLEEP_UNDER_RAIN = id.apply("sleep_rain");
        HIT_DREAM = id.apply("woke_hit");
        IN_WATER_WITHOUT_STRENGTH = id.apply("water_weak");
        BED_BROKE = id.apply("bed_broken");
        WET = id.apply("bed_wet");
        WET_WITHOUT_STRENGTH = id.apply("bed_wet_tired");
        BED_OCCUPIED = id.apply("bed_taken");
        YIELDS = id.apply("bed_yield");
        GO_BEHIND_BY_YOU = id.apply("follow_me");
        BEHIND_ME_GRIP = id.apply("follow_release");
        GAVE_CHANGE_DUE = id.apply("hit_back");
        ANGRY = id.apply("angry_refuse");
        MINE_NOT_USEFUL = id.apply("follow_mine_stop");
        MINE_HOME = id.apply("follow_mine_home");
        MINE_LEFT_PLACE = id.apply("follow_mine_out");
        NOT_CAUGHT_UP = id.apply("hit_back_missed");
        LAGGED = id.apply("left_behind");
        NEW_BED = id.apply("bed_new");
        BED_SHIFT_N_IN_PATH = id.apply("bed_changed_way");
        BED_ALREADY_NOT_MY = id.apply("bed_changed_here");
        BED_NOT_PASSED = id.apply("bed_unreachable");
        GO_SLEEP = id.apply("bed_go");
        MORNING = id.apply("morning");
        NOT_SLEPT_WELL = id.apply("woke_tired");
        ABOUT_WET_IN_SLEEP = id.apply("woke_wet");
        DOUBLE = id.apply("bed_double");
        CARRY_BED = id.apply("bed_carry");
        CARRY_A_YOU_CALLED = id.apply("bed_carry_follow");
        FIREWOOD_GO = id.apply("wood_start");
        FIREWOOD_NO_AXE = id.apply("wood_no_axe");
        FIREWOOD_TAKE_AXE = id.apply("wood_axe_got");
        FIREWOOD_THANKS_A_AXE = id.apply("wood_thanks_more");
        FIREWOOD_HAND = id.apply("wood_by_hand");
        FIREWOOD_OTHER_SPECIES = id.apply("wood_other_kind");
        FIREWOOD_MAY_YOUR = id.apply("wood_ask_yours");
        FIREWOOD_MAY = id.apply("wood_ask_yes");
        FIREWOOD_CANNOT = id.apply("wood_ask_no");
        FIREWOOD_HOLD = id.apply("wood_give");
        FIREWOOD_APPLE = id.apply("wood_apple");
        FIREWOOD_IN_CHEST = id.apply("wood_in_chest");
        FIREWOOD_FROM_CHEST = id.apply("wood_from_chest");
        FIREWOOD_AT_MET = id.apply("wood_met_give");
        FIREWOOD_SEARCH_FAR = id.apply("wood_search_far");
        FIREWOOD_NOT_FOUND = id.apply("wood_none");
        FIREWOOD_AXE_BROKE = id.apply("wood_axe_broke");
        FIREWOOD_WITHOUT_STRENGTH = id.apply("wood_tired_refuse");
        FIREWOOD_TIRED = id.apply("wood_tired_stop");
        FIREWOOD_SLEPT_WELL = id.apply("wood_rested_give");
        FIREWOOD_RAIN = id.apply("wood_rain_refuse");
        FIREWOOD_RAIN_I_WILL_GO = id.apply("wood_rain_stop");
        FIREWOOD_HID = id.apply("wood_rain_hide");
        FIREWOOD_SHELTERED_HOLD = id.apply("wood_rain_shelter_give");
        FIREWOOD_RAIN_HOLD = id.apply("wood_rain_near_give");
        FIREWOOD_NIGHTS = id.apply("wood_night");
        FIREWOOD_HELP = id.apply("wood_help_offer");
        FIREWOOD_TAKE_NEARBY = id.apply("wood_help_start");
        FIREWOOD_HELP_HOLD = id.apply("wood_help_give");
        FIREWOOD_ANGRY = id.apply("wood_angry");
        FIREWOOD_NOT_LIFTS = id.apply("wood_bag_full");
        FIREWOOD_ALREADY = id.apply("wood_already");
        FIREWOOD_ALREADY_HELP = id.apply("wood_help_already");
        FIREWOOD_GIVING_AGAIN = id.apply("wood_give_again");
        FIREWOOD_THROW_FROM_BELOW = id.apply("wood_toss_from");
        FIREWOOD_THROW_FROM_HERE = id.apply("wood_toss_level");
        FIREWOOD_DESCENT = id.apply("wood_come_down");
        FIREWOOD_PLACE_EXISTS = id.apply("wood_bag_free");
        FIREWOOD_STILL_A_IN_CHEST = id.apply("wood_more_chest");
        FIREWOOD_MORE_NO = id.apply("wood_ran_out");
        FIREWOOD_NOT_CAN = id.apply("wood_axe_too_good");
        FIREWOOD_WAIT_A_BIT = id.apply("wood_help_wait");
        FIREWOOD_TREE_NO = id.apply("wood_help_no_trees");
        FIREWOOD_FAR = id.apply("wood_help_far");
        FIREWOOD_YOU_BY_RUN = id.apply("wood_help_ran_off");
        FIREWOOD_YOU_LEAVE = id.apply("wood_help_follow_give");
        FIREWOOD_YOU_TOOK_AWAY = id.apply("wood_chest_taken");
        WALLED_WHY = id.apply("walled_why");
        WALLED_BREAKS = id.apply("walled_break");
        WALLED_ANGRY = id.apply("walled_refuse");
        WALLED_FIREWOOD_ANGRY = id.apply("walled_wood_refuse");
        WALLED_SHELTERED = id.apply("walled_shelter");
        WALLED_WARNED = id.apply("walled_warn");
        WALLED_LEAVE = id.apply("walled_leave");
        WATER_PUSHED = id.apply("push_water");
        WATER_ANGRY = id.apply("push_refuse");
        WATER_FIREWOOD_ANGRY = id.apply("push_wood_refuse");
        VALUABLE = id.apply("gift_valuable");
        FIREWOOD_NOT_WILL_MANAGE = id.apply("wood_help_follow_empty");
        FIREWOOD_WILL_CHOP = id.apply("wood_resume");
        FIREWOOD_GRIP = id.apply("wood_enough");
        TIRED_BEHIND_BY_YOU = id.apply("tired_follow");
        FALLS = id.apply("faint_fall");
        STORM_DAY = id.apply("sleep_storm");
        FIGHT_NOTICED = id.apply("foe_seen");
        FIGHT_TOWARD_YOU_DAT = id.apply("foe_to_you");
        FIGHT_BEHIND_BACK_N = id.apply("foe_behind");
        FIGHT_HOME = id.apply("foe_home");
        FIGHT_ESCAPED = id.apply("foe_safe");
        FIGHT_BEHIND_US = id.apply("foe_warn");
        FIGHT_HOLD = id.apply("foe_cheer");
        FIGHT_WOUNDED = id.apply("foe_hurt");
        FIGHT_ON_PREP_PILLAR = id.apply("foe_pillar");
        FIGHT_IN_HOME = id.apply("foe_in_house");
        FIGHT_BURROW = id.apply("foe_burrow");
        FIGHT_CREEPER = id.apply("foe_creeper");
        FIGHT_NOT_LIE_DOWN = id.apply("foe_no_sleep");
        FIGHT_DANGEROUS = id.apply("foe_refuse");
        FIGHT_CONDUCT = id.apply("foe_escort");
        FIGHT_NOT_CONDUCT = id.apply("foe_escort_no");
        FIGHT_I_WILL_GO = id.apply("foe_escort_yes");
        FIGHT_STEPPED_TO = id.apply("foe_escort_home");
        FIGHT_ARROW = id.apply("foe_arrows");
        FIGHT_NOT_THERE_TO = id.apply("foe_escort_wrong");
        FIGHT_ALONG_ROAD = id.apply("foe_escort_talk");
        FIGHT_MORNING = id.apply("foe_escort_morning");
        FIGHT_WITH_BY_YOU = id.apply("foe_with_you");
        FIGHT_CONDUCT_AGAIN = id.apply("foe_escort_again");
        FIGHT_FIGHT_HIM = id.apply("fight_start");
        FIGHT_HELP = id.apply("fight_help");
        FIGHT_VICTORY = id.apply("fight_won");
        FIGHT_THROW = id.apply("fight_quit");
        FIGHT_SORRY = id.apply("fight_sorry");
        FIGHT_TAKE = id.apply("fight_gear_got");
        FIGHT_NOT_CAN = id.apply("fight_gear_too_good");
        SHOVEL_NOT_CAN = id.apply("shovel_too_good");
        GIFT_ROD_N = id.apply("gift_rod");
        GIFT_OCCUPIED = id.apply("gift_busy");
        GIFT_ALMOST = id.apply("gift_worn");
        GIFT_NOWHERE = id.apply("gift_full");
        GIFT_MANY = id.apply("gift_many");
        BLOCK_GO = id.apply("blocks_go");
        BLOCK_NEARBY = id.apply("blocks_dig_near");
        BLOCK_THANKS = id.apply("blocks_thanks");
        BLOCK_MOVE_HOUSE = id.apply("blocks_spot_moved");
        BLOCK_BY_RUN = id.apply("blocks_ran_off");
        BLOCK_MANY = id.apply("blocks_too_many");
        BLOCK_GIVE = id.apply("blocks_ask");
        SAPLING_GO = id.apply("sapling_go");
        GROVE_GO = id.apply("grove_go");
        FARMING = id.apply("farm_help");
        FARMING_NO = id.apply("farm_need");
        HUSBANDRY = id.apply("breed_help");
        HUSBANDRY_NO = id.apply("breed_need");
        GARDEN_OPENS = id.apply("garden_unlock");
        HERD_OPENS = id.apply("herd_unlock");
        GARDEN_TIER = id.apply("garden_perk");
        HERD_TIER = id.apply("herd_perk");
        SAPLING_THANKS = id.apply("gift_sapling");
        SAPLING_MANY = id.apply("gift_sapling_many");
        TOOL_SHORT_SELF_AXE = id.apply("tools_axe_myself");
        TOOL_SHORT_AXE_IN_FOREST = id.apply("tools_axe_forest");
        TOOL_SHORT_THANKS = id.apply("tools_thanks");
        TOOL_SHORT_TREE_NO = id.apply("tools_no_trees");
        TOOL_SHORT_MADE = id.apply("tools_made");
        TOOL_SHORT_GO = id.apply("tools_go");
        CRAFTING_TABLE_WHERE = id.apply("table_where");
        CRAFTING_TABLE_SHOW = id.apply("table_show");
        CRAFTING_TABLE_WHERE_WANTED = id.apply("table_anywhere");
        CRAFTING_TABLE_SET_DOWN = id.apply("table_placed");
        STONE_GO = id.apply("stone_go");
        STONE_NEARBY = id.apply("stone_dig_near");
        STONE_BY_RUN = id.apply("stone_ran_off");
        STONE_GIVE = id.apply("stone_ask");
        STONE_THANKS = id.apply("stone_thanks");
        STONE_PICKAXE_THERE = id.apply("stone_pickaxe_here");
        STONE_MADE = id.apply("stone_made");
        IRON_GIVE = id.apply("iron_ask");
        IRON_THANKS = id.apply("iron_thanks");
        IRON_WITHOUT_REQUEST_WORD = id.apply("iron_thanks_unasked");
        FURNACE_WHERE = id.apply("furnace_where");
        FURNACE_SHOW = id.apply("furnace_show");
        FURNACE_WHERE_WANTED = id.apply("furnace_anywhere");
        FURNACE_SET_DOWN = id.apply("furnace_placed");
        FURNACE_STONE_GIVE = id.apply("furnace_stone_ask");
        FURNACE_STONE_THANKS = id.apply("furnace_stone_thanks");
        FURNACE_STONE_FEW = id.apply("furnace_stone_few");
        FURNACE_WAIT = id.apply("furnace_wait");
        FURNACE_RETURN_INGOT = id.apply("furnace_give_ingots");
        FURNACE_RETURN_ORE = id.apply("furnace_give_ore");
        FURNACE_RETURN_FUEL = id.apply("furnace_give_fuel");
        FURNACE_FUEL = id.apply("furnace_fuel_taken");
        FURNACE_RETURN = id.apply("furnace_returned");
        FURNACE_ANGRY = id.apply("furnace_refuse");
        FURNACE_FIREWOOD_ANGRY = id.apply("furnace_wood_refuse");
        FOUND_ANGRY_FURNACE = id.apply("hunger_fetch_refuse_furnace");
        FURNACE_BROKE = id.apply("furnace_broken");
        MINE_LEFT_BEHIND_ONESELF = id.apply("mine_ore_keep");
        IRON_MADE = id.apply("iron_made");
        INV_HOME = id.apply("inv_go_unload");
        INV_PACKED = id.apply("inv_follow_full");
        INV_TOSSED = id.apply("inv_drop");
        INV_CAUGHT_UP = id.apply("inv_follow_unload");
        MINE_OPENED = id.apply("mine_ore_opened");
        MINE_NOTICED = id.apply("mine_ore_seen");
        MINE_LISTEN_AFRAID = id.apply("mine_heard_scared");
        MINE_LISTEN_NOT_AFRAID = id.apply("mine_heard_brave");
        MINE_GIVING = id.apply("mine_ore_return");
        MINE_LANDMARK = id.apply("mine_danger_signs");
        MINE_LUSH = id.apply("mine_lush_first");
        MINE_BERRY_WHAT = id.apply("mine_berries_ask");
        MINE_BERRY_ATE = id.apply("mine_berries_ate");
        MINE_KARST = id.apply("mine_dripstone_first");
        MINE_RECALL = id.apply("mine_first_meet_recall");
        MINE_ASKED = id.apply("mine_ask_along");
        MINE_I_WILL_GO = id.apply("mine_ask_yes");
        MINE_NOT_TAKE = id.apply("mine_ask_no");
        MINE_DAY_ASKED = id.apply("ask_mine_day");
        MINE_DAY_I_WILL_GO = id.apply("ask_mine_day_yes");
        MINE_DAY_NO = id.apply("ask_mine_day_no");
        FIGHT_ASKED_NIGHTS = id.apply("ask_fight_night");
        FIGHT_WANTED_BRAWL = id.apply("ask_bed_wanted");
        LONG_PATH = id.apply("follow_long_way");
        LONG_RUN = id.apply("follow_run_long");
        MINE_ABANDONED = id.apply("mine_mineshaft_first");
        MINE_MINECART = id.apply("mine_cart_chest");
        MINE_SPIDER = id.apply("mine_web_stuck");
        MINE_RAILS = id.apply("mine_rails");
        MINE_SPAWNER_SPIDER = id.apply("mine_spawner_spiders");
        MINE_DUNGEON = id.apply("mine_dungeon_after");
        MINE_SPAWNER = id.apply("mine_dungeon_spawner");
        MINE_SPAWNER_BROKE = id.apply("mine_spawner_broken");
        MINE_TORCH = id.apply("mine_spawner_torch");
        MINE_STRONG = id.apply("mine_stronghold_first");
        MINE_LIBRARY = id.apply("mine_library");
        MINE_FRAME_BOX = id.apply("mine_end_portal_room");
        MINE_SILVERFISH = id.apply("mine_silverfish");
        MINE_PORTAL_EDGE = id.apply("mine_end_portal_open");
        MINE_CITY = id.apply("mine_ancient_city_first");
        MINE_SCREAMER = id.apply("mine_shrieker");
        MINE_WARDEN = id.apply("mine_warden");
        MINE_HALL = id.apply("mine_trial_first");
        MINE_TRIAL = id.apply("mine_trial_start");
        MINE_BREEZE = id.apply("mine_breeze_first");
        MINE_STORAGE = id.apply("mine_vault_open");
        MINE_RUINED_PORTAL = id.apply("mine_ruined_portal");
        MINE_PORTAL_HELL = id.apply("mine_nether_portal_lit");
        MINE_DARKNESS = id.apply("mine_deep_dark_first");
        MINE_GEODE = id.apply("mine_geode_first");
        MINE_GEODE_PLAYS = id.apply("mine_geode_play");
        MINE_BONES = id.apply("mine_fossil_first");
        MINE_CANYON = id.apply("mine_canyon_first");
        MINE_CANYON_LAVA = id.apply("mine_canyon_lava");
        MINE_HUGE = id.apply("mine_huge_cave_first");
        MINE_SLIME = id.apply("mine_slime_first");
        MINE_RETURN = id.apply("mine_nether_return");
        MINE_DRAGON = id.apply("mine_end_dragon_won");
        BURNS = id.apply("on_fire");
        HURT_CACTUS = id.apply("hurt_cactus");
        HURT_MAGMA = id.apply("hurt_magma");
        HURT_FALL = id.apply("hurt_fall");
        HURT_DROWN = id.apply("hurt_drown");
        HURT_FREEZE = id.apply("hurt_freeze");
        HURT_BERRY_BUSH = id.apply("hurt_berry_bush");
        HURT_SUFFOCATE = id.apply("hurt_suffocate");
        HURT_STARVE = id.apply("hurt_starve");
        MINE_LEARNED = id.apply("mine_pickaxe_learned");
        MINE_FIRST_COAL = id.apply("mine_first_coal");
        MINE_FIRST_IRON = id.apply("mine_first_iron");
        MINE_FIRST_LAPIS = id.apply("mine_first_lapis");
        MINE_FIRST_GOLD = id.apply("mine_first_gold");
        MINE_FIRST_RED = id.apply("mine_first_redstone");
        MINE_FIRST_DIAMOND = id.apply("mine_first_diamond");
        MINE_FIRST_EMERALD = id.apply("mine_first_emerald");
        MINE_FROM_GAVE_ORE = id.apply("mine_ore_give");
        SELF_IN_MINE_GO = id.apply("mine_solo_go");
        SELF_IN_MINE_AFTER_RAIN = id.apply("mine_solo_rain");
        SELF_IN_MINE_YOU_ARRIVED_HE = id.apply("mine_solo_guest");
        SELF_IN_MINE_I_WITH_BY_YOU = id.apply("mine_solo_with_you");
        MINE_PICKAXE_CRACKLE = id.apply("mine_old_pickaxe_worn");
        MINE_PICKAXE_OWNER_ALL = id.apply("mine_old_pickaxe_broke");
        MINE_GIVE_PICKAXE = id.apply("mine_pickaxe_ask");
        MINE_PICKAXE_ALL = id.apply("mine_pickaxe_broke");
        MINE_NOT_TAKE2 = id.apply("mine_ore_cant_pickaxe");
        MINE_LAVA_BEHIND = id.apply("mine_ore_lava_behind");
        MINE_LAVA_BY = id.apply("mine_ore_lava_near");
        MINE_TIRED = id.apply("mine_tired_stop");
        MINE_WITHOUT_STRENGTH = id.apply("mine_exhausted_home");
        DREAM_NO_SECOND = id.apply("sleep_no_bed_near_you");
        DREAM_YOU_SET_DOWN = id.apply("sleep_bed_you_placed");
        DREAM_ONE_FAR = id.apply("sleep_woke_alone_far");
        DREAM_YOU_NOT_FAR = id.apply("sleep_woke_you_near");
        DREAM_YOU_THERE = id.apply("sleep_woke_you_here");
        FIGHT_GIVE = id.apply("fight_gear_ask");
        FIGHT_FIST = id.apply("fight_gear_fists");
        FIGHT_BROKE = id.apply("fight_gear_broke");
        FIGHT_ARROW_NO = id.apply("fight_arrows_out");
        FIGHT_PAST = id.apply("fight_dodge");
        FIGHT_IN_SHIELD = id.apply("fight_shield_arrow");
        FIGHT_CREEPER_BOUNCE = id.apply("fight_creeper_hop");
        FIGHT_CREEPER_WHOLE = id.apply("fight_creeper_safe");
        FIGHT_CREEPER_GRAZES = id.apply("fight_creeper_hurt");
        FIGHT_CREEPER_SHIELD = id.apply("fight_creeper_pit");
        FIGHT_THROW2 = id.apply("foe_escort_left");
        FIGHT_WITH_BY_YOU_AGAIN = id.apply("foe_with_you_again");
        FIGHT_FAR_SELF = id.apply("foe_escort_self");
        FIGHT_FROM_BURROW_HOME = id.apply("foe_burrow_self");
        FIGHT_I_THERE = id.apply("foe_burrow_here");
        FIGHT_HE_THERE = id.apply("foe_burrow_still");
        FIGHT_NOT_LEAVE = id.apply("foe_burrow_dontgo");
        FIGHT_CLIMBED_OUT = id.apply("foe_burrow_out");
        FIGHT_BOX = id.apply("foe_box");
        FIGHT_OTHER = id.apply("fight_gear_more");
        FLOWERS_VARIOUS = id.apply("flower_many");
        FOOD_ASKED = id.apply("hunger_ask");
        FOOD_REMINDED = id.apply("hunger_remind");
        FOOD_THANKS = id.apply("hunger_thanks");
        FOOD_NOT_FOOD = id.apply("hunger_not_food");
        FOOD_WELL_THEN_ALRIGHT = id.apply("hunger_never_mind");
        FOOD_DESCENTS = id.apply("hunger_go");
        FOOD_ATE = id.apply("hunger_back");
        FOOD_MY = id.apply("hunger_mine");
        FOOD_MY_THANKS = id.apply("hunger_mine_thanks");
        FOOD_MY_NO = id.apply("hunger_mine_no");
        MINES_ANGRY = id.apply("hunger_mine_refuse");
        MINES_FIREWOOD_ANGRY = id.apply("hunger_mine_wood_refuse");
        FOOD_GIVES_OWN = id.apply("hunger_give_own");
        FOOD_HUNT = id.apply("hunger_hunt");
        FOOD_MINES = id.apply("hunger_got");
        FOOD_RAW = id.apply("hunger_raw");
        FOOD_LAZY = id.apply("hunger_lazy_ask");
        FOOD_HUNT_NOT_LEFT_PLACE = id.apply("hunger_hunt_fail");
        FOOD_BEAST_IN_WATER = id.apply("hunger_animal_water");
        FOOD_MEAT_IN_WATER = id.apply("hunger_meat_water");
        FOOD_NOT_TOOK_OUT_COW = id.apply("hunger_cant_reach_cow");
        FOOD_NOT_TOOK_OUT_PIG = id.apply("hunger_cant_reach_pig");
        FOOD_NOT_TOOK_OUT_SHEEP = id.apply("hunger_cant_reach_sheep");
        FOOD_NOT_TOOK_OUT_CHICKEN = id.apply("hunger_cant_reach_chicken");
        FOOD_NOTICED = id.apply("hunger_spotted");
        FOOD_GO_AROUND = id.apply("hunger_around_empty");
        FOOD_HOME = id.apply("hunger_go_home");
        FOOD_ARRIVED_HE = id.apply("hunger_came_to_you");
        FOOD_BY_RUN = id.apply("hunger_escaped");
        FOUND_GO = id.apply("hunger_fetch_ok");
        FOUND_RAIN = id.apply("hunger_fetch_rain");
        FOUND_TIRED = id.apply("hunger_fetch_tired");
        FOUND_UNDER_GROUND = id.apply("hunger_fetch_underground");
        FOUND_HOLD = id.apply("hunger_fetch_give");
        FOUND_NOTHING = id.apply("hunger_fetch_none");
        FOUND_ATE = id.apply("hunger_fetch_eat_own");
        FOUND_FOUND_YOU_DAT = id.apply("hunger_fetch_found_you");
        FOUND_FULL = id.apply("hunger_fetch_full");
        FOUND_ANGRY_HIT = id.apply("hunger_fetch_refuse_hit");
        FOUND_ANGRY_WALL = id.apply("hunger_fetch_refuse_wall");
        FOUND_ANGRY_MINES = id.apply("hunger_fetch_refuse_loot");
        FOUND_ANGRY_WATER = id.apply("hunger_fetch_refuse_push");
        FOUND_BEHIND_ME_HOLD = id.apply("hunger_fetch_follow_give");
        FOUND_BEHIND_ME_EMPTY = id.apply("hunger_fetch_follow_empty");
        FOOD_GRUMBLE = id.apply("hunger_follow_grumble");
        FOOD_YOU_FOOD = id.apply("hunger_you_eat");
        FOOD_WAIT = id.apply("hunger_long_waited");
        FOOD_VILLAGER = id.apply("hunger_village_house");
        FOOD_GOLD = id.apply("hunger_golden_given");
        FOOD_GOLD_ATE = id.apply("hunger_golden_eaten");
        FOOD_WITHOUT_REQUEST_WORD = id.apply("hunger_unasked_thanks");
        FOOD_WITHOUT_REQUEST_WORD_MANY = id.apply("hunger_unasked_plenty");
        FOOD_GOLD_IN_PLACE = id.apply("hunger_golden_instead");
        FIREWOOD = Set.of( FIREWOOD_GO, FIREWOOD_NO_AXE, FIREWOOD_TAKE_AXE, FIREWOOD_THANKS_A_AXE, FIREWOOD_HAND,
            FIREWOOD_OTHER_SPECIES, FIREWOOD_MAY_YOUR, FIREWOOD_MAY, FIREWOOD_CANNOT, FIREWOOD_HOLD, FIREWOOD_APPLE,
            FIREWOOD_IN_CHEST, FIREWOOD_FROM_CHEST, FIREWOOD_AT_MET, FIREWOOD_SEARCH_FAR, FIREWOOD_NOT_FOUND,
            FIREWOOD_AXE_BROKE, FIREWOOD_WITHOUT_STRENGTH, FIREWOOD_TIRED, FIREWOOD_SLEPT_WELL, FIREWOOD_RAIN,
            FIREWOOD_RAIN_I_WILL_GO, FIREWOOD_HID, FIREWOOD_SHELTERED_HOLD, FIREWOOD_RAIN_HOLD, FIREWOOD_NIGHTS,
            FIREWOOD_HELP, FIREWOOD_TAKE_NEARBY, FIREWOOD_HELP_HOLD, FIREWOOD_ANGRY, FIREWOOD_NOT_LIFTS,
            FIREWOOD_ALREADY, FIREWOOD_WILL_CHOP, FIREWOOD_GRIP, FIREWOOD_ALREADY_HELP, FIREWOOD_GIVING_AGAIN,
            FIREWOOD_THROW_FROM_BELOW, FIREWOOD_THROW_FROM_HERE, FIREWOOD_DESCENT, FIREWOOD_PLACE_EXISTS,
            FIREWOOD_STILL_A_IN_CHEST, FIREWOOD_MORE_NO, FIREWOOD_NOT_CAN, FIREWOOD_WAIT_A_BIT, FIREWOOD_TREE_NO,
            FIREWOOD_FAR, FIREWOOD_YOU_BY_RUN, FIREWOOD_YOU_LEAVE, FIREWOOD_NOT_WILL_MANAGE, FIREWOOD_YOU_TOOK_AWAY
            );
        GIFT = LineCatalog.gifts(id);
        BLOCK = Set.of(BLOCK_GO, BLOCK_NEARBY, BLOCK_THANKS, BLOCK_MOVE_HOUSE, BLOCK_BY_RUN, BLOCK_MANY,
            BLOCK_GIVE);
        TOOL_SELF = Set.of( TOOL_SHORT_SELF_AXE, TOOL_SHORT_AXE_IN_FOREST, TOOL_SHORT_THANKS, TOOL_SHORT_TREE_NO,
            TOOL_SHORT_GO, CRAFTING_TABLE_WHERE, CRAFTING_TABLE_SHOW, CRAFTING_TABLE_WHERE_WANTED,
            CRAFTING_TABLE_SET_DOWN );
        STONE_SELF = Set.of(STONE_GO, STONE_NEARBY, STONE_BY_RUN, STONE_GIVE, STONE_THANKS, STONE_PICKAXE_THERE);
        IRON_SELF = Set.of( IRON_GIVE, IRON_THANKS, IRON_WITHOUT_REQUEST_WORD, FURNACE_WHERE, FURNACE_SHOW,
            FURNACE_WHERE_WANTED, FURNACE_SET_DOWN, FURNACE_STONE_GIVE, FURNACE_STONE_THANKS, FURNACE_STONE_FEW,
            FURNACE_WAIT, FURNACE_RETURN_INGOT, FURNACE_RETURN_ORE, FURNACE_RETURN_FUEL, FURNACE_FUEL,
            FURNACE_RETURN, FURNACE_BROKE, MINE_LEFT_BEHIND_ONESELF );
        INVENTORY = Set.of(INV_HOME, INV_PACKED, INV_TOSSED, INV_CAUGHT_UP);
        HURT = freezing ? Set.of(HURT_CACTUS, HURT_MAGMA, HURT_FALL, HURT_DROWN, HURT_FREEZE, HURT_BERRY_BUSH,
            HURT_SUFFOCATE, HURT_STARVE) : Set.of(HURT_CACTUS, HURT_MAGMA, HURT_FALL, HURT_DROWN, HURT_BERRY_BUSH,
            HURT_SUFFOCATE, HURT_STARVE);
        MINE_PLACE = Set.of( MINE_ABANDONED, MINE_MINECART, MINE_SPIDER, MINE_RAILS, MINE_SPAWNER_SPIDER,
            MINE_DUNGEON, MINE_SPAWNER, MINE_SPAWNER_BROKE, MINE_TORCH, MINE_STRONG, MINE_LIBRARY, MINE_FRAME_BOX,
            MINE_SILVERFISH, MINE_PORTAL_EDGE, MINE_CITY, MINE_SCREAMER, MINE_WARDEN, MINE_HALL, MINE_TRIAL,
            MINE_BREEZE, MINE_STORAGE, MINE_RUINED_PORTAL, MINE_PORTAL_HELL, MINE_DARKNESS, MINE_GEODE,
            MINE_GEODE_PLAYS, MINE_BONES, MINE_CANYON, MINE_CANYON_LAVA, MINE_HUGE, MINE_SLIME, MINE_RETURN,
            MINE_DRAGON );
        MINE = inPlace( MINE_PLACE, MINE_OPENED, MINE_NOTICED, MINE_LISTEN_AFRAID, MINE_LISTEN_NOT_AFRAID,
            MINE_GIVING, MINE_LANDMARK, MINE_LUSH, MINE_BERRY_WHAT, MINE_BERRY_ATE, MINE_KARST, MINE_RECALL,
            MINE_ASKED, MINE_I_WILL_GO, MINE_NOT_TAKE, MINE_DAY_ASKED, MINE_DAY_I_WILL_GO, MINE_DAY_NO,
            MINE_FIRST_IRON, MINE_FIRST_LAPIS, MINE_FIRST_GOLD, MINE_FIRST_RED, MINE_FIRST_DIAMOND,
            MINE_FIRST_EMERALD, MINE_LEARNED, MINE_FIRST_COAL, MINE_FROM_GAVE_ORE, SELF_IN_MINE_GO,
            SELF_IN_MINE_AFTER_RAIN, SELF_IN_MINE_YOU_ARRIVED_HE, SELF_IN_MINE_I_WITH_BY_YOU, MINE_PICKAXE_CRACKLE,
            MINE_PICKAXE_OWNER_ALL, MINE_GIVE_PICKAXE, MINE_PICKAXE_ALL, MINE_NOT_TAKE2, MINE_LAVA_BEHIND,
            MINE_LAVA_BY, MINE_TIRED, MINE_WITHOUT_STRENGTH, DREAM_NO_SECOND, DREAM_YOU_SET_DOWN, DREAM_ONE_FAR,
            DREAM_YOU_NOT_FAR, DREAM_YOU_THERE );
        FIGHT = Set.of( FIGHT_NOTICED, FIGHT_TOWARD_YOU_DAT, FIGHT_BEHIND_BACK_N, FIGHT_HOME, FIGHT_ESCAPED,
            FIGHT_BEHIND_US, FIGHT_HOLD, FIGHT_WOUNDED, FIGHT_ON_PREP_PILLAR, FIGHT_IN_HOME, FIGHT_BURROW,
            FIGHT_CREEPER, FIGHT_NOT_LIE_DOWN, FIGHT_DANGEROUS, FIGHT_CONDUCT, FIGHT_NOT_CONDUCT, FIGHT_I_WILL_GO,
            FIGHT_STEPPED_TO, FIGHT_ARROW, FIGHT_NOT_THERE_TO, FIGHT_ALONG_ROAD, FIGHT_MORNING, FIGHT_WITH_BY_YOU,
            FIGHT_CONDUCT_AGAIN, FIGHT_THROW2, FIGHT_FIGHT_HIM, FIGHT_HELP, FIGHT_VICTORY, FIGHT_THROW, FIGHT_SORRY,
            FIGHT_TAKE, FIGHT_NOT_CAN, FIGHT_GIVE, FIGHT_FIST, FIGHT_BROKE, FIGHT_WITH_BY_YOU_AGAIN, FIGHT_FAR_SELF,
            FIGHT_FROM_BURROW_HOME, FIGHT_I_THERE, FIGHT_HE_THERE, FIGHT_NOT_LEAVE, FIGHT_CLIMBED_OUT, FIGHT_BOX,
            FIGHT_OTHER, FIGHT_ARROW_NO, FIGHT_PAST, FIGHT_IN_SHIELD, FIGHT_CREEPER_BOUNCE, FIGHT_CREEPER_WHOLE,
            FIGHT_CREEPER_GRAZES, FIGHT_CREEPER_SHIELD );
        FLOWERS = LineCatalog.flowers(name -> id.apply("flower_" + name), FLOWERS_VARIOUS);
        FOUND = Set.of( FOUND_GO, FOUND_RAIN, FOUND_TIRED, FOUND_UNDER_GROUND, FOUND_ANGRY_HIT, FOUND_ANGRY_WALL,
            FOUND_ANGRY_MINES, FOUND_ANGRY_WATER, FOUND_ANGRY_FURNACE, FOUND_BEHIND_ME_HOLD, FOUND_BEHIND_ME_EMPTY
            );
        FOOD = Set.of( FOOD_ASKED, FOOD_REMINDED, FOOD_THANKS, FOOD_NOT_FOOD, FOOD_WELL_THEN_ALRIGHT, FOOD_DESCENTS,
            FOOD_ATE, FOOD_MY, FOOD_MY_THANKS, FOOD_MY_NO );
    }

    @SafeVarargs
    private static <K> Set<K> inPlace(Set<K> was, K... more) {
        Set<K> all = new HashSet<>(was);
        Collections.addAll(all, more);
        return Set.copyOf(all);
    }

    boolean rain(K kind) {
        return RAIN_BEGAN.equals(kind)
            || RAIN_RUN.equals(kind)
            || RAIN_SHELTERED.equals(kind)
            || RAIN_HOME.equals(kind)
            || RAIN_NOWHERE.equals(kind)
            || RAIN_WAIT.equals(kind)
            || RAIN_ENDED.equals(kind)
            || SNOW.equals(kind);
    }

    boolean thunder(K kind) {
        return BLAST.equals(kind)
            || LIGHTNING.equals(kind)
            || HID2.equals(kind)
            || BED.equals(kind)
            || FUSE.equals(kind)
            || AFTER_FUSE.equals(kind)
            || TNT_PLACED.equals(kind);
    }

    boolean water(K kind) {
        return BEFORE_WATER.equals(kind) || SPLASH_IN.equals(kind) || CLIMBED_OUT.equals(kind);
    }
}
