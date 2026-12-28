package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Route;
import net.donila.friend.move.Thinker;

/** Scan a bounded area, then test routes in order of home and distance. */
abstract class ShelterSearch<P> {
    abstract P copyOrigin(P origin);
    abstract BedShelter.Place scanColumn(BoryaEntity who, int dx, int dz);
    abstract Thinker startPath(BoryaEntity who, BedShelter.Place place);
    abstract P head(BedShelter.Place place);
    abstract int manhattan(P a, P b);

    static final int FAR = 50;
    static final int BEHIND_TICK = 400;
    static final int DOWN = 12;
    static final int ALONG_HEIGHT = 24;
    static final int PATH = 8;
    static final int NEARBY_WITH_FAILURE = 3;
    private Step step2 = Step.NOT_SEARCH;
    P fromWhere;
    HomeMemory.Home home;
    private int ringShape2;
    private int inRingShape;
    private final List<BedShelter.Place> candidate = new ArrayList<>();
    private final List<P> failure2 = new ArrayList<>();
    private Thinker road;
    private BedShelter.Place tryName2;
    private BedShelter.Place found2;
    private int path;
    private int pillar;
    private String result = "";

    BedShelter.Place place3() {
        return this.step2 == Step.FOUND ? this.found2 : null;
    }

    boolean no() {
        return this.step2 == Step.NO;
    }

    String result() {
        return this.result;
    }

    void search(BoryaEntity who, P fromWhere, Set<P> except) {
        this.throwName2();
        this.fromWhere = copyOrigin(fromWhere);
        this.home = who.home().home();
        this.ringShape2 = 0;
        this.inRingShape = 0;
        this.path = 0;
        this.pillar = 0;
        this.candidate.clear();
        this.failure2.clear();
        this.failure2.addAll(except);
        this.found2 = null;
        this.result = "";
        this.step2 = Step.RING_SHAPE;
    }

    void throwName2() {
        if (this.road != null) {
            this.road.drop();
            this.road = null;
        }

        this.step2 = Step.NOT_SEARCH;
    }

    void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            switch (this.step2) {
                case RING_SHAPE:
                    this.ringShape(who);
                    break;
                case PATH:
                    this.waitRoad(who);
            }
        }
    }

    private void ringShape(BoryaEntity who) {
        int remained = BEHIND_TICK;

        while (remained > 0) {
            if (this.ringShape2 > FAR) {
                this.candidate.sort(Comparator.<BedShelter.Place, Boolean>comparing(mX -> !mX.inHome()).thenComparingDouble(BedShelter.Place::far));
                this.next(who);
                return;
            }

            int r = this.ringShape2;

            int length;
            for (length = r == 0 ? 1 : 8 * r; this.inRingShape < length && remained > 0; remained--) {
                int[] dxz = onPrepRingShape(r, this.inRingShape);
                if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= FAR * FAR) {
                    this.pillar++;
                    BedShelter.Place m = scanColumn(who, dxz[0], dxz[1]);
                    if (m != null) {
                        this.candidate.add(m);
                    }
                }

                this.inRingShape++;
            }

            if (this.inRingShape < length) {
                return;
            }

            this.ringShape2++;
            this.inRingShape = 0;
        }
    }

    static int[] onPrepRingShape(int r, int i) {
        if (r == 0) {
            return new int[]{0, 0};
        }

        int sides = 2 * r;
        int facet = i / sides;
        int step2 = i % sides;

        switch (facet) {
            case 0: return new int[]{-r + step2, -r};
            case 1: return new int[]{r, -r + step2};
            case 2: return new int[]{r - step2, r};
            default: return new int[]{-r, r - step2};
        }
    }

    private void next(BoryaEntity who) {
        this.candidate.removeIf(m -> this.byFailure(head(m)));
        if (this.candidate.isEmpty()) {
            this.ended(String.format(Locale.ROOT, "под крышей мест нет до %d бл, столбов %d, путей %d", FAR, this.pillar, this.path));
        } else if (this.path >= PATH) {
            this.ended(String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.path, this.pillar));
        } else {
            this.tryName2 = this.candidate.remove(0);
            this.path++;
            this.road = startPath(who, tryName2);
            this.step2 = Step.PATH;
        }
    }

    private void waitRoad(BoryaEntity who) {
        if (this.road != null && this.road.ready()) {
            Route answer = this.road.answer();
            this.road = null;
            if (answer.reached()) {
                this.found2 = this.tryName2;
                this.step2 = Step.FOUND;
                McFriend.LOGGER.info("Боря: навес для кровати — {} (столбов {}, путей {})", new Object[]{this.found2.word(), this.pillar, this.path});
            } else {
                McFriend.LOGGER.info("Боря: навес для кровати {} — не дойти: {}", PositionText.format(this.tryName2.head()), answer.why());
                this.failure2.add(head(tryName2));
                this.next(who);
            }
        }
    }

    private boolean byFailure(P where) {
        for (P n2 : this.failure2) {
            if (manhattan(n2, where) <= NEARBY_WITH_FAILURE) {
                return true;
            }
        }

        return false;
    }

    private void ended(String whySo) {
        this.step2 = Step.NO;
        this.result = whySo;
        McFriend.LOGGER.info("Боря: навеса для кровати нет — {}", whySo);
    }

    private enum Step {
        NOT_SEARCH,
        RING_SHAPE,
        PATH,
        FOUND,
        NO;
    }
}
