package net.donila.friend.task;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Underground.Meeting;
import net.donila.friend.task.Underground.Manner;

/** Shared cave encounters, remembered warnings, and landmark cooldowns. */
public abstract class CaveMemory<W,P,U,V,C extends P,M,E,K> extends CaveNotices<W,P,U,V,C> {
    static String recallLabel(String path) {
        switch (path) {
            case "bat": return "летучая мышь";
            case "glow_squid": return "спрут";
            case "axolotl": return "аксолотль";
            default: return "общее";
        }
    }

    static <A> A nearestBeast(Iterable<A> candidates, java.util.function.ToDoubleFunction<A> distance,
                              java.util.function.Predicate<A> visible, java.util.function.Predicate<A> unseen) {
        A closest = null;
        A novel = null;
        double nearest = Double.MAX_VALUE;
        double first = Double.MAX_VALUE;
        for (A candidate : candidates) {
            double far = distance.applyAsDouble(candidate);
            if (far > 144.0 || far >= nearest && far >= first || !visible.test(candidate)) continue;
            if (unseen.test(candidate) && far < first) {
                first = far;
                novel = candidate;
            }
            if (far < nearest) {
                nearest = far;
                closest = candidate;
            }
        }
        return novel == null ? closest : novel;
    }

    static boolean stillVisible(Object kind, java.util.function.Supplier<Object> cave,
                                java.util.function.BooleanSupplier visible) {
        if (Lines.MINE_LUSH.equals(kind) || Lines.MINE_KARST.equals(kind)) return kind.equals(cave.get());
        return visible.getAsBoolean();
    }

    abstract K parseKind(String key);
    abstract UUID id(M m);
    abstract long mobTime(M m);
    abstract M listenUnseen(BoryaEntity who, java.util.function.Predicate<M> filter);
    abstract boolean living(M m);
    abstract boolean bold(BoryaEntity who, M m);
    abstract boolean alert(BoryaEntity who, M m, Object task, boolean bold);
    abstract double range(BoryaEntity who, M m);
    abstract String enemyKey(M m);
    abstract Iterable<M> enemies(Enemies enemy);
    abstract boolean noticed(Enemies enemy, M m);
    abstract boolean saw(Enemies enemy, M m);
    abstract boolean darkMob(BoryaEntity who, M m);
    abstract M angry(BoryaEntity who);
    abstract String mobName(M m);
    abstract double mobDistance(BoryaEntity who, M m);
    abstract K caveKey(W level, BoryaEntity who);
    abstract boolean unseen(BoryaEntity who, K key);
    abstract boolean goals(BoryaEntity who, K key);
    abstract Meeting meeting(Manner manner, K key, String mark, E mob);
    abstract Meeting building(W level, BoryaEntity who);
    abstract E beast(W level, BoryaEntity who);
    abstract K kind(E beast);
    abstract boolean may(BoryaEntity who, K key, long tick);
    abstract String mark(K key);
    abstract String path(K key);
    abstract boolean still(W level, BoryaEntity who, K key);
    abstract V ceiling(P p);
    abstract V center(P p);
    abstract void lookAt(BoryaEntity who, V point);
    abstract void lookBehind(BoryaEntity who);
    abstract boolean lavaHeard(W level, BoryaEntity who);
    abstract boolean sawLava(W level, BoryaEntity who);
    abstract P dripped(W level, BoryaEntity who, boolean lava);
    abstract Lines.Phrase about(BoryaEntity who, E beast);
    abstract void remember(BoryaEntity who, K kind, long now);
    abstract void face(BoryaEntity who, E beast);

    private void sayOnPrepMove(BoryaEntity who, E beast, K kind) {
        Lines.Phrase phrase = about(who, beast);
        if (phrase.empty()) return;
        remember(who, kind, MinePort.now(who));
        face(who, beast);
        String key = path(kind);
        who.bubble().sayWithFaceSkin(phrase, who.tasks().current(), key);
        McFriend.LOGGER.info("Боря: под землёй на ходу — {}: «{}»", key, phrase.text());
    }

