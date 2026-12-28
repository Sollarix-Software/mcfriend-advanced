package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Route;
import net.donila.friend.move.Thinker;
import net.donila.friend.perception.Weather;

public abstract class ShelterRoutine {
    public static final double HOME = 24.0;
    public static final int FAR = 100;
    static final int BEHIND_TICK = 400;
    static final int DOWN = 12;
    static final int ALONG_HEIGHT = 24;
    static final int PATH = 8;
    static final int EXIT = 24;
    static final int EXIT_CELL = 1500;
    static final int NEARBY_WITH_FAILURE = 3;
    static final double STEP_AWAY = 8.0;
    static final int ANEW = 200;
    private Step step2 = Step.NOT_SEARCH;
    private long began;
    private int ringShape2;
    private int inRingShape;
    private final List<Shelter.Place> candidate = new ArrayList<>();
    static final int BAD = 1200;
    private Thinker road;
    private Shelter.Place tryName2;
    private Shelter.Place inHome;
    private Shelter.Place found2;
    private int path;
    private int pillar;
    final Shelter.Cells cells = new Shelter.Cells();
    private String result = "";
    static final int IN_DEEPER = 2;

    public Shelter.Place place3() {
        return this.step2 == Step.FOUND ? this.found2 : null;
    }

    public boolean no() {
        return this.step2 == Step.NO;
    }

    public boolean search2() {
        return this.step2 == Step.HOME || this.step2 == Step.RING_SHAPE || this.step2 == Step.PATH;
    }

    public String word() {
        switch (this.step2) {
            case NOT_SEARCH: return "не ищет";
            case FOUND: return this.found2.word();
            case NO: return "укрытия нет — " + this.result;
            default: return String.format(Locale.ROOT, "ищет: кольцо %d, путей %d", this.ringShape2, this.path);
        }
    }

    public int path() {
        return this.path;
    }

    public int pillar() {
        return this.pillar;
    }

    public void search(BoryaEntity who) {
        this.throwName2();
        cells.fromWhere = ErrandWorld.block(who);
        this.began = ErrandWorld.time(who);
        this.ringShape2 = 0;
        this.inRingShape = 0;
        this.path = 0;
        this.pillar = 0;
        this.candidate.clear();
        cells.failure2.clear();
        cells.withoutExit.clear();
        this.found2 = null;
        this.inHome = null;
        long now2 = ErrandWorld.time(who);
        cells.bad.values().removeIf(to -> to <= now2);
        cells.failure2.addAll(cells.bad.keySet());
        this.inHome = Shelter.inHome(who);
        if (this.inHome != null && failed(this.inHome)) {
            this.inHome = null;
        }

        if (this.inHome != null) {
            this.tryName(who, this.inHome);
            this.step2 = Step.HOME;
        } else if (Shelter.dryThere(who)) {
            this.found2(who, new Shelter.Place(ErrandWorld.block(who), Shelter.Kind.THERE, 0.0, 0));
        } else {
            this.step2 = Step.RING_SHAPE;
        }
    }

