package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.task.OwnMine.Expedition;
import net.donila.friend.task.OwnMine.Step;

/** Server-side expedition controller. The terrain and movement operations depend on the world API. */
abstract class ExpeditionRun<W> implements Task {
    static void tallyOre(BoryaEntity who, int height, String position, Underground.Ore which) {
        OwnMine.Expedition trip = who.ownMine().trip();
        if (trip == null) return;
        int belt = OwnMine.belt(height);
        boolean counted = trip.diggingOut(belt, which);
        net.donila.friend.McFriend.LOGGER.info(
            "Боря: своя шахта — выкопал {} в {} (пояс {}: {} из {}{}); всего {} из {}",
            new Object[]{which.mark, position, belt + 1, trip.mines[belt], trip.share2[belt],
                counted ? "" : ", сверх счёта", trip.all2(), trip.norm});
    }

    static <A> boolean veinNear(Iterable<A> positions, java.util.function.ToDoubleFunction<A> distance) {
        for (A position : positions) if (distance.applyAsDouble(position) <= 256.0) return true;
        return false;
    }

    int empty;
    boolean ended;
    String what = "";
    private long hungerWith = -1L;
    long carryWith = -1L;
    long carryTrip = -1L;
    final Parcel towardYouDat = new Parcel();

    abstract void illuminate(BoryaEntity who, W world, OwnMine mine);
    abstract void guest(BoryaEntity who, W world, Expedition trip);
    abstract void guards(BoryaEntity who, W world, OwnMine mine, Expedition trip);
    abstract void place3(BoryaEntity who, W world, OwnMine mine, Expedition trip);
    abstract void down(BoryaEntity who, W world, OwnMine mine, Expedition trip);
    abstract void up(BoryaEntity who, W world, OwnMine mine, Expedition trip);
    abstract void home2(BoryaEntity who, W world, OwnMine mine, Expedition trip, String reason);
    abstract void stands2(BoryaEntity who);
    abstract void task2(BoryaEntity who);
    abstract boolean underground(BoryaEntity who, W world);

    abstract void endedMines(BoryaEntity who, W world, Expedition trip, String reason);

    static <W> void finish(BoryaEntity who, W world, OwnMine mine, Expedition trip, ExpeditionRun<W> active) {
        if (active == null) trip.returnFrom(mine.exists(), "хватит");
        else active.home2(who, world, mine, trip, "хватит");
        who.pickaxe().releaseVein();
        who.bubble().say2(trip.step2 == Step.UP
            ? "Сворачиваюсь. Выбираюсь наверх с добычей!"
            : "Ладно, заканчиваю вылазку.");
    }

    final void workVein(BoryaEntity who, W world, Expedition trip, Mines vein, int elapsed) {
        if (Excess.packed(who) && Excess.tossed(who).isEmpty()) {
            trip.throwName = "мешок полон";
            endedMines(who, world, trip, trip.throwName);
            return;
        }
        int before = trip.all2();
        vein.tick(who);
        what = vein.doing();
        task2(who);
        if (trip.all2() > before) empty = 0;
        if (vein.done(who)) endedMines(who, world, trip, null);
        else if (elapsed > 4800) endedMines(who, world, trip, "долго");
    }

    final void advance(BoryaEntity who, W world, OwnMine mine, Expedition trip, boolean mining) {
        long now = MinePort.now(who);
        if (trip.step2 == Step.DOWN && trip.throwName.isEmpty()) {
            illuminate(who, world, mine);
            guest(who, world, trip);
            guards(who, world, mine, trip);
        }
        if (trip.outbound()) {
            String reason = reasonToReturn(who, world, trip, now);
            if (reason != null && !(mining && ("норма".equals(reason) || "20 минут".equals(reason)))) {
                home2(who, world, mine, trip, reason);
            } else if (reason == null && hungerWith >= 0L) {
                stands2(who);
                what = "хочет есть, в шахту пока не идёт";
                task2(who);
                return;
            }
        }
        switch (trip.step2) {
            case PLACE: place3(who, world, mine, trip); break;
            case DOWN: down(who, world, mine, trip); break;
            case UP: up(who, world, mine, trip); break;
            case FROM_GIVE:
            case AT_MET: deliver(who, mine, trip, now); break;
        }
    }

    private String reasonToReturn(BoryaEntity who, W world, Expedition trip, long now) {
        if (!trip.throwName.isEmpty()) return trip.throwName;
        if (trip.gathered()) return "норма";
        if (now - trip.began >= 24000L) return "20 минут";
        if (Tiredness.tired(who)) return "устал";
        if (!who.existsPickaxe() || trip.goal() == OwnMine.Goal.DIAMOND && !OwnMine.hasDiamondMiningPick(who))
            return "нет кирки";
        boolean hungry = who.meters().value("сытость") < 3.0;
        if (hungry && underground(who, world)) return "голоден";
        if (hungry && !HimselfIntoMine.existsFood(who)) {
            if (hungerWith < 0L) hungerWith = now;
            if (now - hungerWith >= 600L) return "голоден";
        } else {
            hungerWith = -1L;
        }
        return who.getHealth() <= who.getMaxHealth() / 2.0F ? "мало здоровья" : null;
    }

    private void deliver(BoryaEntity who, OwnMine mine, Expedition trip, long now) {
        what = "несёт руду";
        boolean ore = !who.pickaxe().own2(who).isEmpty();
        double distance = MinePort.recipientDistance(who, trip.whose);
        boolean nearby = distance <= 60.0;
        if (ore && nearby && distance > 8.0) {
            if (carryWith < 0L) {
                carryWith = now;
                carryTrip = trip.began;
                towardYouDat.reset();
            }
            if (now - carryWith <= 1800L) {
                who.onFoot(false);
                OreForYou.approach(who, MinePort.player(who, trip.whose), towardYouDat);
                return;
            }
            nearby = false;
        }
        stands2(who);
        if (towardYouDat.go2(who)) who.stop();
        carryWith = -1L;
        if (nearby) {
            if (ore) OreForYou.pressed(who, MinePort.player(who, trip.whose));
            if (trip.behindMe && !who.mine().cannotBehindByYou()) who.flip("ходить за мной", true);
            mine.ended(false);
        } else if (ore && who.home().home() == null) {
            trip.step2 = Step.AT_MET;
            trip.notEarly = now + 100L;
        } else {
            mine.ended(trip.behindMe);
        }
        ended = true;
    }
}
