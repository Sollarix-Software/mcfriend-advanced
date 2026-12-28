package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public final class Fallen implements Task {
    static final int RANK = 100;

    @Override
    public String name() {
        return "без сознания";
    }

    @Override
    public int rank() {
        return 100;
    }

    @Override
    public String doing() {
        return "лежит, здоровье кончилось";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.perished();
    }

    @Override
    public void begin(BoryaEntity who) {
        who.stop();
        who.bubble().sleep(true);
        who.eyes().release2();
        ErrandWorld.lieDown(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        ErrandWorld.keepDown(who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!who.perished()) {
            ErrandWorld.stand(who);
            who.bubble().sleep(false);
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.perished();
    }
}
