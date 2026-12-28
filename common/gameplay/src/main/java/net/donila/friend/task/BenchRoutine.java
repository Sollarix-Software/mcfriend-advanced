package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.talk.Remark;

abstract class BenchRoutine extends StationVisit {
    static final int KNOCK = 3;
    static final int BETWEEN = 7;
    static final int SHOW = 20;
    static final int PHRASE_WAIT = 200;
    final Workshop.Work work = new Workshop.Work();
    private final ArrayDeque<WoodenThings.Product> queue;
    final List<WoodenThings.Product> made = new ArrayList<>();
    private Step step2 = Step.GO;
    private int knock;
    private boolean show3;
    private Object phrase;
    private int phraseWait;
    boolean withoutPhrase;

    BenchRoutine(Workshop.Station station, List<? extends WoodenThings.Product> what) {
        super(station);
        queue = new ArrayDeque<>(what);
    }

    abstract boolean exists(HouseholdAccess.Area area);
    abstract void hit(BoryaEntity who, HouseholdAccess.Area area);
    abstract void finishedItem(BoryaEntity who, HouseholdAccess.Area area);
    abstract void readMain(BoryaEntity who);
    abstract void exchange(BoryaEntity who, int slot);

    WoodenThings.Product now2() { return queue.peek(); }
    Step step2() { return step2; }

    final boolean craft(BoryaEntity who, HouseholdAccess.Area area) {
        if (step2 != Step.READY && step2 != Step.NOT_LEFT_PLACE) {
            if (!exists(area)) {
                return this.notLeftPlace(who, "верстака нет");
            }

            if (who.answer3()) {
                return false;
            }

            switch (this.step2) {
                case GO:
                    if (approach(who, area)) {
                        this.step2 = Step.ALONG_RETURN;
                        this.tick2 = 0;
                    } else if (timedOut(who)) {
                        return this.notLeftPlace(who, "не дошёл до верстака");
                    }
                    break;
                case ALONG_RETURN:
                    if (faced(who)) {
                        this.step2 = Step.KNOCK;
                        this.tick2 = 0;
                        this.knock = 0;
                    }
                    break;
                case KNOCK:
                    Gaze.eye3(who, station.center);
                    if (this.tick2 % BETWEEN == 0 && this.knock < KNOCK) {
                        HouseholdAccess.swing(who);
                        hit(who, area);
                        this.knock++;
                    }

                    this.tick2++;
                    if (this.knock >= KNOCK && this.tick2 >= KNOCK * BETWEEN) {
                        WoodenThings.Product in = this.queue.peek();
                        work.product = in instanceof WoodenThings.Order
                            ? WoodenThings.withDoes(who, area.world, (WoodenThings.Order) in)
                            : IronThings.withDoes(who, area.world, (IronThings.ArmorPiece)in);
                        if (work.product.isEmpty()) {
                            return this.notLeftPlace(
                                who,
                                (
                                        in.tier() == WoodenThings.Tier.IRON
                                            ? "не хватило слитков, палок или досок на "
                                            : (in.tier() == WoodenThings.Tier.STONE ? "не хватило камня или палок на " : "не хватило дерева на ")
                                    )
                                    + in.displayName()
                            );
                        }

                        who.stockIron().recount();
                        show2(who);
                        work.made = work.product.copy();
                        work.remainder = who.stow(work.product);
                        finishedItem(who, area);
                        work.product = work.remainder = null;
                        McFriend.LOGGER.info("Боря: добыча — сделал {} у верстака {}", in.displayName(), PositionText.format(station.pos));
                        this.phrase = null;
                        this.phraseWait = 0;
                        if (!this.withoutPhrase && WoodenThings.youNearby(who) != null) {
                            Object sign = new Object();
                            if (announce(who, sign, in)) {
                                this.phrase = sign;
                            }
                        }

                        work.hand = LearnsToDig.whereHand(who);
                        this.step2 = Step.SHOW;
                        this.tick2 = 0;
                    }
                    break;
                case SHOW:
                    who.eyes().look2(work.hand, false);
                    this.tick2++;
                    boolean say = this.phrase != null && who.bubble().my(this.phrase);
                    if (say && who.bubble().whose() != this.phrase && ++this.phraseWait >= PHRASE_WAIT) {
                        McFriend.LOGGER.info("Боря: добыча — фраза про {} не дождалась очереди за {} с: не говорю", this.queue.peek().displayName(), 10);
                        this.phraseAway(who);
                        say = false;
                    }

                    if (this.tick2 >= SHOW && !say) {
                        this.phrase = null;
                        this.byTakeShow(who);
                        inPawBest(who);
                        if (this.queue.peek() instanceof IronThings.ArmorPiece) {
                            Gear.wearIt(who);
                        }

                        work.made = GiftAccess.empty();
                        this.made.add(this.queue.poll());
                        if (this.queue.isEmpty()) {
                            this.releaseGaze(who);
                            this.step2 = Step.READY;
                            return true;
                        }

                        this.step2 = Step.KNOCK;
                        this.tick2 = 0;
                        this.knock = 0;
                    }
            }

            return false;
        } else {
            return true;
        }
    }

