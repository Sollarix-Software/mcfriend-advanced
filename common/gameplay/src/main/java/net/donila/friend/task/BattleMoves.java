package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Combat decisions shared by all loaders. Coordinates and native hit effects come from Fight. */
public abstract class BattleMoves<M, P, L, A, S> extends CombatSession<M, P, L, A> {
    enum Side { CANNOT, EVENLY, STAIR }
    final void prepareMelee(long now) {
        this.readyIn = now + HIT_EVERY;
        this.leaving = LEAVING;
    }

    final boolean markMelee(BoryaEntity who, M m, long now) {
        BORYA_BEAT.put(id(m), who);
        boolean explosive = creeper(m);
        if (explosive) this.bounceTo = now + BOUNCE_TICK;
        return explosive;
    }

    final void landed(M m, float previousHealth, boolean primary) {
        this.myDamage.merge(id(m), Math.max(0.0F, previousHealth - health(m)), Float::sum);
        this.alongBeat(m);
        // Secondary targets of a sweep count towards the group, not as extra strikes.
        if (primary) {
            this.beat = true;
            this.hit2++;
        }
    }

    final void fired(BoryaEntity who, M m) {
        BORYA_BEAT.put(id(m), who);
        this.alongBeat(m);
        this.myDamage.merge(id(m), BOW_DAMAGE, Float::sum);
        this.beat = true;
        this.hit2++;
    }

    static boolean maySwitch(boolean currentAlive, boolean behindOwner, long elapsed) {
        return !currentAlive || elapsed >= (behindOwner ? SWITCH_BEHIND_BACK_N : SWITCH);
    }

    @Override
    void beforeBrawl(BoryaEntity who, M m, long now2) {
        if (this.phraseBrawlIn >= 0L && now2 >= this.phraseBrawlIn) {
            this.phraseBrawlIn = -1L;
            if (!this.beat) {
                this.phraseIn = now2;
                boolean onPrepYouDat = targetsPlayer(m);
                McFriend.LOGGER
                    .info(
                        "Боря: дерусь — {} в {} бл, {}, сумма {} из {}",
                        new Object[]{
                            mobName(m),
                            String.format(Locale.ROOT, "%.1f", distance(who, m)),
                            onPrepYouDat ? "на тебе, помогаю" : "на мне",
                            String.format(Locale.ROOT, "%.1f", sum(who, m)),
                            String.format(Locale.ROOT, "%.1f", Confidence.RULES.stock(who))
                        }
                    );
                if (onPrepYouDat) {
                    this.help(who, m);
                } else {
                    Remark.say2(who, Lines.FIGHT_FIGHT_HIM, this, marks(who, m));
                }
            }
        }
    }

    private void help(BoryaEntity who, M m) {
        Set<String> mark2 = marks(who, m);
        List<String> moreExact = new ArrayList<>();
        if (mark2.contains("много")) {
            moreExact.add("много");
        }

        for (String landmark : Enemies.LANDMARK) {
            if (mark2.contains(landmark)) {
                moreExact.add(landmark);
            }
        }

        String group = group(m);
        if (!group.isEmpty()) {
            moreExact.add(group);
        }

        for (String mark : moreExact) {
            if (Lines.withMark2(Lines.FIGHT_HELP, mark)) {
                Remark.say2(who, Lines.FIGHT_HELP, this, mark2, Set.of(mark));
                return;
            }
        }

        Set<String> sharedValues = new HashSet<>(mark2);
        sharedValues.removeAll(Enemies.GROUP);
        sharedValues.removeAll(Enemies.LANDMARK);
        sharedValues.remove("много");
        Remark.say2(who, Lines.FIGHT_HELP, this, sharedValues);
    }

