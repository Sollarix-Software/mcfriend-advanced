package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;

/** One search per teleport attempt. The game supplies its native block positions and collision tests. */
public abstract class Landing<P> extends CatchUp {
    final BoryaEntity who;
    final ErrandWorld.Recipient route = new ErrandWorld.Recipient();

    Landing(BoryaEntity who) {
        this.who = who;
    }

    abstract int x(P p);
    abstract int z(P p);
    abstract P pos(int x, int y, int z);
    abstract int surface(int x, int z, boolean load);
    abstract boolean loaded(P p);
    abstract P ground(int x, int z, int y);
    abstract boolean painful(P p);
    abstract boolean thorns(P p);
    abstract boolean web(P p);
    abstract int heatDistance(P p);
    abstract boolean standable(P p);
    abstract boolean fluid(P p);
    abstract P below(P p);
    abstract boolean climbable(P p);
    abstract boolean door(P p);

    final boolean safe(P p) {
        return !painful(p) && !thorns(p) && !web(p) && heatDistance(p) >= 3;
    }

    final boolean dry(P p) {
        return standable(p) && !fluid(p) && !fluid(below(p));
    }

    final boolean open(P p) {
        return !climbable(p) && !door(p);
    }

    // Test feet, body and head separately. A wall may hide just one of them.
    static boolean visibleBody(double height, java.util.function.DoublePredicate visible) {
        return visible.test(0.2) || visible.test(height / 2.0) || visible.test(height - 0.1);
    }

    static boolean visiblePoint(double length, double dot, boolean narrow,
                                java.util.function.BooleanSupplier unblocked) {
        if (length < 0.01) return true;
        if (dot / length < Math.cos(Math.toRadians(narrow ? 40.0 : 80.0))) return false;
        return unblocked.getAsBoolean();
    }

    abstract boolean seen(P p, boolean bottom);
    abstract double gazeX();
    abstract double gazeZ();
    abstract void visit(int limit, Predicate<P> pass, Predicate<P> accept);
    abstract void loadChunk(P center, int dx, int dz);
    abstract P searchNear(P center, int radius, int vertical, Predicate<P> test);

    final P around(P center, Predicate<P> test) {
        for (int dx = -HOME_AROUND; dx <= HOME_AROUND; dx += HOME_AROUND) {
            for (int dz = -HOME_AROUND; dz <= HOME_AROUND; dz += HOME_AROUND) loadChunk(center, dx, dz);
        }
        return searchNear(center, HOME_AROUND, 3, test);
    }
    abstract String move(P p);

    private boolean watched() {
        return route.player != null && Teleport.saw(route.player, ErrandWorld.position(who), ErrandWorld.height(who));
    }

    private boolean underground() {
        return Cramped.underGround(Sleep.level(who), ErrandWorld.block(route.player));
    }

    private boolean refuse(String why) {
        reportFailure(who, ErrandWorld.time(who), why);
        return false;
    }

    final boolean closer(String noRoad) {
        if (route.player == null || !ErrandWorld.sameLevel(who, route.player) || Teleport.windowOpens(who)) return false;
        String reason = noRoad == null ? "поближе" : noRoad;
        if (who.onFootAfterDeaths()) return noRoad != null && refuse(reason + ": после твоей смерти — пешком");
        if (watched()) return noRoad != null && refuse(reason + ": ты смотришь в его сторону");
        if (noRoad == null && who.mine().cannotBehindByYou()) return false;
        P target = noRoad == null ? surfaceNearPlayer() : null;
        if (target == null) {
            boolean below = underground();
            if (below && !OpenSkills.mine()) return refuse(reason + ": ты под землёй, а навыка «Шахта» нет");
            if (below || noRoad != null) target = walkable(false, FAR2);
        }
        if (target == null) return refuse(reason + ": места рядом с тобой, где ты не видишь, не нашлось");
        return approach(target, noRoad == null ? "поближе к тебе по делу" : noRoad + " — дороги нет, перенёсся к тебе");
    }

    final boolean behind(double radius) {
        if (route.player == null || watched() || who.onFootAfterDeaths() || Teleport.windowOpens(who)) return false;
        P target = walkable(true, radius);
        return target != null && approach(target, "к тебе за спину");
    }

    private boolean approach(P target, String reason) {
        double before = who.distanceTo(route.player);
        String where = move(target);
        McFriend.LOGGER.info("Боря: {} — был в {} бл, стал в {} бл, {}", reason,
            String.format("%.0f", before), String.format("%.1f", who.distanceTo(route.player)), where);
        return true;
    }

