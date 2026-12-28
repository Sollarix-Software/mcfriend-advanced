package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public abstract class HomeDefence<M, P, V, U, W, R, D> extends EscapeRoute<M, P, V, U, W, R> {
    void runHome(BoryaEntity who) {
        W world3 = server(who);
        if (mineRun(who, world3, this.mob)) {
            this.ended(who);
        } else {
            if (!this.roomChoice && this.home.contains(here(who)) && !who.willCloseBehindSelf()) {
                this.roomChoice = true;
                Set<P> room = this.roomWhere(here(who));
                if (this.whereTo != null && !room.contains(this.whereTo)) {
                    P hereTo = middle(room);
                    McFriend.LOGGER.info("Боря: вошёл, дверь за собой закрыл — вглубь не иду, встану в {}", location(hereTo));
                    this.sentOff2(who, hereTo);
                }
            }

            if (!this.home.contains(here(who))
                || this.go2(who) && this.whereTo != null && (!(distanceToCell(who, this.whereTo) <= 1.0) || who.willCloseBehindSelf())) {
                if (!this.selfHome || this.go2(who) && this.tick2 <= 600) {
                    if (!this.go2(who) || this.tick2 > 600) {
                        McFriend.LOGGER.info("Боря: до дома не добежал — дальше");
                        mineFailed(who, this.whereTo);
                        this.homeNotTrustsTo = time(who) + 1200L;
                        this.run(who, this.fearN(who, owner(who, 32.0)), null);
                    }
                } else {
                    McFriend.LOGGER.info("Боря: сам до дома не дошёл — дальше как было");
                    this.ended(who);
                }
            } else if (this.selfHome) {
                McFriend.LOGGER.info("Боря: сам добежал домой");
                this.ended(who);
            } else {
                this.closesDoor = true;
                this.inHome(who);
            }
        }
    }

    void inHome(BoryaEntity who) {
        this.onPrepStep(Step.HOME);
        this.tick2 = 0;
        if (this.go2(who)) {
            who.stop();
        }

        who.runsAway(false);
        who.withoutShovel(false);
        this.moanWas = memory(who).moanIn();
        this.opening = null;
        this.homeWhereTo = null;
    }

    void home2(BoryaEntity who) {
        if (!this.dangerousHome(who) && !this.closesIf(who)) {
            EnemyMemory<M, V> enemy = memory(who);
            M breaksIn = enemy.uneasy(who, 32.0);
            this.lookOnPrep(who, breaksIn);
            if (breaksIn == null) {
                this.lookedAroundHome(who);
            }

            if (enemy.quiet() >= 200L) {
                this.escaped(who);
            }
        }
    }

    private void lookedAroundHome(BoryaEntity who) {
        W world3 = server(who);
        long now2 = time(who);
        EnemyMemory<M, V> enemy = memory(who);
        V groan = enemy.moanAfter(this.moanWas);
        if (groan != null) {
            this.moanWas = enemy.moanIn();
            V whereTo = this.openingToward(who, world3, groan);
            if (whereTo != null) {
                inspect(who, whereTo, 25);
                this.homeWhereTo = whereTo;
                this.homeTo = now2 + 25L + 50L;
                if (who.eyes().anticNow() == 15) {
                    who.eyes().extend(15, 1.0F);
                } else if (!who.eyes().anticGo()) {
                    who.eyes().antic(15, 1.0F);
                }

                McFriend.LOGGER
                    .info(
                        "Боря: дома — стонут за стеной, гляжу на {} {}",
                        doorAt(world3, block(whereTo)) ? "дверь" : "окно",
                        location(block(whereTo))
                    );
            }
        }

        if (this.homeWhereTo == null || now2 >= this.homeTo) {
            this.homeWhereTo = this.whereToHome(who, world3);
            this.homeTo = now2 + 50L + randomInt(who, 50);
        }

        if (this.homeWhereTo != null) {
            watchOpening(who, this.homeWhereTo);
        }
    }

    private boolean dangerousHome(BoryaEntity who) {
        EnemyMemory<M, V> enemy = memory(who);
        M inHome = inside(who, this.home);
        M aim = enemy.aim(who);
        boolean OVERTOOK = aim != null && distance(who, aim) < 2.0 && memory(who).canSee(aim, who);
        if (inHome == null && !OVERTOOK && this.allStillHome(who)) {
            this.room2 = null;
            return false;
        }

        M burstIn = inHome != null ? inHome : (OVERTOOK ? aim : null);
        W world3 = server(who);
        if (burstIn != null && this.allStillHome(who) && world3 != null) {
            if (this.room2 == null) {
                this.room2 = this.roomNearby(who, world3, burstIn);
                this.roomSearching = beginSearch(who, Set.of());
                account(this.roomSearching, burstIn);
            }

            P[] where = this.room(world3);
            if (where == pending()) {
                return true;
            }

            this.room2 = null;
            if (where != null) {
                this.inRoom2(who, where, burstIn);
                return true;
            }
        }

        this.room2 = null;
        this.fromHome(who, inHome, aim, OVERTOOK);
        return true;
    }

    private void fromHome(BoryaEntity who, M inHome, M aim, boolean OVERTOOK) {
        McFriend.LOGGER.info("Боря: дома опасно ({}) — бегу дальше", inHome != null ? "злой в доме" : (OVERTOOK ? "настиг" : "я не дома"));
        this.offFromDoor(who);
        this.homeNotTrustsTo = time(who) + 1200L;
        this.run(who, inHome != null ? inHome : (aim != null ? aim : this.mob), inHome != null ? homeWarning() : null);
    }

    private P[] room(W world3) {
        P[] toward = this.room2.poll();
        if (toward == null) {
            return null;
        } else {
            Foe.Search p = this.roomSearching;
            Breach.Result result = breach(world3, toward[1], p, toward);
            if (result.kind() == Breach.Kind.CLOSES) {
                return toward;
            } else {
                return this.room2.isEmpty() ? null : pending();
            }
        }
    }

    boolean afterHitHome(BoryaEntity who) {
        Set<P> place2 = this.hitHome;
        P[] where = this.towardRoom;
        this.hitHome = null;
        this.towardRoom = null;
        if (time(who) - this.hitHomeIn > 40L) {
            return false;
        }

        M angry = memory(who).aim(who);
        if (angry == null) {
            M recent = attackerNow(who);
            if (recent != null && memory(who).alive(recent)) angry = recent;
        }

        this.home = place2;
        if (this.allStillHome(who) && angry != null) {
            M inHome = inside(who, place2);
            boolean OVERTOOK = distance(who, angry) < 2.0 && memory(who).canSee(angry, who);
            if (where != null || inHome != null || OVERTOOK) {
                this.mob = angry;
                this.closesDoor = true;
                memory(who).noticed(angry);
                if (where == null) {
                    this.inHome(who);
                    return true;
                }

                this.inRoom2(who, where, angry);
                if (this.step2 == Step.IN_ROOM) {
                    this.tick2 = this.towardRoomTick;
                }

                return true;
            }
        }

        this.home = Set.of();
        this.homeNotTrustsTo = time(who) + 1200L;
        return false;
    }

    boolean sheltered() {
        switch (this.step2) {
            case BURROW: case PILLAR: case ON_PREP_PILLAR: case CLIMBED_DOWN:
            case BOX: case IN_BOX: case IN_BURROW: case EXIT: case DIGGING_OUT:
                return true;
            default:
                return false;
        }
    }

    private void inRoom2(BoryaEntity who, P[] where, M inHome) {
        McFriend.LOGGER.info("Боря: злой в доме — прячусь в другой комнате, за дверью {}", location(where[0]));
        releaseDoor(who);
        this.door = where[0];
        this.byDoor = where[1];
        this.closes = false;
        this.onPrepStep(Step.IN_ROOM);
        this.tick2 = 0;
        who.withoutShovel(true);
        who.runsAway(true);
        who.eyes().release2();
        Remark.say2(who, Lines.FIGHT_IN_HOME, this, about(inHome));
        if (distanceToCell(who, where[1]) <= 1.0) {
            if (this.go2(who)) {
                who.stop();
            }

            this.trip = -1;
        } else if (!this.sentOff2(who, where[1])) {
            this.fromHome(who, inHome, null, false);
        }
    }

    void inRoom(BoryaEntity who) {
        W world3 = server(who);
        M aim = memory(who).aim(who);
        boolean OVERTOOK = aim != null && distance(who, aim) < 2.0 && memory(who).canSee(aim, who);
        boolean onPrepPlace = distanceToCell(who, this.byDoor) <= 1.6;
        boolean close = who.closesDoor();
        if (doorAt(world3, this.door)
            && this.tick2 <= 200
            && (!OVERTOOK || (onPrepPlace ? isOpen(world3, this.door) : safeToPass(who, this.byDoor, aim)))
            && (!this.closes || close || !isOpen(world3, this.door))
            && (this.go2(who) || onPrepPlace || close)) {
            if (!close) {
                if (!isOpen(world3, this.door)) {
                    if (onPrepPlace) {
                        McFriend.LOGGER.info("Боря: спрятался за дверью {}", location(this.door));
                        this.notLeftPlace.add(this.door);
                        this.offFromDoor(who);
                        this.inHome(who);
                    }
                } else if (onPrepPlace && !this.closes) {
                    if (this.go2(who)) {
                        who.stop();
                    }

                    closeDoor(who);
                    this.closes = true;
                }
            }
        } else {
            this.fromHome(who, inside(who, this.home), aim, OVERTOOK);
        }
    }

    private boolean closesIf(BoryaEntity who) {
        W world3 = server(who);
        if (this.closesDoor && !who.closesDoor() && world3 != null) {
            if (this.searching == null) {
                if (time(who) < this.floodIn) {
                    return false;
                }

                this.searching = beginSearch(who, this.notLeftPlace);
            }

            P[] found = this.search(who, world3);
            if (found == null) {
                return false;
            }

            this.door = found[0];
            this.byDoor = found[1];
            this.closes = false;
            this.onPrepStep(Step.DOOR);
            this.tick2 = 0;
            if (doorDistance(who, found[0]) <= 1.6) {
                if (this.go2(who)) {
                    who.stop();
                }

                this.trip = -1;
            } else if (!this.sentOff2(who, found[1])) {
                McFriend.LOGGER.info("Боря: к двери не пройти — сижу дома как есть");
                this.notLeftPlace.add(found[0]);
                this.offFromDoor(who);
                this.inHome(who);
            }

            return true;
        } else {
            return false;
        }
    }

    private P[] search(BoryaEntity who, W world3) {
        Foe.Search p = this.searching;
        long with = System.nanoTime();
        Breach.Result result = breach(world3, here(who), p, null);
        p.ns = p.ns + (System.nanoTime() - with);
        p.cell2 = p.cell2 + result.cell2();
        p.flood++;
        if (result.kind() == Breach.Kind.DOOR) {
            p.door.add(result);
            p.past.add(result.door());
            if (p.door.size() < 4) {
                return null;
            }
        } else if (result.kind() == Breach.Kind.HOLE && p.door.isEmpty() && !this.hole2 && this.home.contains(here(who))) {
            this.hole2 = true;
            McFriend.LOGGER.info("Боря: дом дырявый — с улицы дойдут мимо дверей, двери не трогаю (заливка {} клеток)", p.cell2);
        }

        this.searching = null;
        this.floodIn = time(who) + 10L;
        return this.choice(who, world3, p);
    }

    private P[] choice(BoryaEntity who, W world3, Foe.Search p) {
        Breach.Result better = null;
        double nearest = Double.MAX_VALUE;

        for (Breach.Result d3 : p.door) {
            if (!mobCloser(who, p, d3)) {
                if (ownerAtDoor(world3, entrance(d3))) {
                    if (!d3.door().equals(this.waitBy)) {
                        this.waitBy = entrance(d3);
                        McFriend.LOGGER.info("Боря: ты у двери {} — жду, пока отойдёшь", location(entrance(d3)));
                    }
                } else {
                    double far = insideDistance(who, d3);
                    if (far < nearest) {
                        nearest = far;
                        better = d3;
                    }
                }
            }
        }

        if (better == null) {
            return null;
        }

        this.waitBy = null;
        McFriend.LOGGER
            .info(
                "Боря: с улицы дойдут через дверь {} — иду закрыть (дверей {}, заливок {} по тику, {} клеток, {} мс)",
                new Object[]{location(entrance(better)), p.door.size(), p.flood, p.cell2, String.format(Locale.ROOT, "%.2f", p.ns / 1000000.0)}
            );
        return entrancePair(better);
    }

    void towardDoor(BoryaEntity who) {
        if (!this.dangerousHome(who)) {
            W world3 = server(who);
            if (doorAt(world3, this.door) && isOpen(world3, this.door)) {
                if (world3 != null && ownerAtDoor(world3, this.door)) {
                    McFriend.LOGGER.info("Боря: ты у двери {} — жду, пока отойдёшь", location(this.door));
                    this.waitBy = this.door;
                    this.offFromDoor(who);
                    this.inHome(who);
                } else if (this.tick2 <= 200 && (!this.closes || who.closesDoor())) {
                    if (!this.closes) {
                        this.lookOnPrep(who, memory(who).nearest2(who, 32.0));
                        boolean byDoor = doorDistance(who, this.door) <= 1.6;
                        if (!this.go2(who) || byDoor) {
                            if (!byDoor && doorDistance(who, this.door) > 2.2) {
                                McFriend.LOGGER.info("Боря: до двери {} не дошёл — сижу дома как есть", location(this.door));
                                this.notLeftPlace.add(this.door);
                                this.offFromDoor(who);
                                this.inHome(who);
                            } else {
                                if (this.go2(who)) {
                                    who.stop();
                                }

                                if (this.look != null) {
                                    releaseLook(who, this.look);
                                    this.look = null;
                                }

                                closeDoor(who);
                                this.closes = true;
                            }
                        }
                    }
                } else {
                    McFriend.LOGGER.info("Боря: дверь {} закрыть не вышло — сижу дома как есть", location(this.door));
                    this.notLeftPlace.add(this.door);
                    this.offFromDoor(who);
                    this.inHome(who);
                }
            } else {
                McFriend.LOGGER.info("Боря: дверь {} закрыта — сижу дома", location(this.door));
                this.offFromDoor(who);
                this.inHome(who);
            }
        }
    }

    private void offFromDoor(BoryaEntity who) {
        releaseDoor(who);
        this.door = null;
        this.byDoor = null;
        this.closes = false;
        this.floodIn = 0L;
        this.searching = null;
    }

    void burrowed(BoryaEntity who, W world3) {
        if (this.sayBurrowed && !this.burrowedWillSay) {
            this.sayBurrowed = false;
            this.burrowedWillSay = true;
            U whomDat = distantOwner(who);
            if (whomDat != null) {
                notifyHidden(who, whomDat);
            }
        }
    }

    boolean pierced(BoryaEntity who, W world3) {
        if (memory(who).age(who) % 10 == 0 && this.hole(who, world3)) {
            M offFrom = memory(who).aim(who);
            McFriend.LOGGER.info("Боря: коробку пробили");
            if (this.inBox(who, world3, offFrom, false)) {
                return true;
            }

            who.burrowOpens(List.of());
            M who2 = offFrom != null ? offFrom : this.mob;
            if (who2 != null && memory(who).alive(who2)) {
                this.run(who, who2, null);
            } else {
                this.escaped(who);
            }

            return true;
        } else {
            return false;
        }
    }

    void lieDown(BoryaEntity who) {
        if (who.burrowStands() || (this.burrow != null ? this.burrow.niche() : Burrow.inGrowth(who))) {
            this.lying2 = false;
            if (prone(who)) {
                stand(who);
            }

            stopHorizontal(who);
        } else {
            this.lying2 = true;
            who.runsAway(false);
            if (!prone(who)) {
                lay(who);
            }

            stopHorizontal(who);
        }
    }

    void afraid(BoryaEntity who) {
        if (!this.lying2) {
            who.crouch(true);
        }

        who.inspects2();
        if (memory(who).age(who) - this.inBurrowWas > 40) {
            McFriend.LOGGER.info("Боря: в норе — {}, голова по сторонам, лицо страх", this.lying2 ? "лёжа" : "присел");
        }

        this.inBurrowWas = memory(who).age(who);
        if (memory(who).age(who) >= this.sidesInBurrowTo || this.sidesInBurrowTo - memory(who).age(who) > 120) {
            float corner2 = 20.0F + randomFloat(who) * 40.0F;
            this.sidesInBurrow = this.sidesInBurrow > 0.0F ? -corner2 : corner2;
            float tilt = randomFloat(who) < 0.3F ? -(5.0F + randomFloat(who) * 15.0F) : 0.0F;
            this.sidesInBurrowTo = memory(who).age(who) + 40 + randomInt(who, 61);
            glanceAround(who, tilt, this.sidesInBurrow);
            who.eyes().antic(16, (this.sidesInBurrowTo - memory(who).age(who)) / 20.0F + 0.5F);
        }
    }

    boolean fromDig(BoryaEntity who, W world3) {
        U you = owner(who, 8.0);
        if (you != null && memory(who).age(who) % 5 == 0) {
            if (!entryOpen(who, world3)) {
                return false;
            } else {
                McFriend.LOGGER.info("Боря: ты меня откопал");
                List<M> angry2 = nearExit(who, you);
                if (!angry2.isEmpty() && Burrow.inGrowth(who)) {
                    who.burrowOpens(List.of());
                    this.lying2 = false;
                    stand(who);
                    this.run(who, angry2.get(0), null);
                    return true;
                } else {
                    this.onPrepStep(this.nightsForBurrow(world3) && !who.refusalConduct() ? Step.DIGGING_OUT : Step.EXIT);
                    this.tick2 = 0;
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    void climbedOutTowardYou(BoryaEntity who, W world3, U you) {
        McFriend.LOGGER.info("Боря: вылез к тебе{}", this.atYouDat ? ", зарылся при тебе" : "");
        if (time(who) - this.shoutedThereIn < 100L || !Remark.say2(who, Lines.FIGHT_CLIMBED_OUT, this, this.youArrivedHe())) {
            who.eyes().antic(9, 1.0F);
        }

        P place3 = nearExitPoint(who, you);
        if (place3 != null && !place3.equals(here(who))) {
            this.onPrepStep(Step.LEFT_PLACE_TOWARD_YOU_DAT);
            this.tick2 = 0;
            who.hurry(true);
            if (!this.sentOff2(who, place3)) {
                this.ended(who);
            }
        } else {
            this.ended(who);
        }
    }

    void shoutedFromBurrow(BoryaEntity who, boolean quiet) {
        U you = owner(who, 16.0);
        double far = you == null ? Double.MAX_VALUE : ownerDistance(who, you);
        long now2 = time(who);
        if (far <= 4.0) {
            this.towardBurrowAlongSteppedTo = true;
        }

        if (far <= 7.0) {
            this.towardBurrowWent = true;
            if (this.nearestWith < 0L) {
                this.nearestWith = now2;
            }

            if (quiet && !this.shoutedThere && far > 4.0 && now2 - this.nearestWith >= 40L) {
                this.shoutedThere = true;
                this.shoutedThereIn = now2;
                McFriend.LOGGER.info("Боря: из норы тебе — «я тут»");
                Remark.say2(who, Lines.FIGHT_I_THERE, this, this.youArrivedHe());
            } else if (!quiet && !this.shoutedHeThere && this.tick2 >= 10) {
                this.shoutedHeThere = true;
                int angry = nearExit(who, you).size();
                McFriend.LOGGER.info("Боря: из норы тебе — «он ещё тут», злых {}", angry);
                Remark.say2(who, Lines.FIGHT_HE_THERE, this, Set.of(angry > 1 ? "много злых" : "один злой"));
            }
        } else {
            this.nearestWith = -1L;
            if (far > 10.0 && this.towardBurrowWent) {
                if (!this.towardBurrowAlongSteppedTo) {
                    McFriend.LOGGER.info("Боря: из норы тебе — «не уходи»");
                    Remark.say2(who, Lines.FIGHT_NOT_LEAVE, this);
                }

                this.fromBurrowForgets();
            }
        }
    }

    boolean homeSelf2(BoryaEntity who, W world3) {
        Set<P> place2 = homeArea(who, world3);
        P place3 = middle(place2);
        if (place3 == null) {
            return false;
        }

        this.home = place2;
        this.selfHome = true;
        this.mob = null;
        this.onPrepStep(Step.HOME2);
        this.tick2 = 0;
        this.roomChoice = false;
        who.withoutShovel(true);
        who.hurry(true);
        who.caughtUp(true);
        who.eyes().release2();
        if (this.sentOff2(who, place3)) {
            return true;
        }

        this.selfHome = false;
        this.freely(who);
        return false;
    }

    abstract double squaredBetween(V a, V b);

    private V whereToHome(BoryaEntity who, W world3) {
        if (randomInt(who, 5) < 2) {
            V door = ownDoor(who, world3);
            if (door != null && (homeWhereTo == null || squaredBetween(door, homeWhereTo) > 0.25)) return door;
        }
        List<V> candidates = visibleOpenings(who, world3);
        if (homeWhereTo != null) candidates.removeIf(in -> squaredBetween(in, homeWhereTo) < 0.25);
        return candidates.isEmpty() ? null : candidates.get(randomInt(who, candidates.size()));
    }

    final boolean inClosedShelter(BoryaEntity who) {
        if (step2 != Step.HOME || !home.contains(here(who)) || server(who) == null) return false;
        Foe.Search search = beginSearch(who, Set.of());
        if (mob != null && memory(who).alive(mob)) account(search, mob);
        return breach(server(who), here(who), search, null).kind() == Breach.Kind.CLOSES;
    }
    abstract boolean hole(BoryaEntity who, W world3);

    abstract boolean mineRun(BoryaEntity who, W w, M m);
    abstract void mineFailed(BoryaEntity who, P p);
    abstract void inspect(BoryaEntity who, V where, int ticks);
    abstract P block(V where);
    abstract boolean doorAt(W w, P p);
    abstract boolean isOpen(W w, P p);
    abstract int randomInt(BoryaEntity who, int bound);
    abstract float randomFloat(BoryaEntity who);
    abstract void watchOpening(BoryaEntity who, V where);
    abstract M inside(BoryaEntity who, Set<P> rooms);
    abstract void account(Foe.Search p, M m);
    abstract P[] pending();
    abstract Breach.Result breach(W w, P pos, Foe.Search search, P[] room);
    abstract M attackerNow(BoryaEntity who);
    abstract boolean safeToPass(BoryaEntity who, P where, M aim);
    abstract void closeDoor(BoryaEntity who);
    abstract double doorDistance(BoryaEntity who, P door);
    abstract Foe.Search beginSearch(BoryaEntity who, Set<P> past);
    abstract boolean ownerAtDoor(W w, P door);
    abstract boolean mobCloser(BoryaEntity who, Foe.Search p, Breach.Result candidate);
    abstract P entrance(Breach.Result result);
    abstract double insideDistance(BoryaEntity who, Breach.Result result);
    abstract P[] entrancePair(Breach.Result result);
    abstract void notifyHidden(BoryaEntity who, U you);
    abstract boolean prone(BoryaEntity who);
    abstract void lay(BoryaEntity who);
    abstract void stopHorizontal(BoryaEntity who);
    abstract void glanceAround(BoryaEntity who, float tilt, float turn);
    abstract boolean entryOpen(BoryaEntity who, W w);
    abstract P nearExitPoint(BoryaEntity who, U you);
    abstract R homeWarning();

    abstract Iterable<D> horizontal();
    abstract D[] directions();
    abstract P neighbor(P from, D side, int dy);
    abstract P openingCell(W world, P cell);
    abstract V eyes(BoryaEntity who);
    abstract V center(P where);
    abstract boolean canSeeCell(BoryaEntity who, P cell);
    abstract List<Sights.Notable> landmarks(BoryaEntity who, W world);
    abstract P landmarkCell(Sights.Notable point);
    abstract D doorFacing(W world, P cell);
    abstract D opposite(D direction);
    abstract boolean lowerDoor(W world, P cell, D toward);
    abstract boolean clearApproach(BoryaEntity who, P cell, Foe.Search search);
    abstract P[] pair(P door, P inside);

    interface Neighbor<P, D> {
        P at(P from, D side, int dy);
    }

    /** Flood through walkable cells, permitting at most one step up or down. */
    static <P, D> Set<P> connectedRoom(Set<P> home, P start, Iterable<D> sides, Neighbor<P, D> neighbor) {
        Set<P> room = new HashSet<>();
        ArrayDeque<P> queue = new ArrayDeque<>();
        room.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            P from = queue.poll();
            for (D side : sides) {
                for (int dy = -1; dy <= 1; dy++) {
                    P next = neighbor.at(from, side, dy);
                    if (home.contains(next) && room.add(next)) queue.add(next);
                }
            }
        }
        return room;
    }

    private Set<P> roomWhere(P here) {
        return connectedRoom(home, here, horizontal(), this::neighbor);
    }

    private List<P> opening(BoryaEntity who, W world) {
        if (opening != null) return opening;
        Set<P> found = new LinkedHashSet<>();
        P origin = here(who);
        for (P cell : home) {
            if (squared(cell, origin) > 144.0) continue;
            for (D side : horizontal()) {
                for (int up = 0; up <= 2; up++) {
                    P where = neighbor(cell, side, up);
                    if (home.contains(where)) continue;
                    P openingCell = openingCell(world, where);
                    if (openingCell != null) found.add(openingCell);
                }
            }
        }
        opening = new ArrayList<>(found);
        return opening;
    }

    private V openingToward(BoryaEntity who, W world, V groan) {
        V eye = eyes(who);
        EnemyMemory<M, V> positions = memory(who);
        double dx = positions.x(groan) - positions.x(eye);
        double dz = positions.z(groan) - positions.z(eye);
        double length = Math.hypot(dx, dz);
        V best = null;
        double bestAlignment = Math.cos(Math.toRadians(70.0));
        if (length > 0.01) {
            for (P where : opening(who, world)) {
                V point = center(where);
                double x = positions.x(point) - positions.x(eye);
                double z = positions.z(point) - positions.z(eye);
                double distance = Math.hypot(x, z);
                if (distance < 0.5 || distance > 12.0) continue;
                double alignment = (dx * x + dz * z) / (length * distance);
                if (alignment > bestAlignment && canSeeCell(who, where)) {
                    bestAlignment = alignment;
                    best = point;
                }
            }
        }
        return best != null ? best : ownDoor(who, world);
    }

    private V ownDoor(BoryaEntity who, W world) {
        V best = null;
        V eye = eyes(who);
        double nearest = Double.MAX_VALUE;
        for (P where : opening(who, world)) {
            if (!doorAt(world, where)) continue;
            V point = center(where);
            double distance = squaredBetween(eye, point);
            if (distance < nearest && canSeeCell(who, where)) {
                nearest = distance;
                best = point;
            }
        }
        return best;
    }

    private List<V> visibleOpenings(BoryaEntity who, W world) {
        List<V> choices = new ArrayList<>();
        for (P where : opening(who, world)) {
            if (canSeeCell(who, where)) choices.add(center(where));
        }
        for (Sights.Notable point : landmarks(who, world)) {
            if (point.kind() != Sights.Landmark.THING && point.kind() != Sights.Landmark.LIGHT_N) continue;
            P where = landmarkCell(point);
            if (byRoom(where) && canSeeCell(who, where)) choices.add(center(where));
        }
        return choices;
    }

    private boolean byRoom(P where) {
        if (home.contains(where)) return true;
        for (D side : directions()) {
            if (home.contains(neighbor(where, side, 0))) return true;
        }
        return false;
    }

    private boolean allStillHome(BoryaEntity who) {
        P where = here(who);
        if (home.contains(where)) return true;
        D facing = doorFacing(server(who), where);
        return facing != null && (home.contains(neighbor(where, facing, 0))
            || home.contains(neighbor(where, opposite(facing), 0)));
    }

    private ArrayDeque<P[]> roomNearby(BoryaEntity who, W world, M intruder) {
        Foe.Search search = beginSearch(who, Set.of());
        account(search, intruder);
        List<P[]> options = new ArrayList<>();
        P origin = here(who);
        for (P inside : home) {
            if (squared(inside, origin) > 256.0) continue;
            for (D side : horizontal()) {
                P door = neighbor(inside, side, 0);
                if (lowerDoor(world, door, side) && !notLeftPlace.contains(door) && clearApproach(who, inside, search)) {
                    options.add(pair(door, inside));
                }
            }
        }
        V position = positionOf(who);
        options.sort(Comparator.comparingDouble(candidate -> squaredBetween(position, bottom(candidate[1]))));
        return new ArrayDeque<>(options.subList(0, Math.min(6, options.size())));
    }

    @Override final boolean stillRunInRoom(BoryaEntity who) {
        W world = server(who);
        return doorAt(world, door) && (isOpen(world, door) || distanceToCell(who, byDoor) > 1.6);
    }

    static boolean angryPillar(BoryaEntity who) {
        return who.enemy().angry2().stream().anyMatch(mob -> mob.isAlive()
                && Math.hypot(mob.getX() - who.getX(), mob.getZ() - who.getZ()) <= 4.0);
    }

    static boolean quietByBurrow(BoryaEntity who) {
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = Foe.player(who, 7.0);
        return owner.player == null ? quietNearby(who) : who.enemy().byBurrow(who, owner.player).isEmpty();
    }

    /** The positions and fall limit must always describe the same set of known threats. */
    static abstract class DefenceSearch<M, P> {
        final List<M> angry2 = new ArrayList<>();
        final List<P> where = new ArrayList<>();
        final Set<P> past;
        final List<Breach.Result> door = new ArrayList<>();
        int falls = 3;
        int flood;
        int cell2;
        long ns;

        DefenceSearch(Set<P> excluded) { past = new HashSet<>(excluded); }
        abstract P position(M mob);
        abstract int safeFall(M mob);

        final void observe(Iterable<M> mobs, java.util.function.Predicate<M> known) {
            for (M mob : mobs) if (known.test(mob)) add(mob);
        }

        final Set<P> excludedDoors(P[] room) {
            return room != null ? java.util.Collections.singleton(room[0]) : past;
        }

        final boolean arrivesFirst(double distance, java.util.function.ToDoubleFunction<M> toDoor) {
            for (M mob : angry2) if (toDoor.applyAsDouble(mob) < distance) return true;
            return false;
        }

        final void accountFor(M mob) {
            if (!angry2.contains(mob)) add(mob);
        }

        private void add(M mob) {
            angry2.add(mob);
            where.add(position(mob));
            falls = Math.max(falls, safeFall(mob));
        }
    }

    @Override final boolean nearAfterAttack(BoryaEntity who) {
        U you = owner(who, 32.0);
        return you != null && ownerDistance(who, you) <= 4.0;
    }

    static boolean recentlyFighting(boolean attackedEnemy, int age) {
        return attackedEnemy && age <= 100;
    }

    static boolean canLookAt(BoryaEntity who, double x, double y, double z, float yaw, float pitch) {
        float[] angle = net.donila.friend.face.Aim.pupil(who.getX(), who.getY() + 1.501, who.getZ(), x, y, z, yaw, pitch, 1.0F);
        return Math.max(Math.abs(angle[0]), Math.abs(angle[1])) <= who.eyes().movePupil();
    }

    static double escapeAngle(double dx, double dz, java.util.function.DoubleSupplier random) {
        return Math.hypot(dx, dz) < 0.01 ? random.getAsDouble() * Math.PI * 2.0 : Math.atan2(dz, dx);
    }

    static boolean protects(double distance, double eyes, double height, java.util.function.DoublePredicate blocked) {
        return distance >= 4.0 && blocked.test(eyes) && blocked.test(height * 0.5);
    }

    static <T> boolean doorOccupied(Iterable<? extends T> players, java.util.function.Predicate<T> active,
                                   java.util.function.ToDoubleFunction<T> px, java.util.function.ToDoubleFunction<T> py,
                                   java.util.function.ToDoubleFunction<T> pz, int x, int y, int z) {
        for (T player : players) {
            if (active.test(player) && blockingDoor(px.applyAsDouble(player), py.applyAsDouble(player),
                    pz.applyAsDouble(player), x + 0.5, y, z + 0.5)) return true;
        }
        return false;
    }

    static <C> void removeBurrow(Iterable<C> cells, java.util.function.Predicate<C> owned,
                                 java.util.function.Predicate<C> remove, java.util.function.Consumer<C> forget) {
        for (C cell : cells) if (owned.test(cell) && remove.test(cell)) forget.accept(cell);
    }

    static boolean faceEnemy(boolean hasTarget, java.util.function.BooleanSupplier neutral, java.util.function.Supplier<String> tone) {
        return !hasTarget && !neutral.getAsBoolean() && "уверенный".equals(tone.get());
    }

    public static Set<String> toneRefusal(BoryaEntity who) {
        Enemies enemy = who.enemy();
        return Set.of(Confidence.RULES.toneToBrawl(who, aimedOrNearest(enemy.aim(who), () -> enemy.nearest2(who, 16.0))));
    }

    private static <T> T aimedOrNearest(T aim, java.util.function.Supplier<T> closest) {
        return aim == null ? closest.get() : aim;
    }

    static boolean canReachOwner(BoryaEntity who) {
        return !who.mine().youUnreachable() || who.guidingHome();
    }

    static boolean nearbyWithYou(BoryaEntity who) {
        return Foe.player(who, 8.0) != null;
    }

    static boolean canRespond(BoryaEntity who, double distance) {
        return distance <= 3.0 || who.hurtTime > 0;
    }

    static Set<String> sky(BoryaEntity who) {
        Set<String> marks = new HashSet<>();
        if (!ErrandWorld.level(who).isRaining() && !ErrandWorld.level(who).isThundering()) marks.add("ясно");
        marks.add(Foe.openSky(who) ? "не под крышей" : "под крышей");
        return marks;
    }

    static Set<String> threatMarks(BoryaEntity who, Set<String> about, String tone) {
        Set<String> marks = new HashSet<>(about);
        if (toHome(who) <= 24.0) marks.add("у дома");
        marks.add(tone);
        return marks;
    }

    static boolean blockingDoor(double playerX, double playerY, double playerZ, double x, double y, double z) {
        double dx = playerX - x;
        double dz = playerZ - z;
        return Math.abs(playerY - y) < 2.0 && dx * dx + dz * dz < 4.0;
    }

    @Override final void flee(BoryaEntity who, M mob, boolean wounded) {
        run(who, mob, wounded ? woundedLine() : null);
    }

    abstract R woundedLine();

    @Override final boolean hurtByMob(BoryaEntity who) {
        return who.hurtTime > 0 && lastAttackByMob(who);
    }

    static <T> T hidingBehind(Task task, java.util.function.Function<Foe, T> owner) {
        if (!(task instanceof Foe)) return null;
        Foe retreat = (Foe)task;
        return retreat.step2 == Step.BEHIND_BACK_N ? owner.apply(retreat) : null;
    }

    static <T> T reachableOwner(BoryaEntity who, double range, java.util.function.DoubleFunction<T> find) {
        return canReachOwner(who) ? find.apply(range) : null;
    }

    static <T> Set<T> searchHome(BoryaEntity who,
            java.util.function.Predicate<net.donila.friend.home.HomeMemory.Home> loaded,
            java.util.function.DoubleFunction<Set<T>> search) {
        net.donila.friend.home.HomeMemory.Home home = who.home().home();
        if (home == null || !loaded.test(home)) return java.util.Collections.emptySet();
        return search.apply(HOME);
    }

    static <T> boolean openingClear(List<T> entry, List<T> openings, java.util.function.Predicate<T> air) {
        for (T p : entry.isEmpty() ? openings : entry) if (air.test(p)) return true;
        return false;
    }

    static String hiddenMessage(BoryaEntity who) {
        return who.burrowStands() ? "mcfriend.box.hid" : "mcfriend.burrow.hid";
    }

    static <T> List<T> rememberBreaks(List<T> openings, java.util.Collection<T> breaks) {
        List<T> all = new ArrayList<>(openings);
        all.addAll(breaks);
        return all;
    }

    static boolean announceRunner(BoryaEntity who, Object whose, java.util.function.BooleanSupplier building,
            java.util.function.BooleanSupplier dark, java.util.function.BooleanSupplier underground,
            java.util.function.Supplier<Set<String>> marks, Runnable remember) {
        boolean said = building.getAsBoolean() || (dark.getAsBoolean() ? underground.getAsBoolean()
                : Remark.say2(who, Lines.FIGHT_NOTICED, whose, marks.get()));
        if (said) remember.run();
        return said;
    }

    static <E> java.util.function.Predicate<E> otherEnemies(E source, java.util.function.Predicate<E> alive,
            java.util.function.Predicate<E> angry) {
        return e -> e != source && alive.test(e) && angry.test(e);
    }

    static Pillar defensivePillar(boolean zombie, java.util.function.Supplier<Pillar> place) {
        return zombie ? place.get() : null;
    }
}