    void alongWillReach(BoryaEntity who, M m, long now2) {
        if (this.tookOutWith < 0L) {
            this.tookOutWith = now2;
        }

        if (now2 - this.tookOutWith > 200L) {
            McFriend.LOGGER.info("Боря: драка — {} не достать, бросаю", mobName(m));
            this.notTakeTo = now2 + 100L;
            this.ended = true;
        } else {
            P there2 = position(m);
            boolean arrow2 = ranged(m);
            boolean onPrepHim = threatens(who, m);
            boolean shield = arrow2 && Gear.canShield(who);
            if (shield && onPrepHim && (projectileNear(who, m)) && who.gear().tookOutShield(who)) {
                who.liftsShield();
            } else if (!arrow2 && onPrepHim && distance(who, m) <= 4.0 && Gear.canShield(who) && who.gear().tookOutShield(who)) {
                who.liftsShield();
            } else {
                who.lowerItShield();
            }

            boolean droveOff = this.whereTo == null || squared(there2, this.whereTo) > 2.25;
            if (droveOff && now2 - this.sentOffIn >= 10L) {
                this.sentOffIn = now2;
                this.whereTo = there2;
                who.hurry(true);
                who.caughtUp(distance(who, m) > 6.0);
                send(who, there2);
            }
        }
    }

