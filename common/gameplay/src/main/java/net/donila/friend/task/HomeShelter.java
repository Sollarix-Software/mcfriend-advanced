package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Zones;
import net.donila.friend.task.Shelter.Kind;

abstract class HomeShelter<P> extends ShelterPaths<P> {
    abstract Iterable<P> positions(Zones.Zone zone, double height);
    abstract double distance(P p, P q);
    abstract double centerDistance(P p, double x, double y, double z);
    abstract boolean hearth(int x, int y, int z);
    abstract int roofHeight(P feet);
    abstract int cover(P feet, int y);
    abstract Shelter.Place place(P p, Kind kind, double distance);

    private static Zones.Zone zone(HomeMemory.Home home) {
        return new Zones.Zone(inDouble(home.cornerX()), inDouble(home.cornerZ()), home.lower(), home.top(), 0);
    }

    private static double[] inDouble(float[] from) {
        double[] in = new double[from.length];

        for (int i = 0; i < from.length; i++) {
            in[i] = from[i];
        }

        return in;
    }

    static boolean inside(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        return home != null && who.getY() >= home.lower() - 1 && who.getY() <= home.top() + 1
            && HomeGuess.inside(zone(home), who.getX(), who.getZ());
    }

    final Shelter.Place atHome(BoryaEntity who, P origin) {
        HomeMemory.Home home = who.home().home();
        if (home == null || Math.hypot(home.x() - who.getX(), home.z() - who.getZ()) > 24) return null;
        List<P> choices = new ArrayList<>();
        for (P cell : positions(zone(home), ErrandWorld.height(who))) {
            if (dry(cell)) choices.add(cell);
        }
        if (choices.isEmpty()) return null;
        P hearth = furnace(home);
        P selected;
        if (hearth != null) {
            selected = choices.stream().min(Comparator.comparingDouble(p -> distance(p, hearth))).get();
        } else {
            double x = choices.stream().mapToDouble(this::x).average().orElse(0);
            double y = choices.stream().mapToDouble(this::y).average().orElse(0);
            double z = choices.stream().mapToDouble(this::z).average().orElse(0);
            selected = choices.stream().min(Comparator.comparingDouble(p -> centerDistance(p, x, y, z))).get();
        }
        return place(selected, hearth == null ? Kind.HOME : Kind.HOME_BY_FURNACE, Math.sqrt(distance(origin, selected)));
    }

    final P furnace( HomeMemory.Home home) {
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;

        for (int i = 0; i < home.cornerX().length; i++) {
            minX = Math.min(minX, home.cornerX()[i]);
            maxX = Math.max(maxX, home.cornerX()[i]);
            minZ = Math.min(minZ, home.cornerZ()[i]);
            maxZ = Math.max(maxZ, home.cornerZ()[i]);
        }

        P best = null;
        double better = Double.MAX_VALUE;

        for (int x = (int)Math.floor(minX); x <= (int)Math.ceil(maxX); x++) {
            for (int z = (int)Math.floor(minZ); z <= (int)Math.ceil(maxZ); z++) {
                for (int y = home.lower(); y <= home.top(); y++) {
                    if (hearth(x, y, z)) {
                        double d3 = Math.hypot(x + 0.5 - home.x(), z + 0.5 - home.z());
                        if (d3 < better) {
                            better = d3;
                            best = pos(x, y, z);
                        }
                    }
                }
            }
        }

        return best;
    }

    final boolean underLeaf(P feet) {
        int top = roofHeight(feet);
        for (int level = y(feet) + 2; level < top; level++) {
            int block = cover(feet, level);
            if (block != 0) return block == 1;
        }
        return false;
    }

    final Shelter.Place inspect(P origin, int dx, int dz, double height, Predicate<P> failed) {
        P dry = pillar(origin, x(origin) + dx, z(origin) + dz, height);
        if (dry == null || failed.test(dry)) return null;
        P inside = deeper(dry, height);
        Kind kind = !roof(inside) ? Kind.DRY : underLeaf(inside) ? Kind.LEAF : Kind.ROOF;
        return place(inside, kind, Math.sqrt(distance(origin, dry)));
    }

    static <P> boolean nearFailure(Iterable<P> failures, java.util.function.ToIntFunction<P> distance) {
        for (P p : failures) if (distance.applyAsInt(p) <= 3) return true;
        return false;
    }
}
