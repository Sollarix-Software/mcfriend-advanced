package net.donila.friend.talk;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.biome.Biome;

public abstract class LineWorld extends LineGrammar {
    private static final LineTopics<ResourceLocation> TOPICS = new LineTopics<>(McFriend::id, true);

    private static final ResourceLocation TRADER = net.donila.friend.platform.ResourceIds.vanilla("wandering_trader");
    public static final ResourceLocation SUN = TOPICS.SUN;
    public static final ResourceLocation MOON = TOPICS.MOON;
    public static final ResourceLocation THOUGHT = TOPICS.THOUGHT;
    public static final ResourceLocation CARRY_PICKUP = TOPICS.CARRY_PICKUP;
    public static final ResourceLocation CARRY_SAFE = TOPICS.CARRY_SAFE;
    public static final ResourceLocation MUSIC = TOPICS.MUSIC;
    public static final ResourceLocation MUSIC_CREEPY = TOPICS.MUSIC_CREEPY;
    public static final ResourceLocation MUSIC_SPECIAL = TOPICS.MUSIC_SPECIAL;
    public static final ResourceLocation POTION_HEAL = TOPICS.POTION_HEAL;
    public static final ResourceLocation POTION_HARM = TOPICS.POTION_HARM;
    public static final ResourceLocation POTION_POISON = TOPICS.POTION_POISON;
    public static final ResourceLocation POTION_SLOW = TOPICS.POTION_SLOW;
    public static final ResourceLocation POTION_INVISIBILITY = TOPICS.POTION_INVISIBILITY;
    public static final ResourceLocation POTION_GOOD = TOPICS.POTION_GOOD;
    public static final ResourceLocation STARE_YES = TOPICS.STARE_YES;
    public static final ResourceLocation STARE_NO = TOPICS.STARE_NO;
    public static final ResourceLocation STARED = TOPICS.STARED;
    public static final ResourceLocation FISH_IN_DOES = TOPICS.FISH_IN_DOES;
    public static final ResourceLocation BLAST = TOPICS.BLAST;
    public static final ResourceLocation LIGHTNING = TOPICS.LIGHTNING;
    public static final ResourceLocation HID2 = TOPICS.HID2;
    public static final ResourceLocation BED = TOPICS.BED;
    public static final ResourceLocation FUSE = TOPICS.FUSE;
    public static final ResourceLocation AFTER_FUSE = TOPICS.AFTER_FUSE;
    public static final ResourceLocation TNT_PLACED = TOPICS.TNT_PLACED;
    public static final ResourceLocation BEFORE_WATER = TOPICS.BEFORE_WATER;
    public static final ResourceLocation SPLASH_IN = TOPICS.SPLASH_IN;
    public static final ResourceLocation CLIMBED_OUT = TOPICS.CLIMBED_OUT;
    public static final ResourceLocation HOME_BEGAN = TOPICS.HOME_BEGAN;
    public static final ResourceLocation HOME_GO = TOPICS.HOME_GO;
    public static final ResourceLocation HOME_ANGRY = TOPICS.HOME_ANGRY;
    public static final ResourceLocation HOME_WITHOUT_STRENGTH = TOPICS.HOME_WITHOUT_STRENGTH;
    public static final ResourceLocation FIRST_PHRASE = TOPICS.FIRST_PHRASE;
    public static final ResourceLocation HOME_ALMOST = TOPICS.HOME_ALMOST;
    public static final ResourceLocation HOME_BECAME = TOPICS.HOME_BECAME;
    public static final ResourceLocation RAIN_BEGAN = TOPICS.RAIN_BEGAN;
    public static final ResourceLocation RAIN_RUN = TOPICS.RAIN_RUN;
    public static final ResourceLocation RAIN_SHELTERED = TOPICS.RAIN_SHELTERED;
    public static final ResourceLocation RAIN_HOME = TOPICS.RAIN_HOME;
    public static final ResourceLocation RAIN_NOWHERE = TOPICS.RAIN_NOWHERE;
    public static final ResourceLocation RAIN_WAIT = TOPICS.RAIN_WAIT;
    public static final ResourceLocation RAIN_ENDED = TOPICS.RAIN_ENDED;
    public static final ResourceLocation SNOW = TOPICS.SNOW;
    public static final ResourceLocation CALM_NIGHTS = TOPICS.CALM_NIGHTS;
    public static final ResourceLocation VILLAGER_IN_BED = TOPICS.VILLAGER_IN_BED;
    public static final ResourceLocation VILLAGER_IN_FOREIGN = TOPICS.VILLAGER_IN_FOREIGN;
    public static final ResourceLocation GETTING_UP_BEHIND_BY_YOU = TOPICS.GETTING_UP_BEHIND_BY_YOU;
    public static final ResourceLocation TIRED2 = TOPICS.TIRED2;
    public static final ResourceLocation WAIT_NIGHTS = TOPICS.WAIT_NIGHTS;
    public static final ResourceLocation WITHOUT_STRENGTH = TOPICS.WITHOUT_STRENGTH;
    public static final ResourceLocation NOT_I_WILL_GO = TOPICS.NOT_I_WILL_GO;
    public static final ResourceLocation WAKE_UP = TOPICS.WAKE_UP;
    public static final ResourceLocation WOKE_HIM = TOPICS.WOKE_HIM;
    public static final ResourceLocation SLEEP_DAY = TOPICS.SLEEP_DAY;
    public static final ResourceLocation NO_BED = TOPICS.NO_BED;
    public static final ResourceLocation NO_HOME = TOPICS.NO_HOME;
    public static final ResourceLocation SLEEP_UNDER_RAIN = TOPICS.SLEEP_UNDER_RAIN;
    public static final ResourceLocation HIT_DREAM = TOPICS.HIT_DREAM;
    public static final ResourceLocation IN_WATER_WITHOUT_STRENGTH = TOPICS.IN_WATER_WITHOUT_STRENGTH;
    public static final ResourceLocation BED_BROKE = TOPICS.BED_BROKE;
    public static final ResourceLocation WET = TOPICS.WET;
    public static final ResourceLocation WET_WITHOUT_STRENGTH = TOPICS.WET_WITHOUT_STRENGTH;
    public static final ResourceLocation BED_OCCUPIED = TOPICS.BED_OCCUPIED;
    public static final ResourceLocation YIELDS = TOPICS.YIELDS;
    public static final ResourceLocation GO_BEHIND_BY_YOU = TOPICS.GO_BEHIND_BY_YOU;
    public static final ResourceLocation BEHIND_ME_GRIP = TOPICS.BEHIND_ME_GRIP;
    public static final ResourceLocation GAVE_CHANGE_DUE = TOPICS.GAVE_CHANGE_DUE;
    public static final ResourceLocation ANGRY = TOPICS.ANGRY;
    public static final ResourceLocation MINE_NOT_USEFUL = TOPICS.MINE_NOT_USEFUL;
    public static final ResourceLocation MINE_HOME = TOPICS.MINE_HOME;
    public static final ResourceLocation MINE_LEFT_PLACE = TOPICS.MINE_LEFT_PLACE;
    public static final ResourceLocation NOT_CAUGHT_UP = TOPICS.NOT_CAUGHT_UP;
    public static final ResourceLocation LAGGED = TOPICS.LAGGED;
    public static final ResourceLocation NEW_BED = TOPICS.NEW_BED;
    public static final ResourceLocation BED_SHIFT_N_IN_PATH = TOPICS.BED_SHIFT_N_IN_PATH;
    public static final ResourceLocation BED_ALREADY_NOT_MY = TOPICS.BED_ALREADY_NOT_MY;
    public static final ResourceLocation BED_NOT_PASSED = TOPICS.BED_NOT_PASSED;
    public static final ResourceLocation GO_SLEEP = TOPICS.GO_SLEEP;
    public static final ResourceLocation MORNING = TOPICS.MORNING;
    public static final ResourceLocation NOT_SLEPT_WELL = TOPICS.NOT_SLEPT_WELL;
    public static final ResourceLocation ABOUT_WET_IN_SLEEP = TOPICS.ABOUT_WET_IN_SLEEP;
    public static final ResourceLocation DOUBLE = TOPICS.DOUBLE;
    public static final ResourceLocation CARRY_BED = TOPICS.CARRY_BED;
    public static final ResourceLocation CARRY_A_YOU_CALLED = TOPICS.CARRY_A_YOU_CALLED;
    public static final ResourceLocation FIREWOOD_GO = TOPICS.FIREWOOD_GO;
    public static final ResourceLocation FIREWOOD_NO_AXE = TOPICS.FIREWOOD_NO_AXE;
    public static final ResourceLocation FIREWOOD_TAKE_AXE = TOPICS.FIREWOOD_TAKE_AXE;
    public static final ResourceLocation FIREWOOD_THANKS_A_AXE = TOPICS.FIREWOOD_THANKS_A_AXE;
    public static final ResourceLocation FIREWOOD_HAND = TOPICS.FIREWOOD_HAND;
    public static final ResourceLocation FIREWOOD_OTHER_SPECIES = TOPICS.FIREWOOD_OTHER_SPECIES;
    public static final ResourceLocation FIREWOOD_MAY_YOUR = TOPICS.FIREWOOD_MAY_YOUR;
    public static final ResourceLocation FIREWOOD_MAY = TOPICS.FIREWOOD_MAY;
    public static final ResourceLocation FIREWOOD_CANNOT = TOPICS.FIREWOOD_CANNOT;
    public static final ResourceLocation FIREWOOD_HOLD = TOPICS.FIREWOOD_HOLD;
    public static final ResourceLocation FIREWOOD_APPLE = TOPICS.FIREWOOD_APPLE;
    public static final ResourceLocation FIREWOOD_IN_CHEST = TOPICS.FIREWOOD_IN_CHEST;
    public static final ResourceLocation FIREWOOD_FROM_CHEST = TOPICS.FIREWOOD_FROM_CHEST;
    public static final ResourceLocation FIREWOOD_AT_MET = TOPICS.FIREWOOD_AT_MET;
    public static final ResourceLocation FIREWOOD_SEARCH_FAR = TOPICS.FIREWOOD_SEARCH_FAR;
    public static final ResourceLocation FIREWOOD_NOT_FOUND = TOPICS.FIREWOOD_NOT_FOUND;
    public static final ResourceLocation FIREWOOD_AXE_BROKE = TOPICS.FIREWOOD_AXE_BROKE;
    public static final ResourceLocation FIREWOOD_WITHOUT_STRENGTH = TOPICS.FIREWOOD_WITHOUT_STRENGTH;
    public static final ResourceLocation FIREWOOD_TIRED = TOPICS.FIREWOOD_TIRED;
    public static final ResourceLocation FIREWOOD_SLEPT_WELL = TOPICS.FIREWOOD_SLEPT_WELL;
    public static final ResourceLocation FIREWOOD_RAIN = TOPICS.FIREWOOD_RAIN;
    public static final ResourceLocation FIREWOOD_RAIN_I_WILL_GO = TOPICS.FIREWOOD_RAIN_I_WILL_GO;
    public static final ResourceLocation FIREWOOD_HID = TOPICS.FIREWOOD_HID;
    public static final ResourceLocation FIREWOOD_SHELTERED_HOLD = TOPICS.FIREWOOD_SHELTERED_HOLD;
    public static final ResourceLocation FIREWOOD_RAIN_HOLD = TOPICS.FIREWOOD_RAIN_HOLD;
    public static final ResourceLocation FIREWOOD_NIGHTS = TOPICS.FIREWOOD_NIGHTS;
    public static final ResourceLocation FIREWOOD_HELP = TOPICS.FIREWOOD_HELP;
    public static final ResourceLocation FIREWOOD_TAKE_NEARBY = TOPICS.FIREWOOD_TAKE_NEARBY;
    public static final ResourceLocation FIREWOOD_HELP_HOLD = TOPICS.FIREWOOD_HELP_HOLD;
    public static final ResourceLocation FIREWOOD_ANGRY = TOPICS.FIREWOOD_ANGRY;
    public static final ResourceLocation FIREWOOD_NOT_LIFTS = TOPICS.FIREWOOD_NOT_LIFTS;
    public static final ResourceLocation FIREWOOD_ALREADY = TOPICS.FIREWOOD_ALREADY;
    public static final ResourceLocation FIREWOOD_ALREADY_HELP = TOPICS.FIREWOOD_ALREADY_HELP;
    public static final ResourceLocation FIREWOOD_GIVING_AGAIN = TOPICS.FIREWOOD_GIVING_AGAIN;
    public static final ResourceLocation FIREWOOD_THROW_FROM_BELOW = TOPICS.FIREWOOD_THROW_FROM_BELOW;
    public static final ResourceLocation FIREWOOD_THROW_FROM_HERE = TOPICS.FIREWOOD_THROW_FROM_HERE;
    public static final ResourceLocation FIREWOOD_DESCENT = TOPICS.FIREWOOD_DESCENT;
    public static final ResourceLocation FIREWOOD_PLACE_EXISTS = TOPICS.FIREWOOD_PLACE_EXISTS;
    public static final ResourceLocation FIREWOOD_STILL_A_IN_CHEST = TOPICS.FIREWOOD_STILL_A_IN_CHEST;
    public static final ResourceLocation FIREWOOD_MORE_NO = TOPICS.FIREWOOD_MORE_NO;
    public static final ResourceLocation FIREWOOD_NOT_CAN = TOPICS.FIREWOOD_NOT_CAN;
    public static final ResourceLocation FIREWOOD_WAIT_A_BIT = TOPICS.FIREWOOD_WAIT_A_BIT;
    public static final ResourceLocation FIREWOOD_TREE_NO = TOPICS.FIREWOOD_TREE_NO;
    public static final ResourceLocation FIREWOOD_FAR = TOPICS.FIREWOOD_FAR;
    public static final ResourceLocation FIREWOOD_YOU_BY_RUN = TOPICS.FIREWOOD_YOU_BY_RUN;
    public static final ResourceLocation FIREWOOD_YOU_LEAVE = TOPICS.FIREWOOD_YOU_LEAVE;
    public static final ResourceLocation FIREWOOD_YOU_TOOK_AWAY = TOPICS.FIREWOOD_YOU_TOOK_AWAY;
    public static final ResourceLocation WALLED_WHY = TOPICS.WALLED_WHY;
    public static final ResourceLocation WALLED_BREAKS = TOPICS.WALLED_BREAKS;
    public static final ResourceLocation WALLED_ANGRY = TOPICS.WALLED_ANGRY;
    public static final ResourceLocation WALLED_FIREWOOD_ANGRY = TOPICS.WALLED_FIREWOOD_ANGRY;
    public static final ResourceLocation WALLED_SHELTERED = TOPICS.WALLED_SHELTERED;
    public static final ResourceLocation WALLED_WARNED = TOPICS.WALLED_WARNED;
    public static final ResourceLocation WALLED_LEAVE = TOPICS.WALLED_LEAVE;
    public static final ResourceLocation WATER_PUSHED = TOPICS.WATER_PUSHED;
    public static final ResourceLocation WATER_ANGRY = TOPICS.WATER_ANGRY;
    public static final ResourceLocation WATER_FIREWOOD_ANGRY = TOPICS.WATER_FIREWOOD_ANGRY;
    public static final ResourceLocation VALUABLE = TOPICS.VALUABLE;
    public static final ResourceLocation FIREWOOD_NOT_WILL_MANAGE = TOPICS.FIREWOOD_NOT_WILL_MANAGE;
    public static final ResourceLocation FIREWOOD_WILL_CHOP = TOPICS.FIREWOOD_WILL_CHOP;
    public static final ResourceLocation FIREWOOD_GRIP = TOPICS.FIREWOOD_GRIP;
    public static final Set<ResourceLocation> FIREWOOD = TOPICS.FIREWOOD;
    public static final ResourceLocation TIRED_BEHIND_BY_YOU = TOPICS.TIRED_BEHIND_BY_YOU;
    public static final ResourceLocation FALLS = TOPICS.FALLS;
    public static final ResourceLocation STORM_DAY = TOPICS.STORM_DAY;
    public static final ResourceLocation FIGHT_NOTICED = TOPICS.FIGHT_NOTICED;
    public static final ResourceLocation FIGHT_TOWARD_YOU_DAT = TOPICS.FIGHT_TOWARD_YOU_DAT;
    public static final ResourceLocation FIGHT_BEHIND_BACK_N = TOPICS.FIGHT_BEHIND_BACK_N;
    public static final ResourceLocation FIGHT_HOME = TOPICS.FIGHT_HOME;
    public static final ResourceLocation FIGHT_ESCAPED = TOPICS.FIGHT_ESCAPED;
    public static final ResourceLocation FIGHT_BEHIND_US = TOPICS.FIGHT_BEHIND_US;
    public static final ResourceLocation FIGHT_HOLD = TOPICS.FIGHT_HOLD;
    public static final ResourceLocation FIGHT_WOUNDED = TOPICS.FIGHT_WOUNDED;
    public static final ResourceLocation FIGHT_ON_PREP_PILLAR = TOPICS.FIGHT_ON_PREP_PILLAR;
    public static final ResourceLocation FIGHT_IN_HOME = TOPICS.FIGHT_IN_HOME;
    public static final ResourceLocation FIGHT_BURROW = TOPICS.FIGHT_BURROW;
    public static final ResourceLocation FIGHT_CREEPER = TOPICS.FIGHT_CREEPER;
    public static final ResourceLocation FIGHT_NOT_LIE_DOWN = TOPICS.FIGHT_NOT_LIE_DOWN;
    public static final ResourceLocation FIGHT_DANGEROUS = TOPICS.FIGHT_DANGEROUS;
    public static final ResourceLocation FIGHT_CONDUCT = TOPICS.FIGHT_CONDUCT;
    public static final ResourceLocation FIGHT_NOT_CONDUCT = TOPICS.FIGHT_NOT_CONDUCT;
    public static final ResourceLocation FIGHT_I_WILL_GO = TOPICS.FIGHT_I_WILL_GO;
    public static final ResourceLocation FIGHT_STEPPED_TO = TOPICS.FIGHT_STEPPED_TO;
    public static final ResourceLocation FIGHT_ARROW = TOPICS.FIGHT_ARROW;
    public static final ResourceLocation FIGHT_NOT_THERE_TO = TOPICS.FIGHT_NOT_THERE_TO;
    public static final ResourceLocation FIGHT_ALONG_ROAD = TOPICS.FIGHT_ALONG_ROAD;
    public static final ResourceLocation FIGHT_MORNING = TOPICS.FIGHT_MORNING;
    public static final ResourceLocation FIGHT_WITH_BY_YOU = TOPICS.FIGHT_WITH_BY_YOU;
    public static final ResourceLocation FIGHT_CONDUCT_AGAIN = TOPICS.FIGHT_CONDUCT_AGAIN;
    public static final ResourceLocation FIGHT_FIGHT_HIM = TOPICS.FIGHT_FIGHT_HIM;
    public static final ResourceLocation FIGHT_HELP = TOPICS.FIGHT_HELP;
    public static final ResourceLocation FIGHT_VICTORY = TOPICS.FIGHT_VICTORY;
    public static final ResourceLocation FIGHT_THROW = TOPICS.FIGHT_THROW;
    public static final ResourceLocation FIGHT_SORRY = TOPICS.FIGHT_SORRY;
    public static final ResourceLocation FIGHT_TAKE = TOPICS.FIGHT_TAKE;
    public static final ResourceLocation FIGHT_NOT_CAN = TOPICS.FIGHT_NOT_CAN;
    public static final ResourceLocation SHOVEL_NOT_CAN = TOPICS.SHOVEL_NOT_CAN;
    public static final ResourceLocation GIFT_ROD_N = TOPICS.GIFT_ROD_N;
    public static final ResourceLocation GIFT_OCCUPIED = TOPICS.GIFT_OCCUPIED;
    public static final ResourceLocation GIFT_ALMOST = TOPICS.GIFT_ALMOST;
    public static final ResourceLocation GIFT_NOWHERE = TOPICS.GIFT_NOWHERE;
    public static final ResourceLocation GIFT_MANY = TOPICS.GIFT_MANY;
    public static final Set<ResourceLocation> GIFT = TOPICS.GIFT;
    public static final ResourceLocation BLOCK_GO = TOPICS.BLOCK_GO;
    public static final ResourceLocation BLOCK_NEARBY = TOPICS.BLOCK_NEARBY;
    public static final ResourceLocation BLOCK_THANKS = TOPICS.BLOCK_THANKS;
    public static final ResourceLocation BLOCK_MOVE_HOUSE = TOPICS.BLOCK_MOVE_HOUSE;
    public static final ResourceLocation BLOCK_BY_RUN = TOPICS.BLOCK_BY_RUN;
    public static final ResourceLocation BLOCK_MANY = TOPICS.BLOCK_MANY;
    public static final ResourceLocation BLOCK_GIVE = TOPICS.BLOCK_GIVE;
    public static final Set<ResourceLocation> BLOCK = TOPICS.BLOCK;
    public static final ResourceLocation SAPLING_GO = TOPICS.SAPLING_GO;
    public static final ResourceLocation GROVE_GO = TOPICS.GROVE_GO;
    public static final ResourceLocation FARMING = TOPICS.FARMING;
    public static final ResourceLocation FARMING_NO = TOPICS.FARMING_NO;
    public static final ResourceLocation HUSBANDRY = TOPICS.HUSBANDRY;
    public static final ResourceLocation HUSBANDRY_NO = TOPICS.HUSBANDRY_NO;
    public static final ResourceLocation GARDEN_OPENS = TOPICS.GARDEN_OPENS;
    public static final ResourceLocation HERD_OPENS = TOPICS.HERD_OPENS;
    public static final ResourceLocation GARDEN_TIER = TOPICS.GARDEN_TIER;
    public static final ResourceLocation HERD_TIER = TOPICS.HERD_TIER;
    public static final ResourceLocation SAPLING_THANKS = TOPICS.SAPLING_THANKS;
    public static final ResourceLocation SAPLING_MANY = TOPICS.SAPLING_MANY;
    public static final ResourceLocation TOOL_SHORT_SELF_AXE = TOPICS.TOOL_SHORT_SELF_AXE;
    public static final ResourceLocation TOOL_SHORT_AXE_IN_FOREST = TOPICS.TOOL_SHORT_AXE_IN_FOREST;
    public static final ResourceLocation TOOL_SHORT_THANKS = TOPICS.TOOL_SHORT_THANKS;
    public static final ResourceLocation TOOL_SHORT_TREE_NO = TOPICS.TOOL_SHORT_TREE_NO;
    public static final ResourceLocation TOOL_SHORT_MADE = TOPICS.TOOL_SHORT_MADE;
    public static final ResourceLocation TOOL_SHORT_GO = TOPICS.TOOL_SHORT_GO;
    public static final ResourceLocation CRAFTING_TABLE_WHERE = TOPICS.CRAFTING_TABLE_WHERE;
    public static final ResourceLocation CRAFTING_TABLE_SHOW = TOPICS.CRAFTING_TABLE_SHOW;
    public static final ResourceLocation CRAFTING_TABLE_WHERE_WANTED = TOPICS.CRAFTING_TABLE_WHERE_WANTED;
    public static final ResourceLocation CRAFTING_TABLE_SET_DOWN = TOPICS.CRAFTING_TABLE_SET_DOWN;
    public static final Set<ResourceLocation> TOOL_SELF = TOPICS.TOOL_SELF;
    public static final ResourceLocation STONE_GO = TOPICS.STONE_GO;
    public static final ResourceLocation STONE_NEARBY = TOPICS.STONE_NEARBY;
    public static final ResourceLocation STONE_BY_RUN = TOPICS.STONE_BY_RUN;
    public static final ResourceLocation STONE_GIVE = TOPICS.STONE_GIVE;
    public static final ResourceLocation STONE_THANKS = TOPICS.STONE_THANKS;
    public static final ResourceLocation STONE_PICKAXE_THERE = TOPICS.STONE_PICKAXE_THERE;
    public static final ResourceLocation STONE_MADE = TOPICS.STONE_MADE;
    public static final Set<ResourceLocation> STONE_SELF = TOPICS.STONE_SELF;
    public static final ResourceLocation IRON_GIVE = TOPICS.IRON_GIVE;
    public static final ResourceLocation IRON_THANKS = TOPICS.IRON_THANKS;
    public static final ResourceLocation IRON_WITHOUT_REQUEST_WORD = TOPICS.IRON_WITHOUT_REQUEST_WORD;
    public static final ResourceLocation FURNACE_WHERE = TOPICS.FURNACE_WHERE;
    public static final ResourceLocation FURNACE_SHOW = TOPICS.FURNACE_SHOW;
    public static final ResourceLocation FURNACE_WHERE_WANTED = TOPICS.FURNACE_WHERE_WANTED;
    public static final ResourceLocation FURNACE_SET_DOWN = TOPICS.FURNACE_SET_DOWN;
    public static final ResourceLocation FURNACE_STONE_GIVE = TOPICS.FURNACE_STONE_GIVE;
    public static final ResourceLocation FURNACE_STONE_THANKS = TOPICS.FURNACE_STONE_THANKS;
    public static final ResourceLocation FURNACE_STONE_FEW = TOPICS.FURNACE_STONE_FEW;
    public static final ResourceLocation FURNACE_WAIT = TOPICS.FURNACE_WAIT;
    public static final ResourceLocation FURNACE_RETURN_INGOT = TOPICS.FURNACE_RETURN_INGOT;
    public static final ResourceLocation FURNACE_RETURN_ORE = TOPICS.FURNACE_RETURN_ORE;
    public static final ResourceLocation FURNACE_RETURN_FUEL = TOPICS.FURNACE_RETURN_FUEL;
    public static final ResourceLocation FURNACE_FUEL = TOPICS.FURNACE_FUEL;
    public static final ResourceLocation FURNACE_RETURN = TOPICS.FURNACE_RETURN;
    public static final ResourceLocation FURNACE_ANGRY = TOPICS.FURNACE_ANGRY;
    public static final ResourceLocation FURNACE_FIREWOOD_ANGRY = TOPICS.FURNACE_FIREWOOD_ANGRY;
    public static final ResourceLocation FOUND_ANGRY_FURNACE = TOPICS.FOUND_ANGRY_FURNACE;
    public static final ResourceLocation FURNACE_BROKE = TOPICS.FURNACE_BROKE;
    public static final ResourceLocation MINE_LEFT_BEHIND_ONESELF = TOPICS.MINE_LEFT_BEHIND_ONESELF;
    public static final ResourceLocation IRON_MADE = TOPICS.IRON_MADE;
    public static final Set<ResourceLocation> IRON_SELF = TOPICS.IRON_SELF;
    public static final ResourceLocation INV_HOME = TOPICS.INV_HOME;
    public static final ResourceLocation INV_PACKED = TOPICS.INV_PACKED;
    public static final ResourceLocation INV_TOSSED = TOPICS.INV_TOSSED;
    public static final ResourceLocation INV_CAUGHT_UP = TOPICS.INV_CAUGHT_UP;
    public static final Set<ResourceLocation> INVENTORY = TOPICS.INVENTORY;
    public static final ResourceLocation MINE_OPENED = TOPICS.MINE_OPENED;
    public static final ResourceLocation MINE_NOTICED = TOPICS.MINE_NOTICED;
    public static final ResourceLocation MINE_LISTEN_AFRAID = TOPICS.MINE_LISTEN_AFRAID;
    public static final ResourceLocation MINE_LISTEN_NOT_AFRAID = TOPICS.MINE_LISTEN_NOT_AFRAID;
    public static final ResourceLocation MINE_GIVING = TOPICS.MINE_GIVING;
    public static final ResourceLocation MINE_LANDMARK = TOPICS.MINE_LANDMARK;
    public static final ResourceLocation MINE_LUSH = TOPICS.MINE_LUSH;
    public static final ResourceLocation MINE_BERRY_WHAT = TOPICS.MINE_BERRY_WHAT;
    public static final ResourceLocation MINE_BERRY_ATE = TOPICS.MINE_BERRY_ATE;
    public static final ResourceLocation MINE_KARST = TOPICS.MINE_KARST;
    public static final ResourceLocation MINE_RECALL = TOPICS.MINE_RECALL;
    public static final ResourceLocation MINE_ASKED = TOPICS.MINE_ASKED;
    public static final ResourceLocation MINE_I_WILL_GO = TOPICS.MINE_I_WILL_GO;
    public static final ResourceLocation MINE_NOT_TAKE = TOPICS.MINE_NOT_TAKE;
    public static final ResourceLocation MINE_DAY_ASKED = TOPICS.MINE_DAY_ASKED;
    public static final ResourceLocation MINE_DAY_I_WILL_GO = TOPICS.MINE_DAY_I_WILL_GO;
    public static final ResourceLocation MINE_DAY_NO = TOPICS.MINE_DAY_NO;
    public static final ResourceLocation FIGHT_ASKED_NIGHTS = TOPICS.FIGHT_ASKED_NIGHTS;
    public static final ResourceLocation FIGHT_WANTED_BRAWL = TOPICS.FIGHT_WANTED_BRAWL;
    public static final ResourceLocation LONG_PATH = TOPICS.LONG_PATH;
    public static final ResourceLocation LONG_RUN = TOPICS.LONG_RUN;
    public static final ResourceLocation MINE_ABANDONED = TOPICS.MINE_ABANDONED;
    public static final ResourceLocation MINE_MINECART = TOPICS.MINE_MINECART;
    public static final ResourceLocation MINE_SPIDER = TOPICS.MINE_SPIDER;
    public static final ResourceLocation MINE_RAILS = TOPICS.MINE_RAILS;
    public static final ResourceLocation MINE_SPAWNER_SPIDER = TOPICS.MINE_SPAWNER_SPIDER;
    public static final ResourceLocation MINE_DUNGEON = TOPICS.MINE_DUNGEON;
    public static final ResourceLocation MINE_SPAWNER = TOPICS.MINE_SPAWNER;
    public static final ResourceLocation MINE_SPAWNER_BROKE = TOPICS.MINE_SPAWNER_BROKE;
    public static final ResourceLocation MINE_TORCH = TOPICS.MINE_TORCH;
    public static final ResourceLocation MINE_STRONG = TOPICS.MINE_STRONG;
    public static final ResourceLocation MINE_LIBRARY = TOPICS.MINE_LIBRARY;
    public static final ResourceLocation MINE_FRAME_BOX = TOPICS.MINE_FRAME_BOX;
    public static final ResourceLocation MINE_SILVERFISH = TOPICS.MINE_SILVERFISH;
    public static final ResourceLocation MINE_PORTAL_EDGE = TOPICS.MINE_PORTAL_EDGE;
    public static final ResourceLocation MINE_CITY = TOPICS.MINE_CITY;
    public static final ResourceLocation MINE_SCREAMER = TOPICS.MINE_SCREAMER;
    public static final ResourceLocation MINE_WARDEN = TOPICS.MINE_WARDEN;
    public static final ResourceLocation MINE_HALL = TOPICS.MINE_HALL;
    public static final ResourceLocation MINE_TRIAL = TOPICS.MINE_TRIAL;
    public static final ResourceLocation MINE_BREEZE = TOPICS.MINE_BREEZE;
    public static final ResourceLocation MINE_STORAGE = TOPICS.MINE_STORAGE;
    public static final ResourceLocation MINE_RUINED_PORTAL = TOPICS.MINE_RUINED_PORTAL;
    public static final ResourceLocation MINE_PORTAL_HELL = TOPICS.MINE_PORTAL_HELL;
    public static final ResourceLocation MINE_DARKNESS = TOPICS.MINE_DARKNESS;
    public static final ResourceLocation MINE_GEODE = TOPICS.MINE_GEODE;
    public static final ResourceLocation MINE_GEODE_PLAYS = TOPICS.MINE_GEODE_PLAYS;
    public static final ResourceLocation MINE_BONES = TOPICS.MINE_BONES;
    public static final ResourceLocation MINE_CANYON = TOPICS.MINE_CANYON;
    public static final ResourceLocation MINE_CANYON_LAVA = TOPICS.MINE_CANYON_LAVA;
    public static final ResourceLocation MINE_HUGE = TOPICS.MINE_HUGE;
    public static final ResourceLocation MINE_SLIME = TOPICS.MINE_SLIME;
    public static final ResourceLocation MINE_RETURN = TOPICS.MINE_RETURN;
    public static final ResourceLocation MINE_DRAGON = TOPICS.MINE_DRAGON;
    public static final ResourceLocation BURNS = TOPICS.BURNS;
    public static final ResourceLocation HURT_CACTUS = TOPICS.HURT_CACTUS;
    public static final ResourceLocation HURT_MAGMA = TOPICS.HURT_MAGMA;
    public static final ResourceLocation HURT_FALL = TOPICS.HURT_FALL;
    public static final ResourceLocation HURT_DROWN = TOPICS.HURT_DROWN;
    public static final ResourceLocation HURT_FREEZE = TOPICS.HURT_FREEZE;
    public static final ResourceLocation HURT_BERRY_BUSH = TOPICS.HURT_BERRY_BUSH;
    public static final ResourceLocation HURT_SUFFOCATE = TOPICS.HURT_SUFFOCATE;
    public static final ResourceLocation HURT_STARVE = TOPICS.HURT_STARVE;
    /** Реплики на разные виды урона: говорит Боря, когда урон действительно прошёл (#72). */
    public static final Set<ResourceLocation> HURT = TOPICS.HURT;
    public static final ResourceLocation MINE_LEARNED = TOPICS.MINE_LEARNED;
    public static final ResourceLocation MINE_FIRST_COAL = TOPICS.MINE_FIRST_COAL;
    public static final ResourceLocation MINE_FIRST_IRON = TOPICS.MINE_FIRST_IRON;
    public static final ResourceLocation MINE_FIRST_LAPIS = TOPICS.MINE_FIRST_LAPIS;
    public static final ResourceLocation MINE_FIRST_GOLD = TOPICS.MINE_FIRST_GOLD;
    public static final ResourceLocation MINE_FIRST_RED = TOPICS.MINE_FIRST_RED;
    public static final ResourceLocation MINE_FIRST_DIAMOND = TOPICS.MINE_FIRST_DIAMOND;
    public static final ResourceLocation MINE_FIRST_EMERALD = TOPICS.MINE_FIRST_EMERALD;
    public static final ResourceLocation MINE_FROM_GAVE_ORE = TOPICS.MINE_FROM_GAVE_ORE;
    public static final ResourceLocation SELF_IN_MINE_GO = TOPICS.SELF_IN_MINE_GO;
    public static final ResourceLocation SELF_IN_MINE_AFTER_RAIN = TOPICS.SELF_IN_MINE_AFTER_RAIN;
    public static final ResourceLocation SELF_IN_MINE_YOU_ARRIVED_HE = TOPICS.SELF_IN_MINE_YOU_ARRIVED_HE;
    public static final ResourceLocation SELF_IN_MINE_I_WITH_BY_YOU = TOPICS.SELF_IN_MINE_I_WITH_BY_YOU;
    public static final ResourceLocation MINE_PICKAXE_CRACKLE = TOPICS.MINE_PICKAXE_CRACKLE;
    public static final ResourceLocation MINE_PICKAXE_OWNER_ALL = TOPICS.MINE_PICKAXE_OWNER_ALL;
    public static final ResourceLocation MINE_GIVE_PICKAXE = TOPICS.MINE_GIVE_PICKAXE;
    public static final ResourceLocation MINE_PICKAXE_ALL = TOPICS.MINE_PICKAXE_ALL;
    public static final ResourceLocation MINE_NOT_TAKE2 = TOPICS.MINE_NOT_TAKE2;
    public static final ResourceLocation MINE_LAVA_BEHIND = TOPICS.MINE_LAVA_BEHIND;
    public static final ResourceLocation MINE_LAVA_BY = TOPICS.MINE_LAVA_BY;
    public static final ResourceLocation MINE_TIRED = TOPICS.MINE_TIRED;
    public static final ResourceLocation MINE_WITHOUT_STRENGTH = TOPICS.MINE_WITHOUT_STRENGTH;
    public static final ResourceLocation DREAM_NO_SECOND = TOPICS.DREAM_NO_SECOND;
    public static final ResourceLocation DREAM_YOU_SET_DOWN = TOPICS.DREAM_YOU_SET_DOWN;
    public static final ResourceLocation DREAM_ONE_FAR = TOPICS.DREAM_ONE_FAR;
    public static final ResourceLocation DREAM_YOU_NOT_FAR = TOPICS.DREAM_YOU_NOT_FAR;
    public static final ResourceLocation DREAM_YOU_THERE = TOPICS.DREAM_YOU_THERE;
    public static final Set<ResourceLocation> MINE_PLACE = TOPICS.MINE_PLACE;
    public static final Set<ResourceLocation> MINE = TOPICS.MINE;
    public static final ResourceLocation FIGHT_GIVE = TOPICS.FIGHT_GIVE;
    public static final ResourceLocation FIGHT_FIST = TOPICS.FIGHT_FIST;
    public static final ResourceLocation FIGHT_BROKE = TOPICS.FIGHT_BROKE;
    public static final ResourceLocation FIGHT_ARROW_NO = TOPICS.FIGHT_ARROW_NO;
    public static final ResourceLocation FIGHT_PAST = TOPICS.FIGHT_PAST;
    public static final ResourceLocation FIGHT_IN_SHIELD = TOPICS.FIGHT_IN_SHIELD;
    public static final ResourceLocation FIGHT_CREEPER_BOUNCE = TOPICS.FIGHT_CREEPER_BOUNCE;
    public static final ResourceLocation FIGHT_CREEPER_WHOLE = TOPICS.FIGHT_CREEPER_WHOLE;
    public static final ResourceLocation FIGHT_CREEPER_GRAZES = TOPICS.FIGHT_CREEPER_GRAZES;
    public static final ResourceLocation FIGHT_CREEPER_SHIELD = TOPICS.FIGHT_CREEPER_SHIELD;
    public static final ResourceLocation FIGHT_THROW2 = TOPICS.FIGHT_THROW2;
    public static final ResourceLocation FIGHT_WITH_BY_YOU_AGAIN = TOPICS.FIGHT_WITH_BY_YOU_AGAIN;
    public static final ResourceLocation FIGHT_FAR_SELF = TOPICS.FIGHT_FAR_SELF;
    public static final ResourceLocation FIGHT_FROM_BURROW_HOME = TOPICS.FIGHT_FROM_BURROW_HOME;
    public static final ResourceLocation FIGHT_I_THERE = TOPICS.FIGHT_I_THERE;
    public static final ResourceLocation FIGHT_HE_THERE = TOPICS.FIGHT_HE_THERE;
    public static final ResourceLocation FIGHT_NOT_LEAVE = TOPICS.FIGHT_NOT_LEAVE;
    public static final ResourceLocation FIGHT_CLIMBED_OUT = TOPICS.FIGHT_CLIMBED_OUT;
    public static final ResourceLocation FIGHT_BOX = TOPICS.FIGHT_BOX;
    public static final ResourceLocation FIGHT_OTHER = TOPICS.FIGHT_OTHER;
    public static final Set<ResourceLocation> FIGHT = TOPICS.FIGHT;
    public static final ResourceLocation FLOWERS_VARIOUS = TOPICS.FLOWERS_VARIOUS;
    public static final Set<ResourceLocation> FLOWERS = TOPICS.FLOWERS;
    public static final ResourceLocation FOOD_ASKED = TOPICS.FOOD_ASKED;
    public static final ResourceLocation FOOD_REMINDED = TOPICS.FOOD_REMINDED;
    public static final ResourceLocation FOOD_THANKS = TOPICS.FOOD_THANKS;
    public static final ResourceLocation FOOD_NOT_FOOD = TOPICS.FOOD_NOT_FOOD;
    public static final ResourceLocation FOOD_WELL_THEN_ALRIGHT = TOPICS.FOOD_WELL_THEN_ALRIGHT;
    public static final ResourceLocation FOOD_DESCENTS = TOPICS.FOOD_DESCENTS;
    public static final ResourceLocation FOOD_ATE = TOPICS.FOOD_ATE;
    public static final ResourceLocation FOOD_MY = TOPICS.FOOD_MY;
    public static final ResourceLocation FOOD_MY_THANKS = TOPICS.FOOD_MY_THANKS;
    public static final ResourceLocation FOOD_MY_NO = TOPICS.FOOD_MY_NO;
    public static final ResourceLocation MINES_ANGRY = TOPICS.MINES_ANGRY;
    public static final ResourceLocation MINES_FIREWOOD_ANGRY = TOPICS.MINES_FIREWOOD_ANGRY;
    public static final ResourceLocation FOOD_GIVES_OWN = TOPICS.FOOD_GIVES_OWN;
    public static final ResourceLocation FOOD_HUNT = TOPICS.FOOD_HUNT;
    public static final ResourceLocation FOOD_MINES = TOPICS.FOOD_MINES;
    public static final ResourceLocation FOOD_RAW = TOPICS.FOOD_RAW;
    public static final ResourceLocation FOOD_LAZY = TOPICS.FOOD_LAZY;
    public static final ResourceLocation FOOD_HUNT_NOT_LEFT_PLACE = TOPICS.FOOD_HUNT_NOT_LEFT_PLACE;
    public static final ResourceLocation FOOD_BEAST_IN_WATER = TOPICS.FOOD_BEAST_IN_WATER;
    public static final ResourceLocation FOOD_MEAT_IN_WATER = TOPICS.FOOD_MEAT_IN_WATER;
    public static final ResourceLocation FOOD_NOT_TOOK_OUT_COW = TOPICS.FOOD_NOT_TOOK_OUT_COW;
    public static final ResourceLocation FOOD_NOT_TOOK_OUT_PIG = TOPICS.FOOD_NOT_TOOK_OUT_PIG;
    public static final ResourceLocation FOOD_NOT_TOOK_OUT_SHEEP = TOPICS.FOOD_NOT_TOOK_OUT_SHEEP;
    public static final ResourceLocation FOOD_NOT_TOOK_OUT_CHICKEN = TOPICS.FOOD_NOT_TOOK_OUT_CHICKEN;
    public static final ResourceLocation FOOD_NOTICED = TOPICS.FOOD_NOTICED;
    public static final ResourceLocation FOOD_GO_AROUND = TOPICS.FOOD_GO_AROUND;
    public static final ResourceLocation FOOD_HOME = TOPICS.FOOD_HOME;
    public static final ResourceLocation FOOD_ARRIVED_HE = TOPICS.FOOD_ARRIVED_HE;
    public static final ResourceLocation FOOD_BY_RUN = TOPICS.FOOD_BY_RUN;
    public static final ResourceLocation FOUND_GO = TOPICS.FOUND_GO;
    public static final ResourceLocation FOUND_RAIN = TOPICS.FOUND_RAIN;
    public static final ResourceLocation FOUND_TIRED = TOPICS.FOUND_TIRED;
    public static final ResourceLocation FOUND_UNDER_GROUND = TOPICS.FOUND_UNDER_GROUND;
    public static final ResourceLocation FOUND_HOLD = TOPICS.FOUND_HOLD;
    public static final ResourceLocation FOUND_NOTHING = TOPICS.FOUND_NOTHING;
    public static final ResourceLocation FOUND_ATE = TOPICS.FOUND_ATE;
    public static final ResourceLocation FOUND_FOUND_YOU_DAT = TOPICS.FOUND_FOUND_YOU_DAT;
    public static final ResourceLocation FOUND_FULL = TOPICS.FOUND_FULL;
    public static final ResourceLocation FOUND_ANGRY_HIT = TOPICS.FOUND_ANGRY_HIT;
    public static final ResourceLocation FOUND_ANGRY_WALL = TOPICS.FOUND_ANGRY_WALL;
    public static final ResourceLocation FOUND_ANGRY_MINES = TOPICS.FOUND_ANGRY_MINES;
    public static final ResourceLocation FOUND_ANGRY_WATER = TOPICS.FOUND_ANGRY_WATER;
    public static final ResourceLocation FOUND_BEHIND_ME_HOLD = TOPICS.FOUND_BEHIND_ME_HOLD;
    public static final ResourceLocation FOUND_BEHIND_ME_EMPTY = TOPICS.FOUND_BEHIND_ME_EMPTY;
    public static final ResourceLocation FOOD_GRUMBLE = TOPICS.FOOD_GRUMBLE;
    public static final ResourceLocation FOOD_YOU_FOOD = TOPICS.FOOD_YOU_FOOD;
    public static final ResourceLocation FOOD_WAIT = TOPICS.FOOD_WAIT;
    public static final ResourceLocation FOOD_VILLAGER = TOPICS.FOOD_VILLAGER;
    public static final ResourceLocation FOOD_GOLD = TOPICS.FOOD_GOLD;
    public static final ResourceLocation FOOD_GOLD_ATE = TOPICS.FOOD_GOLD_ATE;
    public static final ResourceLocation FOOD_WITHOUT_REQUEST_WORD = TOPICS.FOOD_WITHOUT_REQUEST_WORD;
    public static final ResourceLocation FOOD_WITHOUT_REQUEST_WORD_MANY = TOPICS.FOOD_WITHOUT_REQUEST_WORD_MANY;
    public static final ResourceLocation FOOD_GOLD_IN_PLACE = TOPICS.FOOD_GOLD_IN_PLACE;
    public static final Set<ResourceLocation> FOUND = TOPICS.FOUND;
    public static final Set<ResourceLocation> FOOD = TOPICS.FOOD;
    private static final double NEARBY = 16.0;
    private static final LineCatalog<ResourceLocation> CATALOG = new LineCatalog<>(McFriend::id, ResourceLocation::getPath, ResourceLocation::getNamespace);

