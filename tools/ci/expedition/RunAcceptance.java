package net.donila.friend.task;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.OwnMine.Expedition;
import net.donila.friend.task.OwnMine.Step;

/** Run production decisions with a deterministic world clock and simulated movement. */
public final class RunAcceptance extends ExpeditionRun<Void> {
    final BoryaEntity who = new BoryaEntity();
    final OwnMine mine = who.ownMine();
    final Expedition trip = new Expedition();
    String work;
    int descents;

    RunAcceptance() {
        who.pick = true;
        who.cargo.put("diamond", 6);
        trip.start(who.owner, 0, 1, true, true, false);
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    public String name() { return "test"; }
    public int rank() { return 1; }
    public boolean claims(BoryaEntity actor) { return true; }
    public void begin(BoryaEntity actor) {}
    public void end(BoryaEntity actor) {}
    public boolean done(BoryaEntity actor) { return ended; }
    public void tick(BoryaEntity actor) { advance(actor, null, mine, trip, false); }
    void illuminate(BoryaEntity actor, Void world, OwnMine sh) {}
    void guest(BoryaEntity actor, Void world, Expedition p) {}
    void guards(BoryaEntity actor, Void world, OwnMine sh, Expedition p) {}
    void place3(BoryaEntity actor, Void world, OwnMine sh, Expedition p) { p.step2 = Step.DOWN; }
    void down(BoryaEntity actor, Void world, OwnMine sh, Expedition p) { descents++; }
    void up(BoryaEntity actor, Void world, OwnMine sh, Expedition p) { p.step2 = Step.FROM_GIVE; }
    void home2(BoryaEntity actor, Void world, OwnMine sh, Expedition p, String reason) {
        p.returnFrom(sh.exists(), reason);
    }
    void stands2(BoryaEntity actor) {}
    void task2(BoryaEntity actor) {}
    boolean underground(BoryaEntity actor, Void world) { return actor.underground; }
    void endedMines(BoryaEntity actor, Void world, Expedition p, String reason) { work = reason; }

    private void run() {
        tick(who);
        check(descents == 1 && !trip.diggingOut(2, Underground.Ore.COAL), "wrong ore");
        check(trip.diggingOut(2, Underground.Ore.DIAMOND), "diamond");
        advance(who, null, mine, trip, true);
        check(descents == 2, "finish active vein first");
        tick(who);
        check(trip.step2 == Step.FROM_GIVE && "норма".equals(trip.throwName), "surface after quota");
        who.distance = 12;
        tick(who);
        check(who.walks == 1 && !mine.finished, "approach requester");
        who.distance = 8;
        tick(who);
        OreForYou delivery = new OreForYou();
        check(mine.finished && who.follow && delivery.claims(who), "hand-off and follow");
        delivery.begin(who);
        delivery.tick(who);
        check(who.walks == 2 && who.given == 0, "walk closer");
        who.distance = 2;
        delivery.tick(who);
        delivery.tick(who);
        check(who.given == 5 && who.cargo.get("diamond") == 1, "reserve and single delivery");
    }

    public static void main(String[] args) {
        RunAcceptance sample = new RunAcceptance();
        tallyOre(sample.who, 12, "0, 12, 0", Underground.Ore.DIAMOND);
        check(sample.trip.all2() == 0, "ignore mining outside a trip");
        sample.mine.active = sample.trip;
        tallyOre(sample.who, 12, "0, 12, 0", Underground.Ore.COAL);
        check(sample.trip.all2() == 0, "ignore unwanted ore");
        tallyOre(sample.who, 12, "0, 12, 0", Underground.Ore.DIAMOND);
        check(sample.trip.mines[2] == 1, "ore added to the current expedition");
        check(veinNear(java.util.Arrays.asList(17, 16), d -> d * d)
            && !veinNear(java.util.Collections.singleton(17), d -> d * d), "vein range");
        new RunAcceptance().run();
        RunAcceptance t = new RunAcceptance();
        t.who.hunger = 1;
        t.tick(t.who);
        check(t.descents == 0, "wait for food");
        t.who.now = 600;
        t.tick(t.who);
        check("голоден".equals(t.trip.throwName), "food timeout");
        t = new RunAcceptance();
        t.who.health = 10;
        t.advance(t.who, null, t.mine, t.trip, true);
        check("мало здоровья".equals(t.trip.throwName), "injury overrides mining");
        t = new RunAcceptance();
        t.workVein(t.who, null, t.trip, new Mines(), 4801);
        check("долго".equals(t.work), "vein timeout");
        t.who.full = true;
        t.workVein(t.who, null, t.trip, new Mines(), 1);
        check("мешок полон".equals(t.trip.throwName), "full bag");
        t = new RunAcceptance();
        finish(t.who, null, t.mine, t.trip, t);
        check(t.who.pickaxe().released && t.trip.step2 == Step.UP, "stop and release vein");
        t.tick(t.who);
        t.who.online = false;
        t.tick(t.who);
        check(t.trip.step2 == Step.AT_MET && t.trip.notEarly == 100 && !t.mine.finished, "wait without home");
        t = new RunAcceptance();
        t.trip.step2 = Step.FROM_GIVE;
        t.who.distance = 30;
        t.who.house = true;
        t.tick(t.who);
        t.who.now = 1801;
        t.tick(t.who);
        check(t.mine.finished && t.mine.resume && t.who.given == 0, "home fallback");
        t = new RunAcceptance();
        OreForYou delivery = new OreForYou();
        OreForYou.pressed(t.who, UUID.randomUUID());
        check(!delivery.claims(t.who), "foreign request");
        OreForYou.pressed(t.who, t.who.owner);
        delivery.begin(t.who);
        t.who.online = false;
        delivery.tick(t.who);
        check(delivery.done(t.who) && t.who.given == 0, "recipient left before hand-off");
        System.out.println("CI_EXPEDITION_RUN_OK");
    }
}

final class OreForYou extends OreDelivery<String> {
    static boolean approach(BoryaEntity who, UUID owner, Parcel parcel) { who.walks++; return true; }
    static void pressed(BoryaEntity who, UUID owner) {
        who.pickaxe().oreYouDatWhomDat = owner;
        who.pickaxe().oreYouDatIn = who.now;
    }
    Map<String, Integer> cargo(BoryaEntity who) { return who.cargo; }
    int reserve(BoryaEntity who, Map<String, Integer> items) {
        items.put("diamond", items.get("diamond") - 1);
        return 1;
    }
    int give(BoryaEntity who, UUID owner, String item, int amount) {
        int count = Math.min(2, amount);
        who.cargo.put(item, who.cargo.get(item) - count);
        who.given += count;
        return count;
    }
    void release(BoryaEntity who, UUID owner) {}
}
