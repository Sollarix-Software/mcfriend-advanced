package net.donila.friend.task;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Training, requests for replacement tools and the reminder about a second bed. */
public abstract class PickaxeRoutine<P> {
    final Set<P> my = new HashSet<>();
    boolean windowWait;
    long brokeIn = -1L;
    boolean askedBehindDescent;
    abstract void expireShown(long now);
    abstract void recoverOffhand(BoryaEntity who);
    abstract void openLesson(BoryaEntity who);
    boolean wasMasterN;
    boolean willSayNoSecond;
    boolean afterLoaded = true;

    public void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % 20 != 0 || !ErrandWorld.server(who)) return;
        if (OpenSkills.mine() && !Pickaxe.can() && Pickaxe.inPlace(MinePort.server(who), who, Pickaxe.you(MinePort.server(who), who, 20.0))) {
            boolean was = Pickaxe.timeToLearns();
            long became = MineProgress.plusInPlace(20L);
            if (became % 1200L < 20L) {
                McFriend.LOGGER.info("Боря: учёба кирке — вместе в шахте {} мин, руд {} {}", new Object[]{became / 1200L, MineProgress.oreLearns().size(), MineProgress.oreLearns()});
            }
            if (!was && Pickaxe.timeToLearns()) {
                McFriend.LOGGER.info("Боря: учёба кирке — пора: вместе {} мин, руды {}", (became / 1200L), MineProgress.oreLearns());
            }
        }
        expireShown(MinePort.now(who));
        if (!who.mine().locked()) my.clear();
        askedPickaxe(who);
        noSecond(who);
        if (afterLoaded) {
            afterLoaded = false;
            if (!(who.tasks().current() instanceof Mines)) recoverOffhand(who);
        }
        if (windowWait && Underground.free(who) && !who.bubble().say()) openLesson(who);
    }

    private void askedPickaxe(BoryaEntity who) {
        this.wasMasterN = Pickaxe.existsMasterN(who);
        if (!who.mine().locked()) {
            this.askedBehindDescent = false;
        }
        if (this.brokeIn < 0L) {
            return;
        }
        if (who.existsPickaxe()) {
            this.brokeIn = -1L;
            return;
        }
        if (!Pickaxe.can() || !who.mine().locked() || this.askedBehindDescent || MinePort.now(who) - this.brokeIn < 1200L || !Underground.free(who) || who.bubble().say() || Pickaxe.you(MinePort.server(who), who, 24.0) == null) {
            return;
        }
        if (Remark.say2(who, Lines.MINE_GIVE_PICKAXE, null, Collections.emptySet(), Collections.emptySet(), Collections.singletonMap("кирка", Pickaxe.whichCan()))) {
            this.askedBehindDescent = true;
            McFriend.LOGGER.info("Боря: кирка сломалась минуту назад, новой нет — прошу у тебя ({})", Pickaxe.whichCan());
        }
    }

    private void noSecond(BoryaEntity who) {
        if (!who.mine().locked() || who.isSleeping() || !Sleep.youLayDown(MinePort.server(who), who)) {
            this.willSayNoSecond = false;
        } else if (!this.willSayNoSecond && Sleep.whereToLieDown(MinePort.server(who), who) == null && !who.bubble().say()) {
            this.willSayNoSecond = Remark.say2(who, Lines.DREAM_NO_SECOND, null);
            if (this.willSayNoSecond) {
                McFriend.LOGGER.info("Боря: сон в шахте — ты лёг, а второй кровати рядом нет");
            }
        }
    }
}