    public void throwName2() {
        if (this.road != null) {
            this.road.drop();
            this.road = null;
        }

        this.step2 = Step.NOT_SEARCH;
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            Weather.Summary weather = who.weather().now2();
            boolean rain = weather.what() == Weather.Precipitation.RAIN || weather.what() == Weather.Precipitation.STORM;
            boolean need = rain && (weather.where() == Weather.Where.ON_PREP_HIM_LOC || weather.where() == Weather.Where.SHELTERED);
            if (!need) {
                if (this.step2 != Step.NOT_SEARCH) {
                    this.throwName2();
                }

                cells.hid2 = null;
            } else {
                if (cells.hid2 == null && who.weather().inSheltered()) {
                    cells.hid2 = ErrandWorld.block(who);
                }

                if (!(who.tasks().current() instanceof Hide)) {
                    long now2 = ErrandWorld.time(who);
                    boolean pushedOut = this.step2 == Step.FOUND && this.found2.kind() == Shelter.Kind.THERE && weather.where() == Weather.Where.ON_PREP_HIM_LOC;
                    boolean obsolete = this.step2 == Step.NOT_SEARCH
                        || pushedOut
                        || (this.step2 == Step.FOUND || this.step2 == Step.NO)
                            && (now2 - this.began >= 200L || Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(who), cells.fromWhere)) > 8.0);
                    if (obsolete) {
                        this.search(who);
                    }

                    switch (this.step2) {
                        case HOME:
                        case PATH:
                            this.waitRoad(who);
                            break;
                        case RING_SHAPE:
                            this.ringShape(who);
                    }
                }
            }
        }
    }

    private void ringShape(BoryaEntity who) {
        int remained = BEHIND_TICK;

        while (remained > 0) {
            if (this.ringShape2 > FAR) {
                if (!this.candidate.isEmpty()) {
                    this.next(who);
                } else {
                    this.ended(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.pillar, this.path));
                }

                return;
            }

            int r = this.ringShape2;

            int length;
            for (length = r == 0 ? 1 : 8 * r; this.inRingShape < length && remained > 0; remained--) {
                int[] dxz = onPrepRingShape(r, this.inRingShape);
                if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 10000) {
                    this.pillar++;
                    Shelter.Place place = inspect(who, dxz[0], dxz[1]);
                    if (place != null) candidate.add(place);
                }

                this.inRingShape++;
            }

            if (this.inRingShape < length) {
                return;
            }

            this.ringShape2++;
            this.inRingShape = 0;
            if (this.candidate.stream().anyMatch(m -> m.far() <= this.ringShape2)) {
                this.next(who);
                return;
            }
        }
    }

    private void next(BoryaEntity who) {
        while (true) {
            this.candidate.removeIf(mX -> failed(mX));
            this.candidate.sort(Comparator.comparingDouble(Shelter.Place::far));
            boolean ringShapeMore = this.ringShape2 <= FAR;
            if (this.candidate.isEmpty() || ringShapeMore && this.candidate.get(0).far() > this.ringShape2) {
                if (ringShapeMore) {
                    this.step2 = Step.RING_SHAPE;
                } else {
                    this.ended(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.pillar, this.path));
                }

                return;
            }

            Shelter.Place m = this.candidate.get(0);
            boolean know = cells.withoutExit.contains(m.where());
            if (!(ErrandWorld.server(who) && !hasExit(who, m))) {
                if (this.path >= PATH) {
                    this.ended(who, String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.path, this.pillar));
                    return;
                }

                this.tryName(who, this.candidate.remove(0));
                this.step2 = Step.PATH;
                return;
            }

            this.candidate.remove(0);
            if (!know) {
                McFriend.LOGGER.info("Боря: укрытие {} в {} — выхода на улицу нет", m.kind().word2, PositionText.format(m.where()));
            }
        }
    }

    private void tryName(BoryaEntity who, Shelter.Place place3) {
        this.tryName2 = place3;
        this.path++;
        this.road = Thinker.start(ErrandWorld.level(who), ErrandWorld.block(who), place3.where(), who.body(), 0.0, false);
    }

    private void waitRoad(BoryaEntity who) {
        if (this.road != null && this.road.ready()) {
            Route answer = this.road.answer();
            this.road = null;
            if (answer.reached()) {
                this.found2(who, new Shelter.Place(this.tryName2.where(), this.tryName2.kind(), this.tryName2.far(), answer.size()));
            } else {
                McFriend.LOGGER
                    .info("Боря: укрытие {} в {} — не дойти: {}", new Object[]{this.tryName2.kind().word2, PositionText.format(this.tryName2.where()), answer.why()});
                cells.failure2.add(this.tryName2.where());
                if (this.step2 == Step.HOME) {
                    if (Shelter.dryThere(who)) {
                        this.found2(who, new Shelter.Place(ErrandWorld.block(who), Shelter.Kind.THERE, 0.0, 0));
                    } else {
                        this.step2 = Step.RING_SHAPE;
                    }
                } else {
                    this.next(who);
                }
            }
        }
    }

    private void found2(BoryaEntity who, Shelter.Place place3) {
        this.found2 = place3;
        this.step2 = Step.FOUND;
        this.result = "";
        McFriend.LOGGER
            .info("Боря: укрытие — {} ({}; столбов {}, путей {})", new Object[]{place3.word(), PositionText.format(place3.where()), this.pillar, this.path});
    }

    private void ended(BoryaEntity who, String whySo) {
        this.step2 = Step.NO;
        this.result = whySo;
        McFriend.LOGGER.info("Боря: укрытия нет — {}", whySo);
    }

    private enum Step {
        NOT_SEARCH,
        HOME,
        RING_SHAPE,
        PATH,
        FOUND,
        NO;
    }

    abstract Shelter.Place inspect(BoryaEntity who, int x, int z);
    abstract boolean failed(Shelter.Place place);
    abstract boolean hasExit(BoryaEntity who, Shelter.Place place);

    static int[] onPrepRingShape(int radius, int index) {
        if (radius == 0) return new int[]{0, 0};
        int width = 2 * radius;
        int offset = index % width;
        switch (index / width) {
            case 0: return new int[]{offset - radius, -radius};
            case 1: return new int[]{radius, offset - radius};
            case 2: return new int[]{radius - offset, radius};
            default: return new int[]{-radius, radius - offset};
        }
    }
}