    private final Map<UUID, Long> listen2 = new HashMap<>();
    static final long LISTEN_TIME_N_IN = 400L;
    private long listenIn = -400L;
    static final double BEHIND_WALL = 8.0;
    static final int MANY_ANGRY = 3;
    private M listen3;
    static final double NAMED = 0.6666666666666666;
    static final long DARK_TIME_N_IN = 1800L;
    static final double DARK_NEAREST = 16.0;
    static final long DARK_REMEMBERS = 6000L;
    private final Map<String, Long> darkKind = new HashMap<>();
    private final Map<UUID, Long> darkAboutIt = new HashMap<>();
    static final double GO = 0.4;
    static final double BEAST_FAR = 12.0;
    static final long CALM = 100L;
    private final Map<K, String> recall = new LinkedHashMap<>();
    private long angryWaitIn = -4611686018427387904L;
    static final long LANDMARK_TIME_N_IN = 2400L;
    static final long GRAVEL_TIME_N_IN = 1200L;
    static final int DRIPPED_FAR = 8;
    static final int LAVA_LISTEN = 8;
    private final Map<String, Long> landmarkIn = new HashMap<>();
    final Set<P> drippedWhere = new HashSet<>();
    static final double UP_WITH = 3.0;
    static final double DOWN_TO = -2.0;
    static final double UNDER_FEET = 4.0;

    final void saveMemory(CompanionTag tag) {
        CompanionTag recall = new CompanionTag();

        for (Entry<K, String> e : this.recall.entrySet()) {
            recall.putString(e.getKey().toString(), e.getValue());
        }

        tag.put("ШахтаВспомнить", recall);
        CompanionTag darkness = new CompanionTag();

        for (Entry<String, Long> e : this.darkKind.entrySet()) {
            darkness.putLong(e.getKey(), e.getValue());
        }

        tag.put("ШахтаТемнота", darkness);
    }

    final void loadMemory(CompanionTag tag) {
        this.darkKind.clear();
        CompanionTag darkness = tag.child("ШахтаТемнота");

        for (String kind : darkness.keys()) {
            this.darkKind.put(kind, darkness.getLong(kind));
        }

        this.recall.clear();
        CompanionTag recall = tag.child("ШахтаВспомнить");

        for (String key : recall.keys()) {
            K kind = parseKind(key);
            if (kind != null) {
                this.recall.put(kind, recall.getString(key));
            }
        }
    }

    public M heard(BoryaEntity who) {
        if (ErrandWorld.server(who) && MinePort.now(who) - this.listenIn >= 400L && Underground.free(who) && Underground.listenSelf(who) && !who.bubble().say()) {
            long now2 = MinePort.now(who);
            this.listen2.values().removeIf(whenName -> now2 - whenName > 600L);
            this.darkAboutIt.values().removeIf(whenName -> now2 - whenName > 6000L);
            this.listen3 = listenUnseen(who, m -> !this.listen2.containsKey(id(m)) && !this.darkAboutIt.containsKey(id(m)));
            return this.listen3;
        } else {
            return null;
        }
    }

    M takeHeard() {
        M m = this.listen3;
        this.listen3 = null;
        return m != null && living(m) ? m : null;
    }

    void listen(BoryaEntity who, M m) {
        long now2 = MinePort.now(who);
        this.listen2.put(id(m), now2);
        this.listenIn = now2;
    }

    public void willSayAboutIt(M m) {
        this.darkAboutIt.put(id(m), mobTime(m));
    }

    boolean warned2(BoryaEntity who, M m, Object whose) {
        long now2 = MinePort.now(who);
        this.darkAboutIt.values().removeIf(whenName -> now2 - whenName > 6000L);
        if (this.darkAboutIt.containsKey(id(m))) {
            return false;
        }

        double far = range(who, m);
        String kind = enemyKey(m);
        if (far > 16.0) {
            McFriend.LOGGER
                .info(
                    "Боря: под землёй вижу злого в темноте — {} в {} бл, дальше {}: молчу, подойдёт — скажу",
                    new Object[]{kind, String.format(Locale.ROOT, "%.1f", far), 16}
                );
            return false;
        }

        Long was = this.darkKind.get(kind);
        if (was != null && now2 - was < 1800L) {
            this.darkAboutIt.put(id(m), now2);
            McFriend.LOGGER
                .info(
                    "Боря: под землёй вижу злого в темноте — {} в {} бл: про {} говорил {} с назад, молчу",
                    new Object[]{kind, String.format(Locale.ROOT, "%.1f", far), kind, (now2 - was) / 20L}
                );
            return false;
        }

        boolean notAfraid = bold(who, m);
        if (!alert(who, m, whose, notAfraid)) {
            return false;
        }

        this.darkAboutIt.put(id(m), now2);
        this.darkKind.put(kind, now2);
        McFriend.LOGGER
            .info(
                "Боря: под землёй вижу злого в темноте, тебе не видно — {} в {} бл, {}",
                new Object[]{kind, String.format(Locale.ROOT, "%.1f", far), notAfraid ? "не боюсь" : "тревожно"}
            );
        return true;
    }

