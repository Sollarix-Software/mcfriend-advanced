package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Schedule morning remarks and choose one fatigue remark in priority order. */
public final class TiredTalk extends RestWorld {
    public static final double YAWNS = 5.0;
    static final double NEARBY = 16.0;
    static final int MORNING_ACROSS_PREP = 100;
    static final int MORNING_SCATTER = 100;
    private long morningIn;

    @Override
    void schedule(BoryaEntity who, boolean poorSleep) {
        long now = ErrandWorld.time(who);
        morningIn = now + MORNING_ACROSS_PREP + jitter(who, MORNING_SCATTER + 1);
        if (poorSleep) who.said().willSay(Lines.TIRED2, now);
    }

    private void morningSay(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!who.isSleeping() && !who.inFaint() && !(task instanceof Boom) && !(task instanceof Fear)
                && !(task instanceof Foe) && !(task instanceof Fight) && !(task instanceof Fallen)) {
            Remark.say2(who, morningKind, null);
        }
        morningKind = null;
    }

    public void tick(BoryaEntity who) {
        if (morningKind != null && ErrandWorld.time(who) >= morningIn) morningSay(who);
        if (ErrandWorld.age(who) % 20 != 0 || who.isSleeping() || who.inFaint()
                || who.meters().value("энергия") >= YAWNS || who.bubble().say()) return;
        Task task = who.tasks().current();
        if (task instanceof Boom || task instanceof Fear || task instanceof Tell || task instanceof Ashore
                || task instanceof Faint || task instanceof Foe || task instanceof Fallen) return;

        if (ErrandWorld.wet(who) && who.meters().value("энергия") <= 1.0
                && spoken(who, Remark.say2(who, Lines.IN_WATER_WITHOUT_STRENGTH, this))) return;
        if (task instanceof Sleep) return;
        boolean following = who.switched("ходить за мной");
        if (!following && night(who) && bed(who)) return;
        boolean heard = listener(who, NEARBY);
        if (heard && Tiredness.withoutStrength(who) && who.mine().locked() && !mineBed(who)
                && spoken(who, Remark.say2(who, Lines.MINE_WITHOUT_STRENGTH, this))) return;
        if (heard && Tiredness.tired(who) && !who.mine().locked() && !bed(who)
                && spoken(who, Remark.say2(who, who.home().home() == null ? Lines.NO_HOME : Lines.NO_BED,
                    this, Sleep.homeVeryFar(who) ? Set.of("дом далеко") : Set.of("кровати нет")))) return;
        if (Tiredness.tired(who) && following) {
            if (heard) spoken(who, Remark.say2(who, Lines.TIRED_BEHIND_BY_YOU, this));
            return;
        }
        if (heard && who.waitNightsBy() != null && spoken(who, Remark.say2(who, Lines.WAIT_NIGHTS, this))) return;
        Remark.say2(who, Lines.TIRED2, this);
    }

    private boolean spoken(BoryaEntity who, boolean success) {
        if (success) who.said().willSay(Lines.TIRED2, ErrandWorld.time(who));
        return success;
    }
}