    LineWorld() {
    }

    public static ResourceLocation gift2(String genus, String place3) {
        return McFriend.id("gift_" + genus + "_" + place3);
    }

    public static ResourceLocation flower(String name) {
        return McFriend.id("flower_" + name);
    }

    public static boolean rain(ResourceLocation kind) {
        return TOPICS.rain(kind);
    }

    public static boolean thunder(ResourceLocation kind) {
        return TOPICS.thunder(kind);
    }

    public static boolean water(ResourceLocation kind) {
        return TOPICS.water(kind);
    }

    private static boolean youNearby(Entity who2) {
        return who2.level().getNearestPlayer(who2.getX(), who2.getY(), who2.getZ(), 16.0, you -> !you.isSpectator() && you.isAlive()) != null;
    }

    public static void load() {
        CATALOG.load(BuiltInRegistries.ENTITY_TYPE.keySet(), FLOWERS, FOOD, GIFT);
    }

    public static boolean know(Entity who2) {
        return know(name(who2));
    }

    public static boolean know(ResourceLocation kind) {
        return !CATALOG.lines.getOrDefault(kind, List.of()).isEmpty();
    }

    public static boolean withMark(ResourceLocation kind, Set<String> mark2) {
        return CATALOG.withMark(kind, mark2);
    }

