package net.donila.friend.task;

import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Hand-off shared by an expedition and a manual request. Only tracked ore can be given. */
abstract class OreDelivery<I> implements Task {
    static final int RANK = 12;
    private UUID recipient;
    private long started;
    private final Parcel parcel = new Parcel();
    private int trip = -1;
    private boolean ended;

    abstract Map<I, Integer> cargo(BoryaEntity who);
    abstract int reserve(BoryaEntity who, Map<I, Integer> items);
    abstract int give(BoryaEntity who, UUID owner, I item, int amount);
    abstract void release(BoryaEntity who, UUID owner);

    @Override public String name() { return "отдаёт свою руду"; }
    @Override public String doing() { return "несёт тебе свою руду"; }
    @Override public int rank() { return RANK; }

    @Override public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !ended;
        Pickaxe pick = who.pickaxe();
        return pick.oreYouDatIn >= 0L && MinePort.now(who) - pick.oreYouDatIn <= 600L
            && !who.isSleeping() && !who.inFaint() && MinePort.recipientDistance(who, pick.oreYouDatWhomDat) <= 64.0;
    }

    @Override public void begin(BoryaEntity who) {
        recipient = who.pickaxe().oreYouDatWhomDat;
        started = MinePort.now(who);
        parcel.reset();
        trip = -1;
        ended = MinePort.recipientDistance(who, recipient) > 64.0 || cargo(who).isEmpty();
        who.pickaxe().oreYouDatIn = -1L;
    }

    @Override public void tick(BoryaEntity who) {
        if (ended) return;
        double distance = MinePort.recipientDistance(who, recipient);
        boolean timeout = MinePort.now(who) - started > 300L;
        if (distance <= (timeout ? 5.0 : 2.5)) {
            who.stop();
            MinePort.look(who, recipient);
            handOver(who);
            ended = true;
        } else if (timeout || distance > 64.0) {
            ended = true;
        } else if (OreForYou.approach(who, MinePort.player(who, recipient), parcel)) {
            trip = who.trip();
        }
    }

    private void handOver(BoryaEntity who) {
        Map<I, Integer> items = new LinkedHashMap<>(cargo(who));
        int kept = reserve(who, items);
        int given = 0;
        for (Map.Entry<I, Integer> entry : items.entrySet()) {
            int left = entry.getValue();
            while (left > 0) {
                int moved = give(who, recipient, entry.getKey(), left);
                if (moved <= 0) break;
                left -= moved;
                given += moved;
            }
        }
        if (given > 0) Remark.say2(who, Lines.MINE_FROM_GAVE_ORE, null);
        if (kept > 0) Remark.say2(who, Lines.MINE_LEFT_BEHIND_ONESELF, null);
    }

    @Override public boolean done(BoryaEntity who) { return ended || recipient == null; }

    @Override public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        release(who, recipient);
        recipient = null;
        trip = -1;
    }
}
