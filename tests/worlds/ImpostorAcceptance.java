package net.donila.friend.module.impostor;

import java.util.Random;
import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import static net.donila.friend.module.impostor.ImpostorStory.*;

/** Exercised on both legacy bindings and every compiled port with its native NBT implementation. */
public final class ImpostorAcceptance {
    private static void require(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    private static ImpostorStory reopen(ImpostorStory s) {
        var tag = new CompanionTag();
        StoryCodec.write(s, tag);
        var read = StoryCodec.read(tag);
        var saved = new CompanionTag();
        StoryCodec.write(read, saved);
        require(tag.value().equals(saved.value()), "story codec changed a field");
        require(read.phase == s.phase && read.ending == s.ending && read.difficulty == s.difficulty, "progress");
        require(s.actor.equals(read.actor) && !s.actor.equals(read.original), "actor identity");
        return read;
    }

    public static void verify() {
        for (int level = 1; level <= 4; level++) {
            for (Ending ending : Ending.values()) {
                if (ending == Ending.NONE) continue;
                var s = new ImpostorStory(level);
                var rng = new Random(7);
                long age = DAY * 20;
                require(!s.start(age, 18000, true, rng), "no night at home");
                s.slept = true;
                require(!s.start(age - 1, 18000, true, rng), "too young");
                require(!s.start(age, 18000, false, rng), "no house/friendship");
                require(!s.start(age, 12000, true, rng), "daytime");
                require(!s.start(age, 18000, true, rng), "first roll should miss");
                s = reopen(s);
                for (int i = 0; i < 1000; i++) require(!s.start(age, 18000, true, rng), "repeated roll");
                for (int i = 1; i < 1000 && s.phase == Phase.WAIT; i++) s.start(age, DAY * i + 18000, true, rng);
                require(s.phase == Phase.SIGNS, "first night");
                s.original = UUID.randomUUID();
                s.gift = "old";
                s.recent = "new";
                s.word = 2;
                s.overheard = true;
                s.scarf = "cyan";
                while (s.phase != Phase.CHOOSE) {
                    require(!s.advance(rng), "premature transition");
                    s.clock = s.due;
                    s = reopen(s);
                    require(s.advance(rng), "phase stalled");
                }
                require(s.clock >= 7 * DAY && s.clock <= 15 * DAY, "duration");
                require(!s.choose(Ending.MIRROR) && !s.choose(Ending.ALONE), "locked ending");
                require(s.draw(0, rng) == null, "unavailable scene");
                for (int i = 0; i < 6; i++) {
                    var picked = s.draw(ALL, rng);
                    s.witness(picked);
                    s = reopen(s);
                    require(s.playing == picked && Integer.bitCount(s.clues) == i + 1, "unique clues");
                }
                require(!s.canMerge(), "site missing");
                s.found = true;
                s.attacks = 3;
                require(s.choose(ending), "cannot reach " + ending);
                s = reopen(s);
                require(!s.choose(Ending.CHANCE), "double reward");
                if (s.companion()) {
                    require(s.gainTrust() && !s.gainTrust(), "daily bond");
                    s.order = Order.STAY;
                    s.stay = 1234;
                    s.health = 7;
                    s = reopen(s);
                    require(s.health == 7 && s.order == Order.STAY && s.stay == 1234, "companion");
                }
                if (ending == Ending.ALONE || ending == Ending.WRONG) require(s.reconcile(), "reunion");
                require(s.phase == Phase.END && !s.reconcile(), "ending not final");
                require(!s.latePage(), "early epilogue");
                s.clock += 30 * DAY;
                require(s.latePage() == (ending == Ending.FRIEND) && !reopen(s).latePage(), "late page");
            }
        }
        try {
            StoryCodec.read(new CompanionTag());
            throw new AssertionError("corrupt story accepted");
        } catch (IllegalArgumentException expected) { }
        System.out.println("CI_IMPOSTOR_STORY_OK 4 difficulties / 5 endings");
    }
}
