package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

/** Shared staircase schedule. Block tags, reach, collision and tool wear stay in the adapter. */
abstract class StoneWork<W,P,U> extends Worksite<W,U> {
    enum Step { GO, DIG }
    abstract boolean ladderHome(W level, BoryaEntity who);
    abstract boolean ladderNearby(W level, BoryaEntity who);
    abstract void rememberStart(BoryaEntity who, boolean remember);
    abstract void announce(BoryaEntity who);
    abstract boolean safe(BoryaEntity who, W level, P pos);
    abstract boolean air(W level, P pos);
    abstract boolean stone(W level, P pos);
    abstract void clearCracks(BoryaEntity who, W level, P pos);
    abstract void exhaust(BoryaEntity who);
    abstract boolean occupied(W level, P pos);
    abstract boolean grounded(BoryaEntity who);
    abstract boolean reachable(BoryaEntity who, W level, P pos);
    abstract boolean breakBlock(BoryaEntity who, W level, P pos);
    abstract boolean youFar(BoryaEntity who);
    abstract void goSay(BoryaEntity who);
    abstract double distance(BoryaEntity who, P pos);
    abstract boolean send(BoryaEntity who, P pos);
    abstract P frozen(P pos);
    abstract String label(P pos);
    abstract boolean inRange(BoryaEntity who);
    abstract void leftBehind(BoryaEntity who);

    Step step2;
    P top;
    int step;
    final List<P> cell2 = new ArrayList<>();
    final List<P> stands2 = new ArrayList<>();
    int number;
    P goals2;
    P became;
    int trip = -1;
    P sentOff;
    int notLeftPlace;
    long goNotEarly;
    long stepWith;
    long diggingOutIn;
    int diggingOut;
    int stoneDiggingOut;
    int stoneWas;
    int must;
    long nearbyWillSayIn = -600L;

