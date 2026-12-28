package net.donila.friend.task;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.MinePreparation.Supply;
import net.donila.friend.talk.Lines;
import net.donila.friend.wheel.Wheel;

/** Rules for supplies, accessible storage and accepted quantities for independent mining. */
abstract class MinePacking<P, I, S> extends MineStock<P, I, S> {
    final BoryaEntity who;
    final net.donila.friend.home.HomeMemory.Home home;

    MinePacking(BoryaEntity who, MinePreparation<P> order) {
        super(order);
        this.who = who;
        this.home = who.home().home();
    }

    static boolean valid(BoryaEntity who, UUID owner) {
        MinePort.Owner player = new MinePort.Owner(who, owner);
        return player.value != null && who.isAlive() && !who.perished() && Wheel.canOrderMine(player.value, who);
    }

    static double recipientDistance(BoryaEntity who, UUID owner) {
        MinePort.Owner recipient = new MinePort.Owner(who, owner);
        if (recipient.value == null || !recipient.value.isAlive() || recipient.value.isSpectator()
                || !who.allowsControl(recipient.value) || !recipient.sameWorld(who)) return Double.POSITIVE_INFINITY;
        return who.distanceTo(recipient.value);
    }

    static boolean near(BoryaEntity who, UUID owner) { return MinePort.player(who, owner).distanceTo(who) <= 24.0; }

    static void announce(BoryaEntity who, UUID owner, boolean rain) {
        who.answer2(rain ? Lines.SELF_IN_MINE_AFTER_RAIN : Lines.SELF_IN_MINE_GO, MinePort.player(who, owner));
    }

    static boolean plan(BoryaEntity who, UUID owner, OwnMine.Goal goal, Supply wanted) {
        return new MinePort(who).planVisit(owner, MinePort.now(who), goal, wanted);
    }

    static boolean reached(BoryaEntity who) {
        return who.ownMine().torchChest() != null && new MinePort(who).distance(who.ownMine().torchChest()) <= 10.24;
    }

    static void collect(BoryaEntity who) {
        Gaze.eye3(who, ErrandWorld.center(who.ownMine().torchChest()));
        new MinePort(who).collectVisit();
    }

    static void donate(BoryaEntity who, UUID owner) {
        if (!who.hasBagOverflow()) new MinePort(who).transfer(new MinePort.Owner(who, owner).inventory(),
            Supply.TORCH, 16 - OwnMine.carriedTorchCount(who), null);
    }

    abstract Iterable<P> positions(int x, int z);
    abstract boolean allowed(P pos);
    abstract boolean storage(Object block);
    abstract boolean accessible(P pos);
    abstract I container(P pos);
    abstract I bag();
    abstract S sample(S item, int amount);
    abstract int insert(S item);
    abstract void debit(I source, int index, int amount);
    abstract void remember(P pos, S item);

    private boolean hasHome() { return home != null && home.whose() != null; }

    @Override final Iterable<P> positions() {
        return hasHome() ? positions((int)Math.floor(home.x()), (int)Math.floor(home.z())) : java.util.Collections.emptyList();
    }

    @Override final I open(P pos) {
        if (!hasHome() || !allowed(pos) || !storage(entity(pos))) return null;
        P second = other(pos);
        if (!accessible(pos) || (!pos.equals(second) && !accessible(second))) return null;
        return container(pos);
    }

    @Override final boolean overflow() { return who.hasBagOverflow(); }

    @Override int held(Supply wanted) {
        if (wanted == Supply.FOOD) return HimselfIntoMine.existsFood(who) ? 1 : 0;
        if (wanted == Supply.IRON && OwnMine.hasDiamondMiningPick(who)) return 3;
        int n = 0;
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            S item = stack(bag(), i);
            if (kind(item) == wanted) n += count(item);
        }
        return n;
    }

    @Override final int move(I source, int index, int limit, P pos) {
        S stack = stack(source, index);
        int offered = Math.min(count(stack), limit);
        S sample = sample(stack, offered);
        int moved = offered - insert(sample);
        if (moved > 0) {
            debit(source, index, moved);
            if (pos != null) {
                remember(pos, sample);
                HouseholdAccess.swing(who);
            }
        }
        return moved;
    }
}
