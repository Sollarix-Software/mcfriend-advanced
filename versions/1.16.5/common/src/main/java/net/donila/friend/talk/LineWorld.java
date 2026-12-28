package net.donila.friend.talk;
import net.donila.friend.shim.ServerValues;

import net.donila.friend.talk.Lines.Phrase;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Met;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.HorseBaseEntity;
import net.minecraft.entity.passive.BatEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import java.util.Random;
import net.minecraft.world.biome.Biome;

public abstract class LineWorld extends LineGrammar {
    private static final LineTopics<Identifier> TOPICS = new LineTopics<>(McFriend::id, false);

    private static final Identifier TRADER = new Identifier((String)"wandering_trader");
    public static final Identifier SUN = TOPICS.SUN;
    public static final Identifier MOON = TOPICS.MOON;
    public static final Identifier THOUGHT = TOPICS.THOUGHT;
    public static final Identifier CARRY_PICKUP = TOPICS.CARRY_PICKUP;
    public static final Identifier CARRY_SAFE = TOPICS.CARRY_SAFE;
    public static final Identifier MUSIC = TOPICS.MUSIC;
    public static final Identifier MUSIC_CREEPY = TOPICS.MUSIC_CREEPY;
    public static final Identifier MUSIC_SPECIAL = TOPICS.MUSIC_SPECIAL;
    public static final Identifier POTION_HEAL = TOPICS.POTION_HEAL;
    public static final Identifier POTION_HARM = TOPICS.POTION_HARM;
    public static final Identifier POTION_POISON = TOPICS.POTION_POISON;
    public static final Identifier POTION_SLOW = TOPICS.POTION_SLOW;
    public static final Identifier POTION_INVISIBILITY = TOPICS.POTION_INVISIBILITY;
    public static final Identifier POTION_GOOD = TOPICS.POTION_GOOD;
    public static final Identifier STARE_YES = TOPICS.STARE_YES;
    public static final Identifier STARE_NO = TOPICS.STARE_NO;
    public static final Identifier STARED = TOPICS.STARED;
    public static final Identifier FISH_IN_DOES = TOPICS.FISH_IN_DOES;
    public static final Identifier BLAST = TOPICS.BLAST;
    public static final Identifier LIGHTNING = TOPICS.LIGHTNING;
    public static final Identifier HID2 = TOPICS.HID2;
    public static final Identifier BED = TOPICS.BED;
    public static final Identifier FUSE = TOPICS.FUSE;
    public static final Identifier AFTER_FUSE = TOPICS.AFTER_FUSE;
    public static final Identifier BEFORE_WATER = TOPICS.BEFORE_WATER;
    public static final Identifier SPLASH_IN = TOPICS.SPLASH_IN;
    public static final Identifier CLIMBED_OUT = TOPICS.CLIMBED_OUT;
    public static final Identifier HOME_BEGAN = TOPICS.HOME_BEGAN;
    public static final Identifier HOME_GO = TOPICS.HOME_GO;
    public static final Identifier HOME_ANGRY = TOPICS.HOME_ANGRY;
    public static final Identifier HOME_WITHOUT_STRENGTH = TOPICS.HOME_WITHOUT_STRENGTH;
    public static final Identifier FIRST_PHRASE = TOPICS.FIRST_PHRASE;
    public static final Identifier HOME_ALMOST = TOPICS.HOME_ALMOST;
    public static final Identifier HOME_BECAME = TOPICS.HOME_BECAME;
    public static final Identifier RAIN_BEGAN = TOPICS.RAIN_BEGAN;
    public static final Identifier RAIN_RUN = TOPICS.RAIN_RUN;
    public static final Identifier RAIN_SHELTERED = TOPICS.RAIN_SHELTERED;
    public static final Identifier RAIN_HOME = TOPICS.RAIN_HOME;
    public static final Identifier RAIN_NOWHERE = TOPICS.RAIN_NOWHERE;
    public static final Identifier RAIN_WAIT = TOPICS.RAIN_WAIT;
    public static final Identifier RAIN_ENDED = TOPICS.RAIN_ENDED;
    public static final Identifier SNOW = TOPICS.SNOW;
    public static final Identifier CALM_NIGHTS = TOPICS.CALM_NIGHTS;
    public static final Identifier VILLAGER_IN_BED = TOPICS.VILLAGER_IN_BED;
    public static final Identifier VILLAGER_IN_FOREIGN = TOPICS.VILLAGER_IN_FOREIGN;
    public static final Identifier GETTING_UP_BEHIND_BY_YOU = TOPICS.GETTING_UP_BEHIND_BY_YOU;
    public static final Identifier TIRED2 = TOPICS.TIRED2;
    public static final Identifier WAIT_NIGHTS = TOPICS.WAIT_NIGHTS;
    public static final Identifier WITHOUT_STRENGTH = TOPICS.WITHOUT_STRENGTH;
    public static final Identifier NOT_I_WILL_GO = TOPICS.NOT_I_WILL_GO;
    public static final Identifier WAKE_UP = TOPICS.WAKE_UP;
    public static final Identifier WOKE_HIM = TOPICS.WOKE_HIM;
    public static final Identifier SLEEP_DAY = TOPICS.SLEEP_DAY;
    public static final Identifier NO_BED = TOPICS.NO_BED;
    public static final Identifier NO_HOME = TOPICS.NO_HOME;
    public static final Identifier SLEEP_UNDER_RAIN = TOPICS.SLEEP_UNDER_RAIN;
    public static final Identifier HIT_DREAM = TOPICS.HIT_DREAM;
    public static final Identifier IN_WATER_WITHOUT_STRENGTH = TOPICS.IN_WATER_WITHOUT_STRENGTH;
    public static final Identifier BED_BROKE = TOPICS.BED_BROKE;
    public static final Identifier WET = TOPICS.WET;
    public static final Identifier WET_WITHOUT_STRENGTH = TOPICS.WET_WITHOUT_STRENGTH;
    public static final Identifier BED_OCCUPIED = TOPICS.BED_OCCUPIED;
    public static final Identifier YIELDS = TOPICS.YIELDS;
    public static final Identifier GO_BEHIND_BY_YOU = TOPICS.GO_BEHIND_BY_YOU;
    public static final Identifier BEHIND_ME_GRIP = TOPICS.BEHIND_ME_GRIP;
    public static final Identifier GAVE_CHANGE_DUE = TOPICS.GAVE_CHANGE_DUE;
    public static final Identifier ANGRY = TOPICS.ANGRY;
    public static final Identifier MINE_NOT_USEFUL = TOPICS.MINE_NOT_USEFUL;
    public static final Identifier MINE_HOME = TOPICS.MINE_HOME;
    public static final Identifier MINE_LEFT_PLACE = TOPICS.MINE_LEFT_PLACE;
    public static final Identifier NOT_CAUGHT_UP = TOPICS.NOT_CAUGHT_UP;
    public static final Identifier LAGGED = TOPICS.LAGGED;
    public static final Identifier NEW_BED = TOPICS.NEW_BED;
    public static final Identifier BED_SHIFT_N_IN_PATH = TOPICS.BED_SHIFT_N_IN_PATH;
    public static final Identifier BED_ALREADY_NOT_MY = TOPICS.BED_ALREADY_NOT_MY;
    public static final Identifier BED_NOT_PASSED = TOPICS.BED_NOT_PASSED;
    public static final Identifier GO_SLEEP = TOPICS.GO_SLEEP;
    public static final Identifier MORNING = TOPICS.MORNING;
    public static final Identifier NOT_SLEPT_WELL = TOPICS.NOT_SLEPT_WELL;
    public static final Identifier ABOUT_WET_IN_SLEEP = TOPICS.ABOUT_WET_IN_SLEEP;
    public static final Identifier DOUBLE = TOPICS.DOUBLE;
    public static final Identifier CARRY_BED = TOPICS.CARRY_BED;
    public static final Identifier CARRY_A_YOU_CALLED = TOPICS.CARRY_A_YOU_CALLED;
    public static final Identifier FIREWOOD_GO = TOPICS.FIREWOOD_GO;
    public static final Identifier FIREWOOD_NO_AXE = TOPICS.FIREWOOD_NO_AXE;
    public static final Identifier FIREWOOD_TAKE_AXE = TOPICS.FIREWOOD_TAKE_AXE;
    public static final Identifier FIREWOOD_THANKS_A_AXE = TOPICS.FIREWOOD_THANKS_A_AXE;
    public static final Identifier FIREWOOD_HAND = TOPICS.FIREWOOD_HAND;
    public static final Identifier FIREWOOD_OTHER_SPECIES = TOPICS.FIREWOOD_OTHER_SPECIES;
    public static final Identifier FIREWOOD_MAY_YOUR = TOPICS.FIREWOOD_MAY_YOUR;
    public static final Identifier FIREWOOD_MAY = TOPICS.FIREWOOD_MAY;
    public static final Identifier FIREWOOD_CANNOT = TOPICS.FIREWOOD_CANNOT;
    public static final Identifier FIREWOOD_HOLD = TOPICS.FIREWOOD_HOLD;
    public static final Identifier FIREWOOD_APPLE = TOPICS.FIREWOOD_APPLE;
    public static final Identifier FIREWOOD_IN_CHEST = TOPICS.FIREWOOD_IN_CHEST;
    public static final Identifier FIREWOOD_FROM_CHEST = TOPICS.FIREWOOD_FROM_CHEST;
    public static final Identifier FIREWOOD_AT_MET = TOPICS.FIREWOOD_AT_MET;
    public static final Identifier FIREWOOD_SEARCH_FAR = TOPICS.FIREWOOD_SEARCH_FAR;
    public static final Identifier FIREWOOD_NOT_FOUND = TOPICS.FIREWOOD_NOT_FOUND;
    public static final Identifier FIREWOOD_AXE_BROKE = TOPICS.FIREWOOD_AXE_BROKE;
    public static final Identifier FIREWOOD_WITHOUT_STRENGTH = TOPICS.FIREWOOD_WITHOUT_STRENGTH;
    public static final Identifier FIREWOOD_TIRED = TOPICS.FIREWOOD_TIRED;
    public static final Identifier FIREWOOD_SLEPT_WELL = TOPICS.FIREWOOD_SLEPT_WELL;
    public static final Identifier FIREWOOD_RAIN = TOPICS.FIREWOOD_RAIN;
    public static final Identifier FIREWOOD_RAIN_I_WILL_GO = TOPICS.FIREWOOD_RAIN_I_WILL_GO;
    public static final Identifier FIREWOOD_HID = TOPICS.FIREWOOD_HID;
    public static final Identifier FIREWOOD_SHELTERED_HOLD = TOPICS.FIREWOOD_SHELTERED_HOLD;
    public static final Identifier FIREWOOD_RAIN_HOLD = TOPICS.FIREWOOD_RAIN_HOLD;
    public static final Identifier FIREWOOD_NIGHTS = TOPICS.FIREWOOD_NIGHTS;
    public static final Identifier FIREWOOD_HELP = TOPICS.FIREWOOD_HELP;
    public static final Identifier FIREWOOD_TAKE_NEARBY = TOPICS.FIREWOOD_TAKE_NEARBY;
    public static final Identifier FIREWOOD_HELP_HOLD = TOPICS.FIREWOOD_HELP_HOLD;
    public static final Identifier FIREWOOD_ANGRY = TOPICS.FIREWOOD_ANGRY;
    public static final Identifier FIREWOOD_NOT_LIFTS = TOPICS.FIREWOOD_NOT_LIFTS;
    public static final Identifier FIREWOOD_ALREADY = TOPICS.FIREWOOD_ALREADY;
    public static final Identifier FIREWOOD_ALREADY_HELP = TOPICS.FIREWOOD_ALREADY_HELP;
    public static final Identifier FIREWOOD_GIVING_AGAIN = TOPICS.FIREWOOD_GIVING_AGAIN;
    public static final Identifier FIREWOOD_THROW_FROM_BELOW = TOPICS.FIREWOOD_THROW_FROM_BELOW;
    public static final Identifier FIREWOOD_THROW_FROM_HERE = TOPICS.FIREWOOD_THROW_FROM_HERE;
    public static final Identifier FIREWOOD_DESCENT = TOPICS.FIREWOOD_DESCENT;
    public static final Identifier FIREWOOD_PLACE_EXISTS = TOPICS.FIREWOOD_PLACE_EXISTS;
    public static final Identifier FIREWOOD_STILL_A_IN_CHEST = TOPICS.FIREWOOD_STILL_A_IN_CHEST;
    public static final Identifier FIREWOOD_MORE_NO = TOPICS.FIREWOOD_MORE_NO;
    public static final Identifier FIREWOOD_NOT_CAN = TOPICS.FIREWOOD_NOT_CAN;
    public static final Identifier FIREWOOD_WAIT_A_BIT = TOPICS.FIREWOOD_WAIT_A_BIT;
    public static final Identifier FIREWOOD_TREE_NO = TOPICS.FIREWOOD_TREE_NO;
    public static final Identifier FIREWOOD_FAR = TOPICS.FIREWOOD_FAR;
    public static final Identifier FIREWOOD_YOU_BY_RUN = TOPICS.FIREWOOD_YOU_BY_RUN;
    public static final Identifier FIREWOOD_YOU_LEAVE = TOPICS.FIREWOOD_YOU_LEAVE;
    public static final Identifier FIREWOOD_YOU_TOOK_AWAY = TOPICS.FIREWOOD_YOU_TOOK_AWAY;
    public static final Identifier WALLED_WHY = TOPICS.WALLED_WHY;
    public static final Identifier WALLED_BREAKS = TOPICS.WALLED_BREAKS;
    public static final Identifier WALLED_ANGRY = TOPICS.WALLED_ANGRY;
    public static final Identifier WALLED_FIREWOOD_ANGRY = TOPICS.WALLED_FIREWOOD_ANGRY;
    public static final Identifier WALLED_SHELTERED = TOPICS.WALLED_SHELTERED;
    public static final Identifier WALLED_WARNED = TOPICS.WALLED_WARNED;
    public static final Identifier WALLED_LEAVE = TOPICS.WALLED_LEAVE;
    public static final Identifier WATER_PUSHED = TOPICS.WATER_PUSHED;
    public static final Identifier WATER_ANGRY = TOPICS.WATER_ANGRY;
    public static final Identifier WATER_FIREWOOD_ANGRY = TOPICS.WATER_FIREWOOD_ANGRY;
    public static final Identifier VALUABLE = TOPICS.VALUABLE;
    public static final Identifier FIREWOOD_NOT_WILL_MANAGE = TOPICS.FIREWOOD_NOT_WILL_MANAGE;
    public static final Identifier FIREWOOD_WILL_CHOP = TOPICS.FIREWOOD_WILL_CHOP;
    public static final Identifier FIREWOOD_GRIP = TOPICS.FIREWOOD_GRIP;
    public static final Set<Identifier> FIREWOOD = TOPICS.FIREWOOD;
    public static final Identifier TIRED_BEHIND_BY_YOU = TOPICS.TIRED_BEHIND_BY_YOU;
    public static final Identifier FALLS = TOPICS.FALLS;
    public static final Identifier STORM_DAY = TOPICS.STORM_DAY;
    public static final Identifier FIGHT_NOTICED = TOPICS.FIGHT_NOTICED;
    public static final Identifier FIGHT_TOWARD_YOU_DAT = TOPICS.FIGHT_TOWARD_YOU_DAT;
    public static final Identifier FIGHT_BEHIND_BACK_N = TOPICS.FIGHT_BEHIND_BACK_N;
    public static final Identifier FIGHT_HOME = TOPICS.FIGHT_HOME;
    public static final Identifier FIGHT_ESCAPED = TOPICS.FIGHT_ESCAPED;
    public static final Identifier TNT_PLACED = TOPICS.TNT_PLACED;
    public static final Identifier FIGHT_BEHIND_US = TOPICS.FIGHT_BEHIND_US;
    public static final Identifier FIGHT_HOLD = TOPICS.FIGHT_HOLD;
    public static final Identifier FIGHT_WOUNDED = TOPICS.FIGHT_WOUNDED;
    public static final Identifier FIGHT_ON_PREP_PILLAR = TOPICS.FIGHT_ON_PREP_PILLAR;
    public static final Identifier FIGHT_IN_HOME = TOPICS.FIGHT_IN_HOME;
    public static final Identifier FIGHT_BURROW = TOPICS.FIGHT_BURROW;
    public static final Identifier FIGHT_CREEPER = TOPICS.FIGHT_CREEPER;
    public static final Identifier FIGHT_NOT_LIE_DOWN = TOPICS.FIGHT_NOT_LIE_DOWN;
    public static final Identifier FIGHT_DANGEROUS = TOPICS.FIGHT_DANGEROUS;
    public static final Identifier FIGHT_CONDUCT = TOPICS.FIGHT_CONDUCT;
    public static final Identifier FIGHT_NOT_CONDUCT = TOPICS.FIGHT_NOT_CONDUCT;
    public static final Identifier FIGHT_I_WILL_GO = TOPICS.FIGHT_I_WILL_GO;
    public static final Identifier FIGHT_STEPPED_TO = TOPICS.FIGHT_STEPPED_TO;
    public static final Identifier FIGHT_ARROW = TOPICS.FIGHT_ARROW;
    public static final Identifier FIGHT_NOT_THERE_TO = TOPICS.FIGHT_NOT_THERE_TO;
    public static final Identifier FIGHT_ALONG_ROAD = TOPICS.FIGHT_ALONG_ROAD;
    public static final Identifier FIGHT_MORNING = TOPICS.FIGHT_MORNING;
    public static final Identifier FIGHT_WITH_BY_YOU = TOPICS.FIGHT_WITH_BY_YOU;
    public static final Identifier FIGHT_CONDUCT_AGAIN = TOPICS.FIGHT_CONDUCT_AGAIN;
    public static final Identifier FIGHT_FIGHT_HIM = TOPICS.FIGHT_FIGHT_HIM;
    public static final Identifier FIGHT_HELP = TOPICS.FIGHT_HELP;
    public static final Identifier FIGHT_VICTORY = TOPICS.FIGHT_VICTORY;
    public static final Identifier FIGHT_THROW = TOPICS.FIGHT_THROW;
    public static final Identifier FIGHT_SORRY = TOPICS.FIGHT_SORRY;
    public static final Identifier FIGHT_TAKE = TOPICS.FIGHT_TAKE;
    public static final Identifier FIGHT_NOT_CAN = TOPICS.FIGHT_NOT_CAN;
    public static final Identifier SHOVEL_NOT_CAN = TOPICS.SHOVEL_NOT_CAN;
    public static final Identifier GIFT_ROD_N = TOPICS.GIFT_ROD_N;
    public static final Identifier GIFT_OCCUPIED = TOPICS.GIFT_OCCUPIED;
    public static final Identifier GIFT_ALMOST = TOPICS.GIFT_ALMOST;
    public static final Identifier GIFT_NOWHERE = TOPICS.GIFT_NOWHERE;
    public static final Identifier GIFT_MANY = TOPICS.GIFT_MANY;
    public static final Set<Identifier> GIFT = TOPICS.GIFT;
    public static final Identifier BLOCK_GO = TOPICS.BLOCK_GO;
    public static final Identifier BLOCK_NEARBY = TOPICS.BLOCK_NEARBY;
    public static final Identifier BLOCK_THANKS = TOPICS.BLOCK_THANKS;
    public static final Identifier BLOCK_MOVE_HOUSE = TOPICS.BLOCK_MOVE_HOUSE;
    public static final Identifier BLOCK_BY_RUN = TOPICS.BLOCK_BY_RUN;
    public static final Identifier BLOCK_MANY = TOPICS.BLOCK_MANY;
    public static final Identifier BLOCK_GIVE = TOPICS.BLOCK_GIVE;
    public static final Set<Identifier> BLOCK = TOPICS.BLOCK;
    public static final Identifier SAPLING_GO = TOPICS.SAPLING_GO;
    public static final Identifier GROVE_GO = TOPICS.GROVE_GO;
    public static final Identifier SAPLING_THANKS = TOPICS.SAPLING_THANKS;
    public static final Identifier SAPLING_MANY = TOPICS.SAPLING_MANY;
    public static final Identifier TOOL_SHORT_SELF_AXE = TOPICS.TOOL_SHORT_SELF_AXE;
    public static final Identifier TOOL_SHORT_AXE_IN_FOREST = TOPICS.TOOL_SHORT_AXE_IN_FOREST;
    public static final Identifier TOOL_SHORT_THANKS = TOPICS.TOOL_SHORT_THANKS;
    public static final Identifier TOOL_SHORT_TREE_NO = TOPICS.TOOL_SHORT_TREE_NO;
    public static final Identifier TOOL_SHORT_MADE = TOPICS.TOOL_SHORT_MADE;
    public static final Identifier TOOL_SHORT_GO = TOPICS.TOOL_SHORT_GO;
    public static final Identifier CRAFTING_TABLE_WHERE = TOPICS.CRAFTING_TABLE_WHERE;
    public static final Identifier CRAFTING_TABLE_SHOW = TOPICS.CRAFTING_TABLE_SHOW;
    public static final Identifier CRAFTING_TABLE_WHERE_WANTED = TOPICS.CRAFTING_TABLE_WHERE_WANTED;
    public static final Identifier CRAFTING_TABLE_SET_DOWN = TOPICS.CRAFTING_TABLE_SET_DOWN;
    public static final Set<Identifier> TOOL_SELF = TOPICS.TOOL_SELF;
    public static final Identifier STONE_GO = TOPICS.STONE_GO;
    public static final Identifier STONE_NEARBY = TOPICS.STONE_NEARBY;
    public static final Identifier STONE_BY_RUN = TOPICS.STONE_BY_RUN;
    public static final Identifier STONE_GIVE = TOPICS.STONE_GIVE;
    public static final Identifier STONE_THANKS = TOPICS.STONE_THANKS;
    public static final Identifier STONE_PICKAXE_THERE = TOPICS.STONE_PICKAXE_THERE;
    public static final Identifier STONE_MADE = TOPICS.STONE_MADE;
    public static final Set<Identifier> STONE_SELF = TOPICS.STONE_SELF;
    public static final Identifier IRON_GIVE = TOPICS.IRON_GIVE;
    public static final Identifier IRON_THANKS = TOPICS.IRON_THANKS;
    public static final Identifier IRON_WITHOUT_REQUEST_WORD = TOPICS.IRON_WITHOUT_REQUEST_WORD;
    public static final Identifier FURNACE_WHERE = TOPICS.FURNACE_WHERE;
    public static final Identifier FURNACE_SHOW = TOPICS.FURNACE_SHOW;
    public static final Identifier FURNACE_WHERE_WANTED = TOPICS.FURNACE_WHERE_WANTED;
    public static final Identifier FURNACE_SET_DOWN = TOPICS.FURNACE_SET_DOWN;
    public static final Identifier FURNACE_STONE_GIVE = TOPICS.FURNACE_STONE_GIVE;
    public static final Identifier FURNACE_STONE_THANKS = TOPICS.FURNACE_STONE_THANKS;
    public static final Identifier FURNACE_STONE_FEW = TOPICS.FURNACE_STONE_FEW;
    public static final Identifier FURNACE_WAIT = TOPICS.FURNACE_WAIT;
    public static final Identifier FURNACE_RETURN_INGOT = TOPICS.FURNACE_RETURN_INGOT;
    public static final Identifier FURNACE_RETURN_ORE = TOPICS.FURNACE_RETURN_ORE;
    public static final Identifier FURNACE_RETURN_FUEL = TOPICS.FURNACE_RETURN_FUEL;
    public static final Identifier FURNACE_FUEL = TOPICS.FURNACE_FUEL;
    public static final Identifier FURNACE_RETURN = TOPICS.FURNACE_RETURN;
    public static final Identifier FURNACE_ANGRY = TOPICS.FURNACE_ANGRY;
    public static final Identifier FURNACE_FIREWOOD_ANGRY = TOPICS.FURNACE_FIREWOOD_ANGRY;
    public static final Identifier FOUND_ANGRY_FURNACE = TOPICS.FOUND_ANGRY_FURNACE;
    public static final Identifier FURNACE_BROKE = TOPICS.FURNACE_BROKE;
    public static final Identifier MINE_LEFT_BEHIND_ONESELF = TOPICS.MINE_LEFT_BEHIND_ONESELF;
    public static final Identifier IRON_MADE = TOPICS.IRON_MADE;
    public static final Set<Identifier> IRON_SELF = TOPICS.IRON_SELF;
    public static final Identifier INV_HOME = TOPICS.INV_HOME;
    public static final Identifier INV_PACKED = TOPICS.INV_PACKED;
    public static final Identifier INV_TOSSED = TOPICS.INV_TOSSED;
    public static final Identifier INV_CAUGHT_UP = TOPICS.INV_CAUGHT_UP;
    public static final Set<Identifier> INVENTORY = TOPICS.INVENTORY;
    public static final Identifier MINE_OPENED = TOPICS.MINE_OPENED;
    public static final Identifier MINE_NOTICED = TOPICS.MINE_NOTICED;
    public static final Identifier MINE_LISTEN_AFRAID = TOPICS.MINE_LISTEN_AFRAID;
    public static final Identifier MINE_LISTEN_NOT_AFRAID = TOPICS.MINE_LISTEN_NOT_AFRAID;
    public static final Identifier MINE_GIVING = TOPICS.MINE_GIVING;
    public static final Identifier MINE_LANDMARK = TOPICS.MINE_LANDMARK;
    public static final Identifier MINE_LUSH = TOPICS.MINE_LUSH;
    public static final Identifier MINE_BERRY_WHAT = TOPICS.MINE_BERRY_WHAT;
    public static final Identifier MINE_BERRY_ATE = TOPICS.MINE_BERRY_ATE;
    public static final Identifier MINE_KARST = TOPICS.MINE_KARST;
    public static final Identifier MINE_RECALL = TOPICS.MINE_RECALL;
    public static final Identifier MINE_ASKED = TOPICS.MINE_ASKED;
    public static final Identifier MINE_I_WILL_GO = TOPICS.MINE_I_WILL_GO;
    public static final Identifier MINE_NOT_TAKE = TOPICS.MINE_NOT_TAKE;
    public static final Identifier MINE_DAY_ASKED = TOPICS.MINE_DAY_ASKED;
    public static final Identifier MINE_DAY_I_WILL_GO = TOPICS.MINE_DAY_I_WILL_GO;
    public static final Identifier MINE_DAY_NO = TOPICS.MINE_DAY_NO;
    public static final Identifier FIGHT_ASKED_NIGHTS = TOPICS.FIGHT_ASKED_NIGHTS;
    public static final Identifier FIGHT_WANTED_BRAWL = TOPICS.FIGHT_WANTED_BRAWL;
    public static final Identifier LONG_PATH = TOPICS.LONG_PATH;
    public static final Identifier LONG_RUN = TOPICS.LONG_RUN;
    public static final Identifier MINE_ABANDONED = TOPICS.MINE_ABANDONED;
    public static final Identifier MINE_MINECART = TOPICS.MINE_MINECART;
    public static final Identifier MINE_SPIDER = TOPICS.MINE_SPIDER;
    public static final Identifier MINE_RAILS = TOPICS.MINE_RAILS;
    public static final Identifier MINE_SPAWNER_SPIDER = TOPICS.MINE_SPAWNER_SPIDER;
    public static final Identifier MINE_DUNGEON = TOPICS.MINE_DUNGEON;
    public static final Identifier MINE_SPAWNER = TOPICS.MINE_SPAWNER;
    public static final Identifier MINE_SPAWNER_BROKE = TOPICS.MINE_SPAWNER_BROKE;
    public static final Identifier MINE_TORCH = TOPICS.MINE_TORCH;
    public static final Identifier MINE_STRONG = TOPICS.MINE_STRONG;
    public static final Identifier MINE_LIBRARY = TOPICS.MINE_LIBRARY;
    public static final Identifier MINE_FRAME_BOX = TOPICS.MINE_FRAME_BOX;
    public static final Identifier MINE_SILVERFISH = TOPICS.MINE_SILVERFISH;
    public static final Identifier MINE_PORTAL_EDGE = TOPICS.MINE_PORTAL_EDGE;
    public static final Identifier MINE_CITY = TOPICS.MINE_CITY;
    public static final Identifier MINE_SCREAMER = TOPICS.MINE_SCREAMER;
    public static final Identifier MINE_WARDEN = TOPICS.MINE_WARDEN;
    public static final Identifier MINE_HALL = TOPICS.MINE_HALL;
    public static final Identifier MINE_TRIAL = TOPICS.MINE_TRIAL;
    public static final Identifier MINE_BREEZE = TOPICS.MINE_BREEZE;
    public static final Identifier MINE_STORAGE = TOPICS.MINE_STORAGE;
    public static final Identifier MINE_RUINED_PORTAL = TOPICS.MINE_RUINED_PORTAL;
    public static final Identifier MINE_PORTAL_HELL = TOPICS.MINE_PORTAL_HELL;
    public static final Identifier MINE_DARKNESS = TOPICS.MINE_DARKNESS;
    public static final Identifier MINE_GEODE = TOPICS.MINE_GEODE;
    public static final Identifier MINE_GEODE_PLAYS = TOPICS.MINE_GEODE_PLAYS;
    public static final Identifier MINE_BONES = TOPICS.MINE_BONES;
    public static final Identifier MINE_CANYON = TOPICS.MINE_CANYON;
    public static final Identifier MINE_CANYON_LAVA = TOPICS.MINE_CANYON_LAVA;
    public static final Identifier MINE_HUGE = TOPICS.MINE_HUGE;
    public static final Identifier MINE_SLIME = TOPICS.MINE_SLIME;
    public static final Identifier MINE_RETURN = TOPICS.MINE_RETURN;
    public static final Identifier MINE_DRAGON = TOPICS.MINE_DRAGON;
    public static final Identifier BURNS = TOPICS.BURNS;
    public static final Identifier HURT_CACTUS = TOPICS.HURT_CACTUS;
    public static final Identifier HURT_MAGMA = TOPICS.HURT_MAGMA;
    public static final Identifier HURT_FALL = TOPICS.HURT_FALL;
    public static final Identifier HURT_DROWN = TOPICS.HURT_DROWN;
    public static final Identifier HURT_BERRY_BUSH = TOPICS.HURT_BERRY_BUSH;
    public static final Identifier HURT_SUFFOCATE = TOPICS.HURT_SUFFOCATE;
    public static final Identifier HURT_STARVE = TOPICS.HURT_STARVE;
    /** Реплики на разные виды урона: говорит Боря, когда урон действительно прошёл (#72). */
    public static final Set<Identifier> HURT = TOPICS.HURT;
    public static final Identifier MINE_LEARNED = TOPICS.MINE_LEARNED;
    public static final Identifier MINE_FIRST_COAL = TOPICS.MINE_FIRST_COAL;
    public static final Identifier MINE_FIRST_IRON = TOPICS.MINE_FIRST_IRON;
    public static final Identifier MINE_FIRST_LAPIS = TOPICS.MINE_FIRST_LAPIS;
    public static final Identifier MINE_FIRST_GOLD = TOPICS.MINE_FIRST_GOLD;
    public static final Identifier MINE_FIRST_RED = TOPICS.MINE_FIRST_RED;
    public static final Identifier MINE_FIRST_DIAMOND = TOPICS.MINE_FIRST_DIAMOND;
    public static final Identifier MINE_FIRST_EMERALD = TOPICS.MINE_FIRST_EMERALD;
    public static final Identifier MINE_FROM_GAVE_ORE = TOPICS.MINE_FROM_GAVE_ORE;
    public static final Identifier SELF_IN_MINE_GO = TOPICS.SELF_IN_MINE_GO;
    public static final Identifier SELF_IN_MINE_AFTER_RAIN = TOPICS.SELF_IN_MINE_AFTER_RAIN;
    public static final Identifier SELF_IN_MINE_YOU_ARRIVED_HE = TOPICS.SELF_IN_MINE_YOU_ARRIVED_HE;
    public static final Identifier SELF_IN_MINE_I_WITH_BY_YOU = TOPICS.SELF_IN_MINE_I_WITH_BY_YOU;
    public static final Identifier MINE_PICKAXE_CRACKLE = TOPICS.MINE_PICKAXE_CRACKLE;
    public static final Identifier MINE_PICKAXE_OWNER_ALL = TOPICS.MINE_PICKAXE_OWNER_ALL;
    public static final Identifier MINE_GIVE_PICKAXE = TOPICS.MINE_GIVE_PICKAXE;
    public static final Identifier MINE_PICKAXE_ALL = TOPICS.MINE_PICKAXE_ALL;
    public static final Identifier MINE_NOT_TAKE2 = TOPICS.MINE_NOT_TAKE2;
    public static final Identifier MINE_LAVA_BEHIND = TOPICS.MINE_LAVA_BEHIND;
    public static final Identifier MINE_LAVA_BY = TOPICS.MINE_LAVA_BY;
    public static final Identifier MINE_TIRED = TOPICS.MINE_TIRED;
    public static final Identifier MINE_WITHOUT_STRENGTH = TOPICS.MINE_WITHOUT_STRENGTH;
    public static final Identifier DREAM_NO_SECOND = TOPICS.DREAM_NO_SECOND;
    public static final Identifier DREAM_YOU_SET_DOWN = TOPICS.DREAM_YOU_SET_DOWN;
    public static final Identifier DREAM_ONE_FAR = TOPICS.DREAM_ONE_FAR;
    public static final Identifier DREAM_YOU_NOT_FAR = TOPICS.DREAM_YOU_NOT_FAR;
    public static final Identifier DREAM_YOU_THERE = TOPICS.DREAM_YOU_THERE;
    public static final Set<Identifier> MINE_PLACE = TOPICS.MINE_PLACE;
    public static final Set<Identifier> MINE = TOPICS.MINE;
    public static final Identifier FIGHT_GIVE = TOPICS.FIGHT_GIVE;
    public static final Identifier FIGHT_FIST = TOPICS.FIGHT_FIST;
    public static final Identifier FIGHT_BROKE = TOPICS.FIGHT_BROKE;
    public static final Identifier FIGHT_ARROW_NO = TOPICS.FIGHT_ARROW_NO;
    public static final Identifier FIGHT_PAST = TOPICS.FIGHT_PAST;
    public static final Identifier FIGHT_IN_SHIELD = TOPICS.FIGHT_IN_SHIELD;
    public static final Identifier FIGHT_CREEPER_BOUNCE = TOPICS.FIGHT_CREEPER_BOUNCE;
    public static final Identifier FIGHT_CREEPER_WHOLE = TOPICS.FIGHT_CREEPER_WHOLE;
    public static final Identifier FIGHT_CREEPER_GRAZES = TOPICS.FIGHT_CREEPER_GRAZES;
    public static final Identifier FIGHT_CREEPER_SHIELD = TOPICS.FIGHT_CREEPER_SHIELD;
    public static final Identifier FIGHT_THROW2 = TOPICS.FIGHT_THROW2;
    public static final Identifier FIGHT_WITH_BY_YOU_AGAIN = TOPICS.FIGHT_WITH_BY_YOU_AGAIN;
    public static final Identifier FIGHT_FAR_SELF = TOPICS.FIGHT_FAR_SELF;
    public static final Identifier FIGHT_FROM_BURROW_HOME = TOPICS.FIGHT_FROM_BURROW_HOME;
    public static final Identifier FIGHT_I_THERE = TOPICS.FIGHT_I_THERE;
    public static final Identifier FIGHT_HE_THERE = TOPICS.FIGHT_HE_THERE;
    public static final Identifier FIGHT_NOT_LEAVE = TOPICS.FIGHT_NOT_LEAVE;
    public static final Identifier FIGHT_CLIMBED_OUT = TOPICS.FIGHT_CLIMBED_OUT;
    public static final Identifier FIGHT_BOX = TOPICS.FIGHT_BOX;
    public static final Identifier FIGHT_OTHER = TOPICS.FIGHT_OTHER;
    public static final Set<Identifier> FIGHT = TOPICS.FIGHT;
    public static final Identifier FLOWERS_VARIOUS = TOPICS.FLOWERS_VARIOUS;
    public static final Identifier FARMING = TOPICS.FARMING;
    public static final Identifier FARMING_NO = TOPICS.FARMING_NO;
    public static final Identifier HUSBANDRY = TOPICS.HUSBANDRY;
    public static final Identifier HUSBANDRY_NO = TOPICS.HUSBANDRY_NO;
    public static final Identifier GARDEN_OPENS = TOPICS.GARDEN_OPENS;
    public static final Identifier HERD_OPENS = TOPICS.HERD_OPENS;
    public static final Identifier GARDEN_TIER = TOPICS.GARDEN_TIER;
    public static final Identifier HERD_TIER = TOPICS.HERD_TIER;
    public static final Set<Identifier> FLOWERS = TOPICS.FLOWERS;
    public static final Identifier FOOD_ASKED = TOPICS.FOOD_ASKED;
    public static final Identifier FOOD_REMINDED = TOPICS.FOOD_REMINDED;
    public static final Identifier FOOD_THANKS = TOPICS.FOOD_THANKS;
    public static final Identifier FOOD_NOT_FOOD = TOPICS.FOOD_NOT_FOOD;
    public static final Identifier FOOD_WELL_THEN_ALRIGHT = TOPICS.FOOD_WELL_THEN_ALRIGHT;
    public static final Identifier FOOD_DESCENTS = TOPICS.FOOD_DESCENTS;
    public static final Identifier FOOD_ATE = TOPICS.FOOD_ATE;
    public static final Identifier FOOD_MY = TOPICS.FOOD_MY;
    public static final Identifier FOOD_MY_THANKS = TOPICS.FOOD_MY_THANKS;
    public static final Identifier FOOD_MY_NO = TOPICS.FOOD_MY_NO;
    public static final Identifier MINES_ANGRY = TOPICS.MINES_ANGRY;
    public static final Identifier MINES_FIREWOOD_ANGRY = TOPICS.MINES_FIREWOOD_ANGRY;
    public static final Identifier FOOD_GIVES_OWN = TOPICS.FOOD_GIVES_OWN;
    public static final Identifier FOOD_HUNT = TOPICS.FOOD_HUNT;
    public static final Identifier FOOD_MINES = TOPICS.FOOD_MINES;
    public static final Identifier FOOD_RAW = TOPICS.FOOD_RAW;
    public static final Identifier FOOD_LAZY = TOPICS.FOOD_LAZY;
    public static final Identifier FOOD_HUNT_NOT_LEFT_PLACE = TOPICS.FOOD_HUNT_NOT_LEFT_PLACE;
    public static final Identifier FOOD_BEAST_IN_WATER = TOPICS.FOOD_BEAST_IN_WATER;
    public static final Identifier FOOD_MEAT_IN_WATER = TOPICS.FOOD_MEAT_IN_WATER;
    public static final Identifier FOOD_NOT_TOOK_OUT_COW = TOPICS.FOOD_NOT_TOOK_OUT_COW;
    public static final Identifier FOOD_NOT_TOOK_OUT_PIG = TOPICS.FOOD_NOT_TOOK_OUT_PIG;
    public static final Identifier FOOD_NOT_TOOK_OUT_SHEEP = TOPICS.FOOD_NOT_TOOK_OUT_SHEEP;
    public static final Identifier FOOD_NOT_TOOK_OUT_CHICKEN = TOPICS.FOOD_NOT_TOOK_OUT_CHICKEN;
    public static final Identifier FOOD_NOTICED = TOPICS.FOOD_NOTICED;
    public static final Identifier FOOD_GO_AROUND = TOPICS.FOOD_GO_AROUND;
    public static final Identifier FOOD_HOME = TOPICS.FOOD_HOME;
    public static final Identifier FOOD_ARRIVED_HE = TOPICS.FOOD_ARRIVED_HE;
    public static final Identifier FOOD_BY_RUN = TOPICS.FOOD_BY_RUN;
    public static final Identifier FOUND_GO = TOPICS.FOUND_GO;
    public static final Identifier FOUND_RAIN = TOPICS.FOUND_RAIN;
    public static final Identifier FOUND_TIRED = TOPICS.FOUND_TIRED;
    public static final Identifier FOUND_UNDER_GROUND = TOPICS.FOUND_UNDER_GROUND;
    public static final Identifier FOUND_HOLD = TOPICS.FOUND_HOLD;
    public static final Identifier FOUND_NOTHING = TOPICS.FOUND_NOTHING;
    public static final Identifier FOUND_ATE = TOPICS.FOUND_ATE;
    public static final Identifier FOUND_FOUND_YOU_DAT = TOPICS.FOUND_FOUND_YOU_DAT;
    public static final Identifier FOUND_FULL = TOPICS.FOUND_FULL;
    public static final Identifier FOUND_ANGRY_HIT = TOPICS.FOUND_ANGRY_HIT;
    public static final Identifier FOUND_ANGRY_WALL = TOPICS.FOUND_ANGRY_WALL;
    public static final Identifier FOUND_ANGRY_MINES = TOPICS.FOUND_ANGRY_MINES;
    public static final Identifier FOUND_ANGRY_WATER = TOPICS.FOUND_ANGRY_WATER;
    public static final Identifier FOUND_BEHIND_ME_HOLD = TOPICS.FOUND_BEHIND_ME_HOLD;
    public static final Identifier FOUND_BEHIND_ME_EMPTY = TOPICS.FOUND_BEHIND_ME_EMPTY;
    public static final Identifier FOOD_GRUMBLE = TOPICS.FOOD_GRUMBLE;
    public static final Identifier FOOD_YOU_FOOD = TOPICS.FOOD_YOU_FOOD;
    public static final Identifier FOOD_WAIT = TOPICS.FOOD_WAIT;
    public static final Identifier FOOD_VILLAGER = TOPICS.FOOD_VILLAGER;
    public static final Identifier FOOD_GOLD = TOPICS.FOOD_GOLD;
    public static final Identifier FOOD_GOLD_ATE = TOPICS.FOOD_GOLD_ATE;
    public static final Identifier FOOD_WITHOUT_REQUEST_WORD = TOPICS.FOOD_WITHOUT_REQUEST_WORD;
    public static final Identifier FOOD_WITHOUT_REQUEST_WORD_MANY = TOPICS.FOOD_WITHOUT_REQUEST_WORD_MANY;
    public static final Identifier FOOD_GOLD_IN_PLACE = TOPICS.FOOD_GOLD_IN_PLACE;
    public static final Set<Identifier> FOUND = TOPICS.FOUND;
    public static final Set<Identifier> FOOD = TOPICS.FOOD;
    private static final double NEARBY = 16.0;
    private static final LineCatalog<Identifier> CATALOG = new LineCatalog<>(McFriend::id, Identifier::getPath, Identifier::getNamespace);