    public static boolean withMark2(ResourceLocation kind, String mark) {
        return CATALOG.withMark2(kind, mark);
    }

    public static Lines.Phrase aboutIt(Entity who2, Met MET, RandomSource lot) {
        return aboutIt(name(who2), who2, MET, lot);
    }

    public static Lines.Phrase aboutIt(ResourceLocation kind, Entity who2, Met MET, RandomSource lot) {
        return aboutIt(kind, who2, MET, lot, Set.of());
    }

    public static Lines.Phrase aboutIt(ResourceLocation kind, Entity who2, Met MET, RandomSource lot, Set<String> exists) {
        return aboutIt(kind, who2, MET, lot, exists, Set.of());
    }

    public static Lines.Phrase aboutIt(ResourceLocation kind, Entity who2, Met MET, RandomSource lot, Set<String> exists, Set<String> need) {
        return CATALOG.about(kind, who2, MET, TRADER, DIALOGUE, lot::nextInt, exists, need);
    }

    public static List<Lines.Phrase> all(ResourceLocation kind) {
        return CATALOG.all(kind);
    }

    public static Set<String> text(ResourceLocation kind, String condition) {
        return Dialogue.text(CATALOG.lines.getOrDefault(kind, List.of()), condition);
    }

    private static final Dialogue<Entity> DIALOGUE = new Dialogue<Entity>() {
        boolean addressPlayer(Entity who2) {
            return youNearby(who2) && (!(who2 instanceof BoryaEntity) || !((BoryaEntity)who2).youDatNotSaw(null));
        }
        boolean another(Entity who2) { return existsSuchSame(who2); }
        boolean sheep(Entity who2, boolean sheared) {
            return who2 instanceof Sheep && ((Sheep)who2).isSheared() == sheared;
        }
        boolean tame(Entity who2) { return manual(who2); }
        boolean sitting(Entity who2) { return sid(who2); }
        boolean traderNearby(Entity who2) { return withTrader(who2); }
        boolean flying(Entity who2) { return flies(who2); }
        boolean hanging(Entity who2) { return who2 instanceof Bat && ((Bat)who2).isResting(); }
        boolean snow(Entity who2) { return inSnow(who2); }
        boolean highSun(Entity who2) { return sunHeight(who2); }
        boolean fullMoon(Entity who2) { return who2.level().getMoonPhase() == 0; }
    };

