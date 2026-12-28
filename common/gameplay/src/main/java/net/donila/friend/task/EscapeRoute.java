package net.donila.friend.task;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public abstract class EscapeRoute<M, P, V, U, W, R> extends ThreatResponse<M, P, V, U, W, R> {
    void towardYouDat(BoryaEntity who, U you, boolean atOnceNow) {
        P goals2 = this.youByRun(who) ? besideRunning(who, you) : behind(who, you, this.fearN(who, you));
        if (goals2 == null) {
            goals2 = ownerCell(you);
        }

        if (this.acrossPrep != null && distanceToCell(who, this.acrossPrep) <= 1.6) {
            this.acrossPrep = null;
            atOnceNow = true;
        }

        if (this.acrossPrep == null && !this.withoutGoAround && (atOnceNow || this.maySend(who))) {
            P acrossPrep = detour(who, you, goals2);
            if (acrossPrep != null && this.sentOff2(who, acrossPrep)) {
                this.acrossPrep = acrossPrep;
                return;
            }
        }

        if (this.acrossPrep == null) {
            boolean gettingUp = !this.go2(who) && distanceToCell(who, goals2) > 1.6;
            if (atOnceNow || this.maySend(who)) {
                if (atOnceNow || this.whereTo == null || squared(goals2, this.whereTo) > 2.25 || gettingUp) {
                    if (gettingUp && !atOnceNow) {
                        this.notSteppedTo++;
                    }

                    this.sentOff2(who, goals2);
                }
            }
        }
    }

    final M fearN(BoryaEntity who, U you) {
        EnemyMemory<M, V> enemy = memory(who);
        M m = enemy.arrow2(who);
        if (m == null) {
            m = enemy.aim(who);
        }

        if (m == null && you != null) {
            m = onOwner(who, you);
        }

        if (m == null) {
            m = enemy.nearest2(who, 16.0);
        }

        return m != null ? m : (this.mob != null && memory(who).alive(this.mob) ? this.mob : null);
    }

    private boolean arrowOnPrepRun(BoryaEntity who) {
        W world3 = server(who);
        if (projectileHit(who) && world3 != null) {
            U you = owner(who, 64.0);
            if (you != null && ownerDistance(who, you) <= 8.0) {
                return false;
            }

            M offFrom = shooter(who);
            if (offFrom == null) offFrom = this.fearN(who, null);
            String toYou = you == null ? "—" : String.format(Locale.ROOT, "%.1f", ownerDistance(who, you));
            if (!this.inBox(who, world3, offFrom, true) && !this.burrowed2(who, world3, true)) {
                return false;
            }

            McFriend.LOGGER.info("Боря: стрела на бегу к тебе, до тебя {} бл — дальше не бегу, прячусь на месте", toYou);
            this.towardYouDatCannotTo = time(who) + 600L;
            return true;
        } else {
            return false;
        }
    }

    void byYouDat(BoryaEntity who) {
        if (this.step2 != Step.TOWARD_YOU_DAT || !this.arrowOnPrepRun(who)) {
            if (avoidOwner(who) && time(who) >= this.towardYouDatCannotTo) {
                M offFrom = this.fearN(who, null);
                if (offFrom != null) {
                    this.run(who, offFrom, null);
                    return;
                }
            }

            U you = owner(who, 64.0);
            if (you == null) {
                M m = this.fearN(who, null);
                if (m == null) {
                    this.escaped(who);
                } else {
                    this.run(who, m, null);
                }
            } else {
                long now2 = time(who);
                if (threatened(who, you)) {
                    this.calmWith = -1L;
                } else if (this.calmWith < 0L) {
                    this.calmWith = now2;
                }

                if (this.calmWith >= 0L && now2 - this.calmWith >= Foe.calm(who)) {
                    this.escaped(who);
                } else {
                    M fearN = this.fearN(who, you);
                    this.measureYouDat(who, you, fearN);
                    if (this.youByRun(who) && ownerDistance(who, you) > 24.0) {
                        McFriend.LOGGER.info("Боря: ты убежал — не догнать, бегу без тебя");
                        this.towardYouDatCannotTo = now2 + 600L;
                        M m = this.fearN(who, null);
                        if (m != null) {
                            this.run(who, m, null);
                        } else {
                            this.escaped(who);
                        }
                    } else {
                        if (this.step2 != Step.BEHIND_BACK_N && this.tick2 % 10 == 0) {
                            this.towardYouDat(who, you, false);
                        }

                        double toPlace2 = this.whereTo == null ? 0.0 : distanceToCell(who, this.whereTo);
                        if (this.acrossPrep == null || this.notSteppedTo < 3 && (this.go2(who) || !(toPlace2 > 1.6) || this.tick2 <= 20)) {
                            if (this.step2 == Step.TOWARD_YOU_DAT
                                && !this.go2(who)
                                && toPlace2 > 1.6
                                && this.tick2 > 20
                                && !ownerReached(who, you)
                                && (who.hurtTime > 0 || memory(who).aim(who) != null && distance(who, memory(who).aim(who)) < 8.0)) {
                                this.notSteppedTo = 3;
                            }

                            if (this.notSteppedTo >= 3) {
                                if (ownerReached(who, you)) {
                                    McFriend.LOGGER
                                        .info(
                                            "Боря: на место не встать, но я рядом с тобой, в {} бл — за спину",
                                            String.format(Locale.ROOT, "%.1f", ownerDistance(who, you))
                                        );
                                    this.notSteppedTo = 0;
                                    this.acrossPrep = null;
                                    this.whereTo = here(who);
                                    this.onPrepStep(Step.BEHIND_BACK_N);
                                    this.tick2 = 0;
                                    this.behindWhom = you;
                                    if (this.go2(who)) {
                                        who.stop();
                                    }

                                    who.runsAway(false);
                                    this.fromGiveMob(who, you);
                                } else {
                                    McFriend.LOGGER.info("Боря: к тебе не пройти — бегу без тебя");
                                    this.towardYouDatCannotTo = now2 + 600L;
                                    this.notSteppedTo = 0;
                                    M m = this.fearN(who, null);
                                    if (m != null) {
                                        this.run(who, m, null);
                                    } else {
                                        this.escaped(who);
                                    }
                                }
                            } else {
                                if (toPlace2 <= 1.6) {
                                    this.notSteppedTo = 0;
                                }

                                if (this.step2 == Step.TOWARD_YOU_DAT
                                    && this.acrossPrep == null
                                    && !this.youByRun(who)
                                    && (toPlace2 <= 1.6 || !this.go2(who) && this.tick2 > 20 && ownerReached(who, you))) {
                                    this.onPrepStep(Step.BEHIND_BACK_N);
                                    this.tick2 = 0;
                                    this.behindWhom = you;
                                    if (this.go2(who)) {
                                        who.stop();
                                    }

                                    who.runsAway(false);
                                    this.fromGiveMob(who, you);
                                }

                                if (this.step2 == Step.BEHIND_BACK_N) {
                                    this.behindWhom = you;
                                    if (this.tick2 % 10 == 0) {
                                        this.fromGiveMob(who, you);
                                    }

                                    M offFromWhomGen = fearN;
                                    P place3 = fearN != null ? behind(who, you, fearN) : null;
                                    double toHim = place3 == null ? toPlace2 : distanceToCell(who, place3);
                                    boolean droveOff = toHim > 3.0;
                                    boolean place3BehindUs = place3 != null && toHim > (this.backsAwayBehindByYou ? 0.5 : 1.0) && behindHere(who, offFromWhomGen, place3);
                                    boolean mustBack = fearN != null && (ownerDistance(who, you) < (this.backsAwayBehindByYou ? 1.3 : 1.0) || place3BehindUs);
                                    if (mustBack
                                        && !droveOff
                                        && place3 != null
                                        && !this.youByRun(who)
                                        && !enemyBehind(who, offFromWhomGen)
                                        && faceToward(who, offFromWhomGen, place3)) {
                                        this.backsAwayBehindByYou = true;
                                        this.whereTo = here(who);
                                        who.crouch(false);
                                    } else {
                                        this.backsAwayBehindByYou = false;
                                        if ((!droveOff && !mustBack || !this.maySend(who)) && !this.youByRun(who)) {
                                            this.lookOnPrep(who, fearN);
                                            who.crouch(!this.go2(who) && toPlace2 <= 1.6);
                                            if (fearN != null && this.tick2 >= 100) {
                                                Set<String> mark2 = new HashSet<>(about(fearN));
                                                if (memory(who).aim(who) != null) {
                                                    mark2.add("на меня");
                                                }

                                                Remark.say2(who, Lines.FIGHT_BEHIND_BACK_N, this, mark2);
                                            }
                                        } else {
                                            this.onPrepStep(Step.TOWARD_YOU_DAT);
                                            this.tick2 = 0;
                                            who.crouch(false);
                                            who.runsAway(true);
                                            this.lookOnPrep(who, null);
                                            this.towardYouDat(who, you, true);
                                        }
                                    }
                                }
                            }
                        } else {
                            McFriend.LOGGER.info("Боря: обход не вышел, {} — прямо к тебе", location(this.acrossPrep));
                            this.acrossPrep = null;
                            this.withoutGoAround = true;
                            this.notSteppedTo = 0;
                            this.towardYouDat(who, you, true);
                        }
                    }
                }
            }
        }
    }

    private void measureYouDat(BoryaEntity who, U you, M angry) {
        long now2 = time(who);
        if (this.youWas == null || now2 - this.youWasIn >= 10L) {
            boolean away = false;
            if (this.youWas != null && angry != null && now2 - this.youWasIn <= 15L) {
                double shX = memory(who).x(ownerLocation(you)) - memory(who).x(this.youWas);
                double shZ = memory(who).z(ownerLocation(you)) - memory(who).z(this.youWas);
                double step2 = Math.hypot(shX, shZ);
                double offFromX = memory(who).x(ownerLocation(you)) - memory(who).x(memory(who).position(angry));
                double offFromZ = memory(who).z(ownerLocation(you)) - memory(who).z(memory(who).position(angry));
                double offFrom = Math.hypot(offFromX, offFromZ);
                away = step2 >= 2.4 && offFrom > 0.01 && (shX * offFromX + shZ * offFromZ) / (step2 * offFrom) >= 0.7;
            }

            if (!away) {
                this.youRunWith = -1L;
            } else if (this.youRunWith < 0L) {
                this.youRunWith = this.youWasIn;
            }

            this.youWas = ownerLocation(you);
            this.youWasIn = now2;
        }
    }

    private boolean youByRun(BoryaEntity who) {
        return this.youRunWith >= 0L && time(who) - this.youRunWith >= 20L;
    }

    private void fromGiveMob(BoryaEntity who, U you) {
        if (targetable(you)) {
            int howMany = 0;

            for (M m : memory(who).angry2()) {
                if (memory(who).alive(m) && targets(m, who)) {
                    setTarget(m, you);
                    howMany++;
                }
            }

            if (howMany > 0) {
                McFriend.LOGGER.info("Боря: добежал за спину — мобы на тебя ({})", howMany);
            }
        }
    }

    private void refreshHome(BoryaEntity who, W world3) {
        HomeMemory.Home d3 = who.home().home();
        if (d3 != this.homeConduct) {
            boolean wasThereEmpty = this.home.isEmpty();
            this.homeConduct = d3;
            this.home = Foe.homeWhole(d3) ? homeBlocks(who, world3) : Set.of();
            if (wasThereEmpty && !this.home.isEmpty()) {
                this.toHomeAtFirst = Foe.toHome(who);
                this.notThereToWillSay = false;
                McFriend.LOGGER.info("Боря: провожаешь — дом появился, мест {}", this.home.size());
            } else if (!wasThereEmpty && this.home.isEmpty()) {
                McFriend.LOGGER.info("Боря: провожаешь — дома больше нет, иду с тобой дальше");
            }
        }
    }

    private boolean homeStands(BoryaEntity who, W world3) {
        checkHome(who);
        this.refreshHome(who, world3);
        return !this.home.isEmpty();
    }

    void conduct2(BoryaEntity who) {
        W world3 = server(who);
        this.homeConduct = who.home().home();
        this.home = Foe.homeWhole(this.homeConduct) ? homeBlocks(who, world3) : Set.of();
        this.onPrepStep(Step.CONDUCT);
        this.tick2 = 0;
        this.whereTo = null;
        this.conductWas = null;
        this.conductWent = null;
        if (this.toHomeAtFirst < 0.0) {
            this.conductBegan(who);
        }

        this.freely(who);
    }

    void conduct(BoryaEntity who, W world3) {
        if (!this.runIf(who)) {
            if (ownerAsleep(who, world3)) {
                this.conductEnded(who);
                McFriend.LOGGER.info("Боря: провожал — ты лёг, ложусь и я");
                who.throwName(false);
                this.ended(who);
            } else {
                this.refreshHome(who, world3);
                if (this.home.contains(here(who)) && this.homeStands(who, world3) && this.home.contains(here(who))) {
                    this.conductEnded(who);
                    McFriend.LOGGER.info("Боря: проводил — дома");
                    who.throwName(false);
                    Remark.say2(who, Lines.FIGHT_STEPPED_TO, this);
                    this.ended(who);
                } else if (!night(world3)) {
                    this.conductEnded(who);
                    McFriend.LOGGER.info("Боря: провожал — утро, дальше сам");
                    who.throwName(false);
                    Remark.say2(who, Lines.FIGHT_MORNING, this, Foe.sky(who));
                    this.ended(who);
                } else if (!emptyWorld(world3)) {
                    U you = owner(who, 64.0);
                    if (you == null || ownerDistance(who, you) > 24.0) {
                        this.conductEnded(who);
                        McFriend.LOGGER.info("Боря: провожал — ты ушёл, не успел; зарываюсь");
                        U far = distantOwner(who);
                        if (far != null) {
                            lost(who, far);
                            who.throwName(ownerAlive(far));
                        }

                        this.inBurrow2(who, world3, false);
                    } else if (!this.home.isEmpty() && Foe.toHome(who) <= homeSelfConduct && Foe.quietNearby(who) && this.homeStands(who, world3) && this.homeSelf2(who, world3)) {
                        this.conductEnded(who);
                        McFriend.LOGGER.info("Боря: провожал — дом рядом, дальше сам");
                        Remark.say2(who, Lines.FIGHT_FAR_SELF, this);
                    } else {
                        if (!this.notThereToWillSay && !this.home.isEmpty() && Foe.toHome(who) >= this.toHomeAtFirst + 16.0) {
                            this.notThereToWillSay = true;
                            McFriend.LOGGER.info("Боря: провожаешь не к дому — спрашиваю");
                            Remark.say2(who, Lines.FIGHT_NOT_THERE_TO, this);
                        }

                        if (time(who) - this.conductWith >= 600L) {
                            Remark.say2(who, Lines.FIGHT_ALONG_ROAD, this, Foe.sky(who));
                        }

                        EnemyMemory<M, V> enemy = memory(who);
                        M newName = enemy.newName(who);
                        if (newName != null) {
                            enemy.noticed(newName);
                            react(who, newName);
                            if (!announceBuilding(who, newName)) {
                                Remark.say2(who, Lines.FIGHT_NOTICED, this, marks(who, newName));
                            }
                        }

                        M offFromWhomGen = backAwayFrom(who);
                        if (offFromWhomGen != null) {
                            McFriend.LOGGER.info("Боря: провожаешь — злой рядом, пячусь, как без проводов");
                            this.backsAway2(who, offFromWhomGen);
                        } else {
                            if (inWater(who) && !Tiredness.tired(who)) {
                                who.swimmingTo(time(who) + 40L);
                            }

                            if (this.tick2 % 5 == 0 && (this.maySend(who) || this.go2(who))) {
                                long now2 = time(who);
                                V youNow = ownerLocation(you);
                                boolean stand = true;
                                if (this.conductWas != null && now2 > this.conductWasIn) {
                                    double went = Math.hypot(memory(who).x(youNow) - memory(who).x(this.conductWas), memory(who).z(youNow) - memory(who).z(this.conductWas));
                                    if (went / (now2 - this.conductWasIn) >= 0.04) {
                                        stand = false;
                                        this.conductWent = offset(memory(who).x(youNow) - memory(who).x(this.conductWas), memory(who).z(youNow) - memory(who).z(this.conductWas));
                                    }
                                }

                                this.conductWas = youNow;
                                this.conductWasIn = now2;
                                if (!stand || !(ownerDistance(who, you) <= 3.0)) {
                                    P place3 = beside(who, you, stand ? null : this.conductWent);
                                    if (place3 != null) {
                                        boolean droveOff = this.whereTo == null || squared(place3, this.whereTo) > 2.25;
                                        boolean gettingUp = !this.go2(who) && distanceToCell(who, place3) > 1.2;
                                        if ((droveOff || gettingUp) && this.maySend(who)) {
                                            who.hurry(true);
                                            who.caughtUp(ownerSprints(you) || ownerDistance(who, you) > 6.0);
                                            who.eyes().release2();
                                            this.sentOff2(who, place3);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void conductEnded(BoryaEntity who) {
        who.conduct(BoryaEntity.SeeOff.NO);
        this.toHomeAtFirst = -1.0;
        this.notThereToWillSay = false;
    }

    abstract V ownerView(U owner);
    abstract P shoulderCell(BoryaEntity who, U owner, int x, int z);
    abstract P nearOwnerCell(BoryaEntity who, U owner);
    abstract P vertical(P cell, int dy);
    abstract boolean water(BoryaEntity who, P cell);
    abstract P groundBehind(BoryaEntity who, U owner, int x, int z);
    abstract P ownerCell(U you);

    abstract double squared(P from, P to);
    abstract M onOwner(BoryaEntity who, U you);
    abstract boolean ownerThreatened(BoryaEntity who, U you);
    abstract boolean canSeeOwner(BoryaEntity who, U you);

    private boolean threatened(BoryaEntity who, U you) {
        return ownerThreatened(who, you) || who.wounded() && who.enemy().nearest2(who, 16.0) != null;
    }
    private boolean ownerReached(BoryaEntity who, U you) {
        return ownerDistance(who, you) <= 6.0 && canSeeOwner(who, you);
    }
    abstract double verticalCoordinate(V at);
    abstract List<M> otherThreats(BoryaEntity who, M except, double radius);
    abstract boolean faceToward(BoryaEntity who, M m, P p);
    abstract double ownerDistance(BoryaEntity who, U you);
    abstract V ownerLocation(U you);
    abstract V offset(double x, double z);
    abstract boolean targetable(U you);
    abstract boolean targets(M m, BoryaEntity who);
    abstract void setTarget(M m, U you);
    abstract boolean projectileHit(BoryaEntity who);
    abstract M shooter(BoryaEntity who);
    abstract Set<P> homeBlocks(BoryaEntity who, W w);
    abstract void checkHome(BoryaEntity who);
    abstract boolean ownerAsleep(BoryaEntity who, W w);
    abstract void lost(BoryaEntity who, U far);
    abstract U distantOwner(BoryaEntity who);
    abstract boolean ownerAlive(U you);
    abstract boolean ownerSprints(U you);
    abstract boolean inWater(BoryaEntity who);

    abstract double toOwner(M m, U you);
    abstract V positionOf(BoryaEntity who);
    abstract V bottom(P where);
    abstract V shifted(U you, double x, double z);
    abstract P cell(V where);
    static double distanceToSegment(double x, double z, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az;
        double squared = dx * dx + dz * dz;
        double t = squared < 1.0E-6 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / squared));
        return Math.hypot(x - (ax + dx * t), z - (az + dz * t));
    }

    private double clearance(BoryaEntity who, V a, V b, List<M> nearby) {
        EnemyMemory<M, V> positions = memory(who);
        double min = Double.MAX_VALUE;
        for (M mob : nearby) {
            V m = positions.position(mob);
            min = Math.min(min, distanceToSegment(positions.x(m), positions.z(m),
                positions.x(a), positions.z(a), positions.x(b), positions.z(b)));
        }
        return min;
    }

    final boolean notPast(BoryaEntity who, P cell, List<M> nearby) {
        EnemyMemory<M, V> positions = memory(who);
        V start = positionOf(who), end = bottom(cell);
        double ax = positions.x(start), ay = verticalCoordinate(start), az = positions.z(start);
        double dx = positions.x(end) - ax, dy = verticalCoordinate(end) - ay, dz = positions.z(end) - az;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (M mob : nearby) {
            V m = positions.position(mob);
            double mx = positions.x(m) - ax, my = verticalCoordinate(m) - ay, mz = positions.z(m) - az;
            double distance = Math.sqrt(mx * mx + my * my + mz * mz);
            if (distance < 2.0) {
                if (length >= 1.0E-4 && distance >= 1.0E-4 &&
                    (mx * dx + my * dy + mz * dz) / (length * distance) > 0.5) return false;
            } else if (distanceToSegment(positions.x(m), positions.z(m), ax, az,
                    positions.x(end), positions.z(end)) < 2.0) return false;
        }
        return true;
    }

    static <P> P behindOwner(double x, double z, double ownerX, double ownerZ,
            double threatX, double threatZ, Ground<P> ground) {
        double dx = ownerX - threatX, dz = ownerZ - threatZ;
        double length = Math.hypot(dx, dz);
        if (length < 0.01) {
            dx = ownerX - x;
            dz = ownerZ - z;
            length = Math.hypot(dx, dz);
        }
        if (length < 0.01) return null;
        return ground.find((int)Math.floor(ownerX + dx / length * 2), (int)Math.floor(ownerZ + dz / length * 2));
    }

    private P behind(BoryaEntity who, U owner, M threat) {
        EnemyMemory<M, V> pos = memory(who);
        V from = threat != null && pos.alive(threat) ? pos.position(threat) : positionOf(who);
        V to = ownerLocation(owner);
        return behindOwner(who.getX(), who.getZ(), pos.x(to), pos.z(to), pos.x(from), pos.z(from),
            (x, z) -> groundBehind(who, owner, x, z));
    }

    private boolean behindHere(BoryaEntity who, M threat, P cell) {
        EnemyMemory<M, V> pos = memory(who);
        V from = pos.position(threat), target = bottom(cell);
        double dx = who.getX() - pos.x(from), dz = who.getZ() - pos.z(from);
        double tx = pos.x(target) - who.getX(), tz = pos.z(target) - who.getZ();
        double length = Math.hypot(dx, dz) * Math.hypot(tx, tz);
        return length > 0.001 && (dx * tx + dz * tz) / length >= -0.1;
    }

    private boolean enemyBehind(BoryaEntity who, M threat) {
        EnemyMemory<M, V> pos = memory(who);
        V from = pos.position(threat);
        double dx = who.getX() - pos.x(from), dz = who.getZ() - pos.z(from);
        for (M other : otherThreats(who, threat, 3.0)) {
            V m = pos.position(other);
            if ((pos.x(m) - who.getX()) * dx + (pos.z(m) - who.getZ()) * dz > 0) return true;
        }
        return false;
    }

    static int saferSide(double direct, double left, double right) {
        if (Math.max(left, right) <= direct) return 0;
        return left >= right ? 1 : -1;
    }

    private P detour(BoryaEntity who, U you, P goal) {
        EnemyMemory<M, V> enemy = memory(who);
        List<M> nearby = new ArrayList<>();
        for (M m : enemy.angry2()) {
            if (enemy.alive(m) && enemy.know(m) && toOwner(m, you) <= 16.0) nearby.add(m);
        }
        if (nearby.isEmpty()) return null;
        V start = positionOf(who);
        V end = bottom(goal);
        double direct = clearance(who, start, end, nearby);
        if (direct >= 2.0) return null;
        double x = 0.0, z = 0.0;
        for (M m : nearby) {
            V pos = enemy.position(m);
            x += enemy.x(pos);
            z += enemy.z(pos);
        }
        V owner = ownerLocation(you);
        double dx = enemy.x(owner) - x / nearby.size();
        double dz = enemy.z(owner) - z / nearby.size();
        double length = Math.hypot(dx, dz);
        if (length < 0.001) return null;
        dx /= length;
        dz /= length;
        V left = shifted(you, -dz * 3.0, dx * 3.0);
        V right = shifted(you, dz * 3.0, -dx * 3.0);
        double l = Math.min(clearance(who, start, left, nearby), clearance(who, left, end, nearby));
        double r = Math.min(clearance(who, start, right, nearby), clearance(who, right, end, nearby));
        int side = saferSide(direct, l, r);
        return side == 0 ? null : cell(side > 0 ? left : right);
    }

    interface Ground<P> {
        P find(int x, int z);
    }

    /** Try the full escape radius before falling back to a closer cell. */
    static <P> P escapePoint(double x, double z, double angle, double radius, int shift,
            Ground<P> ground, java.util.function.ToDoubleFunction<P> separation) {
        for (double range : new double[]{radius, radius * 0.7}) {
            for (int i = shift; i < AWAY_FAN.length; i++) {
                double heading = angle + AWAY_FAN[i];
                int cx = (int)Math.floor(x + Math.cos(heading) * range);
                int cz = (int)Math.floor(z + Math.sin(heading) * range);
                P cell = ground.find(cx, cz);
                if (cell != null && separation.applyAsDouble(cell) >= range - 1.0) return cell;
            }
        }
        return null;
    }

    static <P> P nearestCover(Ground<P> ground, java.util.function.Predicate<P> protectedFromArrows) {
        P best = null;
        int closest = 101;
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                int squared = dx * dx + dz * dz;
                if (squared >= closest) continue;
                P cell = ground.find(dx, dz);
                if (cell != null && protectedFromArrows.test(cell)) {
                    closest = squared;
                    best = cell;
                }
            }
        }
        return best;
    }

    private P besideRunning(BoryaEntity who, U you) {
        EnemyMemory<M, V> positions = memory(who);
        V gaze = ownerView(you);
        if (Math.hypot(positions.x(gaze), positions.z(gaze)) < 0.01) {
            V owner = ownerLocation(you);
            gaze = offset(who.getX() - positions.x(owner), who.getZ() - positions.z(owner));
        }
        return beside(who, you, gaze);
    }

    /** Stand on the nearer shoulder; when the owner stops, keep the current radial direction. */
    static <P> P shoulder(double x, double z, double ox, double oz, double motionX, double motionZ, Ground<P> ground) {
        double length = Math.hypot(motionX, motionZ);
        double dx, dz;
        if (length < 0.01) {
            double distance = Math.max(0.01, Math.hypot(x - ox, z - oz));
            dx = (x - ox) / distance;
            dz = (z - oz) / distance;
        } else {
            dx = -motionZ / length;
            dz = motionX / length;
            if (dx * (x - ox) + dz * (z - oz) < 0.0) {
                dx = -dx;
                dz = -dz;
            }
        }
        return ground.find((int)Math.floor(ox + dx * 2.0), (int)Math.floor(oz + dz * 2.0));
    }

    private P beside(BoryaEntity who, U you, V movement) {
        EnemyMemory<M, V> positions = memory(who);
        V owner = ownerLocation(you);
        double x = movement == null ? 0.0 : positions.x(movement);
        double z = movement == null ? 0.0 : positions.z(movement);
        P shoulder = shoulder(who.getX(), who.getZ(), positions.x(owner), positions.z(owner),
            x, z, (cx, cz) -> shoulderCell(who, you, cx, cz));
        if (shoulder != null) return shoulder;
        P nearby = nearOwnerCell(who, you);
        if (nearby != null) return nearby;
        P feet = ownerCell(you);
        P surface = water(who, feet) ? feet : vertical(feet, -1);
        if (!water(who, surface)) return null;
        P above = vertical(surface, 1);
        while (water(who, above)) {
            surface = above;
            above = vertical(surface, 1);
        }
        return surface;
    }
}
