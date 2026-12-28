package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Return a borrowed bed after sleeping in the mine, including resumed deliveries. */
abstract class MineBedReturn<P, State, Stack> implements Task {
    abstract P bedPosition(BoryaEntity who);
    abstract State state(BoryaEntity who, P position);
    abstract boolean bedBlock(State state);
    abstract P head(P where, State state);
    abstract P feet(P head, State state);
    abstract Stack bedStack(State state);
    abstract boolean canStore(BoryaEntity who, Stack bed);
    abstract boolean removeHead(BoryaEntity who, P head);
    abstract void breakEffect(BoryaEntity who, P feet, State previous);
    abstract void removeFeet(BoryaEntity who, P feet);
    abstract void store(BoryaEntity who, Stack bed);
    abstract int slots(BoryaEntity who);
    abstract boolean bedIn(BoryaEntity who, int slot);
    abstract boolean bedInHand(BoryaEntity who);
    abstract void display(BoryaEntity who, int slot);
    abstract void hide(BoryaEntity who);
    abstract String toss(BoryaEntity who, int slot);

    static int firstBed(int size, java.util.function.IntPredicate bed) {
        for (int i = 0; i < size; i++) {
            if (bed.test(i)) return i;
        }
        return -1;
    }

    private int bedSlot(BoryaEntity who) {
        return firstBed(slots(who), slot -> bedIn(who, slot));
    }

    private boolean takeBed(BoryaEntity who) {
        P where = bedPosition(who);
        if (where == null) return false;
        State original = state(who, where);
        if (!bedBlock(original)) return false;
        P head = head(where, original);
        State top = state(who, head);
        if (!bedBlock(top) || head.equals(who.bed().where())) return false;
        Stack bed = bedStack(top);
        if (!canStore(who, bed)) return false;
        P feet = feet(head, top);
        State previous = state(who, feet);
        if (!removeHead(who, head)) return false;
        if (bedBlock(previous)) {
            breakEffect(who, feet, previous);
            // The neighboring block update may already have removed the lower half.
            if (bedBlock(state(who, feet))) removeFeet(who, feet);
        }
        store(who, bed);
        McFriend.LOGGER.info("Боря: сон в шахте — снял кровать {}, несу тебе", head);
        return true;
    }

    private void show2(BoryaEntity who) {
        int slot = bedSlot(who);
        if (slot < 0) return;
        display(who, slot);
        inHand = true;
    }

    private void byTake(BoryaEntity who) {
        if (inHand && bedInHand(who)) hide(who);
        inHand = false;
    }

    private void threw2(BoryaEntity who) {
        byTake(who);
        int slot = bedSlot(who);
        if (slot >= 0) {
            String where = toss(who, slot);
            McFriend.LOGGER.info("Боря: сон в шахте — кинул тебе кровать {}", where == null ? "(не вышло)" : where);
        }
        who.pickaxe().carryBed = false;
        ended = true;
    }

    static final int RANK = 12;
    static final double NEAREST = 3.0;
    static final int ON_FOOT = 300;
    static final long ALIVE = 2400L;
    static final double BEHIND_BACK_N = 6.0;
    final ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
    private int with;
    private final Parcel parcel = new Parcel();
    private int trip = -1;
    private boolean ended;
    boolean inHand;

    @Override
    public String name() {
        return "после сна в шахте";
    }

    @Override
    public String doing() {
        return "несёт тебе кровать";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        }

        if (!who.isSleeping() && !who.inFaint() && ErrandWorld.server(who)) {
            Pickaxe toward = who.pickaxe();
            boolean woke = toward.wokeIn >= 0L && ErrandWorld.time(who) - toward.wokeIn <= ALIVE;
            if (!woke && toward.wokeIn >= 0L) {
                toward.wokeIn = -1L;
            }

            return (toward.carryBed && bedSlot(who) >= 0 || woke) && Pickaxe.you(Sleep.level(who), who, 512.0) != null;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.with = ErrandWorld.age(who);
        this.parcel.reset();
        this.trip = -1;
        this.inHand = false;
        if (!ErrandWorld.server(who)) {
            this.ended = true;
        } else {
            Pickaxe toward = who.pickaxe();
            owner.player = Pickaxe.you(Sleep.level(who), who, 512.0);
            // The recipient may leave between claims() and begin(). Keep the pending delivery.
            if (owner.player == null) {
                ended = true;
                return;
            }
            if (!toward.carryBed) {
                toward.wokeIn = -1L;
                if (toward.youWasThere) {
                    Remark.say2(who, Lines.DREAM_YOU_THERE, null);

                    McFriend.LOGGER.info("Боря: сон в шахте — проснулся, ты рядом: кровать оставил");
                    this.ended = true;
                    return;
                }

                if (!takeBed(who)) {
                    McFriend.LOGGER.info("Боря: сон в шахте — проснулся, тебя нет, а кровати уже нет: иду к тебе");
                    this.ended = true;
                    return;
                }

                toward.carryBed = true;
            }

            this.show2(who);
            McFriend.LOGGER.info("Боря: сон в шахте — несу тебе кровать, ты в {} бл", String.format(Locale.ROOT, "%.0f", who.distanceTo(owner.player)));
            if (who.distanceTo(owner.player) > 60.0) {
                this.transfer(who);
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && owner.player != null) {
            if (!owner.player.isAlive()) {
                this.ended = true;
            } else if (who.distanceTo(owner.player) <= NEAREST) {
                who.stop();
                Gaze.at(who, ErrandWorld.eyes(owner.player));
                Remark.say2(who, Lines.DREAM_YOU_NOT_FAR, null);
                this.threw2(who);
            } else if (ErrandWorld.age(who) - this.with <= ON_FOOT && !(who.distanceTo(owner.player) > 60.0) || !this.transfer(who)) {
                if (this.parcel.timeTo(who, ErrandWorld.position(owner.player), 2.0)) {
                    owner.target = ErrandWorld.near(who, owner.player, 1, 2, 2, 2);
                    parcel.towardYouDat(who, owner.target != null ? owner.target : ErrandWorld.block(owner.player),
                        ErrandWorld.position(owner.player), 2.0);
                    this.trip = who.trip();
                }
            }
        }
    }

    private boolean transfer(BoryaEntity who) {
        if (!Teleport.behindBackN(who, owner.player, BEHIND_BACK_N) && !Teleport.alongNearest(who, owner.player)) {
            return false;
        }

        Gaze.at(who, ErrandWorld.eyes(owner.player));
        Remark.say2(who, Lines.DREAM_ONE_FAR, null);
        this.threw2(who);
        McFriend.LOGGER.info("Боря: сон в шахте — проснулся один, ты далеко: перенёсся к тебе с кроватью");
        return true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.byTake(who);
        Gaze.release2(who, owner.player != null ? ErrandWorld.eyes(owner.player) : null);
        owner.player = null;
        owner.target = null;
        this.trip = -1;
    }
}
