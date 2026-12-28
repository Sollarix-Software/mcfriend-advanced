package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Reuse a saved stairway if safe, otherwise plan a new descent and the gallery below. */
abstract class StoneLadder<W,P,U,F,S,T> extends StoneWork<W,P,U> {
    static final int RANK = 1;
    static final int TO_STONE = 8;
    static final int ASIDE = 10;
    static final double SEARCH_TO = 64.0;
    static final int WILL_REACH = 1200;
    static final int WITHOUT_SENSE = 600;
    static final double GO_STEP_AWAY = 1.5;
    static final int NEARBY_SAY_AGAIN = 600;
    static final int ASIDE_NEARBY = 8;
    static final int PLACE_SEARCH = 150;
    static final double STOCK_OFF_FROM_HOME = 3.0;
    static final double YOU_LEAVE = 8.0;

    @Override public String name() {
        return step2 == Step.GO ? "идёт за камнем" : "копает себе камень";
    }

    @Override public String doing() {
        return (you != null ? "рядом с тобой, " : "") + "надо " + must + ", выкопал камня " + stoneDiggingOut
            + " (блоков " + diggingOut + "), клетка " + number + "/" + cell2.size()
            + (goals2 == null ? "" : " " + label(goals2));
    }

    @Override public int rank() { return RANK; }

    static boolean digNearbyWithYou(BoryaEntity who) {
        Task task = who.tasks().current();
        return task instanceof DigsStone && ((DigsStone) task).you != null;
    }

    static boolean youLeave(BoryaEntity who) {
        Task task = who.tasks().current();
        return task instanceof DigsStone && ((DigsStone) task).youFar(who);
    }

    abstract boolean alive(U player);
    abstract boolean spectator(U player);
    abstract S state(W world, P pos);
    abstract T held(BoryaEntity who);
    abstract boolean pickBlock(S state);
    abstract boolean pick(T stack);
    abstract void wear(T stack, BoryaEntity who);
    abstract void observe(P pos, S state);
    abstract boolean remove(BoryaEntity who, W level, P pos);

    @Override final boolean lostPlayer(BoryaEntity who) {
        return !alive(you) || spectator(you) || away(who, you) > 24.0;
    }

    @Override final boolean inRange(BoryaEntity who) {
        return alive(you) && away(who, you) <= 24.0;
    }

    @Override final boolean breakBlock(BoryaEntity who, W level, P pos) {
        S was = state(level, pos);
        T hand = held(who);
        observe(pos, was);
        if (!remove(who, level, pos)) return false;
        if (pickBlock(was) && hand == held(who) && pick(hand)) wear(hand, who);
        return true;
    }

    abstract P point(int x,int y,int z);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract long pack(P p);
    abstract boolean loaded(W w,P p);
    abstract boolean chunk(W w,P p);
    abstract int surface(W w,int x,int z);
    abstract boolean dry(W w,P p);
    abstract boolean falling(W w,P p);
    abstract boolean infested(W w,P p);
    abstract boolean special(W w,P p);
    abstract boolean suitable(W w,P p);
    abstract boolean surfaceSoil(W w,P p);
    abstract Object block(W w,P p);
    abstract boolean solid(W w,P p);
    abstract float strength(W w,P p);
    abstract boolean home(HomeMemory.Home home,P p);
    abstract boolean stands(W w,P p);
    abstract Placed placed(W w);
    abstract boolean exists(Placed set,P p);
    abstract boolean built(W w,P p,int r);
    abstract P next(P p,F f);
    abstract P up(P p);
    abstract F[] directions();
    abstract Iterable<F> horizontal();
    abstract int dx(F f);
    abstract int dz(F f);
    abstract P ladder(WoodStock stock);
    abstract F facing(WoodStock stock);
    abstract void save(WoodStock stock,P p,F f,int n);
    abstract void forget(WoodStock stock);
    abstract void reject(WoodStock stock,P p);
    abstract Iterable<P> failed(WoodStock stock);
    abstract void unavailable(WoodStock stock,W w);
    abstract P site(W world,BoryaEntity who,HomeMemory.Home home);
    abstract P owner(U player);
    abstract double px(U u);
    abstract double pz(U u);
    abstract double away(BoryaEntity who,U u);
    abstract double ownerRange(U u,P p);
    abstract double squared(P a,P b);
    abstract void face(BoryaEntity who,P p,Object sign);
    private String whySoNo = "";
    private Set<Long> own = new HashSet<>();
    private boolean leaving;
    private double startX, startZ;

    @Override void rememberStart(BoryaEntity who, boolean remember) {
        leaving = remember;
        startX = who.getX();
        startZ = who.getZ();
    }

