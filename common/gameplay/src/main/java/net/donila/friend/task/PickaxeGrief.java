package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class PickaxeGrief implements Task {
    static final int RANK = 12;
    static final long NOT_FEW = 60L;
    static final long NOT_LONG = 120L;
    private long with;
    private boolean ended;
    private final ErrandWorld.Look hand = new ErrandWorld.Look();

    @Override
    public String name() {
        return "грустит о кирке хозяйки";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this
            ? !this.ended
            : ErrandWorld.server(who) && who.pickaxe().griefTo > ErrandWorld.time(who) && !ErrandWorld.wet(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.with = ErrandWorld.time(who);
        this.ended = false;
        who.stop();
        this.hand.point = LearnsToDig.whereHand(who);
        who.eyes().look2(this.hand.point, false);
        McFriend.LOGGER.info("Боря: кирка хозяйки сломалась — стою, грущу");
    }

    @Override
    public void tick(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        who.stop();
        who.eyes().look2(this.hand.point, false);
        if (now2 >= who.pickaxe().griefTo && (!who.bubble().say() || now2 - this.with >= 120L)) {
            this.ended = true;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        who.pickaxe().griefTo = -1L;
        if (this.hand.point != null) {
            Gaze.release2(who, this.hand.point);
        }

        this.hand.point = null;
        McFriend.LOGGER.info("Боря: погрустил о кирке хозяйки {} с", (ErrandWorld.time(who) - this.with) / 20L);
    }
}
