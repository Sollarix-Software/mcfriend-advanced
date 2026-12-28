package net.donila.friend.task;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Equipment skills, loadout selection, gift reactions and request timeouts. */
public abstract class EquipmentRoutine {
    public static int canOnPrepWall;
    static final int WAIT = 600;
    static final double ASKED_NEAREST = 8.0;
    static final int BY_TAKE_AFTER = 40;
    private BoryaEntity.PickedUp sawGift;
    long brawlIn = -4611686018427387904L;
    long bowTakeIn = -4611686018427387904L;
    long shieldTakeIn = -4611686018427387904L;
    int askedSword;
    int askedArmor;
    long waitWith = -1L;
    boolean waitArmor;
    public static boolean spanOnPrepWall;
    public static boolean jumpOnPrepWall;
    public static boolean bowOnPrepWall;
    public static boolean shieldOnPrepWall;
    public static boolean skeletonOnPrepWall;
    public static boolean creeperOnPrepWall;

    final Tools tool = new Tools();

    abstract void stowWeapon(BoryaEntity who);
    abstract void stowShield(BoryaEntity who);
    abstract void receivedGift(BoryaEntity who, BoryaEntity.PickedUp gift);

    static <S> S strongest(S hand, S empty, int size, IntFunction<S> stack, Predicate<S> allowed, ToDoubleFunction<S> score) {
        S best = allowed.test(hand) ? hand : empty;
        double strength = best == empty ? Double.NEGATIVE_INFINITY : score.applyAsDouble(best);
        for (int i = 0; i < size; i++) {
            S candidate = stack.apply(i);
            if (!allowed.test(candidate)) continue;
            double value = score.applyAsDouble(candidate);
            if (best == empty || value > strength) {
                best = candidate;
                strength = value;
            }
        }
        return best;
    }

    boolean bowOnlyTake(BoryaEntity who) {
        return ErrandWorld.time(who) == this.bowTakeIn;
    }

    public boolean shieldOnlyTake(BoryaEntity who) {
        return ErrandWorld.time(who) == this.shieldTakeIn;
    }

    private boolean may() {
        return canOnPrepWall > 0 || OpenSkills.fight();
    }

    static boolean canSword(int tier) {
        return tier > 0 && (canOnPrepWall >= tier || OpenSkills.opens("fight", "м" + tier));
    }

    static boolean canSpan(BoryaEntity who) {
        return (spanOnPrepWall || OpenSkills.opens("fight", "размах")) && !Gear.bestSword(who).isEmpty();
    }

    static boolean canJump(BoryaEntity who) {
        return jumpOnPrepWall || OpenSkills.opens("fight", "прыжок");
    }

    private static boolean skillBow() {
        return bowOnPrepWall || OpenSkills.opens("fight", "лук");
    }

    static boolean canBow(BoryaEntity who) {
        return skillBow() && Gear.hasBow(who) && Gear.existsArrow(who);
    }

    private static boolean skillShield() {
        return shieldOnPrepWall || OpenSkills.opens("fight", "щит");
    }

    static boolean canShield() {
        return skillShield();
    }

    static boolean skillCreeper() {
        return creeperOnPrepWall || OpenSkills.opens("fight", "крипер");
    }

    static boolean skillSkeleton() {
        return skeletonOnPrepWall || OpenSkills.opens("fight", "скелеты");
    }

    static boolean canArmor(int tier) {
        return tier > 0 && (canOnPrepWall >= tier || OpenSkills.opens("fight", "б" + tier));
    }

    static boolean canIronArmor() {
        return canArmor(2);
    }

    public void alreadyAsked() {
        this.askedSword = canSwordTo();
        this.askedArmor = canArmorTo();
    }

    private static int canSwordTo() {
        for (int with = 5; with >= 1; with--) {
            if (canSword(with)) {
                return with;
            }
        }

        return 0;
    }

    private static int canArmorTo() {
        for (int with = 4; with >= 1; with--) {
            if (canArmor(with)) {
                return with;
            }
        }

        return 0;
    }

    void fightHim(BoryaEntity who) {
        this.brawlIn = ErrandWorld.time(who);
    }

    public boolean wait2() {
        return this.waitWith >= 0L;
    }

    public boolean waitArmor() {
        return this.waitArmor;
    }

    public Tools tool() {
        return this.tool;
    }

    public void tick(BoryaEntity who) {
        tool.tick(who);
        if (!may()) return;
        long now = ErrandWorld.time(who);
        Task current = who.tasks().current();
        if (now - brawlIn > BY_TAKE_AFTER && !(current instanceof Fight)) {
            stowWeapon(who);
            if (!(current instanceof BringBack) && !who.shieldLifts()) stowShield(who);
        }
        BoryaEntity.PickedUp gift = who.pickedUp();
        if (gift != null && gift != sawGift) {
            sawGift = gift;
            if (gift.offFrom() != null) receivedGift(who, gift);
        }
        asked2(who, now);
    }

