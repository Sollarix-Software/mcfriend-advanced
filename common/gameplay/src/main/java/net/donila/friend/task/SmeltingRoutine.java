package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

abstract class SmeltingRoutine extends StationVisit {
    private Step step2 = Step.GO;

    SmeltingRoutine(Workshop.Station station) { super(station); }
    abstract void placed(Smeltery.Kiln area);
    abstract void pickedUp(BoryaEntity who, Smeltery.Kiln area);
    Step step2() { return step2; }
    boolean finished() { return step2 == Step.READY || step2 == Step.NOT_LEFT_PLACE; }

    static int toSmelt(int target, int ingots, int inFurnace, int available) {
        return Math.min(Math.max(0, target - ingots - inFurnace), available);
    }

    final boolean smelt(BoryaEntity who, Smeltery.Kiln area, Object whose) {
        if (!finished()) {
            IronStock emph = who.stockIron();
            if (area.block == null) {
                return this.ended(who, Step.NOT_LEFT_PLACE, "печки нет");
            }

            if (emph.debt() > 0) {
                return this.ended(who, Step.READY, "ты забрал из печки");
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
                        return this.ended(who, Step.NOT_LEFT_PLACE, "не дошёл до печки");
                    }
                    break;
                case ALONG_RETURN:
                    if (faced(who)) {
                        this.step2 = Step.PLACED;
                        this.tick2 = 0;
                    }
                    break;
                case PLACED:
                    Gaze.eye3(who, station.center);
                    emph.recount();
                    IronThings.Spread r2 = emph.spread(who, area.world);
                    int put = toSmelt(r2.onPrepGoals, r2.ingot, r2.inFurnace, r2.raw);
                    if (put > 0) {
                        if (emph.smelter2() == null) {
                            if (!Furnace.free(area.world, station.pos)) {
                                return this.ended(who, Step.NOT_LEFT_PLACE, "печка занята");
                            }

                            emph.began2(area.world, station.pos);
                        }

                        boolean grip2 = Furnace.heatIt(who, area.world, area.block, Furnace.ore(area.block) + put);
                        if (!grip2 && Furnace.fire(area.world, area.block) <= 0) {
                            if (emph.myInFurnace() <= 0) {
                                emph.ended();
                            }

                            return this.ended(who, Step.NOT_LEFT_PLACE, "топить нечем");
                        }

                        int lay = Furnace.placedOre(who, area.block, put);
                        emph.placedOre(area.world, lay);
                        HouseholdAccess.swing(who);
                        placed(area);
                        McFriend.LOGGER
                            .info(
                                "Боря: железо — положил в печку {} сырья {} (хотел {}), огня хватает: {}",
                                new Object[]{PositionText.format(station.pos), lay, put, grip2}
                            );
                    }

                    if (emph.smelter2() == null) {
                        return this.ended(who, Step.READY, "плавить нечего");
                    }

                    this.step2 = Step.STANDS;
                    this.tick2 = 0;
                    break;
                case STANDS:
                    Gaze.eye3(who, station.center);
                    this.tick2++;
                    if (this.tick2 == 30 && !emph.willSayFurnace()) {
                        emph.willSayFurnace(true);
                        Remark.say2(who, Lines.FURNACE_WAIT, whose);
                    }

                    if (this.tick2 % 10 != 0) {
                        return false;
                    }

                    if (emph.fuelTookAway() > 0) {
                        int was = Furnace.fire(area.world, area.block);
                        boolean grip2 = Furnace.heatIt(who, area.world, area.block, Furnace.ore(area.block));
                        boolean slippedUnder = Furnace.fire(area.world, area.block) > was;
                        if (slippedUnder) {
                            Remark.say2(who, Lines.FURNACE_FUEL, whose);
                            HouseholdAccess.swing(who);
                            if (grip2) {
                                emph.fuelSlippedUnder();
                            }
                        } else if (grip2) {
                            emph.fuelSlippedUnder();
                        } else if (Furnace.fire(area.world, area.block) <= 0) {
                            emph.debtBehindFuel();
                            return this.ended(who, Step.READY, "топливо забрали, топить нечем");
                        }
                    }

                    int ore = Furnace.ore(area.block);
                    int ready = Math.min(Furnace.ingot(area.block), emph.myInFurnace());
                    if (ore > 0 && Furnace.fire(area.world, area.block) <= 0 && !Furnace.heatIt(who, area.world, area.block, ore) && Furnace.fire(area.world, area.block) <= 0 && ready <= 0) {
                        return this.ended(who, Step.NOT_LEFT_PLACE, "огонь погас, топить нечем");
                    }

                    IronThings.Spread secondResult = emph.spread(who, area.world);
                    boolean grip = secondResult.firstWait > 0 && ready + secondResult.ingotUnderHerAcc >= secondResult.firstWait;
                    boolean all = ore <= 0 || emph.myInFurnace() <= ready;
                    if (ready > 0 && (grip || all)) {
                        int take = Furnace.takeIngot(who, area.block, ready);
                        emph.tookAwayIngot(area.world, take);
                        HouseholdAccess.swing(who);
                        pickedUp(who, area);
                        McFriend.LOGGER.info("Боря: железо — взял из печки {} слитков, в печке моего ещё {}", take, emph.myInFurnace());
                        return this.ended(who, Step.READY, "");
                    }

                    if (ready <= 0 && all) {
                        emph.ended();
                        return this.ended(who, Step.READY, "в печке моего нет");
                    }

                    if (secondResult.existsNow()) {
                        return this.ended(who, Step.READY, "");
                    }
            }

            return false;
        } else {
            return true;
        }
    }

    private boolean ended(BoryaEntity who, Step than, String whySo) {
        this.whySo = whySo;
        this.step2 = than;
        this.throwName2(who);
        if (!whySo.isEmpty()) {
            McFriend.LOGGER.info("Боря: железо — у печки {}: {}", PositionText.format(station.pos), whySo);
        }

        return true;
    }

    void throwName2(BoryaEntity who) {
        Gaze.release2(who, station.center);
        stop(who);
    }

    enum Step {
        GO,
        ALONG_RETURN,
        PLACED,
        STANDS,
        READY,
        NOT_LEFT_PLACE;
    }
}
