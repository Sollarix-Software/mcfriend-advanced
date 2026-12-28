package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;

public final class HomeIdle implements Task {
    static final int RANK = 0;
    public static final double AROUND = 32.0;
    private int trip = -1;
    private long goNotEarly;
    private int notLeftPlace;
    private String makes = "";
    private final NothingToDo alive2 = new NothingToDo(true);
    private boolean alive;
    private boolean firstOfAllHome;
    private Set<UUID> goAround;
    private long goAroundIn;
    private static final double NEW_ANGRY = 24.0;
    private static final long RECOUNT_IN_CIRCLE = 40L;
    private static final double STEPPED_TO = 6.0;

    public HomeIdle() {
        this.alive2.masterN(this);
        this.goAround = Set.of();
    }

    boolean alive() {
        return this.alive;
    }

    private void throwAlive(BoryaEntity who) {
        if (this.alive) {
            this.alive = false;
            this.alive2.end(who);
        }
    }

    private static Set<UUID> knowAngry(BoryaEntity who) {
        Set<UUID> known = new HashSet<>();
        who.enemy().angry2().forEach(mob -> {
            if (ErrandWorld.active(mob) && mob.distanceTo(who) <= NEW_ANGRY && who.enemy().know(mob)) {
                known.add(ErrandWorld.id(mob));
            }
        });
        return known;
    }

    private boolean goAroundAnew(BoryaEntity who, long now) {
        return who.enemy().angry2().stream().anyMatch(mob ->
            ErrandWorld.active(mob) && mob.distanceTo(who) <= NEW_ANGRY && who.enemy().know(mob)
                && (!goAround.contains(ErrandWorld.id(mob))
                    || (mob.distanceTo(who) < 16.0 && now - goAroundIn >= RECOUNT_IN_CIRCLE)));
    }

    @Override
    public String name() {
        return "дома";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override
    public String doing() {
        return this.alive ? this.alive2.doing() : this.makes;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.byHome() && who.home().home() != null && !who.isSleeping() && !who.inFaint();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.makes = "";
        this.firstOfAllHome = true;
        this.notLeftPlace = 0;
        this.alive = false;
        who.homeSteppedTo(false);
        McFriend.LOGGER.info("Боря: дома — тебя рядом нет, я у дома");
    }

    @Override
    public void tick(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home != null && ErrandWorld.server(who)) {
            boolean go2 = this.trip >= 0 && who.trip() == this.trip;
            int way = WalkerEntity.WAY_ANGRY;
            if (way >= 1 && who.searchRoad()) {
                this.goAroundIn = ErrandWorld.time(who);
            }

            if (way <= 2 && go2 && ErrandWorld.age(who) % 10 == 0 && who.inPathHome() && (way < 1 || !who.searchRoad()) && this.goAroundAnew(who, ErrandWorld.time(who))) {
                this.trip = -1;
                this.goNotEarly = 0L;
                go2 = false;
            }

            double offFromHome2 = Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
            if (offFromHome2 <= STEPPED_TO || offFromHome2 <= AROUND && this.notLeftPlace > 1) {
                this.firstOfAllHome = false;
                who.homeSteppedTo(true);
            }

            if (offFromHome2 <= AROUND && !this.firstOfAllHome) {
                this.notLeftPlace = 0;
                if (!go2 || this.alive) {
                    if (!this.alive) {
                        this.alive = true;
                        this.trip = -1;
                        who.hurry(false);
                        who.swimming(false);
                        this.alive2.begin(who);
                    }

                    this.alive2.tick(who);
                }
            } else {
                this.throwAlive(who);
                if (ErrandWorld.time(who) % 20L == 0L && (this.notLeftPlace > 1 || who.mine().cannotBehindByYou() && who.mine().heDeeper()) && Teleport.choice2(who, home)) {
                    this.trip = -1;
                    this.notLeftPlace = 0;
                    this.goNotEarly = 0L;
                } else {
                    if (!go2 && ErrandWorld.time(who) >= this.goNotEarly) {
                        if (this.trip >= 0) {
                            this.notLeftPlace++;
                        }

                        who.hurry(true);
                        who.swimming(!Tiredness.tired(who));
                        this.goAround = knowAngry(who);
                        this.goAroundIn = ErrandWorld.time(who);
                        this.trip = ErrandWorld.goHome(who, home) ? who.trip() : -1;
                        if (this.trip < 0) {
                            this.notLeftPlace++;
                        }

                        this.goNotEarly = ErrandWorld.time(who) + (this.notLeftPlace > 1 ? 200 : 40);
                        this.makes = this.notLeftPlace > 1 ? "не может дойти домой" : "идёт домой";
                    }
                }
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        this.throwAlive(who);
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.hurry(false);
        who.swimming(false);
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.claims(who);
    }
}