    public static boolean manual(Entity who2) {
        return who2 instanceof TamableAnimal beast ? beast.isTame() : who2 instanceof AbstractHorse horse && horse.isTamed();
    }

    private static boolean sid(Entity who2) {
        return who2 instanceof TamableAnimal beast && beast.isInSittingPose();
    }

    public static boolean afraid(Entity who2) {
        return CATALOG.feared.contains(name(who2));
    }

    public static boolean afraid(ResourceLocation kind) {
        return CATALOG.feared.contains(kind);
    }

    public static boolean fromAfar(Entity who2) {
        return CATALOG.distances.containsKey(name(who2));
    }

    public static double fromAfarFar(Entity who2) {
        return CATALOG.distances.getOrDefault(name(who2), 0.0);
    }

    private static boolean flies(Entity who2) {
        return who2 instanceof Bat mouse && !mouse.isResting();
    }

    private static boolean withTrader(Entity who2) {
        return !who2.level().getEntitiesOfClass(WanderingTrader.class, who2.getBoundingBox().inflate(16.0), Entity::isAlive).isEmpty();
    }

    public static int priority(Entity who2) {
        return CATALOG.priorities.getOrDefault(name(who2), 1);
    }

    public static int gaze(ResourceLocation kind) {
        return CATALOG.gaze(kind);
    }