    long aboutItKindEarly(BoryaEntity who, M m) {
        Long was = this.darkKind.get(enemyKey(m));
        long now2 = MinePort.now(who);
        return was != null && now2 - was < 1800L ? (now2 - was) / 20L : -1L;
    }

    void aboutItKindWillSay(BoryaEntity who, M m) {
        this.darkKind.put(enemyKey(m), MinePort.now(who));
    }

    @Override void darkNearest(BoryaEntity who) {
        if (Underground.listenSelf(who) && !who.bubble().say() && !who.isSleeping() && !who.inFaint() && !who.perished()) {
            Enemies enemy = who.enemy();

            for (M m : enemies(enemy)) {
                if (living(m)
                    && noticed(enemy, m)
                    && saw(enemy, m)
                    && !this.darkAboutIt.containsKey(id(m))
                    && range(who, m) <= 16.0
                    && darkMob(who, m)
                    && this.warned2(who, m, this)) {
                    return;
                }
            }
        }
    }

    public Underground.Meeting met() {
        return this.met;
    }

    Underground.Meeting takeMet() {
        Underground.Meeting in = this.met;
        this.met = null;
        return in;
    }

    void interrupted(K kind, String mark) {
        this.recall.put(kind, mark);
        McFriend.LOGGER.info("Боря: под землёй — первую встречу ({}) перебили, вспомню, когда будет спокойно", path(kind));
    }

    void tookPlace(K kind) {
        this.recall.remove(kind);
    }