    @Override void goSay(BoryaEntity who) {
        if (!leaving) return;
        if (step2 == Step.GO && Math.hypot(who.getX() - startX, who.getZ() - startZ) < 1.5) return;
        leaving = false;
        if (step2 == Step.GO && WoodenThings.youNearby(who) != null) {
            Object sign = new Object();
            face(who, top, sign);
            Remark.say2(who, Lines.STONE_GO, sign);
        }
    }

    @Override void exhaust(BoryaEntity who) {
        reject(who.stockTree(), top);
        if (you == null) forget(who.stockTree());
    }

    @Override boolean youFar(BoryaEntity who) {
        return you != null && top != null && away(who, you) > 8.0 && ownerRange(you, top) > 8.0;
    }

    private boolean rejected(WoodStock stock, P pos, double radiusSquared) {
        for (P other : failed(stock)) if (squared(other, pos) < radiusSquared) return true;
        return false;
    }

    private boolean solidFloor(W world, P p) {
        return dry(world, p) && solid(world, p);
    }

    @Override boolean safe(BoryaEntity who, W world, P pos) {
        return fit(world, pos, who.home().home(), placed(world), own, false);
    }

    private boolean aboveGround(W world, P p) {
        return y(p) >= surface(world, x(p), z(p));
    }

    private boolean fit(W world, P p, HomeMemory.Home home, Placed marked, Set<Long> plan, boolean first) {
        if (!loaded(world, p)) return false;
        if (air(world, p)) return !first || aboveGround(world, p);
        if (!dry(world, p) || falling(world, p) || infested(world, p) || special(world, p)
                || exists(marked, p) || home != null && home(home, p)) return false;
        float hardness = strength(world, p);
        if (hardness < 0 || hardness > 3.5F || !suitable(world, p) || falling(world, up(p))) return false;
        for (F side : directions()) {
            P cell = next(p, side);
            if (!dry(world, cell)) return false;
            if (!plan.contains(pack(cell)) && air(world, cell) && !aboveGround(world, cell)) return false;
        }
        return true;
    }

    @Override boolean ladderHome(W world3, BoryaEntity who) {
        WoodStock z2 = who.stockTree();
        HomeMemory.Home home = who.home().home();
        if (ladder(z2) != null) {
            P b = ladder(z2);
            boolean loaded = loaded(world3, b);
            boolean notByHome2 = BlockStock.offFromEdgeHome(home, x(b) + 0.5, z(b) + 0.5) > 32.0;
            boolean plan = loaded && notByHome2 && this.planIt(world3, b, facing(z2), home, z2.ladderDeeper());
            boolean existsWhat = plan && this.existsWhatDig(world3);
            if (existsWhat) {
                return true;
            }

            McFriend.LOGGER
                .info(
                    "Боря: камень — своя лесенка {} больше не годится ({}), ищу другое место",
                    label(b),
                    !loaded
                        ? "не загружена"
                        : (!notByHome2 ? "у дома" : (!plan ? "план не вышел: " + this.whySoNo : "всё выкопано, клеток " + this.cell2.size()))
                );
            reject(z2, b);
            forget(z2);
        }

        P place3 = site(world3, who, home);
        if (place3 != null && this.tryName(world3, who, home, top(world3, x(place3), z(place3)))) {
            return true;
        }

        int cx = (int)Math.floor(home.x());
        int cz = (int)Math.floor(home.z());
        List<P> place2 = new ArrayList<>();
        int far = 88;

        for (int dx = -far; dx <= far; dx += 4) {
            for (int dz = -far; dz <= far; dz += 4) {
                int x = cx + dx;
                int z = cz + dz;
                double offFrom = BlockStock.offFromEdgeHome(home, x + 0.5, z + 0.5);
                if (offFrom > 35.0 && offFrom <= 64.0 && chunk(world3, point(x, 0, z))) {
                    place2.add(point(x, 0, z));
                }
            }
        }

        place2.sort(Comparator.comparingDouble(px -> BlockStock.offFromEdgeHome(home, x(px) + 0.5, z(px) + 0.5)));

        for (P p : place2.subList(0, Math.min(place2.size(), 150))) {
            P in = top(world3, x(p), z(p));
            if (in != null && this.tryName(world3, who, home, in)) {
                return true;
            }
        }

        unavailable(z2, world3);
        return false;
    }

    private boolean tryName(W world3, BoryaEntity who, HomeMemory.Home home, P in) {
        WoodStock z2 = who.stockTree();
        if (in != null
            && !rejected(z2, in, 16.0)
            && fitTop(world3, in, home)
            && !(BlockStock.offFromEdgeHome(home, x(in) + 0.5, z(in) + 0.5) <= 35.0)) {
            for (F d : sides(x(in) + 0.5 - home.x(), z(in) + 0.5 - home.z())) {
                if (this.planIt(world3, in, d, home, 0)) {
                    save(z2, in, d, this.step);
                    return true;
                }
            }

            reject(z2, in);
            return false;
        } else {
            return false;
        }
    }