    @Override
    public boolean claims(BoryaEntity who) {
        if (ErrandWorld.server(who)
            && WoodenThings.mines2()
            && !who.ordered()
            && !who.isSleeping()
            && !ErrandWorld.wet(who)
            && !who.inFaint()
            && !who.angry()
            && Pickaxe.tierPickaxe() >= 1
            && who.existsPickaxe()) {
            WoodStock z2 = who.stockTree();
            if (who.home().home() == null) {
                this.you = z2.stoneNearby() ? nearbyPlayer(who) : null;
                return this.you != null;
            } else if (z2.digStone() <= 0) {
                return false;
            } else {
                Task now2 = who.tasks().current();
                if (now2 != null && !(now2 instanceof NothingToDo) && !(now2 instanceof HomeIdle)) {
                    return false;
                } else if (BlockStock.day(MinePort.server(who)) && !MinePort.raining(who) && !Sleep.youLayDown(MinePort.server(who), who) && !(who.meters().value("энергия") < 5.0)) {
                    this.you = null;
                    return true;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.number = 0;
        this.goals2 = null;
        this.became = null;
        this.trip = -1;
        this.sentOff = null;
        this.notLeftPlace = 0;
        this.goNotEarly = 0L;
        this.diggingOut = 0;
        this.stoneDiggingOut = 0;
        rememberStart(who, false);
        this.cell2.clear();
        this.stands2.clear();
        if (ErrandWorld.server(who)) {
            WoodStock var5 = who.stockTree();
            this.stepWith = MinePort.now(who);
            this.diggingOutIn = this.stepWith;
            this.stoneWas = WoodenThings.stoneByHim(who);
            int decided = var5.digStone();
            this.must = decided > 0 ? decided : WoodenThings.stoneOnPrep(WoodenThings.waitStone(WoodenThings.need2(who), this.stoneWas));
            var5.digStone(0);
            if (this.you != null && this.must <= 0) {
                McFriend.LOGGER.info("Боря: камень — рядом с тобой: камня уже хватает ({}), не копаю", this.stoneWas);
                var5.stoneNearbyGrip();
                this.ended = true;
            } else {
                who.building3(who.existsThanBuilding());
                who.digBehindBlock(true);
                if (this.you != null) {
                    if (!this.ladderNearby(world(who), who)) {
                        McFriend.LOGGER.info("Боря: камень — рядом с тобой до {} вниз камня нет, тут не копаю", 8);
                        var5.stoneNearbyEmpty();
                        this.ended = true;
                        return;
                    }

                    this.step2 = Step.DIG;
                    if (this.stepWith - this.nearbyWillSayIn >= 600L) {
                        this.nearbyWillSayIn = this.stepWith;
                        announce(who);
                    }
                } else {
                    if (!this.ladderHome(world(who), who)) {
                        this.ended = true;
                        return;
                    }

                    this.step2 = Step.GO;
                    rememberStart(who, true);
                }

                McFriend.LOGGER.info("Боря: камень — копаю {} камня, лесенка от {}, клеток в плане {}", must, top, cell2.size());
            }
        } else {
            this.ended = true;
        }
    }


    @Override
    public void tick(BoryaEntity who) {
        if (ended || !ErrandWorld.server(who)) return;
        W world3 = world(who);
        long now2 = MinePort.now(who);
        this.goSay(who);
        if (this.goals2 != null && !air(world3, this.goals2) && !safe(who, world3, goals2)) {
            McFriend.LOGGER.info("Боря: камень — клетку {} копать уже нельзя, кончаю", this.goals2);
            clearCracks(who, world3, goals2);
            this.ended = true;
            return;
        }
        if (this.goals2 == null) {
            if (!grounded(who)) {
                return;
            }
            if (this.grip(who)) {
                McFriend.LOGGER.info("Боря: камень — хватает: выкопал камня {}, у меня {}", this.stoneDiggingOut, WoodenThings.stoneByHim(who));
                if (this.you != null) {
                    who.stockTree().stoneNearbyGrip();
                }
                this.ended = true;
                return;
            }
            if (expired(step2 == Step.DIG, now2 - (step2 == Step.DIG ? diggingOutIn : stepWith))) {
                McFriend.LOGGER.info("Боря: камень — {} с без толку ({}), бросаю это место", ((now2 - Math.max(this.diggingOutIn, this.stepWith)) / 20L), (this.step2 == Step.GO ? "не дошёл" : "ни блока"));
                this.bad(who);
                this.ended = true;
                return;
            }
            while (this.number < this.cell2.size() && air(world3, this.cell2.get(this.number))) {
                ++this.number;
            }
            if (this.number >= this.cell2.size()) {
                McFriend.LOGGER.info("Боря: камень — лесенка {} кончилась: выкопал камня {}", this.top, this.stoneDiggingOut);
                exhaust(who);
                this.ended = true;
                return;
            }
            this.goals2 = this.cell2.get(this.number);
            this.became = this.stands2.get(this.number);
        }
        P b = goals2;
        if (occupied(world3, b)) return;
        if (grounded(who) && reachable(who, world3, b)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            if (this.step2 == Step.GO) {
                this.step2 = Step.DIG;
                this.diggingOutIn = now2;
            }
            who.digDoes();
            boolean stone2 = stone(world3, b);
            if (breakBlock(who, world3, b)) {
                diggingOut++;
                diggingOutIn = now2;
                goals2 = null;
                if (stone2) stoneDiggingOut++;
            }
        } else {
            alongWillReach(who, world3, became, now2);
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return ended || !ErrandWorld.server(who) || finishedForDay(who)
            || !who.existsPickaxe() && goals2 != null && stone(world(who), goals2)
            || ErrandWorld.rainingAbove(who) || you != null && (lostPlayer(who) || youFar(who));
    }

    private boolean grip(BoryaEntity who) {
        return this.stoneDiggingOut >= this.must || WoodenThings.waitStone(WoodenThings.need2(who), WoodenThings.stoneByHim(who)).isEmpty();
    }

    private void bad(BoryaEntity who) {
        if (this.you != null) {
            who.stockTree().stoneNearbyEmpty();
        } else {
            exhaust(who);
        }
    }

    private void alongWillReach(BoryaEntity who, W world3, P whereTo, long now2) {
        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        boolean went = this.sentOff == null || !this.sentOff.equals(whereTo);
        if ((!go2 || went) && now2 >= this.goNotEarly) {
            if (!go2 && !went && this.trip >= 0) {
                this.notLeftPlace++;
            }

            if (this.notLeftPlace >= 3) {
                McFriend.LOGGER.info("Боря: камень — до {} трижды не дошёл, бросаю это место", label(whereTo));
                this.bad(who);
                this.ended = true;
                return;
            }

            who.swimming(true);
            who.hurry(this.step2 == Step.GO && distance(who, whereTo) > 256.0);
            if (send(who, whereTo)) {
                this.trip = who.trip();
                this.sentOff = frozen(whereTo);
            } else {
                this.notLeftPlace++;
            }

            this.goNotEarly = now2 + 20L;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (this.goals2 != null) {
            clearCracks(who, world(who), goals2);
        }

        if (this.you != null && inRange(who) && this.youFar(who)) {
            leftBehind(who);
        }

        if (this.diggingOut > 0) {
            McFriend.LOGGER
                .info(
                    "Боря: камень — выкопал {} блоков, камня {}, у меня камня {}",
                    new Object[]{this.diggingOut, this.stoneDiggingOut, WoodenThings.stoneByHim(who)}
                );
        }

        who.hurry(false);
        who.building3(false);
        who.digBehindBlock(false);
        this.trip = -1;
        this.goals2 = null;
        this.you = null;
        this.step2 = null;
    }

}