    @Override void alive(W world3, BoryaEntity who) {
        this.met = null;
        if (Underground.free(who) && Underground.listenSelf(who)) {
            M angry = angry(who);
            if (angry != null) {
                if (MinePort.now(who) - this.angryWaitIn >= 100L) {
                    this.angryWaitIn = MinePort.now(who);
                    McFriend.LOGGER
                        .info(
                            "Боря: под землёй злой рядом — «впервые» подождёт ({} в {} бл)",
                            mobName(angry),
                            String.format(Locale.ROOT, "%.1f", mobDistance(who, angry))
                        );
                }
            } else {
                long now2 = MinePort.now(who);
                K cave = caveKey(world3, who);
                if (cave != null && unseen(who, cave) && goals(who, cave)) {
                    this.met = meeting(Underground.Manner.FIRST, cave, Lines.MINE_LUSH.equals(cave) ? "пышная" : "карстовая", null);
                } else {
                    Underground.Meeting place3 = building(world3, who);
                    if (place3 != null) {
                        this.met = place3;
                    } else {
                        E beast = beast(world3, who);
                        if (beast != null) {
                            K kind = kind(beast);
                            if (unseen(who, kind)) {
                                this.met = meeting(Underground.Manner.FIRST, kind, mark(kind), beast);
                                return;
                            }

                            if (may(who, kind, now2) && !who.bubble().say()) {
                                if (Follow.onPrepMove(who)) {
                                    this.sayOnPrepMove(who, beast, kind);
                                    return;
                                }

                                if (who.tasks().current() instanceof Follow) {
                                    this.met = meeting(Underground.Manner.STANDS, kind, mark(kind), beast);
                                    return;
                                }
                            }
                        }

                        if (!this.recall.isEmpty() && who.enemy().quiet() >= 100L && !who.bubble().say()) {
                            for (Entry<K, String> e : this.recall.entrySet()) {
                                if (!still(world3, who, e.getKey())) {
                                    this.met = meeting(Underground.Manner.RECALL, e.getKey(), e.getValue(), null);
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Override void landmark2(W world3, BoryaEntity who) {
        if (Underground.free(who) && !who.bubble().say() && Underground.listenSelf(who)) {
            long now2 = MinePort.now(who);
            this.drippedWhere.removeIf(toward -> far(who, toward));

            for (boolean lava : new boolean[]{true, false}) {
                String mark = lava ? "лава сверху" : "вода сверху";
                if (now2 - this.landmarkIn.getOrDefault(mark, -2400L) >= 2400L && (!lava || !sawLava(world3, who))) {
                    P CEILING = this.dripped(world3, who, lava);
                    if (CEILING != null) {
                        this.drippedWhere.add(CEILING);
                        this.sayLandmark(who, mark, ceiling(CEILING));
                        return;
                    }
                }
            }

            if (now2 - this.landmarkIn.getOrDefault("лава звук", -2400L) >= 2400L && lavaHeard(world3, who) && !sawLava(world3, who)) {
                lookBehind(who);
                this.sayLandmark(who, "лава звук", null);
            }
        }
    }

    void gravelAbove(BoryaEntity who, P gravel) {
        long now2 = MinePort.now(who);
        if (now2 - this.landmarkIn.getOrDefault("гравий", -1200L) >= 1200L
            && Underground.free(who)
            && !who.bubble().say()
            && Underground.listenSelf(who)) {
            this.sayLandmark(who, "гравий", center(gravel));
        }
    }

    private void sayLandmark(BoryaEntity who, String mark, V whereTo) {
        if (whereTo != null) {
            lookAt(who, whereTo);
        }

        if (Remark.say2(who, Lines.MINE_LANDMARK, this, java.util.Collections.singleton(mark), java.util.Collections.singleton(mark))) {
            this.landmarkIn.put(mark, MinePort.now(who));
            McFriend.LOGGER.info("Боря: под землёй примета — {}", mark);
        }
    }

    abstract double playerX(U you);
    abstract double playerZ(U you);
    abstract double mobX(M m);
    abstract double mobZ(M m);
    abstract void lookMob(BoryaEntity who, M m, Object whose);
    abstract double chance(BoryaEntity who);
    abstract boolean skip(M m);
    abstract Set<String> attributes(M m);

    private boolean tracking;
    private double lastX, lastZ;
    private double dx, dz;

    @Override void trackBehindByYou(BoryaEntity who) {
        U you = player(who, 16.0);
        if (you == null) {
            tracking = false;
            return;
        }
        double x = playerX(you);
        double z = playerZ(you);
        dx = tracking ? x - lastX : 0.0;
        dz = tracking ? z - lastZ : 0.0;
        lastX = x;
        lastZ = z;
        tracking = true;
    }

    boolean youGoToward(M m) {
        if (!tracking) return false;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.4) return false;
        double x = mobX(m) - lastX, z = mobZ(m) - lastZ;
        double far = Math.sqrt(x * x + z * z);
        return far > 0.01 && (dx * x + dz * z) / (length * far) >= 0.5;
    }

    static String recognize(Set<String> labels) {
        if (labels.contains("утопленник")) return "утопленник";
        if (labels.contains("зомби")) return "зомби";
        if (labels.contains("скелет")) return "скелет";
        return labels.contains("паук") ? "паук" : null;
    }

    final boolean warnMob(BoryaEntity who, M m, Object whose, boolean inDark, boolean notAfraid) {
        if (skip(m)) {
            return false;
        }

        Set<String> exists = new HashSet<>();
        Set<String> need = new HashSet<>();
        String who2 = recognize(attributes(m));
        exists.add("кто-то");
        if (inDark) {
            exists.add("в темноте");
            need.add("в темноте");
            if (youGoToward(m)) {
                exists.add("туда");
            }
        } else {
            if (who.enemy().listenUnseen() >= 3) {
                exists.add("много");
                need.add("много");
            }

            if (mobDistance(who, m) <= 8.0) {
                exists.add("за стеной");
            }
        }

        if (who2 != null && chance(who) < 0.6666666666666666) {
            Set<String> withHim = new HashSet<>(need);
            withHim.add(who2);
            if (Lines.withMark(notAfraid ? Lines.MINE_LISTEN_NOT_AFRAID : Lines.MINE_LISTEN_AFRAID, withHim)) {
                exists.add(who2);
                need = withHim;
            }
        }

        lookMob(who, m, whose);
        return Remark.say2(who, notAfraid ? Lines.MINE_LISTEN_NOT_AFRAID : Lines.MINE_LISTEN_AFRAID, whose, exists, need);
    }

    static boolean free(BoryaEntity who) {
        if (!who.isSleeping() && !who.inFaint() && !who.ordered() && !who.notToTalk()) {
            Task task2 = who.tasks().current();
            return task2 == null || task2 instanceof NothingToDo || task2 instanceof Follow || task2 instanceof Blocks;
        } else {
            return false;
        }
    }
}