    @Override boolean ladderNearby(W world3, BoryaEntity who) {
        P there = owner(you);
        List<P> place2 = new ArrayList<>();

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) > 1 || Math.abs(dz) > 1) {
                    P in = top(world3, x(there) + dx, z(there) + dz);
                    if (in != null
                        && Math.abs(y(in) - (y(there) - 1)) <= 2
                        && fitTop(world3, in, null)
                        && !rejected(who.stockTree(), in, 9.0)) {
                        place2.add(in);
                    }
                }
            }
        }

        place2.sort(Comparator.comparingDouble(p -> distance(who, p)));

        for (P in : place2) {
            for (F d : sides(x(in) + 0.5 - px(you), z(in) + 0.5 - pz(you))) {
                if (this.planIt(world3, in, d, null, 0)) {
                    return true;
                }
            }
        }

        return false;
    }

    private P top(W world3, int x, int z) {
        if (!chunk(world3, point(x, 0, z))) {
            return null;
        }

        int y = surface(world3, x, z) - 1;
        return point(x, y, z);
    }

    private boolean fitTop(W world3, P in, HomeMemory.Home home) {
        return dry(world3, in) && !falling(world3, in) && surfaceSoil(world3, in)
            && !built(world3, in, 2) && (home == null || !home(home, in)) && stands(world3, in);
    }

    private List<F> sides(double dx, double dz) {
        List<F> all = new ArrayList<>();
        for (F d : horizontal()) all.add(d);
        all.sort(Comparator.comparingDouble(d -> -(dx(d) * dx + dz(d) * dz)));
        return all;
    }

    private boolean planIt(W world3, P in, F d, HomeMemory.Home home, int step) {
        this.cell2.clear();
        this.stands2.clear();
        boolean first = step <= 0;
        List<P> cell2 = new ArrayList<>();
        List<P> stands2 = new ArrayList<>();
        List<P> floor22 = new ArrayList<>();
        P pillar2 = in;
        int feet = y(in) + 1;
        int tier = 0;
        boolean stone2 = false;

        while (first ? !stone2 : tier < step) {
            if (++tier > 8) {
                this.whySoNo = "камня до 8 ступеней нет";
                return false;
            }

            P with = next(pillar2, d);
            P stay = point(x(pillar2), feet, z(pillar2));
            int n2 = feet - 1;
            P floor2 = point(x(with), n2 - 1, z(with));

            for (int h = 2; h >= 0; h--) {
                cell2.add(point(x(with), n2 + h, z(with)));
                stands2.add(stay);
                floor22.add(floor2);
            }

            stone2 = stone(world3, point(x(with), n2 + 1, z(with)));
            pillar2 = with;
            feet = n2;
        }

        int stepCell = cell2.size();

        for (int j = 0; j < (home == null ? 8 : 10); j++) {
            P with = next(pillar2, d);
            P stay = point(x(pillar2), feet, z(pillar2));
            P floor2 = point(x(with), feet - 1, z(with));
            cell2.add(point(x(with), feet + 1, z(with)));
            stands2.add(stay);
            floor22.add(floor2);
            cell2.add(point(x(with), feet, z(with)));
            stands2.add(stay);
            floor22.add(floor2);
            pillar2 = with;
        }

        Set<Long> plan = new HashSet<>();

        for (P toward : cell2) {
            plan.add(pack(toward));
        }

        Placed setDown = placed(world3);
        int fit = cell2.size();

        for (int i = 0; i < cell2.size(); i++) {
            if (!fit(world3, cell2.get(i), home, setDown, plan, first) || !solidFloor(world3, floor22.get(i))) {
                if (i < stepCell) {
                    this.whySoNo = "ступень "
                        + (i / 3 + 1)
                        + ", клетка "
                        + label(cell2.get(i))
                        + " "
                        + block(world3, cell2.get(i))
                        + ", пол "
                        + block(world3, floor22.get(i));
                    return false;
                }

                fit = stepCell + (i - stepCell) / 2 * 2;
                break;
            }
        }

        this.cell2.addAll(cell2.subList(0, fit));
        this.stands2.addAll(stands2.subList(0, fit));
        this.own = new HashSet<>();

        for (P toward : this.cell2) {
            this.own.add(pack(toward));
        }

        this.top = in;
        this.step = tier;
        return true;
    }

    private boolean existsWhatDig(W world3) {
        for (P toward : this.cell2) {
            if (!air(world3, toward)) {
                return true;
            }
        }

        return false;
    }

}
