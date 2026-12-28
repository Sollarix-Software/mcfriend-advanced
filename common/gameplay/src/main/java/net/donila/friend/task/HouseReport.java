package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
abstract class HouseReport<P, V> implements Task {
    abstract List<P> places(BoryaEntity who, Zones.Zone zone);
    abstract boolean wall(BoryaEntity who, P point);
    abstract Placed placed(BoryaEntity who);
    abstract boolean exists(Placed mark, P point);
    abstract P pos(int x, int y, int z);
    abstract int x(P block);
    abstract int y(P block);
    abstract int z(P block);
    abstract String label(P block);
    abstract double distance(BoryaEntity who, P block);
    abstract P ground(BoryaEntity who, int x, int z, int y);
    abstract P playerBlock();
    abstract P current(BoryaEntity who);
    abstract boolean send(BoryaEntity who, P point);
    abstract boolean visible(BoryaEntity who, P point);
    abstract boolean visible(BoryaEntity who, long point);
    abstract V center(P block);
    abstract V vector(double x, double y, double z);
    abstract double vx(V point);
    abstract double vz(V point);
    abstract V eye(BoryaEntity who);
    abstract V playerPosition();
    abstract V location(HomeEvents.Thing thing);
    abstract V roomPoint(BoryaEntity who, V eye, double angle, double lift);
    abstract void lookAt(BoryaEntity who, V target);
    abstract double moved(V from);
    abstract P nearby(BoryaEntity who, Spots.Columns columns, boolean requireSight);
    abstract double wrap(double angle);

    static final int RANK = 1;
    static final double NEAREST = 2.5;
    static final double NEAREST_STOCK = 1.0;
    static final double FROM_MIDDLE = 8.0;
    static final int INNER = 1;
    static final int OUTER = 2;
    static final int DOWN = 4;
    static final int UP = 3;
    static final int OFF_FROM_WALL = 2;
    static final int TO_BUILDING = 3;
    static final int FLOOR_LOWER = 3;
    static final double STEPPED_TO = 0.6;
    static final double ALMOST_STEPPED_TO = 2.5;
    static final int BLOCK_TO = 4096;
    static final double REAIM = 2.0;
    static final int CHECK = 10;
    static final int GIVE_UP = 600;
    static final int REST = 40;
    static final int HOLD = 20;
    static final int TURN_MORE = 30;
    static final int THING = 10;
    static final int GAZE = 4;
    private static final double[] LIFTS = new double[]{0.15, -0.1, 0.25, 0.0};
    static final double ROOM = 12.0;
    static final double IN_FAR = 6.0;
    static final int SEARCH_SAW = 16;
    static final int AFTER_GAZE = 10;
    private Step step2 = Step.GO_IN;
    final ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
    private P aim;
    private V aimedFrom;
    private int trip = -1;
    private boolean walking;
    private int walked;
    private int rest;
    private int nextCheck;
    private int nextLook;
    private P place3;
    private boolean inRoom;
    private Set<P> room = Set.of();
    private List<P> block2 = List.of();
    private HomeEvents.Said ready;
    private List<Gaze> gaze = List.of();
    private int number;
    private int rides;
    private int hold2;
    private boolean inspects2;
    private boolean fromHome;
    private boolean willSay;
    private HomeEvents.Said said;
    private boolean eye2;

