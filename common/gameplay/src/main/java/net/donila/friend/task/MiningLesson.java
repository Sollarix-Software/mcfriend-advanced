package net.donila.friend.task;

import java.util.Collections;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** First mining lesson, including deferred window delivery on interruption. */
abstract class MiningLesson<U,V> implements Task {
    abstract boolean grounded(BoryaEntity who);
    abstract U student(BoryaEntity who);
    abstract void equip(BoryaEntity who);
    abstract void look(BoryaEntity who);
    abstract void celebrate(BoryaEntity who);
    abstract void putAway(BoryaEntity who);
    abstract boolean supportsWindow();
    abstract void open();
    private enum Step { TOOK_OUT, SAY }
    Step step2 = Step.TOOK_OUT;
    U you;
    int with;
    boolean ended;
    boolean learned;
    boolean window;
    V hand;

    @Override
    public String name() {
        return "учится копать";
    }

    @Override
    public String doing() {
        return this.step2 == Step.TOOK_OUT ? "достаёт кирку хозяйки" : "научился копать";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        } else if (Pickaxe.timeToLearns() && ErrandWorld.server(who)) {
            return Pickaxe.inPlace(MinePort.server(who), who, Pickaxe.you(MinePort.server(who), who, 20.0)) && Underground.free(who) && !who.bubble().say() && grounded(who) && !ErrandWorld.wet(who);
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.step2 = Step.TOOK_OUT;
        this.with = ErrandWorld.age(who);
        this.ended = false;
        this.learned = false;
        this.window = false;
        this.you = ErrandWorld.server(who) ? student(who) : null;
        who.stop();
        equip(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended) {
            if (ErrandWorld.age(who) - this.with > 600) {
                this.ended = true;
            } else {
                look(who);
                if (this.step2 == Step.TOOK_OUT) {
                    if (ErrandWorld.age(who) - this.with >= 15) {
                        this.learned2(who);
                    }
                } else {
                    if (!who.bubble().my(this)) {
                        this.opensWindow(who);
                        this.ended = true;
                    }
                }
            }
        }
    }

    private void learned2(BoryaEntity who) {
        this.step2 = Step.SAY;
        if (!Pickaxe.can()) {
            if (MineProgress.showWall() == null || MineProgress.showNode() == null) {
                MineProgress.show2(Collections.emptyList(), Collections.singletonList("к1"));
            }

            MineProgress.plusLevelN();
            if (supportsWindow()) {
                MineProgress.waitFirstDig();
            }
        }

        this.learned = true;
        celebrate(who);
        LearnsToDig.effect++;
        McFriend.LOGGER.info("Боря: учёба кирке — как новый уровень: искры, звук, строка «уровень шахты {}», зелёная надпись", MineProgress.levelN());
        McFriend.LOGGER
            .info(
                "Боря: учёба кирке — научился копать: «Деревянная кирка» открыта, уровень шахты {}, вместе {} мин, руды {}",
                new Object[]{MineProgress.levelN(), MineProgress.inPlaceInMine() / 1200L, MineProgress.oreLearns()}
            );
        if (!Remark.say2(who, Lines.MINE_LEARNED, this)) {
            this.opensWindow(who);
            this.ended = true;
        }
    }

    private void opensWindow(BoryaEntity who) {
        if (!this.window) {
            this.window = true;
            who.pickaxe().windowWait = false;
            open();
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        who.show2(false);
        Received.byTakeFromHand(who);
        putAway(who);
        if (this.learned && !this.window) {
            who.pickaxe().windowWait = true;
        }

        this.you = null;
        this.hand = null;
    }

}