    private static boolean inSnow(Entity who2) {
        BlockPos where = who2.blockPosition();
        return ((Biome)who2.level().getBiome(where).value()).coldEnoughToSnow(where);
    }

    private static boolean sunHeight(Entity who2) {
        return Math.cos(who2.level().getSunAngle(1.0F)) >= HEIGHT;
    }

    private static boolean existsSuchSame(Entity who2) {
        EntityType<?> kind = who2.getType();
        return !who2.level().getEntities(who2, who2.getBoundingBox().inflate(16.0), nearby -> nearby.getType() == kind && nearby.isAlive()).isEmpty();
    }

    public static ResourceLocation name(Entity who2) {
        ResourceLocation kind = BuiltInRegistries.ENTITY_TYPE.getKey(who2.getType());
        return CATALOG.groups.getOrDefault(kind, kind);
    }

    public static String called(ResourceLocation kind) {
        return CATALOG.labels.getOrDefault(kind, kind.getPath());
    }

    public static Map<ResourceLocation, String> beast() {
        return Collections.unmodifiableMap(CATALOG.labels);
    }

    public static boolean notBeast(ResourceLocation kind) {
        return CATALOG.topics.contains(kind) || GIFT.contains(kind);
    }

    public static int howMany(ResourceLocation kind) {
        return CATALOG.lines.getOrDefault(kind, List.of()).size();
    }

    public static EntityType<?> kind(ResourceLocation name) {
        return (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getOptional(name).orElse(null);
    }

}
