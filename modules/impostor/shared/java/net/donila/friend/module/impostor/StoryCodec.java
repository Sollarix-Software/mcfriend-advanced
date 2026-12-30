package net.donila.friend.module.impostor;

import net.donila.friend.platform.CompanionTag;

/** One world record. An invalid version must never start a second story. */
final class StoryCodec {
    private StoryCodec() {}

    static void write(ImpostorStory s, CompanionTag tag) {
        tag.putInt("Version", 1);
        tag.putInt("Difficulty", s.difficulty);
        tag.putUuid("Actor", s.actor);
        if (s.original != null) tag.putUuid("Original", s.original);
        tag.putString("Phase", s.phase.name());
        tag.putString("Ending", s.ending.name());
        tag.putString("Order", s.order.name());
        tag.putLong("clock", s.clock);
        tag.putLong("due", s.due);
        tag.putLong("nextScene", s.nextScene);
        tag.putLong("lastNight", s.lastNight);
        tag.putLong("first", s.first);
        tag.putLong("stay", s.stay);
        tag.putLong("rewardAt", s.rewardAt);
        tag.putLong("restUntil", s.restUntil);
        tag.putLong("lastBond", s.lastBond);
        tag.putLong("until", s.until);
        tag.putLong("copyAt", s.copyAt);
        tag.putInt("clues", s.clues);
        tag.putInt("attacks", s.attacks);
        tag.putInt("bond", s.bond);
        tag.putInt("skin", s.skin);
        tag.putInt("coat", s.coat);
        tag.putInt("nature", s.nature);
        tag.putInt("word", s.word);
        tag.putInt("real", s.real);
        tag.putInt("gesture", s.gesture);
        tag.putInt("lastScene", s.lastScene);
        tag.putBoolean("slept", s.slept);
        tag.putBoolean("overheard", s.overheard);
        tag.putBoolean("found", s.found);
        tag.putBoolean("tracking", s.tracking);
        tag.putBoolean("epilogue", s.epilogue);
        tag.putBoolean("reunited", s.reunited);
        tag.putBoolean("anchored", s.anchored);
        tag.putBoolean("originSet", s.originSet);
        tag.putString("scarf", s.scarf);
        tag.putString("name", s.name);
        tag.putString("gift", s.gift);
        tag.putString("recent", s.recent);
        tag.putFloat("health", s.health);
    }

    static ImpostorStory read(CompanionTag tag) {
        if (tag.getInt("Version") != 1) throw new IllegalArgumentException("Invalid story version");
        ImpostorStory s = new ImpostorStory(tag.getInt("Difficulty"));
        s.actor = tag.uuid("Actor");
        s.original = tag.uuid("Original");
        s.phase = ImpostorStory.Phase.valueOf(tag.getString("Phase"));
        s.ending = ImpostorStory.Ending.valueOf(tag.getString("Ending"));
        s.order = ImpostorStory.Order.valueOf(tag.getString("Order"));
        s.clock = tag.getLong("clock");
        s.due = tag.getLong("due");
        s.nextScene = tag.getLong("nextScene");
        s.lastNight = tag.getLong("lastNight");
        s.first = tag.getLong("first");
        s.stay = tag.getLong("stay");
        s.rewardAt = tag.getLong("rewardAt");
        s.restUntil = tag.getLong("restUntil");
        s.lastBond = tag.getLong("lastBond");
        s.until = tag.getLong("until");
        s.copyAt = tag.getLong("copyAt");
        s.clues = tag.getInt("clues");
        s.attacks = tag.getInt("attacks");
        s.bond = tag.getInt("bond");
        s.skin = tag.getInt("skin");
        s.coat = tag.getInt("coat");
        s.nature = tag.getInt("nature");
        s.word = tag.getInt("word");
        s.real = tag.getInt("real");
        s.gesture = tag.getInt("gesture");
        s.lastScene = tag.getInt("lastScene");
        s.slept = tag.getBoolean("slept");
        s.overheard = tag.getBoolean("overheard");
        s.found = tag.getBoolean("found");
        s.tracking = tag.getBoolean("tracking");
        s.epilogue = tag.getBoolean("epilogue");
        s.reunited = tag.getBoolean("reunited");
        s.anchored = tag.getBoolean("anchored");
        s.originSet = tag.getBoolean("originSet");
        s.scarf = tag.getString("scarf");
        s.name = tag.getString("name");
        s.gift = tag.getString("gift");
        s.recent = tag.getString("recent");
        s.health = tag.getFloat("health");
        if (s.actor == null || s.actor.equals(s.original) || (s.journal() && s.original == null)
                || s.nature < 0 || s.nature >= 3 || s.real < 0 || s.real > 1 || s.word < 0 || s.word > 3 || s.clock < 0
                || s.lastScene < -1 || s.lastScene >= ImpostorStory.Scene.values().length
                || !Float.isFinite(s.health) || s.health < 0 || s.health > 20
                || s.bond < 0 || s.bond > 10 || s.clues < 0 || s.clues > ImpostorStory.ALL
                || ((s.phase == ImpostorStory.Phase.END || s.phase == ImpostorStory.Phase.AFTER)
                    != (s.ending != ImpostorStory.Ending.NONE))) {
            throw new IllegalArgumentException("Invalid story record");
        }
        if (s.lastScene >= 0 && s.until > s.clock) s.playing = ImpostorStory.Scene.values()[s.lastScene];
        return s;
    }
}
