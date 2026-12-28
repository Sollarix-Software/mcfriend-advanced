package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.MinePreparation.Supply;
import net.donila.friend.wheel.Wheel;

/** Shared server-side order flow. World, recipe and inventory APIs live in MinePort. */
public final class MinePrep implements Task {
    static final int RANK = 13;
    private int trip = -1;
    private long sent;

    public static void prepare(BoryaEntity who, UUID owner, OwnMine.Goal goal) {
        if (who.ownMine().preparing()) return;
        proceed(who, owner, goal);
    }

    private static boolean visit(BoryaEntity who, UUID owner, OwnMine.Goal goal, Supply wanted) {
        if (!MinePort.plan(who, owner, goal, wanted)) return false;
        who.bubble().say2(wanted == Supply.FOOD ? "Возьму еды в дорогу!" : "Зайду за припасами для шахты!");
        return true;
    }

    private static void proceed(BoryaEntity who, UUID owner, OwnMine.Goal goal) {
        OwnMine mine = who.ownMine();
        if (!MinePort.valid(who, owner) || !Wheel.inMineCannot(who).isEmpty()) {
            mine.clearPreparation();
            return;
        }
        long now = MinePort.now(who);
        if (goal == OwnMine.Goal.TOP && !OwnMine.hasIronMiningPick(who)) {
            refuse(who, "Мне нужна каменная кирка, чтобы добыть железо.");
            return;
        }
        if (goal == OwnMine.Goal.DIAMOND && Pickaxe.tierPickaxe() < 3) {
            refuse(who, "Я ещё не умею работать железной киркой.");
            return;
        }
        if (MinePort.raining(who)) {
            mine.afterRain(owner, now, goal);
            MinePort.announce(who, owner, true);
            return;
        }
        if (!HimselfIntoMine.existsFood(who)) {
            if (!visit(who, owner, goal, Supply.FOOD)) refuse(who, "Дай еды в дорогу, без неё в шахту не пойду.");
            return;
        }
        if (goal == OwnMine.Goal.DIAMOND && !OwnMine.hasDiamondMiningPick(who)) {
            if (!OwnMine.canCraftIronPickaxe(who)) {
                refuse(who, "Для алмазов нужна железная кирка или хотя бы 3 слитка железа дома.");
            } else if (IronThings.ingotByHim(who) >= 3) {
                mine.waitForPickaxe(owner, now, goal);
                who.bubble().say2("Сейчас сделаю железную кирку и пойду за алмазами!");
            } else if (!visit(who, owner, goal, Supply.IRON)) {
                refuse(who, "Не могу забрать железо из дома.");
            }
            return;
        }
        if (!OwnMine.prepareTorchesFromBag(who)) {
            if (visit(who, owner, goal, Supply.TORCH)) return;
            if (MinePort.near(who, owner)) mine.ask(who, owner, now, goal);
            else refuse(who, OwnMine.NEED_TORCHES);
            return;
        }
        mine.clearPreparation();
        Wheel.inMineIWillGo(who, owner, now, goal);
        MinePort.announce(who, owner, false);
    }

    private static void refuse(BoryaEntity who, String message) {
        who.ownMine().clearPreparation();
        who.bubble().say2(message);
    }

    static void update(BoryaEntity who) {
        OwnMine mine = who.ownMine();
        if (!mine.preparing()) return;
        UUID owner = mine.requester;
        long elapsed = MinePort.now(who) - mine.since;
        if (mine.inTrip() || !MinePort.valid(who, owner)) {
            mine.clearPreparation();
            return;
        }
        if (mine.waitRain()) {
            if (elapsed > 24000L) mine.clearPreparation();
            else if (!MinePort.raining(who) && Wheel.inMineCannot(who).isEmpty()) proceed(who, owner, mine.goal);
        } else if (mine.awaitingPickaxe()) {
            if (elapsed > 6000L) refuse(who, "Не вышло сделать железную кирку… За алмазами пока не пойду.");
            else if (OwnMine.hasDiamondMiningPick(who) && Wheel.inMineCannot(who).isEmpty()) proceed(who, owner, mine.goal);
        } else if (mine.requestingTorches()) {
            if (elapsed >= 500L || !MinePort.near(who, owner)) refuse(who, OwnMine.NEED_TORCHES);
            else if (OwnMine.carriedTorchCount(who) > mine.previous && OwnMine.carriedTorchCount(who) >= 4)
                proceed(who, owner, mine.goal);
        } else if (elapsed >= 240L) arrive(who, false);
    }

    static void answer(BoryaEntity who, UUID player, boolean give) {
        OwnMine mine = who.ownMine();
        if (!mine.requestingTorches() || !mine.ownsPreparation(player) || !MinePort.valid(who, player)
                || !MinePort.near(who, player) || MinePort.now(who) - mine.since >= 500L) return;
        if (!give) {
            refuse(who, OwnMine.NEED_TORCHES);
            return;
        }
        MinePort.donate(who, player);
        if (OwnMine.carriedTorchCount(who) >= 4) proceed(who, player, mine.goal);
        else mine.ask(who, player, MinePort.now(who), mine.goal);
    }

    static void arrive(BoryaEntity who, boolean reached) {
        OwnMine mine = who.ownMine();
        if (!mine.fetchingTorches()) return;
        if (!MinePort.valid(who, mine.requester) || !Wheel.inMineCannot(who).isEmpty()) {
            mine.clearPreparation();
            return;
        }
        if (reached && !MinePort.raining(who)) MinePort.collect(who);
        proceed(who, mine.requester, mine.goal);
    }

    @Override public String name() { return "подготовка к шахте"; }
    @Override public String doing() { return "готовится к шахте"; }
    @Override public int rank() { return RANK; }
    @Override public boolean claims(BoryaEntity who) {
        return !done(who) && !who.isSleeping() && !who.inFaint() && !who.perished() && !who.ordered();
    }
    @Override public void begin(BoryaEntity who) { trip = -1; sent = -100; }

    @Override public void tick(BoryaEntity who) {
        OwnMine mine = who.ownMine();
        if (done(who)) return;
        if (!MinePort.valid(who, mine.requester)) {
            mine.clearPreparation();
            return;
        }
        if (mine.requestingTorches()) {
            if (who.goalsMove() != null) who.stop();
            MinePort.look(who, mine.requester);
            return;
        }
        long now = MinePort.now(who);
        boolean reached = MinePort.reached(who);
        if (reached || now - mine.since >= 240L) {
            who.stop();
            arrive(who, reached);
        } else if ((who.trip() != trip || who.goalsMove() == null) && now - sent >= 20) {
            who.hurry(true);
            who.sendTo(mine.torchChest());
            trip = who.trip();
            sent = now;
        }
    }

    @Override public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
    }

    @Override public boolean done(BoryaEntity who) {
        return !who.ownMine().fetchingTorches() && !who.ownMine().requestingTorches();
    }
}
