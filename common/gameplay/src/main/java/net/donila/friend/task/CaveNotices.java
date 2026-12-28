package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Underground.Display;

/** Select one relevant vein. Lava takes priority, and veins reserved for mining stay silent. */
public abstract class CaveNotices<W,P,U,V,C extends P> extends CaveSurvey<W,P> {
    enum Topic { LAVA_BY, LAVA_BEHIND, NEED_PICK, NOTICED }
    public static volatile boolean hintNow;
    private long lavaIn = -1200L;
    private long manyIn = -2400L;
    abstract P freeze(P p);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract String label(P p);
    abstract V eyes(BoryaEntity who);
    abstract P point(V eye);
    abstract C cursor();
    abstract void set(C cursor, int x, int y, int z);
    abstract Underground.Ore oreAt(W level, P p);
    abstract boolean visible(W level, BoryaEntity who, P p);
    abstract double squared(P p, V point);
    abstract U player(BoryaEntity who, double range);
    abstract Pickaxe.Decision choice(W level, BoryaEntity who, U player, P pos);
    abstract P markPosition(Display p);
    abstract double moved(BoryaEntity who, Display p);
    abstract Display relocate(Display p, P block, Map<String, String> words);
    abstract boolean lavaBelow(W level, P p);
    abstract void lookOre(BoryaEntity who, P p);
    abstract void showOre(BoryaEntity who, P p, Underground.Ore ore);
    abstract Iterable<P> sides(P p);
    public static volatile boolean lastLavaUnder;
    abstract String relative(BoryaEntity who, P p);
    abstract boolean wouldMine(W level, BoryaEntity who, P p);
    abstract boolean mine(BoryaEntity who, P p);
    abstract boolean dim(W level, P p);
    abstract String needed(W level, P p);
    abstract int roll(BoryaEntity who, int bound);
    abstract Display display(P pos, Topic topic, Set<String> tags, Map<String, String> words, long tick, String gaze, String voice, BoryaEntity who);

    boolean lavaShow(W world3, BoryaEntity who, P where, Pickaxe.Decision which) {
        long now2 = MinePort.now(who);
        Underground.Ore rl = oreAt(world3, where);
        if (rl != null
            && this.wait2 == null
            && now2 - this.lavaIn >= 1200L
            && !this.named2.stream().anyMatch(n2 -> distance(n2, where) <= 9.0)
            && player(who, 16.0) != null) {
            this.wait2 = display(
                freeze(where),
                which == Pickaxe.Decision.LAVA_BY ? Topic.LAVA_BY : Topic.LAVA_BEHIND,
                lavaTags(world3, which, where),
                Map.of("где", relative(who, where), "руда", rl.name),
                now2,
                null,
                null,
                who
            );
            this.named(now2, rl, where);
            this.lavaIn = now2;
            McFriend.LOGGER
                .info(
                    "Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю, говорю сразу",
                    new Object[]{rl.mark, label(where), which == Pickaxe.Decision.LAVA_BY ? "видна" : "за камнем"}
                );
            return true;
        } else {
            return false;
        }
    }

    boolean youBreaksOreVein(P where) {
        return this.youBreaks2.stream().anyMatch(n2 -> distance(n2, where) <= 9.0);
    }

