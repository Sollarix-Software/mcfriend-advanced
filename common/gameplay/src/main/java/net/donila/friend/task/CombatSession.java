package net.donila.friend.task;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Combat lifecycle, threat tracking and outcomes. Native adapters supply entities and item actions. */
public abstract class CombatSession<M, P, L, A> extends CombatTactics<M, P> {
    static int threatReward(boolean golem, double threat) {
        return golem ? 5 : (int)Math.min(threat, 50.0);
    }

    static void victory(UUID id, Fight.Victim enemy) {
        BoryaEntity who = defeated(id);
        if (who == null) return;
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(who)) {
            boolean golem = enemy.golem();
            int weight = threatReward(golem, golem ? 0.0 : Confidence.RULES.weight(enemy.mob, Gear.netheriteAll(who)));
            int level = gainExperience(weight, enemy.mob.getName().getString());
            if (level > 0 && ErrandWorld.server(who)) {
                Fight.celebrate(who);
                who.showLevelN();
                Fight.audience(who).forEach(player -> {
                    if (who.allowsControl(player) && player.distanceTo(who) <= 32.0) Fight.announce(player, level);
                });
            }
        }
    }

    static <E, P extends E> boolean blockedShot(Iterable<? extends P> players, java.util.function.Predicate<P> spectator,
            java.util.function.Supplier<? extends Iterable<E>> bystanders, java.util.function.Predicate<E> hit) {
        for (P player : players) if (!spectator.test(player) && hit.test(player)) return true;
        for (E entity : bystanders.get()) if (hit.test(entity)) return true;
        return false;
    }

    static final int RANK = 56;
    public static boolean always;
    public static final String WITHOUT_BRAWL = "mcfriend.без_драки";
    static final float FIST = 2.0F;
    static final double TOOK_OUT = 2.6;
    static final int HIT_EVERY = 12;
    static final int LEAVING = 8;
    static final double ON_PREP_BORYA = 16.0;
    public static final double ON_PREP_YOU_DAT = 32.0;
    static final double HOLD = 40.0;
    static final int NOT_TOOK_OUT = 200;
    static final int AFTER_THROW = 100;
    static final int HOLD_WITHOUT_GOALS = 30;
    static final int SHIFT_N_GOALS = 20;
    static final double BOW_NEAREST = 5.0;
    static final double BOW_FAR = 16.0;
    static final int BOW_DRAWSTRING = 20;
    static final int BOW_PAUSE = 10;
    static final float BOW_SCATTER = 2.0F;
    static final float BOW_DAMAGE = 3.0F;
    static final int ASIDE_WITH_TICK = 12;
    static final int ASIDE_WITH_TICK_ON_PREP_STEP = 4;
    static final int ASIDE_AFTER = 5;
    static final double ASIDE_STRAIGHT = 5.0;
    static final double ASIDE_BEHIND_TICK = 0.28;
    static final double MOVE_BEHIND_TICK = 2.158;
    static final double BOW_AHEAD = 0.5;
    static final double BOW_LOWER_EYE = 0.2;
    static final double BOUNCE = 8.0;
    static final int BOUNCE_TICK = 30;
    static final double CREEPER_DANGEROUS = 6.0;
    static final double RUN_BEHIND_TICK = 0.28;
    static final int RUN_UP = 3;
    static final int PIT_LOOK = 6;
    static final int PIT_HIGHER = 2;
    static final double CREEPER_DISCARD = 0.5;
    long bounceTo;
    static final double SHIELD_NEARBY = 4.0;
    static final int NOT_TOWARD_YOU_DAT_AFTER = 40;
    static final int GRAZES_OFF_FROM = 60;
    static final int GRAZES_SCATTER = 40;
    static final int PHRASE_NOT_OFTEN = 300;
    static final int PHRASE_ACROSS_PREP = 10;
    static final int SWITCH = 100;
    static final int SWITCH_BEHIND_BACK_N = 20;
    static final Map<UUID, BoryaEntity> BORYA_BEAT = new ConcurrentHashMap<>();
    static final Map<UUID, Float> YOUR_DAMAGE = new ConcurrentHashMap<>();
    final Map<UUID, Float> myDamage = new HashMap<>();
    final Set<UUID> broken = new HashSet<>();
    final Set<String> groupBroken = new HashSet<>();
    UUID bounceWillSayAboutIt;
    UUID shieldWillSayAboutIt;
    boolean creeperDashed;
    static final Map<UUID, Long> CREEPER_BRAWL = new ConcurrentHashMap<>();
    final Map<UUID, A> fliesBorya = new HashMap<>();
    public static final int RARELY = 3;
    long sentOffIn = -4611686018427387904L;
    P bounceWhereTo;
    long bounceIn = -4611686018427387904L;
    long asideTo = -4611686018427387904L;
    int asideSides = 1;
    long phraseIn = -4611686018427387904L;
    long phraseBrawlIn = -1L;
    long grazesIn = -1L;
    L onPrepWhomGen;
    long againKeyIn = -4611686018427387904L;
    int hit2;
    static final double FIGHTS_OFF_NEAREST = 8.0;
    static final double PAST_NEARBY = 2.5;
    static final double CROWD_COUNTS = 8.0;
    static final double CROWD_HOLD = 2.0;
    static final double CROWD_MOVED = 0.02;
    static final int CROWD_WAIT = 60;
    long crowdWaitWith = -1L;
    static final double AHEAD_CORNER = 70.0;
    static final double AHEAD_COUNTS = 10.0;
    static final double AHEAD_BEHIND_SHIELD = 2.5;
    static final int AHEAD_TICK = 60;
    long aheadWith = -1L;
    long aheadNotTo = -4611686018427387904L;
    static final double TOOK_OUT_WITH_TOP = 3.0;
    static final double JUMP_STOCK = 0.15;
    static final int MISS_WITHOUT_JUMP = 20;
    static final float IN_JUMP = 1.5F;
    static final int JUMP_TICK = 16;
    static final int JUMP_TO_DESCENT = 6;
    static final int JUMP_TO_GROUND = 12;
    static final int EXPERIENCE_GOLEM = 5;

    final void alongBeat(M m) {
        this.broken.add(id(m));
        this.groupBroken.add(group(m));
    }

    void forgetsBroken() {
        this.broken.clear();
        this.groupBroken.clear();
    }

    boolean toDeaths() {
        return this.toDeaths;
    }

    public String name() {
        return "дерётся";
    }

    public int rank() {
        return 56;
    }

    public String doing() {
        return this.goals2 == null ? "" : mobName(this.goals2);
    }

    public void begin(BoryaEntity who) {
        this.ended = false;
        this.leaving = 0;
        this.whereTo = null;
        this.tookOutWith = -1L;
        boolean fresh = !this.beat && !this.fromBehindBackN;
        if (fresh) {
            this.harder = Double.MAX_VALUE;
            this.forgetsBroken();
        }

        who.fightHim(true);
        who.withoutShovel(true);
        M m = this.whomGen(who);
        if (m == null) {
            this.ended = true;
        } else {
            equip(who, m, fresh);

            long now2 = gameTime(who);
            if (m != this.goals2) {
                this.withNew(who, m);
            }

            if (!this.fromBehindBackN && now2 - this.phraseIn >= 300L) {
                this.phraseBrawlIn = now2 + 10L;
            }
        }
    }

    void withNew(BoryaEntity who, M m) {
        this.goals2 = m;
        this.shiftNGoalsIn = gameTime(who);
        guard(who, m);
        this.withoutGoalsWith = -1L;
        this.onPrepWhomGen = target(m);
        this.againKeyIn = -4611686018427387904L;
        notice(who, m);
    }

    void updateThreats(BoryaEntity who, long tick) {
        if (creeper(goals2)) {
            M mob = goals2;
            if (!alive(mob) && health(mob) > 0 && !creeperDashed) dashed(who, mob, tick);
            else if (alive(mob)) CREEPER_BRAWL.put(id(mob), tick);
        }
        if (tick % 200 == 0) CREEPER_BRAWL.values().removeIf(time -> tick - time > 200);
        past(who);
    }

    boolean prepareAttack(BoryaEntity who, M m, long now) {
        who.huntStrength(hunting(who, m));
        who.eyes().fight(17);
        beforeBrawl(who, m, now);
        harder = Math.min(harder, strength(who, m));
        who.gear().fightHim(who);
        enemy(who, m, now);
        focus(who, m);
        Lines.Phrase phrase = who.bubble().phraseNow();
        if (phrase == null || !phrase.backsAway() || !who.bubble().my(this)) return true;
        if (creeper(m) && hissing(m) && distance(who, m) < 6) {
            McFriend.LOGGER.info("Боря: крипер зашипел — «{}» обрываю", phrase.text());
            who.bubble().fallSilent();
            return true;
        }
        if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) who.stop();
        stepBack(who, m);
        return false;
    }

    final boolean handleCreeper(BoryaEntity who, M creeper, double far, long now2) {
        if (far <= 2.6 && now2 >= this.readyIn && now2 >= this.bounceTo && lineOfSight(who, creeper)) {
            who.lowerItShield();
            return false;
        }

        if (hissing(creeper) && far < 6.0) {
            if (!canEscape(who, creeper) && Gear.canShield(who) && who.gear().tookOutShield(who)) {
                if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
                    who.stop();
                }

                face(who, creeper);
                who.liftsShield();
                if (!id(creeper).equals(this.shieldWillSayAboutIt)) {
                    this.shieldWillSayAboutIt = id(creeper);
                    Remark.say2(who, Lines.FIGHT_CREEPER_SHIELD, this);
                }

                return true;
            } else {
                who.lowerItShield();
                this.bounce(who, creeper, now2);
                this.bounceSay(who, creeper);
                return true;
            }
        } else if (now2 < this.bounceTo) {
            who.lowerItShield();
            this.bounce(who, creeper, now2);
            if (hissing(creeper)) {
                this.bounceSay(who, creeper);
            }

            return true;
        } else {
            return false;
        }
    }

    private void bounceSay(BoryaEntity who, M creeper) {
        if (!id(creeper).equals(this.bounceWillSayAboutIt)) {
            this.bounceWillSayAboutIt = id(creeper);
            Remark.say2(who, Lines.FIGHT_CREEPER_BOUNCE, this);
        }
    }

    private void dashed(BoryaEntity who, M creeper, long now2) {
        this.creeperDashed = true;
        boolean grazed = now2 - who.blastIn() <= 5L;
        McFriend.LOGGER.info("Боря: крипер рванул, {}", grazed ? "задело" : "цел");
        Remark.say2(who, grazed ? Lines.FIGHT_CREEPER_GRAZES : Lines.FIGHT_CREEPER_WHOLE, this);
    }

    public static void dashedGrazes(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: крипер рванул, задело");
        Remark.say2(who, Lines.FIGHT_CREEPER_GRAZES, null);
    }

    void victory(BoryaEntity who) {
        this.ended = true;
        boolean more = this.fromBehindBackN && !Fight.angryNo(who);
        double wasHarder = this.harder;
        if (this.beat && !this.creeperDashed) {
            boolean inPlace = this.goals2 != null && YOUR_DAMAGE.containsKey(id(this.goals2));
            McFriend.LOGGER
                .info(
                    "Боря: драка кончилась, ударов {}, злых {}, здоровье {}{}",
                    new Object[]{this.hit2, this.broken.size(), String.format(Locale.ROOT, "%.1f", who.getHealth()), inPlace ? ", вместе с тобой" : ""}
                );
            Set<String> mark2 = new HashSet<>();
            mark2.add(Confidence.tone(this.harder));
            mark2.add(this.broken.size() > 1 ? "много злых" : "один злой");
            if (inPlace) {
                mark2.add("вместе");
            }

            if (this.groupBroken.size() == 1
                && (this.groupBroken.contains("крипер") || this.groupBroken.contains("скелет") || this.groupBroken.contains("ведьма"))) {
                mark2.addAll(this.groupBroken);
            }

            if (this.groupBroken.size() == 1 && this.groupBroken.contains("ведьма")) {
                Remark.say2(who, Lines.FIGHT_VICTORY, this, mark2, Set.of("ведьма"));
            } else {
                Remark.say2(who, Lines.FIGHT_VICTORY, this, mark2);
            }
        }

        this.forgets();
        this.fromBehindBackN = more;
        if (more) {
            this.harder = wasHarder;
        } else {
            this.forgetsBroken();
        }
    }

    void throwName(BoryaEntity who, M m, boolean offFromHit) {
        this.ended = true;
        long now2 = gameTime(who);
        this.notTakeTo = now2 + 100L;
        this.runBehindBackNWith = now2;
        Set<String> mark2 = new HashSet<>(about(m));
        mark2.add(!offFromHit && !(who.getHealth() < who.getMaxHealth() * 0.6F) ? "ещё" : "ранен");
        boolean helped = this.beat && YOUR_DAMAGE.containsKey(id(m));
        McFriend.LOGGER
            .info(
                "Боря: бросаю драку — сумма {} из {}, здоровье {}",
                new Object[]{
                    String.format(Locale.ROOT, "%.1f", sum(who, m)),
                    String.format(Locale.ROOT, "%.1f", Confidence.RULES.stock(who)),
                    String.format(Locale.ROOT, "%.1f", who.getHealth())
                }
            );
        Remark.say2(who, helped ? Lines.FIGHT_SORRY : Lines.FIGHT_THROW, this, mark2);
        double wasHarder = Math.min(this.harder, strength(who, m));
        this.forgets();
        this.harder = wasHarder;
        this.fromBehindBackN = true;
    }

    final void forgets() {
        this.goals2 = null;
        this.beat = false;
        this.creeperDashed = false;
        this.bounceWillSayAboutIt = null;
        this.shieldWillSayAboutIt = null;
        this.fliesBorya.clear();
        this.harder = Double.MAX_VALUE;
        this.hit2 = 0;
        this.onPrepWhomGen = null;
        this.myDamage.clear();
        this.grazesIn = -1L;
        this.phraseBrawlIn = -1L;
    }

    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    public void end(BoryaEntity who) {
        this.withBeatIn = !this.ended && who.tasks().pushesOut() == null ? gameTime(who) : -1L;
        this.toDeaths = false;
        if (who.isUsingItem()) {
            stopUse(who);
        }

        who.fightHim(false);
        who.withoutShovel(false);
        who.hurry(false);
        who.caughtUp(false);
        who.eyes().release2();
        if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) {
            who.stop();
        }
    }

    abstract UUID id(M m);
    abstract String group(M m);
    abstract String mobName(M m);
    abstract Set<String> about(M m);
    abstract boolean alive(M m);
    abstract float health(M m);
    abstract boolean hissing(M m);
    abstract boolean canEscape(BoryaEntity who, M m);
    abstract L target(M m);
    abstract double strength(BoryaEntity who, M m);
    abstract double sum(BoryaEntity who, M m);
    abstract float hunting(BoryaEntity who, M m);
    abstract void face(BoryaEntity who, M m);
    abstract void guard(BoryaEntity who, M m);
    abstract void notice(BoryaEntity who, M m);
    abstract void focus(BoryaEntity who, M m);
    abstract void equip(BoryaEntity who, M m, boolean fresh);
    abstract void stopUse(BoryaEntity who);
    static boolean beat2(BoryaEntity who, Object mob) {
        Task current = who.tasks().current();
        return current instanceof Fight && ((Fight)current).goals2 == mob;
    }

    static boolean angryNo(BoryaEntity who) {
        return who.enemy().angry2().stream().noneMatch(mob -> mob.isAlive() && mob.distanceTo(who) <= HOLD);
    }

    static boolean hasTimeToEscape(double distance, float swelling, int delay) {
        double remainingDistance = CREEPER_DANGEROUS - distance;
        if (remainingDistance <= 0.0) return true;
        double remainingTicks = 30.0 - swelling * 28.0;
        return delay + RUN_UP + remainingDistance / RUN_BEHIND_TICK < remainingTicks;
    }

    static boolean inPit(BoryaEntity who, double enemyX, double enemyZ) {
        double dx = who.getX() - enemyX;
        double dz = who.getZ() - enemyZ;
        double length = Math.max(0.01, Math.hypot(dx, dz));
        int feet = Fight.feetY(who);
        for (int step = 1; step <= PIT_LOOK; step++) {
            int x = (int)Math.floor(who.getX() + dx / length * step);
            int z = (int)Math.floor(who.getZ() + dz / length * step);
            int height = Fight.escapeGround(who, x, z, feet);
            if (height == Integer.MIN_VALUE || height - feet >= PIT_HIGHER) return true;
        }
        return false;
    }

    static boolean recentBlast(UUID mob, long now) {
        Long tick = mob == null ? null : CREEPER_BRAWL.get(mob);
        return tick != null && now - tick <= 100L;
    }

    static void playerDamaged(UUID target, float damage) {
        if (YOUR_DAMAGE.size() > 256) YOUR_DAMAGE.clear();
        YOUR_DAMAGE.merge(target, damage, Float::sum);
    }

    static BoryaEntity defeated(UUID mob) {
        BoryaEntity borya = BORYA_BEAT.remove(mob);
        YOUR_DAMAGE.remove(mob);
        return borya != null && borya.isAlive() ? borya : null;
    }

    static int gainExperience(int weight, String enemy) {
        int level = FightProgress.addExperience(weight);
        McFriend.LOGGER.info("Боря: опыт боя +{} за {}, теперь {}/{}, уровень {}",
            new Object[]{weight, enemy, FightProgress.experience(),
                FightProgress.needExperience(), FightProgress.levelN()});
        return level;
    }

    static float huntStrength(double stock, double sum) {
        return sum <= 0.0 ? 1.0F : (float)Math.max(0.0, Math.min(1.0, stock / sum - 1.0));
    }

    static double closingSpeed(double dx, double dz, double vx, double vz) {
        return (vx * dx + vz * dz) / Math.max(0.01, Math.hypot(dx, dz));
    }

    static double jumpDisplacement(double distance, double speed) {
        return Math.max(0.0, Math.min(distance, speed * JUMP_TO_DESCENT));
    }

    static boolean incoming(double speedSquared, double dot) {
        return speedSquared > 0.25 && dot > 0.0;
    }

    abstract void past(BoryaEntity who);
    abstract void bounce(BoryaEntity who, M offFrom, long now2);
    abstract void beforeBrawl(BoryaEntity who, M m, long now2);
    abstract void enemy(BoryaEntity who, M m, long now2);

    static float strikeDamage(float base, boolean falling) {
        return falling ? base * IN_JUMP : base;
    }

    static float sweepDamage(float base) {
        return base / 2.0F;
    }

    static boolean falls(BoryaEntity who) {
        return Gear.canJump(who) && !Fight.onFloor(who) && Fight.verticalSpeed(who) < 0.0
                && !ErrandWorld.wet(who) && !Fight.climbing(who);
    }

    static boolean strongEnough(float health, float maximum) {
        return health > maximum / 2.0F;
    }
}
