package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Lifecycle of one ore vein, both beside the player and on a solo expedition. */
abstract class OreExtraction<P, V> implements Task {
    enum Step { GO, SAY }

    abstract boolean startVein(BoryaEntity who, Pickaxe toward);
    abstract void say(BoryaEntity who);
    abstract void towardVein(BoryaEntity who, Pickaxe toward);
    abstract boolean stillOre(BoryaEntity who, P position, Underground.Ore ore);
    abstract P nextBlock(BoryaEntity who, P last);
    abstract void clearCracks(BoryaEntity who, P position);
    abstract void releaseGaze(BoryaEntity who, V hand);

    static int weight(Underground.Ore which) {
        switch (which) {
            case COAL: return 1;
            case IRON: case RED: return 2;
            case LAPIS: case GOLD: return 3;
            case DIAMOND: case EMERALD: return 6;
            default: throw new IllegalArgumentException(which.name());
        }
    }

    static int absentTicks(boolean solo, boolean nearby, int elapsed) {
        return solo || nearby ? 0 : elapsed + 1;
    }

    Step step2 = Step.GO;
    boolean building;
    int interference;
    boolean digOreCrude;
    boolean ended;
    P goals2;
    P place3;
    int towardGoalsWith;
    int sentOffIn = -1073741824;
    int trip = -1;
    P sentOffWhereTo;
    double nearest = Double.MAX_VALUE;
    P screen;
    final Set<Long> wasThere = new HashSet<Long>();
    P towardPlace;
    P withHand;
    boolean onFootSentOff;
    final Set<Long> onFootNo = new HashSet<Long>();
    P onFootNoFromWhere;
    int shiftN;
    Boolean wentOnFoot;
    P beat2;
    V hand;

    @Override public String name() { return "добывает руду"; }
    @Override public int rank() { return 11; }
    @Override public String doing() {
        if (step2 == Step.SAY) return "глядит на вещь в руке";
        return beat2 != null ? "копает руду" : building ? "строит к руде" : "идёт к руде";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !ended;
        if (!ErrandWorld.server(who) || !Underground.free(who) || ErrandWorld.wet(who) || ErrandWorld.riding(who)) return false;
        if (who.ownMine().inTrip()) {
            return false;
        }
        if (!MineProgress.firstDigMay()) {
            if (ErrandWorld.age(who) % 200 == 0) {
                McFriend.LOGGER.info("Боря: добыча — первый раз жду, пока ты не вернёшься в игру из окна шахты");
            }
            return false;
        }
        Pickaxe toward = who.pickaxe();
        if (returningHome(who, toward)) {
            if (toward.oreVein != null) toward.throwName2(MinePort.server(who), "ты сказал идти домой");
            return false;
        }
        if (toward.oreVein != null && !toward.dugTo2(MinePort.server(who), who)) {
            toward.noAvailableOre(MinePort.server(who));
        }
        if (toward.oreVein != null) {
            return true;
        }
        return toward.found(MinePort.server(who), who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.step2 = Step.GO;
        this.goals2 = null;
        this.place3 = null;
        this.building = false;
        this.beat2 = null;
        this.trip = -1;
        this.towardPlace = null;
        this.withHand = null;
        this.onFootSentOff = false;
        this.onFootNo.clear();
        this.onFootNoFromWhere = null;
        this.shiftN = 0;
        this.wentOnFoot = null;
        this.wasThere.clear();
        this.screen = null;
        this.sentOffIn = -1073741824;
        this.hand = null;
        if (!ErrandWorld.server(who)) {
            this.ended = true;
            return;
        }
        Pickaxe toward = who.pickaxe();
        who.building3(true);
        if (toward.oreVein == null) {
            if (!startVein(who, toward)) {
                this.ended = true;
                return;
            }
            MineProgress.firstDigWas();
        }
    }

    private static boolean returningHome(BoryaEntity who, Pickaxe pickaxe) {
        return !pickaxe.self() && who.homeAlongButton() && who.inPathHome();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.ended || !ErrandWorld.server(who)) {
            return;
        }
        Pickaxe toward = who.pickaxe();
        if (returningHome(who, toward)) {
            if (toward.oreVein != null) toward.throwName2(MinePort.server(who), "ты сказал идти домой");
            this.ended = true;
            return;
        }
        if (this.step2 == Step.SAY) {
            this.say(who);
            return;
        }
        Pickaxe.Vein oreVein = toward.oreVein;
        if (oreVein == null) {
            this.ended = true;
            return;
        }
        ++oreVein.tick2;
        boolean self = toward.self();
        if (Tiredness.tired(who)) {
            if (!self) {
                Remark.say2(who, Lines.MINE_TIRED, null);
            }
            McFriend.LOGGER.info("Боря: добыча — устал посреди жилы, бросаю");
            toward.throwName2(MinePort.server(who), "устал");
            this.ended = true;
            return;
        }
        oreVein.withoutYouDat = absentTicks(self, !self && Pickaxe.you(MinePort.server(who), who, 24.0) != null, oreVein.withoutYouDat);
        if (oreVein.withoutYouDat > 600) {
            McFriend.LOGGER.info("Боря: добыча — ты дальше {} бл, без тебя копаю уже 30 с, хватит; осталось блоков {}", 24, toward.remained(MinePort.server(who)));
            toward.throwName2(MinePort.server(who), "ты ушёл, 30 секунд");
            this.ended = true;
            return;
        }
        if (oreVein.block2.stream().anyMatch(b -> who.underGround().youBreaksOreVein(b))) {
            McFriend.LOGGER.info("Боря: добыча — ты ломаешь эту жилу, ухожу");
            toward.throwName2(MinePort.server(who), "ты её ломаешь");
            this.ended = true;
            return;
        }
        if (!Pickaxe.existsThan(who, oreVein.ore())) {
            McFriend.LOGGER.info("Боря: добыча — кирки нет, жилу бросаю");
            toward.throwName2(MinePort.server(who), "кирки нет");
            this.ended = true;
            return;
        }
        if (this.goals2 == null || !stillOre(who, this.goals2, oreVein.which)) {
            if (beat2 != null) clearCracks(who, beat2);
            this.goals2 = nextBlock(who, goals2);
            this.place3 = null;
            this.building = false;
            this.interference = 0;
            this.towardGoalsWith = ErrandWorld.age(who);
            this.nearest = Double.MAX_VALUE;
            this.shiftN = 0;
            this.wentOnFoot = null;
            this.wasThere.clear();
            this.screen = null;
            this.sentOffWhereTo = null;
            this.beat2 = null;
            if (this.goals2 == null) {
                McFriend.LOGGER.info("Боря: добыча — жила кончилась, добыл блоков {}", oreVein.mines);
                toward.dugTo(MinePort.server(who));
                this.ended = true;
                return;
            }
        }
        towardVein(who, toward);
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
        if (beat2 != null && ErrandWorld.server(who)) clearCracks(who, beat2);
        Pickaxe.byTakeShow(who);
        if (this.hand != null) {
            releaseGaze(who, hand);
        }
        who.building3(false);
        who.onFoot(false);
        if (this.digOreCrude) {
            who.digBehindBlock(false);
            this.digOreCrude = false;
        }
        this.goals2 = null;
        this.place3 = null;
        this.building = false;
        this.beat2 = null;
        this.hand = null;
        this.trip = -1;
    }

}