    @Override void inspects(W world3, BoryaEntity who) {
        V eye2 = eyes(who);
        P center = point(eye2);
        int r = 16;
        List<P> saw22 = new ArrayList<>();
        C toward = cursor();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= r * r) {
                        set(toward, x(center) + dx, y(center) + dy, z(center) + dz);
                        if (oreAt(world3, toward) != null && visible(world3, who, toward)) {
                            saw22.add(freeze(toward));
                        }
                    }
                }
            }
        }

        if (!saw22.isEmpty()) {
            saw22.sort(Comparator.comparingDouble(r2 -> squared(r2, eye2)));
            List<P> oreVein = new ArrayList<>();

            for (P r2 : saw22) {
                if (oreVein.stream().noneMatch(emph -> distance(emph, r2) <= 9.0)) {
                    oreVein.add(r2);
                }
            }

            oreVein.removeIf(emph -> this.named2.stream().anyMatch(n2 -> distance(n2, emph) <= 9.0));
            oreVein.removeIf(emph -> this.youBreaks2.stream().anyMatch(n2 -> distance(n2, emph) <= 9.0));
            U youInMine = player(who, 64.0);
            Map<P, Pickaxe.Decision> decision = new HashMap<>();
            oreVein.removeIf(emph -> {
                Pickaxe.Decision r2 = choice(world3, who, youInMine, emph);
                if (r2 != null) {
                    decision.put(emph, r2);
                }

                return r2 == Pickaxe.Decision.WILL_GET || r2 == Pickaxe.Decision.SILENT;
            });
            if (!oreVein.isEmpty()) {
                long now2 = MinePort.now(who);
                if (now2 - this.lavaIn >= 1200L) {
                    P byLava = null;
                    Pickaxe.Decision which = null;

                    for (P emph : oreVein) {
                        Pickaxe.Decision r2 = decision.get(emph);
                        if ((r2 == Pickaxe.Decision.LAVA_BY || r2 == Pickaxe.Decision.LAVA_BEHIND)
                            && (byLava == null || squared(emph, eye2) < squared(byLava, eye2))) {
                            byLava = emph;
                            which = r2;
                        }
                    }

                    Underground.Ore rl = byLava == null ? null : oreAt(world3, byLava);
                    if (rl != null) {
                        this.wait2 = display(
                            byLava,
                            which == Pickaxe.Decision.LAVA_BY ? Topic.LAVA_BY : Topic.LAVA_BEHIND,
                            lavaTags(world3, which, byLava),
                            Map.of("где", relative(who, byLava), "руда", rl.name),
                            now2,
                            null,
                            null,
                            who
                        );
                        this.named(now2, rl, byLava);
                        this.lavaIn = now2;
                        McFriend.LOGGER
                            .info(
                                "Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю",
                                new Object[]{rl.mark, label(byLava), which == Pickaxe.Decision.LAVA_BY ? "видна" : "за камнем"}
                            );
                        return;
                    }
                }

                if (oreVein.size() >= 3 && now2 - this.manyIn >= 2400L) {
                    P nearest2 = oreVein.get(0);
                    this.wait2 = display(
                        nearest2, Topic.NOTICED, Set.of("много"), Map.of(), now2, null, null, who
                    );
                    this.manyIn = now2;
                    this.named2.addAll(oreVein);
                } else {
                    P best = null;
                    Underground.Ore which = null;

                    for (P emph : oreVein) {
                        Underground.Ore r2 = oreAt(world3, emph);
                        if (r2 != null && (which == null || which.price < r2.price)) {
                            best = emph;
                            which = r2;
                        }
                    }

                    boolean otherNearby = saw22.stream().anyMatch(r2 -> oreAt(world3, r2) != Underground.Ore.COAL);
                    if (which != null
                        && (which != Underground.Ore.COAL || oreVein.size() <= 1 && !otherNearby)
                        && !mine(who, best)
                        && this.mayNamed(now2, which, best)) {
                        Pickaxe.Decision decision2 = decision.get(best);
                        if (decision2 != Pickaxe.Decision.LAVA_BY && decision2 != Pickaxe.Decision.LAVA_BEHIND) {
                            if (!wouldMine(world3, who, best) || !hintNow && roll(who, 5) != 0) {
                                if (dim(world3, best)) {
                                    this.wait2 = display(
                                        best,
                                        Topic.NOTICED,
                                        Set.of("в темноте"),
                                        Map.of("где", relative(who, best), "руда", which.name),
                                        now2,
                                        which.gaze,
                                        which.voice,
                                        who
                                    );
                                } else {
                                    this.wait2 = display(
                                        best,
                                        Topic.NOTICED,
                                        Set.of(which.mark),
                                        Map.of("где", relative(who, best)),
                                        now2,
                                        null,
                                        null,
                                        who
                                    );
                                }

                                this.named(now2, which, best);
                                McFriend.LOGGER
                                    .info("Боря: под землёй — заметил руду: {} в {}, жил {}", new Object[]{which.mark, label(best), oreVein.size()});
                            } else {
                                hintNow = false;
                                this.wait2 = display(
                                    best,
                                    Topic.NEED_PICK,
                                    Set.of(),
                                    Map.of("где", relative(who, best), "руда", which.name, "кирка", needed(world3, best)),
                                    now2,
                                    null,
                                    null,
                                    who
                                );
                                this.named(now2, which, best);
                                McFriend.LOGGER
                                    .info(
                                        "Боря: под землёй — {} в {}: была бы у меня {}",
                                        new Object[]{which.mark, label(best), needed(world3, best)}
                                    );
                            }
                        } else {
                            this.wait2 = display(
                                best,
                                decision2 == Pickaxe.Decision.LAVA_BY ? Topic.LAVA_BY : Topic.LAVA_BEHIND,
                                lavaTags(world3, decision2, best),
                                Map.of("где", relative(who, best), "руда", which.name),
                                now2,
                                null,
                                null,
                                who
                            );
                            this.named(now2, which, best);
                            McFriend.LOGGER
                                .info(
                                    "Боря: под землёй — {} в {}, а у неё лава ({}): не трогаю",
                                    new Object[]{which.mark, label(best), decision2 == Pickaxe.Decision.LAVA_BY ? "видна" : "за камнем"}
                                );
                        }
                    }
                }
            }
        }
    }

    interface Offset<P> { P at(P p, int dx, int dy, int dz); }

    static <P> Set<P> connected(P origin, Offset<P> offset, java.util.function.ToDoubleBiFunction<P,P> squared, java.util.function.Predicate<P> matches) {
        Set<P> vein = new java.util.HashSet<>();
        java.util.ArrayDeque<P> queue = new java.util.ArrayDeque<>();
        vein.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && vein.size() < 64) {
            P source = queue.removeFirst();
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        if (dx * dx + dy * dy + dz * dz > 9) continue;
                        P next = offset.at(source, dx, dy, dz);
                        if (squared.applyAsDouble(next, origin) <= 64 && !vein.contains(next) && matches.test(next)) {
                            vein.add(next);
                            queue.addLast(next);
                        }
                    }
                }
            }
        }
        return vein;
    }

    public Underground.Display wait2() {
        return this.wait2;
    }

    public Underground.Display take2() {
        Underground.Display p = this.wait2;
        this.wait2 = null;
        return p;
    }

    public boolean showFit(BoryaEntity who, double offFromPlace2) {
        Underground.Display p = this.wait2;
        if (p == null) {
            return false;
        } else {
            boolean MANY = p.need().contains("много");
            if (!MANY && oreAt(world(who), markPosition(p)) == null) {
                McFriend.LOGGER.info("Боря: под землёй — руды {} уже нет, молчу про неё", label(markPosition(p)));
                this.wait2 = null;
                return false;
            } else if (moved(who, p) > offFromPlace2) {
                McFriend.LOGGER
                    .info("Боря: под землёй — ушёл от места, где заметил руду {}, дальше {} бл, молчу про неё", label(markPosition(p)), (int)offFromPlace2);
                this.wait2 = null;
                return false;
            } else {
                return true;
            }
        }
    }

    public Underground.Display takeNow(BoryaEntity who) {
        Underground.Display p = this.take2();
        if (p != null && !p.need().contains("много")) {
            W world3 = world(who);
            P block = nearestInVein(world3, who, markPosition(p));
            Map<String, String> word = new HashMap<>(p.word());
            if (word.containsKey("где")) {
                word.put("где", relative(who, block));
            }

            return relocate(p, block, word);
        } else {
            return p;
        }
    }

    private P nearestInVein(W world3, BoryaEntity who, P where) {
        Underground.Ore which = oreAt(world3, where);
        if (which == null) {
            return where;
        }

        V eye2 = eyes(who);
        P best = where;
        double nearest = squared(where, eye2);
        int r = (int)Math.ceil(3.0);
        C toward = cursor();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    set(toward, x(where) + dx, y(where) + dy, z(where) + dz);
                    if (!(distance(toward, where) > 9.0) && oreAt(world3, toward) == which) {
                        double d3 = squared(toward, eye2);
                        if (d3 < nearest && visible(world3, who, toward)) {
                            nearest = d3;
                            best = freeze(toward);
                        }
                    }
                }
            }
        }

        return best;
    }

    void youBreaks(BoryaEntity who, P where, Set<P> oreVein) {
        this.youBreaks2.addAll(oreVein);
        Underground.Display p = this.wait2;
        if (p != null && !p.need().contains("много") && oreVein.stream().anyMatch(b -> distance(b, markPosition(p)) <= 9.0)) {
            this.wait2 = null;
            McFriend.LOGGER.info("Боря: под землёй — ты начал ломать руду {}, молчу про неё", label(where));
        }
    }

    Set<String> lavaTags(W world3, Pickaxe.Decision which, P where) {
        boolean under = which == Pickaxe.Decision.LAVA_BY && lavaBelow(world3, where);
        lastLavaUnder = under;
        McFriend.LOGGER.info("Боря: под землёй — лава у жилы {}: {}", label(where), under ? "под ней" : "сбоку");
        return under ? Set.of("под") : Set.of();
    }

    void youBroke(BoryaEntity who, U you, P where) {
        if (Underground.free(who) && Cramped.underGround(MinePort.server(who), ErrandWorld.block(who))) {
            W world3 = world(who);
            V eye2 = eyes(who);
            P best = null;
            Underground.Ore which = null;

            for (P toward : sides(where)) {
                Underground.Ore r2 = oreAt(world3, toward);
                if (r2 != null && (which == null || which.price < r2.price) && !(squared(toward, eye2) > 256.0) && visible(world3, who, toward)) {
                    best = toward;
                    which = r2;
                }
            }

            if (best != null && !mine(who, best) && this.mayNamed(MinePort.now(who), which, best)) {
                Set<String> need = Set.of(which.mark);
                Set<String> exists = this.named3.contains(which) ? Set.of(which.mark, "снова") : Set.of(which.mark);
                lookOre(who, best);
                if (Remark.say2(who, Lines.MINE_OPENED, this, exists, need)) {
                    this.named(MinePort.now(who), which, best);
                    showOre(who, best, which);
                    McFriend.LOGGER.info("Боря: под землёй — ты вскрыл руду: {} в {}", which.mark, label(best));
                }
            }
        }
    }

}