    boolean jump(BoryaEntity who, M m, long now2) {
        if (Gear.canJump(who) && now2 >= this.withoutJumpTo && grounded(who) && !ErrandWorld.wet(who) && !who.isInLava() && !Fight.climbing(who)) {
            if (creeper(m) && hissing(m) && !safeLeap(who, m, JUMP_TO_GROUND)) {
                return false;
            } else {
                double went = approach(who, m);
                if (!(horizontal(who, m) - went * 6.0 > 2.6) && !withinReach(who, m, went)) {
                    for (M z2 : hostiles(who)) {
                        if (z2 != m && alive(z2) && threatens(who, z2) && withinReach(who, z2, approach(who, z2))) {
                            return false;
                        }
                    }

                    if (overhead(who)) {
                        this.leaving = 0;
                        launch(who);
                        this.jumpIn = now2;
                        return true;
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    boolean inJump(BoryaEntity who, M m, long now2) {
        if (grounded(who)) {
            return now2 - this.jumpIn <= 2L;
        }

        if (now2 - this.jumpIn > 16L) {
            this.jumpIn = -1L;
            return false;
        }

        if (now2 >= this.readyIn && descending(who) && horizontal(who, m) <= 3.0 && lineOfSight(who, m)) {
            who.lowerItShield();
            this.jumpIn = -1L;
            this.hit(who, m, now2, true);
            returnAfterJump(who, m);
        }

        return true;
    }

    boolean grazes(BoryaEntity who, M m, long now2) {
        if (this.beat
            && targetsPlayer(m)
            && close(m)
            && hasAttack(m)
            && !strongGolem(m)) {
            if (this.grazesIn < 0L) {
                this.grazesIn = now2 + 60L + scatter(who);
            }

            if (now2 < this.grazesIn) {
                return false;
            }

            this.grazesIn = now2 + 60L + scatter(who);
            float facing = (float)(Math.atan2(who.getZ() - z(m), who.getX() - x(m)) * 180.0 / Math.PI) - 90.0F;
            boolean landed = graze(who, m, facing);
            McFriend.LOGGER
                .info(
                    "Боря: {} на тебе задел меня, попал {}, здоровье {}",
                    new Object[]{mobName(m), landed, String.format(Locale.ROOT, "%.1f", who.getHealth())}
                );
            return landed;
        } else {
            return false;
        }
    }

    void enemy(BoryaEntity who, M m, long now2) {
        L you = nearby(who);
        float my = this.myDamage.getOrDefault(id(m), 0.0F);
        float your = you == null ? 0.0F : YOUR_DAMAGE.getOrDefault(id(m), 0.0F);
        boolean behindByYou = this.fromBehindBackN && you != null && targetable(you);
        if (my <= 0.0F && your <= 0.0F && !behindByYou) {
            this.onPrepWhomGen = target(m);
        } else {
            L must = !(your > my) && !behindByYou ? self(who) : you;
            if (must == self(who) && you != null && strongGolem(m)) {
                must = you;
            }

            if (behindByYou) {
                for (M other : hostiles(who)) {
                    if (other != m && alive(other) && currentTarget(other) == self(who) && close(other)) {
                        aim(other, you);
                    }
                }
            }

            if (must != this.onPrepWhomGen) {
                boolean behindBackN = you != null && ownerDistance(who, you) < 3.0;
                if (maySwitch(this.onPrepWhomGen != null && living(this.onPrepWhomGen), behindBackN, now2 - this.againKeyIn)) {
                    this.onPrepWhomGen = must;
                    this.againKeyIn = now2;
                }
            }

            if (this.onPrepWhomGen != null && living(this.onPrepWhomGen) && currentTarget(m) != this.onPrepWhomGen) {
                aim(m, this.onPrepWhomGen);
            }
        }
    }

    boolean shield(BoryaEntity who, M m, boolean projectile, boolean crossbowOnly) {
        if (crossbowOnly && !hasCrossbow(m)) return false;
        if (projectile && !projectileNear(who, m)) return false;
        return Gear.canShield(who) && threatens(who, m) && who.gear().tookOutShield(who);
    }

    boolean safeShot(BoryaEntity who, M m, double far) {
        return !(creeper(m) && hissing(m) && far < 6)
            && Gear.canBow(who) && lineOfSight(who, m) && !obstructed(who, m);
    }

    boolean holdAhead(BoryaEntity who, M m, long now2) {
        if (Gear.canShield(who) && now2 >= this.aheadNotTo) {
            List<M> angry2 = new ArrayList<>();
            M nearest2 = null;

            for (M z2 : hostiles(who)) {
                if (!ranged(z2) || !hasCrossbow(z2)) {
                    double far = distance(who, z2);
                    if (alive(z2) && far <= 10.0 && (threatens(who, z2) || far <= 4.0)) {
                        angry2.add(z2);
                        nearest2 = nearest2 != null && !(far < distance(who, nearest2)) ? nearest2 : z2;
                    }
                }
            }

            if (angry2.size() < 2) {
                this.aheadWith = -1L;
                return false;
            }

            double bX = x(m) - who.getX();
            double bZ = z(m) - who.getZ();
            double gd = Math.max(0.01, Math.hypot(bX, bZ));
            double THRESHOLD = Math.cos(Math.toRadians(70.0));
            boolean allFront = true;

            for (M z2 : angry2) {
                double x = x(z2) - who.getX();
                double z = z(z2) - who.getZ();
                double d3 = Math.max(0.01, Math.hypot(x, z));
                allFront &= (x * bX + z * bZ) / (d3 * gd) >= THRESHOLD;
            }

            if (allFront) {
                this.aheadWith = -1L;
                return false;
            }

            if (this.aheadWith < 0L) {
                this.aheadWith = now2;
            } else if (now2 - this.aheadWith > 60L) {
                this.aheadWith = -1L;
                this.aheadNotTo = now2 + 60L;
                return false;
            }

            double cx = 0.0;
            double cz = 0.0;

            for (M z2 : angry2) {
                cx += x(z2) / angry2.size();
                cz += z(z2) / angry2.size();
            }

            double ux = who.getX() - cx;
            double uz = who.getZ() - cz;
            if (Math.hypot(ux, uz) < 0.5) {
                ux = who.getX() - x(nearest2);
                uz = who.getZ() - z(nearest2);
            }

            double ud = Math.max(0.01, Math.hypot(ux, uz));
            ux /= ud;
            uz /= ud;
            double must = 0.0;

            for (M z2 : angry2) {
                double along = (x(z2) - cx) * ux + (z(z2) - cz) * uz;
                double across = Math.abs((x(z2) - cx) * -uz + (z(z2) - cz) * ux);
                must = Math.max(must, along + across / Math.tan(Math.toRadians(60.0)));
            }

            P thereTo = cell(cx + ux * (must + 1.0), who.getY(), cz + uz * (must + 1.0));
            if (distance(who, nearest2) <= 2.5 && who.gear().tookOutShield(who)) {
                who.liftsShield();
            } else {
                who.lowerItShield();
            }

            if (who.goalsMove() != null || who.searchRoad()) {
                who.stop();
            }

            this.whereTo = null;
            if (!faceToward(who, m, thereTo)) {
                this.aheadWith = -1L;
                this.aheadNotTo = now2 + 60L;
                return false;
            }

            if (distance(who, m) <= 2.6 && now2 >= this.readyIn && lineOfSight(who, m)) {
                who.lowerItShield();
                this.hit(who, m, now2, Fight.falls(who));
            }

            return true;
        } else {
            return false;
        }
    }

    boolean inCrowd(BoryaEntity who, M m, double far, long now2) {
        if (creeper(m)) {
            this.crowdWaitWith = -1L;
            return false;
        }

        List<M> angry2 = new ArrayList<>();
        M nearest2 = null;

        for (M z2 : hostiles(who)) {
            if (alive(z2) && !(creeper(z2)) && threatens(who, z2) && distance(who, z2) <= 8.0) {
                angry2.add(z2);
                nearest2 = nearest2 != null && !(distance(who, z2) < distance(who, nearest2)) ? nearest2 : z2;
            }
        }

        if (angry2.size() < 2) {
            this.crowdWaitWith = -1L;
            return false;
        }

        if (distance(who, nearest2) < 2.0 && this.offFromCrowd(who, m, angry2, nearest2)) {
            if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                who.stop();
            }

            this.whereTo = null;
            this.crowdWaitWith = -1L;
            if (far <= 2.6 && now2 >= this.readyIn && lineOfSight(who, m)) {
                who.lowerItShield();
                this.hit(who, m, now2, Fight.falls(who));
            }

            return true;
        } else {
            if (far <= 2.6) {
                this.crowdWaitWith = -1L;
                return false;
            }

            boolean move = false;

            for (M z2 : angry2) {
                move |= advancing(z2);
            }

            if (!move) {
                this.crowdWaitWith = -1L;
                return false;
            }

            if (this.crowdWaitWith < 0L) {
                this.crowdWaitWith = now2;
            }

            if (now2 - this.crowdWaitWith > 60L) {
                return false;
            }

            if (who.goalsMove() != null || who.searchRoad()) {
                who.stop();
            }

            this.whereTo = null;
            return true;
        }
    }

    private boolean offFromCrowd(BoryaEntity who, M m, List<M> angry2, M nearest2) {
        double cx = 0.0;
        double cz = 0.0;

        for (M z2 : angry2) {
            cx += x(z2) / angry2.size();
            cz += z(z2) / angry2.size();
        }

        double ux = who.getX() - cx;
        double uz = who.getZ() - cz;
        if (Math.hypot(ux, uz) < 0.5) {
            ux = who.getX() - x(nearest2);
            uz = who.getZ() - z(nearest2);
        }

        double ud = Math.max(0.01, Math.hypot(ux, uz));
        P thereTo = cell(who.getX() + ux / ud * 2.0, who.getY(), who.getZ() + uz / ud * 2.0);
        return faceToward(who, m, thereTo);
    }

    boolean dodges(BoryaEntity who, M m, long now2) {
        if (ranged(m) && !Gear.canShield(who) && threatens(who, m)) {
            double kx = x(m) - who.getX();
            double towardZ = z(m) - who.getZ();
            double far = Math.max(0.01, Math.hypot(kx, towardZ));
            float faceSkin = yaw(towardZ, kx);
            float AHEAD = (float)Math.min(1.0, Math.max(-0.5, (far - 5.0) / 4.0));
            boolean crossbowCharged = hasCrossbow(m) && loaded(m);
            if (crossbowCharged || drawing(m) && drawTime(m) >= 4) {
                boolean began = now2 <= this.asideTo;
                if (!began) {
                    int sides = -this.asideSides;
                    Side thereTo = checkSide(who, faceSkin, AHEAD, sides);
                    Side back = checkSide(who, faceSkin, AHEAD, -sides);
                    if (thereTo == Side.CANNOT || thereTo == Side.STAIR && back == Side.EVENLY) {
                        sides = -sides;
                    }

                    Side side = checkSide(who, faceSkin, AHEAD, sides);
                    if (side == Side.STAIR || crossbowCharged || drawTime(m) >= 12) {
                        began = true;
                        this.asideSides = sides;
                        describe(
                            who,
                            m,
                            drawTime(m),
                            side == Side.CANNOT
                                ? "некуда: по бокам стена, яма или вода"
                                : (sides > 0 ? "боком влево" : "боком вправо") + (side == Side.STAIR ? ", на ступеньку" : "")
                        );
                    }
                }

                if (began) {
                    this.asideTo = now2 + 5L;
                }
            }

            if (now2 > this.asideTo) {
                return false;
            }

            if (checkSide(who, faceSkin, AHEAD, this.asideSides) == Side.CANNOT) {
                if (checkSide(who, faceSkin, AHEAD, -this.asideSides) == Side.CANNOT) {
                    return false;
                }

                this.asideSides = -this.asideSides;
            }

            if (grounded(who) && stair(who, faceSkin, AHEAD, this.asideSides)) {
                stepUp(who);
            }

            if (who.goalsMove() != null || who.searchRoad()) {
                who.stop();
            }

            this.whereTo = null;
            sidestep(who, faceSkin, AHEAD, 0.28 / (2.158 * walkingSpeed(who)));
            who.lowerItShield();
            if (far <= 2.6 && now2 >= this.readyIn && lineOfSight(who, m)) {
                this.hit(who, m, now2, Fight.falls(who));
            }

            return true;
        } else {
            return false;
        }
    }

    @Override
    void bounce(BoryaEntity who, M enemy, long tick) {
        P goal = destination(who);
        if (bounceWhereTo != null && bounceWhereTo.equals(goal)
                && (who.searchRoad() || !who.getRoute().isEmpty())
                && squared(goal, position(enemy)) > squared(feet(who), position(enemy))) return;
        if (bounceWhereTo != null && tick - bounceIn < 10L) return;

        whereTo = retreat(who, enemy, BOUNCE);
        if (whereTo == null) {
            double dx = who.getX() - x(enemy);
            double dz = who.getZ() - z(enemy);
            double length = Math.max(0.01, Math.hypot(dx, dz));
            whereTo = surface(who, (int)Math.floor(who.getX() + dx / length * BOUNCE),
                (int)Math.floor(who.getZ() + dz / length * BOUNCE));
        }
        sentOffIn = bounceIn = tick;
        who.hurry(true);
        sendRetreat(who, whereTo);
        bounceWhereTo = destination(who);
        logBounce(who, enemy, whereTo);
    }

    private Side checkSide(BoryaEntity who, float yaw, float forward, int direction) {
        Side result = Side.EVENLY;
        for (int step = 1; step <= 2; step++) {
            P ground = groundAlongMove(who, yaw, forward, direction, 0.8 * step);
            if (ground == null) return Side.CANNOT;
            if (blockY(ground) > Fight.feetY(who)) {
                if (!overhead(who)) return Side.CANNOT;
                result = Side.STAIR;
            }
        }
        return result;
    }

    private boolean stair(BoryaEntity who, float yaw, float forward, int direction) {
        P ground = groundAlongMove(who, yaw, forward, direction, 1.4);
        return ground != null && blockY(ground) == Fight.feetY(who) + 1;
    }

    private P groundAlongMove(BoryaEntity who, float yaw, float forward, int direction, double distance) {
        float radians = yaw * (float)(Math.PI / 180.0);
        double sin = sine(radians);
        double cos = cosine(radians);
        double dx = direction * cos - forward * sin;
        double dz = forward * cos + direction * sin;
        double length = Math.max(0.01, Math.hypot(dx, dz));
        P ground = ground(who, (int)Math.floor(who.getX() + dx / length * distance),
            (int)Math.floor(who.getZ() + dz / length * distance));
        return ground != null && !burning(who, ground) ? ground : null;
    }

    @Override
    double horizontal(BoryaEntity who, M mob) {
        return Math.hypot(x(mob) - who.getX(), z(mob) - who.getZ());
    }

    private boolean advancing(M mob) {
        return mobile(mob) && Math.hypot(vx(mob), vz(mob)) > CROWD_MOVED;
    }

    private double approach(BoryaEntity who, M mob) {
        return closingSpeed(who.getX() - x(mob), who.getZ() - z(mob), vx(mob), vz(mob));
    }

    private boolean withinReach(BoryaEntity who, M mob, double speed) {
        if (mobile(mob) && threatens(who, mob)) {
            double movement = movementSpeed(mob);
            speed = Math.max(speed, MOVE_BEHIND_TICK * movement * movement);
        }
        double dx = who.getX() - x(mob);
        double dz = who.getZ() - z(mob);
        double length = Math.max(0.01, Math.hypot(dx, dz));
        double shift = jumpDisplacement(length, speed);
        return intersects(who, mob, dx / length * shift, dz / length * shift, Math.sqrt(2.04) - 0.6 + JUMP_STOCK);
    }

    private boolean projectileNear(BoryaEntity who, M mob) {
        if (ranged(mob) && (hasCrossbow(mob) ? loaded(mob) : using(mob) && drawTime(mob) >= 6)) return true;
        for (A arrow : arrows(who, mob)) {
            if (flying(who, arrow)) return true;
        }
        return false;
    }

    @Override
    void past(BoryaEntity who) {
        for (A arrow : arrows(who, null)) {
            if (flying(who, arrow)) fliesBorya.putIfAbsent(arrowId(arrow), arrow);
        }
        java.util.Iterator<A> iterator = fliesBorya.values().iterator();
        while (iterator.hasNext()) {
            A arrow = iterator.next();
            if (arrowAlive(arrow) && flying(who, arrow)) continue;
            iterator.remove();
            if (arrowAlive(arrow) && torsoDistance(who, arrow) <= PAST_NEARBY
                    && !who.arrowHitIt(arrowId(arrow)) && mentionMiss(who)) {
                McFriend.LOGGER.info("Боря: стрела мимо");
                Remark.say2(who, Lines.FIGHT_PAST, this);
            }
        }
    }

    abstract P destination(BoryaEntity who);
    abstract P feet(BoryaEntity who);
    abstract P retreat(BoryaEntity who, M mob, double radius);
    abstract P surface(BoryaEntity who, int x, int z);
    abstract void sendRetreat(BoryaEntity who, P to);
    abstract void logBounce(BoryaEntity who, M mob, P to);
    abstract int blockY(P pos);
    abstract double sine(float angle);
    abstract double cosine(float angle);
    abstract P ground(BoryaEntity who, int x, int z);
    abstract boolean burning(BoryaEntity who, P pos);
    abstract boolean mobile(M mob);
    abstract double vx(M mob);
    abstract double vz(M mob);
    abstract double movementSpeed(M mob);
    abstract boolean intersects(BoryaEntity who, M mob, double dx, double dz, double margin);
    abstract boolean using(M mob);
    abstract List<A> projectiles(BoryaEntity who, double range, java.util.function.Predicate<A> filter);
    abstract M shooter(A arrow);
    abstract boolean angry(M other);

    private List<A> arrows(BoryaEntity who, M source) {
        return projectiles(who, 24.0, arrow -> {
            if (!arrowAlive(arrow)) return false;
            M owner = shooter(arrow);
            return source != null ? owner == source : owner != null && angry(owner);
        });
    }

    static boolean bystander(Object candidate, BoryaEntity who, Object target, boolean alive,
                             boolean player, java.util.function.BooleanSupplier hostile) {
        return candidate != who && candidate != target && alive && !player && !hostile.getAsBoolean();
    }

    static float huntingPower(double sum, java.util.function.DoubleSupplier stock) {
        return sum <= 0.0 ? 1.0F : huntStrength(stock.getAsDouble(), sum);
    }

    abstract void drawSword(BoryaEntity who, M mob);
    abstract void returnSword(BoryaEntity who, M mob);

    @Override final void equip(BoryaEntity who, M mob, boolean fresh) {
        if (fresh) drawSword(who, mob);
        else returnSword(who, mob);
    }
    abstract boolean flying(BoryaEntity who, A arrow);
    abstract UUID arrowId(A arrow);
    abstract boolean arrowAlive(A arrow);
    abstract double torsoDistance(BoryaEntity who, A arrow);
    abstract boolean mentionMiss(BoryaEntity who);

    @Override
    void shot(BoryaEntity who, M mob, long tick) {
        stopUse(who);
        readyIn = tick + BOW_PAUSE;
        S bow = held(who);
        A arrow = createArrow(who, bow);
        double dx = x(mob) - who.getX();
        double dz = z(mob) - who.getZ();
        double length = Math.max(0.01, Math.hypot(dx, dz));
        placeArrow(arrow, who.getX() + dx / length * BOW_AHEAD, who.getEyeY() - BOW_LOWER_EYE,
            who.getZ() + dz / length * BOW_AHEAD);
        dx = x(mob) - arrowX(arrow);
        dz = z(mob) - arrowZ(arrow);
        double dy = aimHeight(mob) - arrowY(arrow) + Math.hypot(dx, dz) * 0.2;
        shoot(arrow, dx, dy, dz, 1.6F, BOW_SCATTER);
        release(who, arrow, bow);
        wear(who, bow);
        if (unarmed(who)) {
            McFriend.LOGGER.info("Боря: лук сломался");
            Remark.say2(who, Lines.FIGHT_BROKE, this, java.util.Collections.singleton("лук"));
        } else if (!Gear.existsArrow(who)) {
            McFriend.LOGGER.info("Боря: стрелы кончились");
            Remark.say2(who, Lines.FIGHT_ARROW_NO, this);
        }
        fired(who, mob);
    }

    @Override
    void hit(BoryaEntity who, M mob, long tick, boolean inJump) {
        prepareMelee(tick);
        swing(who);
        float previous = health(mob);
        S weapon = held(who);
        boolean sword = sword(weapon);
        float damage = sword ? swordDamage(weapon, mob) : FIST;
        boolean sweep = sword && Gear.canSpan(who);
        boolean explosive = markMelee(who, mob, tick);
        L previousTarget = target(mob);
        float applied = strikeDamage(damage, inJump);
        boolean hit = strike(who, mob, applied);
        logStrike(who, mob, hit, previous, inJump);
        if (!hit) return;

        restoreTarget(mob, previousTarget);
        if (explosive) knockBack(who, mob, applied, 0.5);
        impact(who, mob, sword, inJump);
        landed(mob, previous, true);
        if (sweep) sweep(who, mob, damage);
        if (sword) {
            wear(who, weapon);
            if (unarmed(who)) {
                McFriend.LOGGER.info("Боря: меч сломался");
                Remark.say2(who, Lines.FIGHT_BROKE, this, java.util.Collections.singleton("меч"));
                equip(who, mob, true);
            }
        }
    }

    private void sweep(BoryaEntity who, M primary, float damage) {
        float applied = sweepDamage(damage);
        boolean anyHit = false;
        for (M other : sweepTargets(who, primary)) {
            L victim = target(other);
            if ((victim != who && !player(victim)) || distanceSquared(who, other) > 9.0) continue;
            float previous = health(other);
            BORYA_BEAT.put(id(other), who);
            L previousTarget = target(other);
            if (strike(who, other, applied)) {
                restoreTarget(other, previousTarget);
                knockBack(who, other, applied, 0.4);
                landed(other, previous, false);
                anyHit = true;
            }
        }
        if (anyHit) {
            double dx = x(primary) - who.getX();
            double dz = z(primary) - who.getZ();
            double length = Math.max(0.01, Math.hypot(dx, dz));
            sweepEffect(who, dx / length, dz / length);
        }
    }

    @Override
    boolean canFight(BoryaEntity who, M mob) {
        return allowedInBattle(who, mob) && manageable(who, mob) && !woundedDefending(who, mob);
    }

    @Override
    boolean canContinue(BoryaEntity who, M mob) {
        return manageable(who, mob) && !net.donila.friend.meter.Tiredness.tired(who) && !woundedDefending(who, mob);
    }

    private boolean woundedDefending(BoryaEntity who, M mob) {
        return who.wounded() && targetsPlayer(mob) && close(mob);
    }

    @Override
    M whomGen(BoryaEntity who) {
        M candidate = fightTarget(who);
        return avoidTarget(who, candidate) ? null : candidate;
    }

    @Override
    protected M homeAttacker(BoryaEntity who) {
        if ((!who.inPathHome() && !who.guidingHome()) || who.hurtTime <= 0) return null;
        return hostileAttacker(who);
    }

    abstract S held(BoryaEntity who);
    abstract boolean unarmed(BoryaEntity who);
    abstract A createArrow(BoryaEntity who, S bow);
    abstract void placeArrow(A arrow, double x, double y, double z);
    abstract double arrowX(A arrow);
    abstract double arrowY(A arrow);
    abstract double arrowZ(A arrow);
    abstract double aimHeight(M mob);
    abstract void shoot(A arrow, double dx, double dy, double dz, float speed, float scatter);
    abstract void release(BoryaEntity who, A arrow, S bow);
    abstract void wear(BoryaEntity who, S weapon);
    abstract void swing(BoryaEntity who);
    abstract boolean sword(S weapon);
    abstract float swordDamage(S weapon, M mob);
    abstract boolean strike(BoryaEntity who, M m, float damage);
    abstract void logStrike(BoryaEntity who, M mob, boolean hit, float previous, boolean inJump);
    abstract boolean player(L entity);
    abstract void resumeAnger(M mob, L previous);

    private void restoreTarget(M mob, L previous) {
        if (previous != null && player(previous) && living(previous) && strongGolem(mob)) {
            resumeAnger(mob, previous);
        }
    }
    abstract void knockBack(BoryaEntity who, M m, float damage, double power);
    abstract void impact(BoryaEntity who, M m, boolean sword, boolean inJump);
    abstract List<M> inReach(BoryaEntity who, M primary, double horizontal, double vertical,
                             java.util.function.Predicate<M> filter);

    private List<M> sweepTargets(BoryaEntity who, M primary) {
        return inReach(who, primary, 1.0, 0.25, other -> other != primary && alive(other) && angry(other));
    }
    abstract double distanceSquared(BoryaEntity who, M mob);
    abstract void sweepEffect(BoryaEntity who, double dx, double dz);
    abstract boolean allowedInBattle(BoryaEntity who, M mob);
    abstract boolean manageable(BoryaEntity who, M mob);
    abstract boolean dangerous(M target);

    private boolean avoidTarget(BoryaEntity who, M target) {
        return dangerous(target) || target != null && net.donila.friend.module.ZombieAwarenessModule.retreat(who, target);
    }
    abstract M attacker(BoryaEntity who);

    private M hostileAttacker(BoryaEntity who) {
        M hit = attacker(who);
        return hit != null && angry(hit) ? hit : null;
    }

    abstract Set<String> marks(BoryaEntity who, M m);
    abstract boolean targetsPlayer(M m);
    abstract boolean close(M m);
    abstract boolean strongGolem(M m);
    abstract boolean hasAttack(M m);
    abstract int scatter(BoryaEntity who);
    abstract L nearby(BoryaEntity who);
    abstract L self(BoryaEntity who);
    abstract boolean targetable(L you);
    abstract boolean living(L target);
    abstract double ownerDistance(BoryaEntity who, L you);
    abstract L currentTarget(M m);
    abstract void aim(M m, L target);
    abstract List<M> hostiles(BoryaEntity who);
    abstract P position(M m);
    abstract boolean ranged(M m);
    abstract boolean threatens(BoryaEntity who, M m);
    abstract boolean hasCrossbow(M m);
    abstract boolean loaded(M m);
    abstract boolean drawing(M m);
    abstract int drawTime(M m);
    abstract boolean obstructed(BoryaEntity who, M m);
    abstract double squared(P from, P to);
    abstract void send(BoryaEntity who, P to);

    abstract boolean safeLeap(BoryaEntity who, M m, int delay);
    abstract boolean overhead(BoryaEntity who);
    abstract void launch(BoryaEntity who);
    abstract boolean descending(BoryaEntity who);
    abstract void returnAfterJump(BoryaEntity who, M m);
    abstract double x(M m);
    abstract double z(M m);
    abstract P cell(double x, double y, double z);
    abstract boolean faceToward(BoryaEntity who, M m, P to);
    abstract float yaw(double z, double x);
    abstract void describe(BoryaEntity who, M m, int tick, String text);
    abstract void stepUp(BoryaEntity who);
    abstract void sidestep(BoryaEntity who, float faceSkin, float ahead, double scale);
    abstract double walkingSpeed(BoryaEntity who);
    abstract boolean graze(BoryaEntity who, M m, float facing);
}
