package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Route;

public final class AtEntrance implements Task {
    static final int RANK = 0;
    static final double AROUND = 12.0;
    private static final double STEPPED_TO = 6.0;
    private static final int STANDS_OFF_FROM = 100;
    private static final int STANDS_TO = 400;
    private final ErrandWorld.Recipient route = new ErrandWorld.Recipient();
    private final Survey inspects = new Survey();
    private int trip = -1;
    private long standsTo;
    private long goNotEarly;
    private int notLeftPlace;
    private String makes = "";
    public static volatile boolean WITHOUT_BUILDING;
    static final double GO_AROUND_IN = 2.5;
    static final double GO_AROUND_STILL = 12.0;
    private boolean building;
    private boolean measure;

    @Override
    public String name() {
        return "ждёт у входа";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override
    public String doing() {
        return this.makes;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.mine().waitEntrance(who) && !who.isSleeping() && !who.inFaint();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.standsTo = 0L;
        this.goNotEarly = 0L;
        this.notLeftPlace = 0;
        this.makes = "";
        this.building = false;
        this.measure = false;
        McFriend.LOGGER.info("Боря: ты внизу — жду у входа {}", PositionText.format(who.mine().entrance()));
    }

    @Override
    public void tick(BoryaEntity who) {
        route.current = who.mine().entrance();
        if (route.current != null && ErrandWorld.server(who)) {
            boolean go2 = this.trip >= 0 && who.trip() == this.trip;
            double offFromEntrance = Math.hypot(who.getX() - route.current.getX() - 0.5, who.getZ() - route.current.getZ() - 0.5);
            if (!(offFromEntrance > 6.0) && !Where.inMine(Sleep.level(who), ErrandWorld.block(who))) {
                this.notLeftPlace = 0;
                this.building = false;
                if (!go2) {
                    this.makes = "ждёт";
                    this.inspects.tick(who);
                    if (ErrandWorld.time(who) >= this.standsTo) {
                        who.hurry(false);
                        who.swimming(false);
                        who.building3(false);
                        route.target = Spots.wander(Sleep.level(who), Spots.of(Sleep.level(who)), who, ErrandWorld.bottom(route.current), 4.0, 12.0, 12.0, 16, 6);
                        if (route.target != null && ErrandWorld.time(who) >= this.goNotEarly && !Where.inMine(Sleep.level(who), route.target) && ErrandWorld.send(who, route.target)) {
                            this.trip = who.trip();
                            this.inspects.reset(who);
                            this.makes = "бродит у входа";
                            this.goNotEarly = ErrandWorld.time(who) + 40L;
                        }

                        this.standsTo = ErrandWorld.time(who) + 100L + IdleWorld.random(who).nextInt(300);
                    }
                }
            } else if (ErrandWorld.time(who) % 20L == 0L && this.notLeftPlace > 1 && Where.inMine(Sleep.level(who), ErrandWorld.block(who)) && Teleport.up(who, route.current)) {
                this.trip = -1;
                this.notLeftPlace = 0;
            } else {
                if (!go2 && ErrandWorld.time(who) >= this.goNotEarly) {
                    if (this.trip >= 0) {
                        this.notLeftPlace++;
                    }

                    who.hurry(true);
                    who.swimming(!Tiredness.tired(who));
                    who.building3(this.building && who.existsThanBuilding());
                    this.trip = ErrandWorld.send(who, route.current) ? who.trip() : -1;
                    this.measure = false;
                    if (this.trip < 0) {
                        this.notLeftPlace++;
                    }

                    this.goNotEarly = ErrandWorld.time(who) + (this.notLeftPlace > 1 ? 200 : 40);
                    this.makes = this.notLeftPlace > 1 ? "не может дойти ко входу" : "идёт ко входу";
                } else if (go2 && !this.measure && !this.building && !WITHOUT_BUILDING && !who.searchRoad()) {
                    this.measure2(who);
                }
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.hurry(false);
        who.swimming(false);
        who.building3(false);
        this.inspects.reset(who);
        this.trip = -1;
    }

    private void measure2(BoryaEntity who) {
        Route road = who.getRoute();
        if (road != null && !road.isEmpty()) {
            this.measure = true;
            if (who.existsThanBuilding()) {
                double onFoot = 0.0;

                for (int i = 1; i < road.positions().size(); i++) {
                    onFoot += Math.sqrt(ErrandWorld.distanceSquared(road.positions().get(i), road.positions().get(i - 1)));
                }

                onFoot += Math.sqrt(ErrandWorld.distanceSquared(road.positions().get(road.positions().size() - 1), route.current));
                double straight = Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(who), route.current));
                if (!(onFoot <= straight * 2.5 + 12.0)) {
                    this.building = true;
                    who.building3(true);
                    this.trip = ErrandWorld.send(who, route.current) ? who.trip() : -1;
                    McFriend.LOGGER
                        .info(
                            "Боря: ко входу {} пешком {} бл в обход, по прямой {} — лезу напрямик, блоки ставлю, как за тобой; я в {}",
                            new Object[]{PositionText.format(route.current), Math.round(onFoot), Math.round(straight), PositionText.format(ErrandWorld.block(who))}
                        );
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.claims(who);
    }
}