    LineWorld() {
    }

    public static Identifier gift2(String genus, String place3) {
        return McFriend.id("gift_" + genus + "_" + place3);
    }

    public static Identifier flower(String name) {
        return McFriend.id("flower_" + name);
    }

    public static boolean rain(Identifier kind) {
        return TOPICS.rain(kind);
    }

    public static boolean thunder(Identifier kind) {
        return TOPICS.thunder(kind);
    }

    public static boolean water(Identifier kind) {
        return TOPICS.water(kind);
    }

    private static boolean youNearby(Entity who2) {
        return who2.getEntityWorld().getClosestPlayer(who2.getX(), who2.getY(), who2.getZ(), 16.0, you -> !you.isSpectator() && you.isAlive()) != null;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public static void load() {
        CATALOG.load(Registry.ENTITY_TYPE.getIds(), FLOWERS, FOOD, GIFT);
    }

    public static boolean know(Entity who2) {
        return know(name(who2));
    }

    public static boolean know(Identifier kind) {
        return !CATALOG.lines.getOrDefault(kind, List.of()).isEmpty();
    }

    public static boolean withMark(Identifier kind, Set<String> mark2) {
        return CATALOG.withMark(kind, mark2);
    }

    public static boolean withMark2(Identifier kind, String mark) {
        return CATALOG.withMark2(kind, mark);
    }

    public static Phrase aboutIt(Entity who2, Met MET, Random lot) {
        return aboutIt(name(who2), who2, MET, lot);
    }

    public static Phrase aboutIt(Identifier kind, Entity who2, Met MET, Random lot) {
        return aboutIt(kind, who2, MET, lot, Set.of());
    }

    public static Phrase aboutIt(Identifier kind, Entity who2, Met MET, Random lot, Set<String> exists) {
        return aboutIt(kind, who2, MET, lot, exists, Set.of());
    }

    public static Phrase aboutIt(Identifier kind, Entity who2, Met MET, Random lot, Set<String> exists, Set<String> need) {
        return CATALOG.about(kind, who2, MET, TRADER, DIALOGUE, lot::nextInt, exists, need);
    }

    public static List<Lines.Phrase> all(Identifier kind) {
        return CATALOG.all(kind);
    }

    public static Set<String> text(Identifier kind, String condition) {
        return Dialogue.text(CATALOG.lines.getOrDefault(kind, List.of()), condition);
    }

    private static final Dialogue<Entity> DIALOGUE = new Dialogue<Entity>() {
        boolean addressPlayer(Entity who2) {
            return youNearby(who2) && (!(who2 instanceof BoryaEntity) || !((BoryaEntity)who2).youDatNotSaw(null));
        }
        boolean another(Entity who2) { return existsSuchSame(who2); }
        boolean sheep(Entity who2, boolean sheared) {
            return who2 instanceof SheepEntity && ((SheepEntity)who2).isSheared() == sheared;
        }
        boolean tame(Entity who2) { return manual(who2); }
        boolean sitting(Entity who2) { return sid(who2); }
        boolean traderNearby(Entity who2) { return withTrader(who2); }
        boolean flying(Entity who2) { return flies(who2); }
        boolean hanging(Entity who2) { return who2 instanceof BatEntity && ((BatEntity)who2).isRoosting(); }
        boolean snow(Entity who2) { return inSnow(who2); }
        boolean highSun(Entity who2) { return sunHeight(who2); }
        boolean fullMoon(Entity who2) { return ServerValues.phase(who2.getEntityWorld()) == 0; }
    };

    public static boolean manual(Entity who2) {
        HorseBaseEntity horse;
        if (who2 instanceof TameableEntity) {
            TameableEntity beast = (TameableEntity)who2;
            return beast.isTamed();
        }
        return who2 instanceof HorseBaseEntity && (horse = (HorseBaseEntity)who2).isTame();
    }

    private static boolean sid(Entity who2) {
        TameableEntity beast;
        return who2 instanceof TameableEntity && (beast = (TameableEntity)who2).isInSittingPose();
    }

    public static boolean afraid(Entity who2) {
        return CATALOG.feared.contains(name(who2));
    }

    public static boolean afraid(Identifier kind) {
        return CATALOG.feared.contains(kind);
    }

    public static boolean fromAfar(Entity who2) {
        return CATALOG.distances.containsKey(name(who2));
    }

    public static double fromAfarFar(Entity who2) {
        return CATALOG.distances.getOrDefault(name(who2), 0.0);
    }

    private static boolean flies(Entity who2) {
        BatEntity mouse;
        return who2 instanceof BatEntity && !(mouse = (BatEntity)who2).isRoosting();
    }

    private static boolean withTrader(Entity who2) {
        return !who2.getEntityWorld().getEntitiesByClass(WanderingTraderEntity.class, who2.getBoundingBox().expand(16.0), Entity::isAlive).isEmpty();
    }

    public static int priority(Entity who2) {
        return CATALOG.priorities.getOrDefault(name(who2), 1);
    }

    public static int gaze(Identifier kind) {
        return CATALOG.gaze(kind);
    }

    private static boolean inSnow(Entity who2) {
        BlockPos where = who2.getBlockPos();
        return ((Biome)who2.getEntityWorld().getBiome(where)).getTemperature(where) < 0.15f;
    }

    private static boolean sunHeight(Entity who2) {
        return Math.cos(who2.getEntityWorld().getSkyAngleRadians(1.0f)) >= HEIGHT;
    }

    private static boolean existsSuchSame(Entity who2) {
        EntityType kind = who2.getType();
        return !who2.getEntityWorld().getOtherEntities(who2, who2.getBoundingBox().expand(16.0), nearby -> nearby.getType() == kind && nearby.isAlive()).isEmpty();
    }

    public static Identifier name(Entity who2) {
        Identifier kind = Registry.ENTITY_TYPE.getId(who2.getType());
        return CATALOG.groups.getOrDefault(kind, kind);
    }

    public static String called(Identifier kind) {
        return CATALOG.labels.getOrDefault(kind, kind.getPath());
    }

    public static Map<Identifier, String> beast() {
        return Collections.unmodifiableMap(CATALOG.labels);
    }

    public static boolean notBeast(Identifier kind) {
        return CATALOG.topics.contains(kind) || GIFT.contains(kind);
    }

    public static int howMany(Identifier kind) {
        return CATALOG.lines.getOrDefault(kind, List.of()).size();
    }

    public static EntityType<?> kind(Identifier name) {
        return Registry.ENTITY_TYPE.getOrEmpty(name).orElse(null);
    }

}