    private void asked2(BoryaEntity who, long now) {
        if (waitWith >= 0L) {
            if (now - waitWith >= WAIT) {
                waitWith = -1L;
                ErrandWorld.Recipient target = new ErrandWorld.Recipient();
                target.player = who.nearbyOwner(-1);
                if (!waitArmor && target.player != null && ErrandWorld.visible(who, target.player)) {
                    Remark.say2(who, Lines.FIGHT_FIST, null, Set.of("меч"));
                }
            }
            return;
        }
        Task task = who.tasks().current();
        if (ErrandWorld.age(who) % 40 != 0 || !(task instanceof NothingToDo || task instanceof Follow)) return;
        ErrandWorld.Recipient target = new ErrandWorld.Recipient();
        target.player = who.nearbyOwner(ASKED_NEAREST);
        if (target.player == null || !Gear.serverPlayer(target.player) || target.player.isSpectator()
                || !ErrandWorld.visible(who, target.player)) return;

        int sword = canSwordTo();
        if (sword > askedSword && Gear.bestSword(who).isEmpty() && !WoodenThings.mines2()) {
            askedSword = sword;
            waitWith = now;
            waitArmor = false;
            who.answer2(Lines.FIGHT_GIVE, target.player, Set.of("меч"));
        } else {
            int armor = canArmorTo();
            if (armor >= 2 && armor > askedArmor && !Gear.existsArmor(who) && !IronThings.makes()) {
                askedArmor = armor;
                waitWith = now;
                waitArmor = true;
                who.answer2(Lines.FIGHT_GIVE, target.player, Set.of("броня"));
            }
        }
    }

    static boolean canShield(BoryaEntity who) {
        return skillShield() && Gear.hasShield(who) && who.shieldMay();
    }

    final void cancelRequest(BoryaEntity who, ErrandWorld.Recipient owner) {
        waitWith = -1L;
        who.answer2(Lines.FIGHT_FIST, owner.player, Set.of(waitArmor ? "броня" : "меч"));
    }

    private static boolean unrelated(Gear.Offer gift) {
        return Flowers.kind(gift.what) == null && !BoryaSack.block(gift.what) && Tools.genus(gift.what) == null;
    }

    final void receive(BoryaEntity who, Gear.Offer gift) {
        if (BoryaSack.shovelNotAlongStrength(gift.what)) return;
        if (gift.shield || gift.bow || gift.arrow) {
            boolean can = gift.shield ? skillShield() : skillBow();
            Set<String> tags = Set.of(gift.shield ? "щит" : gift.arrow ? "стрелы" : "лук");
            if (!gift.arrow && !can) {
                gift.reject(who, tags, gift.shield ? "mcfriend.gear.no_shield" : "mcfriend.gear.no_bow");
                return;
            }
            if (can && (!gift.arrow || Gear.hasBow(who))) who.answer2(Lines.FIGHT_TAKE, gift.player, tags);
        } else if (gift.sword == 0 && gift.armor == 0) {
            if (waitWith >= 0L) {
                waitWith = ErrandWorld.time(who);
                if (unrelated(gift)) who.answer2(Lines.FIGHT_OTHER, gift.player, Set.of(waitArmor ? "броня" : "меч"));
            }
            return;
        } else {
            boolean sword = gift.sword > 0;
            Set<String> tags = new HashSet<>();
            tags.add(sword ? "меч" : "броня");
            tags.add(sword ? Gear.kindSword(gift.what) : Gear.kindArmor(gift.what));
            if (canSword(4)) tags.add("умеет алмазный");
            if (!(sword ? canSword(gift.sword) : canArmor(gift.armor))) {
                gift.reject(who, tags, sword ? "mcfriend.gear.no_sword" : "mcfriend.gear.no_armor");
                return;
            }
            boolean requested = waitWith >= 0L && !waitArmor;
            waitWith = -1L;
            if (gift.armor > 0) Gear.wearIt(who);
            if (!requested || !sword || !gift.show(who, tags)) who.answer2(Lines.FIGHT_TAKE, gift.player, tags);
        }
        McFriend.LOGGER.info("Боря: снаряжение — ты дал {}", gift.what.getItem());
    }

    private Gear.ReceivedStack received;
    private Gear.Back back;

    final Gear.ReceivedStack received() { return received; }
    final void forgetsReceived() { received = null; }
    final Gear.Back back() { return back; }

    final boolean show(BoryaEntity who, Gear.ReceivedStack item) {
        if (!Received.may(who)) return false;
        received = item;
        return true;
    }

    final boolean queueReturn(BoryaEntity who, Gear.Back gift, boolean holdOnly) {
        if (holdOnly && !BringBack.may(who)) return false;
        returnNow(who);
        if (holdOnly || BringBack.may(who)) {
            back = new Gear.Back(gift.what().copy(), gift.offFrom(), gift.mark2(), gift.whenName());
            return true;
        }
        who.gear().giveBack(who, gift.what(), gift.offFrom());
        who.answer2(Gear.notCan(gift.what()), gift.offFrom(), gift.mark2());
        return false;
    }

    final void returnNow(BoryaEntity who) {
        if (back == null) return;
        who.gear().giveBack(who, back.what(), back.offFrom());
        back = null;
    }

    final void returnAlongOld(BoryaEntity who) {
        Gear.Back previous = back;
        if (previous == null) return;
        returnNow(who);
        who.answer2(Gear.notCan(previous.what()), previous.offFrom(), previous.mark2());
    }
}
