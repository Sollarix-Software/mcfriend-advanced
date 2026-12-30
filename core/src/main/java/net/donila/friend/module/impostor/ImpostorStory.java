package net.donila.friend.module.impostor;

import java.util.Random;
import java.util.UUID;

/** Server-owned progression. All time here is in active single-player ticks. */
public final class ImpostorStory {
    public enum Phase { WAIT, SIGNS, WATCH, LEARN, REPLACE, CHOOSE, AFTER, END }
    public enum Ending { NONE, FRIEND, WRONG, CHANCE, ALONE, MIRROR }
    public enum Scene { WINDOW, BED, GIFT, WOODS, TUNNEL, PAGE }
    public enum Order { FOLLOW, STAY, GUARD, HOME }
    static final long DAY = 24000L;
    static final int ALL = (1 << Scene.values().length) - 1;
    public final int difficulty;
    Phase phase = Phase.WAIT;
    Ending ending = Ending.NONE;
    Order order = Order.FOLLOW;
    long clock, due, nextScene, lastNight = -1, first, stay, rewardAt, restUntil, lastBond = -DAY;
    int clues, attacks, bond, skin = -1, coat = -1, word, real, nature, gesture;
    String scarf = "", name = "", gift = "", recent = "";
    UUID actor = UUID.randomUUID(), original;
    boolean slept, overheard, found, tracking, epilogue, reunited, anchored, originSet;
    float health = 20;
    int lastScene = -1;
    Scene playing;
    long until, copyAt;

    public ImpostorStory(int level) {
        if (level < 1 || level > 4) throw new IllegalArgumentException("Invalid story difficulty");
        difficulty = level;
    }

    /** At most one roll per night, including after reload and setting the clock backwards. */
    boolean start(long lived, long daytime, boolean eligible, Random random) {
        long night = Math.floorDiv(daytime, DAY);
        long time = Math.floorMod(daytime, DAY);
        if (phase != Phase.WAIT || lived < DAY * 20 || !eligible || !slept ||
                time < 16000 || time >= 22000 || night <= lastNight) return false;
        lastNight = night;
        if (random.nextInt(100) >= 3) return false;
        real = random.nextInt(2);
        nature = random.nextInt(3);
        enter(Phase.SIGNS, random);
        return true;
    }

    void enter(Phase p, Random random) {
        phase = p;
        int days = 0;
        switch (p) {
            case SIGNS: days = 1 + random.nextInt(3); break;
            case WATCH: days = 2 + random.nextInt(3); break;
            case LEARN: days = 2 + random.nextInt(2); break;
            case REPLACE: days = 2 + random.nextInt(4); break;
            default: break;
        }
        due = clock + days * DAY;
        nextScene = clock + 100;
        playing = null;
        until = clock;
    }

    boolean advance(Random random) {
        if (clock < due || phase.ordinal() < Phase.SIGNS.ordinal() || phase.ordinal() > Phase.REPLACE.ordinal()) return false;
        enter(Phase.values()[phase.ordinal() + 1], random);
        return true;
    }

    int copyDelay() { return new int[]{0, 3600, 1800, 600, 200}[difficulty]; }
    int interval() { return (6 - difficulty) * 600; }
    boolean shadow() { return phase == Phase.REPLACE || (phase == Phase.AFTER && ending == Ending.WRONG); }
    boolean companion() { return ending == Ending.CHANCE; }
    boolean journal() { return phase != Phase.WAIT; }
    boolean canMerge() { return clues == ALL && found; }

    /** Sample only feasible scenes. Prefer missing pages even during the final investigation. */
    Scene draw(int feasible, Random random) {
        int mask = feasible & ALL;
        if ((mask & ~clues) != 0) mask &= ~clues;
        if (mask == 0) return null;
        int index = random.nextInt(Integer.bitCount(mask));
        for (Scene s : Scene.values()) if ((mask & (1 << s.ordinal())) != 0 && index-- == 0) return s;
        return null;
    }

    void witness(Scene scene) {
        clues |= 1 << scene.ordinal();
        lastScene = scene.ordinal();
        playing = scene;
        until = clock + 240;
        nextScene = clock + interval();
    }

    boolean choose(Ending result) {
        if (phase != Phase.CHOOSE || ending != Ending.NONE || result == Ending.NONE) return false;
        if (result == Ending.MIRROR && !canMerge()) return false;
        if (result == Ending.ALONE && attacks != 3) return false;
        ending = result;
        phase = (result == Ending.ALONE || result == Ending.WRONG) ? Phase.AFTER : Phase.END;
        rewardAt = clock;
        playing = null;
        until = clock;
        return true;
    }

    boolean reconcile() {
        if (phase != Phase.AFTER) return false;
        reunited = true;
        phase = Phase.END;
        return true;
    }

    boolean latePage() {
        if (ending != Ending.FRIEND || epilogue || clock - rewardAt < 30 * DAY) return false;
        epilogue = true;
        return true;
    }

    boolean gainTrust() {
        if (!companion() || clock - lastBond < DAY || bond >= 10) return false;
        lastBond = clock;
        bond++;
        return true;
    }
}
