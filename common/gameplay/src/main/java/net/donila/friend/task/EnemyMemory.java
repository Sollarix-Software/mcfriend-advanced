package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;

/** Sight, sound, approach and reaction clocks shared by the combat and retreat tasks. */
public abstract class EnemyMemory<M, V> {
    static final int EVERY = 5;
    public static final double SAW = 32.0;
    static final double LISTEN2 = 16.0;
    static final double SEARCH = 48.0;
    static final int REMEMBERS = 200;
    static final int APPROACH_BEHIND = 20;
    static final double APPROACH_ON_PREP = 0.6;
    static final int FORGETS = 600;
    static final int LOOKED_AROUND_NOT_OFTEN = 200;
    static final int SIDES_NOT_OFTEN = 300;
    static final double WATCHES_OVER = 16.0;
    static final double BEHIND_US_NEAREST = 6.0;
    static final double BEHIND_US_CORNER = 100.0;
    static final int TURNED_BEHIND_YOU_DAT = 30;
    static final int FIGHT_HIM = 60;
    public static final int REACTION = 4;
    static final int GAZE_IS_LATE = 2;
    static final double GUARDS = 32.0;
    static final double GUARDS_OTHER = 3.0;
    static final int NOT_SAW_YOU_DAT = 40;
    static final int GLANCES_ON_PREP = 20;
    static final int GLANCES_PAUSE = 80;
    static final double CALM_FAR = 10.0;
    final List<M> angry2 = new ArrayList<>();
    final Map<UUID, Long> saw = new HashMap<>();
    final Map<UUID, Long> listen = new HashMap<>();
    final Map<UUID, Long> counted = new HashMap<>();
    final Map<UUID, Long> noticed = new HashMap<>();
    final Map<UUID, Long> lookedAround = new HashMap<>();
    final Map<UUID, Long> sides = new HashMap<>();
    final Map<UUID, Long> warned = new HashMap<>();
    final Map<UUID, Long> bySawBehindUs = new HashMap<>();
    final Map<UUID, Long> turnedBehindYouDat = new HashMap<>();
    final Map<UUID, Long> youBeat = new HashMap<>();
    final Map<UUID, Long> behindYouDat = new HashMap<>();
    final Set<UUID> frightBehindYouDat = new HashSet<>();
    final Map<UUID, Long> firstTime = new HashMap<>();
    final Map<UUID, Long> hissesWith = new HashMap<>();
    final Map<UUID, Long> aimWith = new HashMap<>();
    final Map<UUID, V> whereWas = new HashMap<>();
    final Map<UUID, Long> whenWas = new HashMap<>();
    final Map<UUID, Long> approach = new HashMap<>();
    M guards;
    long unseenWith = -1L;
    M glancesOnPrep;
    long glancesWith;
    boolean pause;
    long lastTimeN = -4611686018427387904L;
    long killed = -4611686018427387904L;
    long now2;
    static final double STOCK = 1.0;
    static final String CROSSBOW = "арбалет";
    static final String AXE = "топор";
    static final String GREEN = "зелёный";
    static final String DROWNED = "утопленник";
    static final String EVOKER = "вызыватель";
    static final String TRIDENT = "трезубец";
    static final String ZOMBIE = "зомби";
    static final String SKELETON = "скелет";
    static final String SPIDER = "паук";
    static final String CREEPER = "крипер";
    static final String WITCH = "ведьма";
    static final String RAIDER = "разбойник";
    static final String SLIME = "слизень";
    static final String ENDERMAN = "эндермен";
    static final String PHANTOM = "фантом";
    static final String BEAST = "зверь";
    public static final List<String> LANDMARK = List.of(CROSSBOW, AXE, GREEN, DROWNED, EVOKER, TRIDENT);
    public static final List<String> GROUP = List.of(ZOMBIE, SKELETON, SPIDER, CREEPER, WITCH, RAIDER, SLIME, ENDERMAN, PHANTOM, BEAST);
    static final double BURROW_LOWER = 3.0;
    V moanWhere;
    long moanIn = Long.MIN_VALUE;
    boolean youBrawl;
    static final double BRAWL_NEARBY = 8.0;

