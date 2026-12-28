package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.OwnMine.Goal;

/** Exercise the shared task against deterministic weather, owner presence and inventory events. */
public final class PreparationAcceptance {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        BoryaEntity who = new BoryaEntity();
        MinePrep prep = new MinePrep();
        OwnMine order = who.ownMine();
        who.rain = who.homeFood = who.homeIron = true;
        MinePrep.prepare(who, UUID.randomUUID(), Goal.TOP);
        check(!order.preparing(), "foreign order");
        MinePrep.prepare(who, who.owner, Goal.DIAMOND);
        check(order.waitRain() && who.visits == 0, "rain");
        who.rain = false;
        MinePrep.update(who);
        check(prep.claims(who), "food visit");
        prep.tick(who);
        check(who.food && order.fetchingTorches(), "iron visit");
        prep.tick(who);
        check(order.awaitingPickaxe() && who.iron == 3 && prep.done(who), "pickaxe wait");
        who.pick = true;
        MinePrep.update(who);
        check(order.requestingTorches() && order.goal == Goal.DIAMOND, "lost goal");
        who.donation = 2;
        MinePrep.answer(who, UUID.randomUUID(), true);
        check(who.donation == 2, "foreign donation");
        MinePrep.answer(who, who.owner, true);
        check(who.torches == 2 && order.requestingTorches(), "partial gift");
        who.torches += 2;
        MinePrep.update(who);
        check(who.departed == Goal.DIAMOND && who.visits == 2, "pickup did not resume");

        who = new BoryaEntity();
        who.food = true;
        MinePrep.prepare(who, who.owner, Goal.ALL);
        MinePrep.answer(who, who.owner, false);
        check(!who.ownMine().preparing() && who.departed == null, "refusal");
        MinePrep.prepare(who, who.owner, Goal.ALL);
        who.now = 500;
        who.donation = 10;
        MinePrep.answer(who, who.owner, true);
        MinePrep.update(who);
        check(!who.ownMine().preparing() && who.donation == 10, "late donation");
        who.homeIron = true;
        MinePrep.prepare(who, who.owner, Goal.DIAMOND);
        who.online = false;
        prep.tick(who);
        check(!who.ownMine().preparing() && who.visits == 0, "offline owner");
        who.online = true;
        who.iron = 3;
        MinePrep.prepare(who, who.owner, Goal.DIAMOND);
        who.now += 6001;
        MinePrep.update(who);
        check(!who.ownMine().preparing(), "pickaxe timeout");
        System.out.println("CI_MINE_PREPARATION_OK");
    }
}
