package net.donila.friend.home;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;

/** The native scan visits loaded blocks only; selection and bounds are shared. */
public abstract class CampSurvey<P, U> extends HomeState<P> {
    abstract static class Region<P> {
        abstract int x(P p);
        abstract int y(P p);
        abstract int z(P p);
        abstract P stable(P p);
        abstract Iterable<P> area(int x0, int y0, int z0, int x1, int y1, int z1);
        abstract boolean base(P p);
        abstract boolean table(P p);
        abstract boolean anchor(P p);

        double squared(P a, P b) {
            double dx = x(a) - x(b), dy = y(a) - y(b), dz = z(a) - z(b);
            return dx * dx + dy * dy + dz * dz;
        }

        HomeMemory.Home cluster(P center, UUID whose, long now2, HomeGuess.Tier tier, double chance) {
            int minX = x(center);
            int maxX = x(center);
            int minY = y(center);
            int maxY = y(center);
            int minZ = z(center);
            int maxZ = z(center);

            for (P p : area(
                x(center) - 24, y(center) - 6, z(center) - 24,
                x(center) + 24, y(center) + 8, z(center) + 24
            )) {
                if (base(p)) {
                    if (x(p) < minX) minX = x(p);
                    if (x(p) > maxX) maxX = x(p);
                    if (y(p) < minY) minY = y(p);
                    if (y(p) > maxY) maxY = y(p);
                    if (z(p) < minZ) minZ = z(p);
                    if (z(p) > maxZ) maxZ = z(p);
                }
            }

            double cx = (minX + maxX + 1) * 0.5;
            double cz = (minZ + maxZ + 1) * 0.5;
            float x0 = (float)Math.max(x(center) - 28, Math.min(x(center) - CAMP_HALF_WIDTH, minX - 6));
            float x1 = (float)Math.min(x(center) + 29, Math.max(x(center) + 1 + CAMP_HALF_WIDTH, maxX + 7));
            float z0 = (float)Math.max(z(center) - 28, Math.min(z(center) - CAMP_HALF_WIDTH, minZ - 6));
            float z1 = (float)Math.min(z(center) + 29, Math.max(z(center) + 1 + CAMP_HALF_WIDTH, maxZ + 7));
            return new HomeMemory.Home(
                cx,
                cz,
                minY - 2,
                maxY + 6,
                new float[]{x0, x1, x1, x0},
                new float[]{z0, z0, z1, z1},
                tier,
                chance,
                false,
                now2,
                whose
            );
        }

    }

    abstract long clock(BoryaEntity who);
    abstract U nearby(BoryaEntity who, double range);
    abstract boolean accessible(BoryaEntity who, U player);
    abstract UUID id(U player);
    abstract List<HomeGuess.Score> rate(U player, int range);
    abstract P center();
    abstract P spawn();
    abstract Region<P> region();

    public static final int EVERY = 200;
    U player;

    abstract boolean assess(BoryaEntity who, List<HomeGuess.Score> allNearby, long now);
    abstract void checkCamp(BoryaEntity who, List<HomeGuess.Score> nearby, long now);
    abstract boolean campAllowed(List<HomeGuess.Score> nearby, double x, double z);
    abstract void settleCamp(BoryaEntity who, HomeMemory.Home camp, long now);
    abstract void expand(HomeMemory.Home home, int x, int y, int z);

    public U player() {
        return this.player;
    }

    public boolean tick(BoryaEntity who) {
        this.boryaX = who.getX();
        this.boryaZ = who.getZ();
        this.hasPosition = true;
        long now = clock(who);
        if (now == Long.MIN_VALUE) return false;
        question(now);
        if (++tick2 < EVERY) return false;
        tick2 = 0;
        return check(who, nearby(who, 128.0));
    }

    public boolean check(BoryaEntity who, U candidate) {
        if (candidate == null || who == null || home != null && home.whose() != null
                && !home.whose().equals(id(candidate)) || !accessible(who, candidate)) return false;
        long now = clock(who);
        List<HomeGuess.Score> scores = rate(candidate, 48);
        player = candidate;
        return assess(who, scores, now);
    }

    boolean bedAtHome() {
        P bed = spawn();
        if (bed == null) return false;
        Region<P> scan = region();
        return Math.hypot(scan.x(bed) + 0.5 - home.x(), scan.z(bed) + 0.5 - home.z()) <= 9.0;
    }

    boolean campStillExists() {
        Region<P> scan = region();
        int cx = (int)Math.floor(this.temporaryHome.x());
        int cz = (int)Math.floor(this.temporaryHome.z());
        boolean liveState = false;
        for (P p : scan.area(cx - 14, this.temporaryHome.lower(), cz - 14, cx + 14, this.temporaryHome.top(), cz + 14)) {
            if (scan.base(p)) {
                liveState = true;
                break;
            }
        }
        return liveState;
    }

    void findCamp(BoryaEntity who, List<HomeGuess.Score> nearby, long now2) {
        Region<P> scan = region();
        P playerCenter = center();
        P craftingTable = null;
        double nearest = Double.MAX_VALUE;
        for (P p : scan.area(
            scan.x(playerCenter) - 16, scan.y(playerCenter) - 4, scan.z(playerCenter) - 16,
            scan.x(playerCenter) + 16, scan.y(playerCenter) + 6, scan.z(playerCenter) + 16
        )) {
            if (scan.table(p)) {
                double d = scan.squared(p, playerCenter);
                if (d < nearest) {
                    nearest = d;
                    craftingTable = scan.stable(p);
                }
            }
        }

        if (craftingTable == null) {
            this.awaitingCamp = null;
            return;
        }

        double vx = scan.x(craftingTable) + 0.5;
        double vz = scan.z(craftingTable) + 0.5;
        if (!campAllowed(nearby, vx, vz)) return;
        if (this.temporaryHome != null && Math.hypot(vx - this.temporaryHome.x(), vz - this.temporaryHome.z()) <= 24.0) {
            this.temporaryHome = scan.cluster(craftingTable, id(player), this.temporaryHome.with(), HomeGuess.Tier.SHACK, 0.5);
            this.awaitingCamp = null;
            return;
        }
        for (HomeGuess.Score o : nearby) {
            if (o.tier().ordinal() >= HomeGuess.Tier.ALMOST_HOME.ordinal() && HomeGuess.inside(o.zones(), vx, vz)) {
                this.awaitingCamp = null;
                return;
            }
        }

        boolean hasAnchor = false;
        for (P p : scan.area(
            scan.x(craftingTable) - 10, scan.y(craftingTable) - 3, scan.z(craftingTable) - 10,
            scan.x(craftingTable) + 10, scan.y(craftingTable) + 4, scan.z(craftingTable) + 10
        )) {
            if (scan.anchor(p)) {
                hasAnchor = true;
                break;
            }
        }
        P bed = spawn();
        boolean sleepsNearby = bed != null && scan.squared(bed, craftingTable) <= 100.0;
        if (!hasAnchor && !sleepsNearby) {
            this.awaitingCamp = null;
            return;
        }

        if (this.awaitingCamp == null || scan.squared(this.awaitingCamp, craftingTable) > 64.0) {
            this.awaitingCamp = craftingTable;
            return;
        }

        this.awaitingCamp = null;
        this.campEmpty = 0;
        HomeMemory.Home newCamp = scan.cluster(craftingTable, id(player), now2, HomeGuess.Tier.SHACK, 0.5);
        settleCamp(who, newCamp, now2);
    }

}