    public void tick(BoryaEntity who) {
        if (server(who) && who.isAlive()) {
            this.now2 = time(who);

            for (M m : this.angry2) {
                UUID who2 = id(m);
                if (alive(m) && fusing(m)) {
                    this.hissesWith.putIfAbsent(who2, this.now2);
                } else {
                    this.hissesWith.remove(who2);
                }

                if (alive(m) && target(m) == who) {
                    this.aimWith.putIfAbsent(who2, this.now2);
                } else {
                    this.aimWith.remove(who2);
                }
            }

            this.atLook(who);
            this.guardsEye(who);
            if (age(who) % EVERY == 0) {
                for (M m : this.angry2) {
                    if (dead(m)) {
                        this.killed = this.now2;
                    }
                }

                this.angry2.clear();
                if (!who.perished() && !who.isSleeping()) {
                    for (M m : scan(who)) {
                        this.angry2.add(m);
                        UUID who2 = id(m);
                        double far = distance(m, who);
                        boolean knew = this.knowAtOnceNow(who2);
                        if (far <= SAW && !hidden(m) && ahead(who, m)) {
                            this.saw.put(who2, this.now2);
                            if (far <= LISTEN2 || target(m) != null) {
                                this.lastTimeN = this.now2;
                            }
                        }

                        if (far <= LISTEN2 && fusing(m)) {
                            this.listen.put(who2, this.now2);
                            this.lastTimeN = this.now2;
                        }

                        if (far <= LISTEN2 && hasVoice(m)) {
                            long sound = sound(m);
                            Long wasThere = this.counted.get(who2);
                            if (sound > Long.MIN_VALUE && (wasThere == null || sound > wasThere) && this.now2 - sound <= 10L) {
                                this.counted.put(who2, sound);
                                this.listen.put(who2, this.now2);
                                this.lastTimeN = this.now2;
                                this.moanWhere = eye(m);
                                this.moanIn = this.now2;
                            }
                        }

                        this.byKnow(who2, knew);
                        this.measureMove(who, m, who2);
                    }

                    M m = attacker(who);
                    if (m != null) {
                        boolean knew = this.knowAtOnceNow(id(m));
                        this.saw.put(id(m), this.now2);
                        this.lastTimeN = this.now2;
                        this.byKnow(id(m), knew);
                        if (!this.angry2.contains(m)) {
                            this.angry2.add(m);
                        }
                    }

                    this.forgets();
                    this.choiceWhomGenGuards(who);
                } else {
                    this.guards = null;
                    this.unseenWith = -1L;
                }
            }
        }
    }

    final void byKnow(UUID who2, boolean knew) {
        if (!knew && this.knowAtOnceNow(who2)) {
            this.firstTime.put(who2, this.now2 - 2L);
        }
    }

    final void forgets() {
        this.saw.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.listen.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.counted.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.noticed.keySet().removeIf(who2 -> !this.saw.containsKey(who2));
        this.lookedAround.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.sides.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.warned.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.bySawBehindUs.keySet().removeIf(who2 -> !this.saw.containsKey(who2));
        this.turnedBehindYouDat.values().removeIf(whenName -> this.now2 - whenName > 200L);
        this.youBeat.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.behindYouDat.values().removeIf(whenName -> this.now2 - whenName > FORGETS);
        this.frightBehindYouDat.removeIf(who2 -> !this.behindYouDat.containsKey(who2));
        this.firstTime.keySet().removeIf(who2 -> !this.saw.containsKey(who2) && !this.listen.containsKey(who2));
        Set<UUID> nearby = new HashSet<>();

        for (M m : this.angry2) {
            nearby.add(id(m));
        }

        this.hissesWith.keySet().retainAll(nearby);
        this.aimWith.keySet().retainAll(nearby);
        this.whereWas.keySet().retainAll(nearby);
        this.whenWas.keySet().retainAll(nearby);
        this.approach.keySet().retainAll(nearby);
    }

    private void measureMove(BoryaEntity who, M m, UUID who2) {
        Long whenName = this.whenWas.get(who2);
        if (whenName == null || this.now2 - whenName >= APPROACH_BEHIND) {
            V wasThere = this.whereWas.get(who2);
            if (whenName != null && wasThere != null && this.now2 - whenName <= 40L) {
                double kx = who.getX() - x(wasThere);
                double towardZ = who.getZ() - z(wasThere);
                double length = Math.hypot(kx, towardZ);
                double stepped = length < 0.01 ? 0.0 : ((x(position(m)) - x(wasThere)) * kx + (z(position(m)) - z(wasThere)) * towardZ) / length;
                if (stepped >= APPROACH_ON_PREP) {
                    this.approach.put(who2, this.now2);
                } else {
                    this.approach.remove(who2);
                }
            }

            this.whereWas.put(who2, position(m));
            this.whenWas.put(who2, this.now2);
        }
    }

