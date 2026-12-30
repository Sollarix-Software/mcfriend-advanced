package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** Share the normal task scheduler. An interrupted round relinquishes movement and tracking. */
final class LeisureTask implements Task {
    private String label;

    @Override public String name() { return label == null ? "Развлечения" : label; }
    @Override public int rank() { return 11; }
    @Override public boolean claims(BoryaEntity who) { return Pastimes.busy(who); }
    @Override public void begin(BoryaEntity who) {
        label = Pastimes.angler(who) == null ? "Развлечения" : "Рыбалка";
        who.stop();
    }
    @Override public void tick(BoryaEntity who) { Pastimes.play(who); }
    @Override public boolean done(BoryaEntity who) { return !Pastimes.busy(who); }
    @Override public void end(BoryaEntity who) {
        Pastimes.cancel(who);
        who.stop();
        label = null;
    }
}
