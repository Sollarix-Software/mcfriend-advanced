package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;

abstract class FrightReaction implements Task {
    private final Fear.Target site = new Fear.Target();
    static final int RANK = 3;
    static final double NEAREST = 3.0;
    static final long FRIGHT_NOT_OFTEN = 600L;
    static final double FLEW_OFF = 6.0;
    private long frightIn = -1000L;
    static final double RUN_OFF_FROM = 6.0;
    static final double RUN_TO = 9.0;
    static final double ALONG_FAR = 6.0;
    static final int ATTEMPTS = 24;
    static final int RUN_TICK = 200;
    static final int LOOK_OFF_FROM = 100;
    static final int LOOK_TO = 200;
    static final double BACKS_AWAY_TO = 5.0;
    static final int BACKS_AWAY_TICK = 100;
    static final double FAR = 24.0;
    private Phase phase = Phase.DONE;
    private int left;
    private int trip = -1;
    private int pastTense;
    static final double FACE_SKIN_MOVE = 0.35;
    static final float BACKS_AWAY_MOVE = 0.3F;
    private static final double BACK_IN_JUMP = 0.1;

    @Override
    public String name() {
        return "страх";
    }

    @Override
    public int rank() {
        return 3;
    }

    @Override
    public String doing() {
        return this.phase.label;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (site.frightWhomGen != null && (!site.frightWhomGen.isAlive() || site.frightWhomGen.distanceTo(who) > 6.0)) {
            site.frightWhomGen = null;
        }

        Task now2 = who.tasks().current();
        return now2 != null
                && !(now2 instanceof NothingToDo)
                && !(now2 instanceof Afar)
                && !(now2 instanceof Tell)
                && !(now2 instanceof Wood)
                && !(now2 instanceof HomeIdle)
            ? false
            : Fear.fearN(who, 3.0) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        site.fearN = Fear.fearN(who, 3.0);
        this.trip = -1;
        if (site.fearN == null) {
            this.phase = Phase.DONE;
        } else {
            this.fright(who);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.phase != Phase.DONE) {
            if (site.fearN != null && ErrandWorld.active(site.fearN) && !(site.fearN.distanceTo(who) > 24.0) && !Threat.threat(site.fearN)) {
                this.pastTense++;
                switch (this.phase) {
                    case RUN:
                        boolean steppedTo2 = !this.go2(who);
                        if (steppedTo2 || this.pastTense > 200) {
                            if (!steppedTo2) {
                                who.stop();
                            }

                            who.runsAway(false);
                            this.look2(who);
                        }
                        break;
                    case BACK:
                        if (site.fearN.distanceTo(who) >= 5.0 || this.pastTense > 100 || !Fear.stepBack(who, site.fearN)) {
                            who.sneaks(false);
                            this.look2(who);
                        }
                        break;
                    case WATCH:
                        who.eyes().look2(site.fearN);
                        site.nearby = Fear.fearN(who, 3.0);
                        if (site.nearby != null) {
                            site.fearN = site.nearby;
                            this.fright(who);
                            return;
                        }

                        if (--this.left <= 0) {
                            this.ended(who);
                        }
                }
            } else {
                this.ended(who);
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        who.hurry(false);
        who.runsAway(false);
        who.withoutShovel(false);
        who.sneaks(false);
        who.eyes().release2();
        this.phase = Phase.DONE;
        site.fearN = null;
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.phase == Phase.DONE;
    }

    private void fright(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        boolean thatOneSameFright = site.fearN == site.frightWhomGen && now2 - this.frightIn < 600L;
        if (!thatOneSameFright) {
            site.frightWhomGen = site.fearN;
            this.frightIn = now2;
        }

        Lines.Phrase phrase = null;
        if (!thatOneSameFright && !who.silentWithoutYouDat() && who.said().may(Lines.name(site.fearN), now2)) {
            phrase = Lines.aboutIt(site.fearN, who.met(), IdleWorld.random(who));
        }

        if (phrase != null && !phrase.empty()) {
            who.said().willSay(Lines.name(site.fearN), now2);
            who.met().met(Lines.name(site.fearN));
            who.bubble().say2(phrase, this);
            who.eyes().antic(phrase.gazeBegan(), phrase.runThrough(0));
            McFriend.LOGGER.info("Боря: испугался {} — «{}»", Lines.name(site.fearN), phrase.text());
        } else if (!thatOneSameFright) {
            Sounds.ow(who);
            who.eyes().antic(5, 1.5F);
            McFriend.LOGGER.info("Боря: испугался {} — молча, кричал меньше минуты назад", Lines.name(site.fearN));
        }

        this.pastTense = 0;
        if (phrase != null && phrase.backsAway()) {
            this.phase = Phase.BACK;
            who.stop();
            who.sneaks(true);
            who.eyes().look2(site.fearN);
        } else {
            if (!escape(who, true) && !escape(who, false)) {
                McFriend.LOGGER.info("Боря: бежать от {} некуда — смотрю отсюда", Lines.name(site.fearN));
                this.look2(who);
            } else {
                this.phase = Phase.RUN;
                who.withoutShovel(true);
                who.runsAway(true);
                who.eyes().release2();
                ErrandWorld.send(who, site.cell);
                this.trip = who.trip();
            }
        }
    }

    private void look2(BoryaEntity who) {
        this.phase = Phase.WATCH;
        this.left = 100 + IdleWorld.random(who).nextInt(101);
        this.trip = -1;
        who.withoutShovel(false);
        who.runsAway(false);
        if (site.fearN != null) {
            who.eyes().look2(site.fearN);
        }
    }

    private void ended(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        who.hurry(false);
        who.runsAway(false);
        who.withoutShovel(false);
        who.sneaks(false);
        who.eyes().release2();
        this.phase = Phase.DONE;
        site.fearN = null;
    }

    private boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private boolean escape(BoryaEntity who, boolean leash) {
        Spots.Columns columns = Spots.of(ErrandWorld.level(who));
        site.player = Fear.player(who);
        double awayX = who.getX() - site.fearN.getX();
        double awayZ = who.getZ() - site.fearN.getZ();
        double away = Math.hypot(awayX, awayZ) < 0.01 ? IdleWorld.random(who).nextDouble() * Math.PI * 2.0 : Math.atan2(awayZ, awayX);
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double corner = away + (IdleWorld.random(who).nextDouble() - 0.5) * Math.PI;
            double far = RUN_OFF_FROM + IdleWorld.random(who).nextDouble() * (RUN_TO - RUN_OFF_FROM);
            int x = (int)Math.floor(who.getX() + Math.cos(corner) * far);
            int z = (int)Math.floor(who.getZ() + Math.sin(corner) * far);
            if (!columns.loaded(x, z)) continue;
            if (leash && site.player != null && Math.hypot(x + 0.5 - site.player.getX(), z + 0.5 - site.player.getZ()) > FAR) continue;
            site.cell = Spots.ground(ErrandWorld.level(who), x, z, ErrandWorld.block(who).getY(), 3, 3, ErrandWorld.height(who));
            if (site.cell != null && ErrandWorld.bottom(site.cell).distanceTo(ErrandWorld.position(site.fearN)) >= ALONG_FAR) return true;
        }
        return false;
    }

    static boolean retreat(BoryaEntity who, double fromX, double fromZ) {
        double dx = fromX - who.getX();
        double dz = fromZ - who.getZ();
        double length = Math.hypot(dx, dz);
        if (length < 0.01 || !Fear.clear(who, -dx / length * 0.8, -dz / length * 0.8)) return false;
        Fear.turn(who, dx, dz);
        Fear.strafe(who, -BACKS_AWAY_MOVE);
        return true;
    }

    static boolean advanceFacing(BoryaEntity who, double dx, double dz, double goX, double goZ) {
        double length = Math.hypot(goX, goZ);
        if (Math.hypot(dx, dz) < 0.01 || length < 0.01 || !Fear.clear(who, goX / length * 0.8, goZ / length * 0.8)) return false;
        float angle = Fear.turn(who, dx, dz) * (float)(Math.PI / 180.0);
        double sin = Fear.sin(angle), cos = Fear.cos(angle);
        who.move((float)((goZ * cos - goX * sin) / length), (float)((goX * cos + goZ * sin) / length), FACE_SKIN_MOVE);
        return true;
    }

    static <E> E closest(Iterable<E> candidates, double radius, java.util.function.ToDoubleFunction<E> distanceSquared) {
        E result = null;
        double nearest = radius * radius;
        for (E candidate : candidates) {
            double distance = distanceSquared.applyAsDouble(candidate);
            if (distance <= nearest) {
                nearest = distance;
                result = candidate;
            }
        }
        return result;
    }

    private enum Phase {
        RUN("убегает от пчелы"),
        BACK("пятится от пчелы"),
        WATCH("смотрит издалека"),
        DONE("отбоялся");

        final String label;

        Phase(String label) {
            this.label = label;
        }
    }

    @FunctionalInterface
    interface OffsetTest {
        boolean clear(double x, double z);
    }

    @FunctionalInterface
    interface Jump {
        void move(double dx, double dz);
    }

    static void jumpAway(BoryaEntity who, double threatX, double threatZ, OffsetTest free, Jump jump) {
        double dx = threatX - who.getX();
        double dz = threatZ - who.getZ();
        double length = Math.hypot(dx, dz);
        if (length < 0.01) return;
        double x = -dx / length, z = -dz / length;
        if (!free.clear(who.getX() + x * 0.8, who.getZ() + z * 0.8)
                || !free.clear(who.getX() + x * 1.4, who.getZ() + z * 1.4)) return;
        jump.move(x * BACK_IN_JUMP, z * BACK_IN_JUMP);
    }

    static boolean levelGround(boolean wet, boolean climbable, java.util.function.BooleanSupplier standable,
                               int here, int there, java.util.function.DoubleSupplier heightChange) {
        return !wet && !climbable && standable.getAsBoolean() && here == there && Math.abs(heightChange.getAsDouble()) < 0.6;
    }

    static void faceThreat(BoryaEntity who, double x, double z) {
        double dx = x - who.getX(), dz = z - who.getZ();
        if (Math.hypot(dx, dz) >= 0.01) Fear.turn(who, dx, dz);
    }
}