    public boolean approach2(M m) {
        Long whenName = this.approach.get(id(m));
        return whenName != null && this.now2 - whenName <= 40L;
    }

    public M approach2(BoryaEntity who, double radius) {
        M nearest2 = null;
        double nearest = radius * radius;

        for (M m : this.angry2) {
            if (alive(m) && this.saw2(m) && this.approach2(m)) {
                double far = squared(m, who);
                if (far <= nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public boolean know(M m) {
        return this.knowAtOnceNow(id(m)) && this.responded(this.firstTime, m);
    }

    final boolean knowAtOnceNow(UUID who2) {
        Long in = this.saw.get(who2);
        Long with = this.listen.get(who2);
        return in != null && this.now2 - in <= REMEMBERS || with != null && this.now2 - with <= REMEMBERS;
    }

    private boolean responded(Map<UUID, Long> with, M m) {
        Long whenName = with.get(id(m));
        return whenName == null || this.now2 - whenName >= REACTION;
    }

    public boolean remembers(UUID who2) {
        return this.saw.containsKey(who2) || this.listen.containsKey(who2);
    }

    public boolean saw2(M m) {
        Long in = this.saw.get(id(m));
        return in != null && this.now2 - in <= EVERY && this.responded(this.firstTime, m);
    }

    public M aim(BoryaEntity who) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            if (alive(m) && target(m) == who && this.know(m) && this.responded(this.aimWith, m)) {
                double far = squared(m, who);
                if (far < nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public M hisses(BoryaEntity who, double radius) {
        M nearest2 = null;
        double nearest = radius * radius;

        for (M m : this.angry2) {
            if (fusing(m) && this.know(m) && this.responded(this.hissesWith, m)) {
                double far = squared(m, who);
                if (far <= nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public M arrow2(BoryaEntity who) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            if (alive(m)
                && ranged(m)
                && target(m) == who
                && this.know(m)
                && this.responded(this.aimWith, m)
                && canSee(m, who)
                && !(distance(m, who) > weaponRange(m))) {
                double far = squared(m, who);
                if (far < nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public M nearest2(BoryaEntity who, double radius) {
        M nearest2 = null;
        double nearest = radius * radius;

        for (M m : this.angry2) {
            if (alive(m) && this.saw2(m)) {
                double far = squared(m, who);
                if (far <= nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public M newName(BoryaEntity who) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            if (alive(m) && this.saw2(m) && !this.noticed.containsKey(id(m))) {
                double far = squared(m, who);
                if (far < nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public boolean noticed2(M m) {
        return this.noticed.containsKey(id(m));
    }

    public void noticed(M m) {
        this.noticed.put(id(m), this.now2);

        for (M other : this.angry2) {
            if (this.saw2(other)) {
                this.noticed.put(id(other), this.now2);
            }
        }
    }

    public M heard(BoryaEntity who) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            UUID who2 = id(m);
            Long with = this.listen.get(who2);
            Long ogl = this.lookedAround.get(who2);
            if (alive(m) && with != null && this.now2 - with <= 10L && this.now2 - with >= 2L && !this.saw2(m) && (ogl == null || this.now2 - ogl >= LOOKED_AROUND_NOT_OFTEN)) {
                double far = squared(m, who);
                if (far < nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public void lookedAround2(M m) {
        this.lookedAround.put(id(m), this.now2);
    }

    public M listenUnseen2(BoryaEntity who, Predicate<M> fit) {
        M nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (M m : this.angry2) {
            Long with = this.listen.get(id(m));
            if (alive(m) && with != null && this.now2 - with <= 10L && !this.saw2(m) && fit.test(m)) {
                double far = squared(m, who);
                if (far < nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    public int listenUnseen() {
        int all2 = 0;

        for (M m : this.angry2) {
            Long with = this.listen.get(id(m));
            if (alive(m) && with != null && this.now2 - with <= REMEMBERS && !this.saw2(m)) {
                all2++;
            }
        }

        return all2;
    }

    public boolean sides(M m) {
        Long whenName = this.sides.get(id(m));
        return whenName != null && this.now2 - whenName < SIDES_NOT_OFTEN;
    }

    public void sides2(M m) {
        this.sides.put(id(m), this.now2);
    }

    public long quiet() {
        return this.now2 - this.lastTimeN;
    }

    public V moanAfter(long after) {
        return this.moanIn > after ? this.moanWhere : null;
    }

    public long moanIn() {
        return this.moanIn;
    }

    public boolean nearby(BoryaEntity who, double radius) {
        for (M m : this.angry2) {
            if (alive(m) && squared(m, who) < radius * radius) {
                return true;
            }
        }

        return false;
    }

    public boolean reaches(BoryaEntity who, double radius) {
        for (M m : this.angry2) {
            if (alive(m) && squared(m, who) < radius * radius && (target(m) == who || canSee(m, who))) {
                return true;
            }
        }

        return false;
    }

    public boolean killedLast() {
        return this.killed > this.lastTimeN;
    }

    public List<M> angry2() {
        return Collections.unmodifiableList(this.angry2);
    }

    public void forgetsBrawl() {
        this.youBrawl = false;
    }

    public M uneasy(BoryaEntity who, double radius) {
        M nearest2 = null;
        double nearest = radius * radius;

        for (M m : this.angry2) {
            if (alive(m) && this.saw2(m) && !this.calm(who, m)) {
                double far = squared(m, who);
                if (far <= nearest) {
                    nearest = far;
                    nearest2 = m;
                }
            }
        }

        return nearest2;
    }

    private boolean knowWhomGen(BoryaEntity who) {
        for (M m : this.angry2) {
            if (alive(m) && !removed(m) && sameWorld(who, m) && distance(m, who) <= 32.0 && this.know(m)) {
                return true;
            }
        }

        return false;
    }

    public boolean alert() {
        return this.guards != null || this.unseenWith >= 0L;
    }

    private void choiceWhomGenGuards(BoryaEntity who) {
        M best2 = this.guards != null && this.fitGuards(who, this.guards) ? this.guards : null;
        double nearest = best2 != null ? distance(best2, who) - 3.0 : 32.0;

        for (M m : this.angry2) {
            if (m != best2 && this.fitGuards(who, m)) {
                double far = distance(m, who);
                if (far < nearest) {
                    nearest = far;
                    best2 = m;
                }
            }
        }

        this.guards = best2;
        if (best2 != null) {
            this.unseenWith = -1L;
        } else if (this.knowWhomGen(who)) {
            if (this.unseenWith < 0L) {
                this.unseenWith = this.now2;
            }
        } else {
            this.unseenWith = -1L;
        }
    }

    private boolean fitGuards(BoryaEntity who, M m) {
        return alive(m)
            && !removed(m)
            && !hidden(m)
            && sameWorld(who, m)
            && distance(m, who) <= 32.0
            && this.know(m)
            && visible(who, m);
    }

    public M guards() {
        return this.guards;
    }

    public void guards2(M m) {
        this.guards = m;
    }

    abstract boolean server(BoryaEntity who);
    abstract long time(BoryaEntity who);
    abstract int age(BoryaEntity who);
    abstract UUID id(M m);
    abstract boolean alive(M m);
    abstract boolean dead(M m);
    abstract boolean hidden(M m);
    abstract boolean removed(M m);
    abstract boolean sameWorld(BoryaEntity who, M m);
    abstract boolean fusing(M m);
    abstract boolean ranged(M m);
    abstract double weaponRange(M m);
    abstract Object target(M m);
    abstract boolean canSee(M m, BoryaEntity who);
    abstract boolean visible(BoryaEntity who, M m);
    abstract boolean ahead(BoryaEntity who, M m);
    abstract double squared(M m, BoryaEntity who);
    abstract double distance(M m, BoryaEntity who);
    abstract boolean hasVoice(M m);
    abstract long sound(M m);
    abstract V eye(M m);
    abstract V position(M m);
    abstract double x(V position);
    abstract double z(V position);
    abstract List<M> scan(BoryaEntity who);
    abstract M attacker(BoryaEntity who);
    abstract void atLook(BoryaEntity who);
    abstract void guardsEye(BoryaEntity who);
    abstract boolean calm(BoryaEntity who, M m);
}