    private boolean notLeftPlace(BoryaEntity who, String whySo) {
        this.whySo = whySo;
        this.step2 = Step.NOT_LEFT_PLACE;
        this.phraseAway(who);
        this.byTakeShow(who);
        this.releaseGaze(who);
        McFriend.LOGGER.info("Боря: добыча — за верстаком не вышло: {}", whySo);
        return true;
    }

    private boolean announce(BoryaEntity who, Object sign, WoodenThings.Product in) {
        long now = ErrandWorld.time(who);
        int index = in.tier() == WoodenThings.Tier.IRON ? 2 : in.tier() == WoodenThings.Tier.STONE ? 1 : 0;
        Workshop.Phrases phrases = new Workshop.Phrases();
        if (!phrases.lines.stream().allMatch(line -> line.equals(phrases.lines.get(index)) || who.said().may(line, now))) return false;
        if (!Remark.say2(who, phrases.lines.get(index), sign, Set.of(), Set.of(), Map.of("вещь", in.displayName()))) return false;
        phrases.lines.forEach(line -> {
            if (!line.equals(phrases.lines.get(index))) who.said().was(line, now);
        });
        return true;
    }

    private void inPawBest(BoryaEntity who) {
        readMain(who);
        int slot = BoryaSack.own2(work.made);
        if (!work.made.isEmpty() && !work.main.isEmpty() && slot >= 0 && BoryaSack.own2(work.main) == slot
                && BoryaSack.weightTool(work.made) > BoryaSack.weightTool(work.main)) {
            for (int i = 0; i < HouseholdAccess.size(who); i++) {
                if (GiftAccess.same(HouseholdAccess.stack(who, i), work.made)) {
                    exchange(who, i);
                    break;
                }
            }
        }
        work.main = null;
    }

    private void show2(BoryaEntity who) {
        if (!show3) work.wasLeft = GiftAccess.offhand(who).copy();
        GiftAccess.display(who, work.product);
        who.show2(true);
        show3 = true;
    }

    void byTakeShow(BoryaEntity who) {
        if (show3) {
            show3 = false;
            who.show2(false);
            GiftAccess.restore(who, work.wasLeft);
            work.wasLeft = GiftAccess.empty();
        }
    }

    private void phraseAway(BoryaEntity who) {
        if (this.phrase != null && who.bubble().my(this.phrase) && who.bubble().whose() != this.phrase) {
            who.bubble().breakOff(this.phrase);
        }

        this.phrase = null;
    }

    private void releaseGaze(BoryaEntity who) {
        Gaze.release2(who, work.hand);
        Gaze.release2(who, station.center);
        work.hand = null;
    }

    void throwName2(BoryaEntity who) {
        this.phraseAway(who);
        this.byTakeShow(who);
        this.releaseGaze(who);
        stop(who);
    }

    enum Step {
        GO,
        ALONG_RETURN,
        KNOCK,
        SHOW,
        READY,
        NOT_LEFT_PLACE;
    }
}