    @Override
    public String name() {
        return "сказать тебе";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        switch (this.step2) {
            case GO_IN: return this.inRoom ? "идёт в дом" : "идёт к постройке";
            case INSPECTS: return "осматривается";
            case TOWARD_YOU_DAT: return this.rest > 0 ? "пережидает" : (this.walking ? "идёт к тебе" : "рядом");
            case TURNS: return "поворачивается к тебе";
            case SAY: return "говорит тебе";
            default: return "не дойти, ждёт минуту";
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        HomeEvents events = who.eventHome();
        if (!events.wait2() || events.deferred(ErrandWorld.time(who))) {
            return false;
        } else if (who.angry()) {
            return false;
        } else if (!who.weather().outsideRain() && !who.weather().inDryByRain() || who.weather().inSheltered() && inHome(who, events)) {
            this.look(who);
            return owner.player != null && events.youAtBuilding(owner.player) && !who.bubble().say() && !who.mine().cannotBehindByYou();
        } else {
            return false;
        }
    }

    private boolean inHome(BoryaEntity who, HomeEvents events) {
        Zones.Zone z2 = events.zones();
        return z2 != null && who.getY() >= z2.lower() - 1 && who.getY() <= z2.top() + 1 && HomeGuess.inside(z2, who.getX(), who.getZ());
    }

    @Override
    public void begin(BoryaEntity who) {
        this.step2 = Step.GO_IN;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
        this.walked = 0;
        this.rest = 0;
        this.nextCheck = 0;
        this.ready = null;
        this.gaze = List.of();
        this.number = 0;
        this.inspects2 = false;
        this.fromHome = false;
        this.willSay = false;
        this.said = null;
        this.eye2 = false;
        this.whereGettingUp(who);
        if (this.place3 == null) {
            McFriend.LOGGER
                .info("Боря: иду сказать тебе — у постройки встать негде, осмотрюсь у тебя; ты в {} бл", String.format("%.0f", who.distanceTo(owner.player)));
            this.step2 = Step.TOWARD_YOU_DAT;
        } else {
            McFriend.LOGGER
                .info(
                    "Боря: иду сказать тебе — сперва {} {}; ты в {} бл",
                    new Object[]{
                        this.inRoom ? "в дом, в середину, мест в комнате " + this.room.size() + ", —" : "к постройке, комнаты нет, —",
                        label(this.place3),
                        String.format("%.0f", who.distanceTo(owner.player))
                    }
                );
            if (this.steppedTo2(who, false)) {
                this.inspects3(who);
            } else {
                who.withoutShovel(true);
                who.hurry(true);
                who.swimming(true);
                if (!send(who, this.place3)) {
                    this.deferred3(who, "дороги нет");
                } else {
                    this.trip = who.trip();
                    this.walking = true;
                    this.walked = 0;
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.step2 == Step.DEFERRED) {
            return true;
        } else {
            return this.step2 == Step.SAY
                ? !this.willSay || !who.bubble().my(this)
                : owner.player == null || !who.eventHome().wait2() || !who.eventHome().youAtBuilding(owner.player);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        this.scaredOff(who);
        who.eventHome().finishedSaying();
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        who.swimming(false);
        who.withoutShovel(false);
        this.releaseEye(who);
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (owner.player != null && !ErrandWorld.sameLevel(owner.player, who)) {
            owner.player = null;
        }

        this.look(who);
        if (owner.player != null) {
            switch (this.step2) {
                case GO_IN:
                    this.call(who);
                    break;
                case INSPECTS:
                    this.inspects(who);
                    break;
                case TOWARD_YOU_DAT:
                    this.towardYouDat(who);
                    break;
                case TURNS:
                    this.turns(who);
                case SAY:
                case DEFERRED:
            }
        }
    }

    private void whereGettingUp(BoryaEntity who) {
        this.place3 = null;
        this.inRoom = false;
        this.room = Set.of();
        this.block2 = List.of();
        Zones.Zone z2 = who.eventHome().zones();
        if (z2 != null && ErrandWorld.server(who)) {
            List<P> place2 = places(who, z2);
            if (!place2.isEmpty()) {
                this.inRoom = true;
                this.room = new HashSet<>(place2);
                this.place3 = middle(place2);
            } else {
                this.block2 = block2(who, z2);
                this.place3 = this.byBuilding(who, z2);
            }
        }
    }

    private P middle(List<P> place2) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;

        for (P p : place2) {
            x += x(p) + 0.5;
            y += y(p);
            z += z(p) + 0.5;
        }

        x /= place2.size();
        y /= place2.size();
        z /= place2.size();
        P your2 = playerBlock();
        P better = null;
        double nearest = Double.MAX_VALUE;

        for (P p : place2) {
            if (!p.equals(your2)) {
                double dx = x(p) + 0.5 - x;
                double dy = y(p) - y;
                double dz = z(p) + 0.5 - z;
                double far = dx * dx + dy * dy + dz * dz;
                if (far < nearest) {
                    nearest = far;
                    better = p;
                }
            }
        }

        return better;
    }

    private P byBuilding(BoryaEntity who, Zones.Zone z2) {
        if (this.block2.isEmpty()) {
            return null;
        }

        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        List<P> wall2 = new ArrayList<>();

        for (P p : this.block2) {
            x0 = Math.min(x0, x(p));
            x1 = Math.max(x1, x(p));
            z0 = Math.min(z0, z(p));
            z1 = Math.max(z1, z(p));
            if (wall(who, p)) {
                wall2.add(p);
            }
        }

        V with = center(this.block2);
        Spots.Columns columns = Spots.of(ErrandWorld.level(who));
        P your2 = playerBlock();
        P better = null;
        double nearest = Double.MAX_VALUE;
        double towardBorya = Double.MAX_VALUE;

        for (int x = x0 - 3; x <= x1 + 3; x++) {
            for (int z = z0 - 3; z <= z1 + 3; z++) {
                if (columns.loaded(x, z)) {
                    P feet = ground(who, x, z, z2.lower());
                    if (feet != null && !feet.equals(your2) && to(wall2, feet, true) >= 2 && to(this.block2, feet, false) <= 3) {
                        double dx = x + 0.5 - vx(with);
                        double dz = z + 0.5 - vz(with);
                        double far = dx * dx + dz * dz;
                        double borya = distance(who, feet);
                        if (far < nearest - 1.0E-6 || far < nearest + 1.0E-6 && borya < towardBorya) {
                            better = feet;
                            nearest = far;
                            towardBorya = borya;
                        }
                    }
                }
            }
        }

        return better;
    }

    private int to(List<P> block2, P feet, boolean inGrowth) {
        int nearest = Integer.MAX_VALUE;

        for (P p : block2) {
            if (!inGrowth || y(p) >= y(feet) && y(p) <= y(feet) + 1) {
                nearest = Math.min(nearest, Math.max(Math.abs(x(p) - x(feet)), Math.abs(z(p) - z(feet))));
            }
        }

        return nearest;
    }

    private List<P> block2(BoryaEntity who, Zones.Zone z2) {
        Placed mark = placed(who);
        List<P> block2 = new ArrayList<>();
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;

        for (int i = 0; i < z2.x().length; i++) {
            x0 = Math.min(x0, (int)Math.floor(z2.x()[i]));
            x1 = Math.max(x1, (int)Math.ceil(z2.x()[i]));
            z0 = Math.min(z0, (int)Math.floor(z2.z()[i]));
            z1 = Math.max(z1, (int)Math.ceil(z2.z()[i]));
        }

        for (int y = z2.lower(); y < z2.top(); y++) {
            for (int x = x0; x < x1; x++) {
                for (int z = z0; z < z1; z++) {
                    if (HomeGuess.inside(z2, x + 0.5, z + 0.5)) {
                        P p = pos(x, y, z);
                        if (exists(mark, p)) {
                            block2.add(p);
                            if (block2.size() >= 4096) {
                                return block2;
                            }
                        }
                    }
                }
            }
        }

        return block2;
    }

    private void call(BoryaEntity who) {
        if (this.steppedTo2(who, false)) {
            if (this.mine(who)) {
                who.stop();
            }

            this.walking = false;
            this.inspects3(who);
        } else if (!this.mine(who)) {
            this.walking = false;
            if (this.steppedTo2(who, true)) {
                this.inspects3(who);
            } else {
                this.deferred3(who, String.format("ноги встали в %.0f бл от места", Math.sqrt(distance(who, this.place3))));
            }
        } else {
            if (++this.walked > 600) {
                this.deferred3(who, "за 30 с не дошёл");
            }
        }
    }

    private boolean steppedTo2(BoryaEntity who, boolean almost) {
        if (this.place3 == null) {
            return false;
        }

        P there = current(who);
        if (this.inRoom) {
            if (!this.room.contains(there)) {
                return false;
            }

            if (almost) {
                return true;
            }
        }

        double dx = who.getX() - (x(this.place3) + 0.5);
        double dz = who.getZ() - (z(this.place3) + 0.5);
        return Math.abs(y(there) - y(this.place3)) <= 1 && Math.hypot(dx, dz) <= (almost ? 2.5 : 0.6);
    }

    private void deferred3(BoryaEntity who, String whySo) {
        if (this.mine(who)) {
            who.stop();
        }

        this.walking = false;
        this.step2 = Step.DEFERRED;
        who.eventHome().deferred3(ErrandWorld.time(who));
        McFriend.LOGGER.info("Боря: {} — {}; реплика подождёт минуту", this.inRoom ? "в дом не пройти" : "к постройке не подойти", whySo);
    }

    private void inspects3(BoryaEntity who) {
        this.step2 = Step.INSPECTS;
        this.ready = who.eventHome().atReady(who);
        if (this.ready != null) {
            List<Gaze> gaze = new ArrayList<>();
            if (this.ready.phrase().onPrepThing()) {
                for (HomeEvents.Thing thing2 : this.whichThing(who)) {
                    gaze.add(new Gaze(location(thing2), thing2));
                }

                McFriend.LOGGER.info("Боря: осматриваю новые вещи — {} из {}", gaze.size(), this.ready.thing().size());
            }

            if (gaze.isEmpty()) {
                List<V> point2 = this.inRoom ? this.room2(who) : this.building(who);

                for (V point : point2) {
                    gaze.add(new Gaze(point, null));
                }

                McFriend.LOGGER.info("Боря: оглядываю {} — взглядов {}", this.inRoom ? "комнату" : "постройку", point2.size());
            }

            V eye2 = eye(who);
            Circle circle = this.circle(who);
            gaze.sort(Comparator.comparingDouble(in -> circle.where(eye2, in.where)));
            this.gaze = gaze;
            this.eye2 = true;
            this.lookOnPrep(who, 0);
        }
    }

    private List<HomeEvents.Thing> whichThing(BoryaEntity who) {
        List<HomeEvents.Thing> saw22 = new ArrayList<>();

        for (HomeEvents.Thing thing2 : this.ready.thing()) {
            if (saw(who, thing2)) {
                saw22.add(thing2);
                if (saw22.size() >= 10) {
                    break;
                }
            }
        }

        return saw22;
    }

    private boolean saw(BoryaEntity who, HomeEvents.Thing thing2) {
        for (long cell : thing2.cell2()) {
            if (visible(who, cell)) {
                return true;
            }
        }

        return false;
    }

    private List<V> room2(BoryaEntity who) {
        V eye2 = eye(who);
        double towardYouDat = Math.atan2(owner.player.getZ() - vz(eye2), owner.player.getX() - vx(eye2));
        List<V> point2 = new ArrayList<>();

        for (int i = 1; i <= 4; i++) {
            double corner2 = towardYouDat + i * 2.0 * Math.PI / 5.0;
            point2.add(roomPoint(who, eye2, corner2, LIFTS[(i - 1) % LIFTS.length]));
        }

        return point2;
    }

    private List<V> building(BoryaEntity who) {
        if (this.block2.isEmpty() && who.eventHome().zones() != null && ErrandWorld.server(who)) {
            this.block2 = block2(who, who.eventHome().zones());
        }

        if (this.block2.isEmpty()) {
            return List.of();
        }

        V eye2 = eye(who);
        Circle circle = this.circle(who);
        List<P> alongCircle = new ArrayList<>(this.block2);
        alongCircle.sort(Comparator.comparingDouble(p -> circle.where(eye2, center(p))));
        List<V> point2 = new ArrayList<>();
        int n = alongCircle.size();

        for (int i = 0; i < 4; i++) {
            int k = n == 1 ? 0 : (int)Math.round(i * (n - 1) / 3.0);
            V point = saw2(who, alongCircle, k);
            if (point != null && !point2.contains(point)) {
                point2.add(point);
            }
        }

        return point2;
    }

    private V saw2(BoryaEntity who, List<P> alongCircle, int k) {
        for (int step2 = 0; step2 <= 16; step2++) {
            for (int i : new int[]{k + step2, k - step2}) {
                if (i >= 0 && i < alongCircle.size() && visible(who, alongCircle.get(i))) {
                    return center(alongCircle.get(i));
                }
            }
        }

        return null;
    }

    private Circle circle(BoryaEntity who) {
        V eye2 = eye(who);
        Zones.Zone z2 = who.eventHome().zones();
        boolean inside = this.inRoom || this.block2.isEmpty() || z2 != null && HomeGuess.inside(z2, who.getX(), who.getZ());
        return new Circle(corner2(eye2, inside ? playerPosition() : center(this.block2)), inside);
    }

    private void lookOnPrep(BoryaEntity who, int number) {
        this.number = number;
        this.rides = 0;
        this.hold2 = -1;
        if (number < this.gaze.size()) {
            lookAt(who, this.gaze.get(number).where);
        }
    }

    private void inspects(BoryaEntity who) {
        if (this.ready != null) {
            if (this.number >= this.gaze.size()) {
                this.inspects2 = true;
                this.afterInspects(who);
            } else if (this.hold2 >= 0) {
                if (++this.hold2 >= 20) {
                    Gaze in = this.gaze.get(this.number);
                    if (in.thing2 != null) {
                        this.ready.inspects(in.thing2);
                    }

                    this.lookOnPrep(who, this.number + 1);
                }
            } else {
                if (who.eyes().onPrepGoals() || ++this.rides >= 30) {
                    this.hold2 = 0;
                }
            }
        }
    }

    private void afterInspects(BoryaEntity who) {
        if (this.nearby(who, 0.0)) {
            this.alongReturn(who, false);
        } else if (this.fromHome(who)) {
            this.alongReturn(who, true);
        } else {
            McFriend.LOGGER
                .info(
                    "Боря: осмотрелся — иду к тебе, ты в {} бл{}",
                    String.format("%.1f", who.distanceTo(owner.player)),
                    who.eventHome().youInHome(owner.player) ? "" : ", не в доме"
                );
            this.step2 = Step.TOWARD_YOU_DAT;
            this.releaseEye(who);
            who.withoutShovel(false);
        }
    }

    private boolean nearby(BoryaEntity who, double stock) {
        return who.distanceTo(owner.player) <= 2.5 + stock && Sights.saw22(who, owner.player);
    }

    private boolean fromHome(BoryaEntity who) {
        boolean inHome = who.eventHome().youInHome(owner.player) || this.room.contains(playerBlock());
        return inHome && who.distanceTo(owner.player) <= 8.0 && Sights.saw22(who, owner.player);
    }

    private void alongReturn(BoryaEntity who, boolean fromHome) {
        this.step2 = Step.TURNS;
        this.fromHome = fromHome;
        this.eye2 = true;
        this.rides = 0;
        this.hold2 = -1;
        who.eyes().look2(owner.player);
    }

    private void turns(BoryaEntity who) {
        if (this.fromHome ? this.fromHome(who) : this.nearby(who, 1.0)) {
            who.eyes().look2(owner.player);
            if (this.hold2 >= 0) {
                if (++this.hold2 >= 10) {
                    this.say2(who);
                }
            } else {
                if (who.eyes().onPrepGoals() || ++this.rides >= 30) {
                    this.hold2 = 0;
                }
            }
        } else {
            this.step2 = Step.TOWARD_YOU_DAT;
            this.releaseEye(who);
            who.withoutShovel(false);
        }
    }

    private void say2(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: {} — {} бл, говорю", this.fromHome ? "говорю из дома" : "дошёл до тебя", String.format("%.1f", who.distanceTo(owner.player)));
        this.said = who.eventHome().sayYouDat(who, this);
        this.willSay = this.said != null;
        this.step2 = Step.SAY;
        if (this.said != null) {
            who.eventHome().say(this.said);
        }
    }

    private void scaredOff(BoryaEntity who) {
        Task who2 = who.tasks().pushesOut();
        if ((who2 instanceof Fear || who2 instanceof Boom || who2 instanceof Foe) && this.step2 != Step.DEFERRED) {
            long now2 = ErrandWorld.time(who);
            if (this.step2 == Step.SAY) {
                if (this.said != null) {
                    this.said.unsaid(now2);
                    McFriend.LOGGER.info("Боря: спугнули на полуслове («{}») — через минуту скажу то же", who2.name());
                }
            } else {
                if (who.eventHome().wait2()) {
                    who.eventHome().deferred3(now2);
                    McFriend.LOGGER.info("Боря: спугнули («{}») — скажу через минуту", who2.name());
                }
            }
        }
    }

    private void towardYouDat(BoryaEntity who) {
        net.donila.friend.task.Gaze.eye3(who, owner.player);
        this.eye2 = true;
        if (this.rest > 0) {
            this.rest--;
        } else if (this.nearby(who, 0.0)) {
            if (this.mine(who)) {
                who.stop();
            }

            who.hurry(false);
            this.walking = false;
            this.aim = null;
            if (this.inspects2) {
                this.alongReturn(who, false);
            } else {
                this.inspects3(who);
            }
        } else if (this.walking && this.mine(who)) {
            this.onTheWay(who);
        } else {
            this.aimAt(who);
        }
    }

    private void onTheWay(BoryaEntity who) {
        if (++this.walked > 600) {
            McFriend.LOGGER.info("Боря: до тебя не дойти, пережду");
            this.pause(who);
        } else if (ErrandWorld.age(who) >= this.nextCheck) {
            this.nextCheck = ErrandWorld.age(who) + 10;
            if (this.aimedFrom != null && moved(this.aimedFrom) > 4.0) {
                this.aimAt(who);
            }
        }
    }

    private void aimAt(BoryaEntity who) {
        Spots.Columns columns = Spots.of(ErrandWorld.level(who));
        P spot = nearby(who, columns, true);
        if (spot == null) spot = nearby(who, columns, false);

        if (spot != null && !spot.equals(current(who))) {
            who.hurry(true);
            who.swimming(true);
            if (!send(who, spot)) {
                this.pause(who);
            } else {
                this.aim = spot;
                this.aimedFrom = playerPosition();
                this.trip = who.trip();
                this.walking = true;
                this.walked = 0;
                this.nextCheck = ErrandWorld.age(who) + 10;
            }
        } else {
            this.pause(who);
        }
    }

    private void pause(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        this.walking = false;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.rest = 40;
    }

    private boolean mine(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void releaseEye(BoryaEntity who) {
        if (this.eye2) {
            who.eyes().release2();
            this.eye2 = false;
        }
    }

    private double corner2(V offFrom, V to) {
        return Math.toDegrees(Math.atan2(vz(to) - vz(offFrom), vx(to) - vx(offFrom)));
    }

    private V center(List<P> block2) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;

        for (P p : block2) {
            x += x(p) + 0.5;
            y += y(p) + 0.5;
            z += z(p) + 0.5;
        }

        return vector(x / block2.size(), y / block2.size(), z / block2.size());
    }

    private void look(BoryaEntity who) {
        if (ErrandWorld.age(who) >= this.nextLook || owner.player == null) {
            this.nextLook = ErrandWorld.age(who) + 10;
            owner.player = who.nearbyOwner(64.0);
        }
    }

    private final class Gaze {
        final V where;
        final HomeEvents.Thing thing2;
        Gaze(V where, HomeEvents.Thing thing2) {
            this.where = where;
            this.thing2 = thing2;
        }
    }

    private final class Circle {
        final double support;
        final boolean circle;
        Circle(double support, boolean circle) {
            this.support = support;
            this.circle = circle;
        }

        double where(V eye2, V point) {
            double by = wrap(corner2(eye2, point) - this.support);
            return this.circle && by < 0.0 ? by + 360.0 : by;
        }
    }

    private enum Step {
        GO_IN,
        INSPECTS,
        TOWARD_YOU_DAT,
        TURNS,
        SAY,
        DEFERRED;
    }
}