    final P surfaceNearPlayer() {
        double px = route.player.getX(), pz = route.player.getZ();
        double bearing = Math.atan2(who.getZ() - pz, who.getX() - px);
        int y = ErrandWorld.block(route.player).getY();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double angle = bearing + (IdleWorld.random(who).nextDouble() - 0.5) * Math.PI;
            double far = NEAREST + IdleWorld.random(who).nextDouble() * (FAR2 - NEAREST);
            int x = (int)Math.floor(px + Math.cos(angle) * far);
            int z = (int)Math.floor(pz + Math.sin(angle) * far);
            if (!loaded(pos(x, y, z))) continue;
            int top = surface(x, z, false);
            if (Math.abs(top - y) > DROP_OFF) continue;
            P feet = ground(x, z, top);
            if (feet != null && safe(feet) && !seen(feet, false)) return feet;
        }
        return null;
    }

    private static final class Place<T> {
        final T position;
        final double score;
        Place(T position, double score) { this.position = position; this.score = score; }
    }

    static double score(boolean below, double distance, boolean sameSide, DoubleSupplier noise) {
        if (distance < (below ? DOWN_NEAREST : NEAREST)) return distance;
        if (below && distance > DOWN_FAR) return 50.0 - distance;
        return (sameSide ? 200.0 : 100.0) + noise.getAsDouble();
    }

    final P walkable(boolean behind, double radius) {
        double px = route.player.getX(), pz = route.player.getZ();
        double gx = behind ? gazeX() : 0, gz = behind ? gazeZ() : 0;
        double length = Math.hypot(gx, gz);
        boolean below = !behind && underground();
        List<Place<P>> places = new ArrayList<>();
        DoubleSupplier noise = IdleWorld.random(who)::nextDouble;
        visit(behind ? BEHIND_BACK_N_GO_AROUND : GO_AROUND,
            p -> Math.hypot(x(p) + 0.5 - px, z(p) + 0.5 - pz) <= radius,
            p -> {
                double dx = x(p) + 0.5 - px, dz = z(p) + 0.5 - pz;
                double distance = Math.hypot(dx, dz);
                if (behind && distance < BEHIND_BACK_N_NOT_NEAREST) return false;
                if (!open(p) || !safe(p)) return false;
                double price;
                if (behind) {
                    price = length < 0.01 ? 0 : -(gx * dx + gz * dz) / (length * distance);
                    price += noise.getAsDouble() * 0.1;
                } else {
                    boolean sameSide = dx * (who.getX() - px) + dz * (who.getZ() - pz) > 0;
                    price = score(below, distance, sameSide, noise);
                }
                places.add(new Place<>(p, price));
                return false;
            });
        places.sort(Comparator.comparingDouble((Place<P> place) -> place.score).reversed());
        for (Place<P> place : places) {
            if (!seen(place.position, false)) return place.position;
        }
        return null;
    }

    final boolean near(P center, String why) {
        if (watched()) return false;
        P target = around(center, p -> safe(p) && (route.player == null || !NOT_ON_PREP_EYE || !seen(p, false)));
        if (target == null) return false;
        McFriend.LOGGER.info("Боря: {}, {}", why, move(target));
        return true;
    }

    private P top(int x, int z) {
        return pos(x, surface(x, z, true), z);
    }

    final boolean enterWorld(P center, String why) {
        if (near(center, why)) return true;
        for (int r = 8; r <= 48; r += 8) {
            for (int step = 0; step < 16; step++) {
                double angle = step * Math.PI / 8;
                P feet = top(x(center) + (int)Math.round(Math.cos(angle) * r), z(center) + (int)Math.round(Math.sin(angle) * r));
                if (!dry(feet) || !safe(feet)) continue;
                McFriend.LOGGER.info("Боря: {}, {} (в {} бл от места: ближе встать негде)", why, move(feet), r);
                return true;
            }
        }
        return false;
    }

    public static boolean home2(BoryaEntity who, HomeMemory.Home home) {
        if (!ErrandWorld.server(who) || who.onFootAfterDeaths()) return false;
        Teleport search = new Teleport(who, who.nearbyOwner(-1));
        return search.route.player != null && who.distanceTo(search.route.player) > HOME_FAR
            && search.near(search.pos((int)Math.floor(home.x()), home.lower(), (int)Math.floor(home.z())), "ты далеко, сразу домой");
    }

    static boolean above(BoryaEntity who) {
        if (Teleport.windowOpens(who)) return false;
        return new Teleport(who, who.nearbyOwner(-1)).rise("застрял внизу, сам наверх");
    }

    final boolean rise(String why) {
        return near(top(ErrandWorld.block(who).getX(), ErrandWorld.block(who).getZ()), why);
    }

    public static boolean choice2(BoryaEntity who, HomeMemory.Home home) {
        return ErrandWorld.server(who) && home != null && !Teleport.windowOpens(who)
            && new Teleport(who, who.nearbyOwner(-1)).towardsHome(home);
    }

    final boolean towardsHome(HomeMemory.Home home) {
        if (watched()) return false;
        if (Where.underGround(Sleep.level(who), ErrandWorld.block(who))) {
            return rise("застрял под землёй по дороге домой, сам наверх");
        }
        double dx = home.x() - who.getX(), dz = home.z() - who.getZ();
        double length = Math.hypot(dx, dz);
        int maxRadius = (int)Math.min(CHOICE_TO, length);
        for (int r = CHOICE_OFF_FROM; r <= maxRadius; r += 8) {
            for (double angle : new double[]{0, 0.35, -0.35, 0.7, -0.7}) {
                double c = Math.cos(angle), s = Math.sin(angle);
                int x = (int)Math.floor(who.getX() + (dx * c - dz * s) / length * r);
                int z = (int)Math.floor(who.getZ() + (dx * s + dz * c) / length * r);
                P feet = top(x, z);
                if (!dry(feet) || !safe(feet) || (route.player != null && seen(feet, true))) continue;
                McFriend.LOGGER.info("Боря: застрял по дороге домой — выбрался в сторону дома на {} бл, {}", r, move(feet));
                return true;
            }
        }
        return false;
    }
}
