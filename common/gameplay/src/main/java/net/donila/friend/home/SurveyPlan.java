package net.donila.friend.home;
import static net.donila.friend.home.HomeGuess.chance;
import static net.donila.friend.home.HomeGuess.inside;
import static net.donila.friend.home.HomeGuess.min;
import static net.donila.friend.home.HomeGuess.max;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Scores connected buildings and explores their accessible interior. Positions
 * stay packed here so the native adapters only need mutable world probes.
 */
abstract class SurveyPlan {
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DZ = {-1, 0, 1, 0};

    static List<HomeGuess.Score> score(HomeSurvey.Scan scan, int radius) {
        LongOpenHashSet cell2 = cells(scan, radius);
        List<HomeGuess.Score> all = new ArrayList<>();
        for (Zones.Zone zones : Zones.zones2(cell2)) {
            HomeGuess.Features p = inspect(scan, zones, cell2);
            all.add(new HomeGuess.Score(zones, p, chance(p)));
        }
        all.sort(Comparator.comparingDouble(HomeGuess.Score::chance).reversed());
        return all;
    }

    static Optional<HomeGuess.Score> best(List<HomeGuess.Score> all) {
        return !all.isEmpty() && all.get(0).home() ? Optional.of(all.get(0)) : Optional.empty();
    }

    private static LongOpenHashSet cells(HomeSurvey.Scan scan, int radius) {
        Placed mark = Placed.of(scan.level);
        LongOpenHashSet cell2 = new LongOpenHashSet(mark.nearby(scan.center, radius));
        LongArrayList queue = new LongArrayList();
        LongIterator neighbor = cell2.iterator();

        while (neighbor.hasNext()) {
            long toward = (Long)neighbor.next();
            if (Math.abs(PackedPosition.getX(toward) - scan.center.getX()) == radius
                || Math.abs(PackedPosition.getY(toward) - scan.center.getY()) == radius
                || Math.abs(PackedPosition.getZ(toward) - scan.center.getZ()) == radius) {
                queue.add(toward);
            }
        }

        while (!queue.isEmpty() && cell2.size() < 32768) {
            long toward = queue.removeLong(queue.size() - 1);
            int x = PackedPosition.getX(toward);
            int y = PackedPosition.getY(toward);
            int z = PackedPosition.getZ(toward);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        long with = PackedPosition.asLong(x + dx, y + dy, z + dz);
                        if (!cell2.contains(with) && mark.exists(scan.ray.set(x + dx, y + dy, z + dz))) {
                            cell2.add(with);
                            queue.add(with);
                        }
                    }
                }
            }
        }

        return cell2;
    }

    private static final class Interior {
        final HomeSurvey.Scan scan;
        final Zones.Zone zone;
        final LongOpenHashSet walls;
        final int topFeet;
        final LongOpenHashSet look = new LongOpenHashSet();
        final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        final boolean holey;

        Interior(HomeSurvey.Scan scan, Zones.Zone zone, LongOpenHashSet walls) {
            this.scan = scan;
            this.zone = zone;
            this.walls = walls;
            topFeet = Math.max(zone.top() - 2, zone.lower());
            double middleX = 0.0;
            double middleZ = 0.0;
            for (int i = 0; i < zone.x().length; i++) {
                middleX += zone.x()[i] / zone.x().length;
                middleZ += zone.z()[i] / zone.z().length;
            }
            holey = scan.structure(middleX, zone.lower(), middleZ);
            int x0 = (int)Math.floor(min(zone.x()));
            int x1 = (int)Math.ceil(max(zone.x())) - 1;
            int z0 = (int)Math.floor(min(zone.z()));
            int z1 = (int)Math.ceil(max(zone.z())) - 1;
            for (int y = zone.lower(); y <= topFeet; y++) {
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        if (inside(zone, x + 0.5, z + 0.5)) enqueue(x, y, z);
                    }
                }
            }
        }

        private void enqueue(int x, int y, int z) {
            long pos = PackedPosition.asLong(x, y, z);
            if (look.add(pos)) queue.enqueue(pos);
        }

        // -2 is blocked, -1 is a covered passage, nonnegative values encode walls.
        int expand(int x, int y, int z) {
            scan.head.set(x, y + 1, z);
            if (HomeSurvey.hard(scan.level, scan.head)) return -2;
            boolean covered = false;
            for (int i = 1; i <= 3; i++) {
                scan.ray.set(x, y + 1 + i, z);
                if (HomeSurvey.hard(scan.level, scan.ray)) {
                    covered = true;
                    break;
                }
            }
            int hit = round(scan, zone, walls, holey && covered ? 1 : 0);
            if (hit < 0 && !covered) return -2;
            for (int side = 0; side < 4; side++) {
                int nx = x + DX[side];
                int nz = z + DZ[side];
                if (nearby(zone, nx + 0.5, nz + 0.5, 5)) {
                    for (int ny = Math.max(zone.lower(), y - 1); ny <= Math.min(topFeet, y + 1); ny++) {
                        enqueue(nx, ny, nz);
                    }
                }
            }
            return hit;
        }
    }

    static HomeGuess.Features inspect(HomeSurvey.Scan scan, Zones.Zone zones, LongOpenHashSet cell2) {
        int clue = HomeGuess.Clue.WALL.bit();
        int[] material = new int[HomeGuess.Material.values().length];
        int x0 = (int)Math.floor(min(zones.x()));
        int x1 = (int)Math.ceil(max(zones.x())) - 1;
        int z0 = (int)Math.floor(min(zones.z()));
        int z1 = (int)Math.ceil(max(zones.z())) - 1;
        LongIterator box = cell2.iterator();

        while (box.hasNext()) {
            long toward = (Long)box.next();
            int x = PackedPosition.getX(toward);
            int y = PackedPosition.getY(toward);
            int z = PackedPosition.getZ(toward);
            if (y >= zones.lower() && y < zones.top() && inside(zones, x + 0.5, z + 0.5)) {
                clue |= scan.identify(x, y, z, material);
            }
        }
        if ((clue & HomeGuess.Clue.DECOR.bit()) == 0 && scan.decorations(zones, x0, x1, z0, z1)) {
            clue |= HomeGuess.Clue.DECOR.bit();
        }

        int boxValue = 0;
        int underRoof = 0;
        int area = 0;
        int natural = 0;
        int foreign2 = 0;
        boolean exit = false;
        LongOpenHashSet wentAround = new LongOpenHashSet();
        int ex0 = x0 - 5;
        int ex1 = x1 + 5;
        int ez0 = z0 - 5;
        int ez1 = z1 + 5;
        int width = ez1 - ez0 + 1;
        boolean[] column2 = new boolean[Math.max(0, (ex1 - ex0 + 1) * width)];
        Interior room = new Interior(scan, zones, cell2);
        while (!room.queue.isEmpty()) {
            long toward = room.queue.dequeueLong();
            int x = PackedPosition.getX(toward);
            int y = PackedPosition.getY(toward);
            int z = PackedPosition.getZ(toward);
            int hit2 = room.expand(x, y, z);
            if (hit2 < 0) continue;
            int column = (x - ex0) * width + (z - ez0);
            if (column >= 0 && column < column2.length && !column2[column]) {
                column2[column] = true;
                area++;
            }
            scan.feet.set(x, y, z);
            boolean stands = HomeSurvey.gettingUp(scan.level, scan.feet);
            if (!stands && !HomeSurvey.furniture(scan.level.getBlockState(scan.feet))) continue;
            boxValue++;
            natural += hit2 & 7;
            foreign2 += hit2 >> 3;
            if (roof(scan, zones, cell2)) underRoof++;
            if (!exit && stands && !wentAround.contains(toward) && HomeSurvey.passed(scan.level, scan.feet, scan.head)) {
                exit = exit(scan, zones, toward, wentAround);
            }
            if (boxValue >= 2 && underRoof >= 2 && area > 3 && exit) break;
        }

        if (boxValue >= 2) {
            clue |= HomeGuess.Clue.BOX.bit();
            if (area <= 3) {
                clue |= HomeGuess.Clue.CRAMPED.bit();
            }

            if (!exit) {
                clue |= HomeGuess.Clue.WALLED.bit();
            }
        }

        if (underRoof >= 2) {
            clue |= HomeGuess.Clue.ROOF.bit();
        }

        int all2 = 0;

        for (int n : material) {
            all2 += n;
        }

        float[] share = new float[material.length];

        for (int i = 0; i < material.length && all2 > 0; i++) {
            share[i] = (float)material[i] / all2;
        }

        float nature = boxValue >= 2 ? natural / (4.0F * boxValue) : 0.0F;
        float foreign = boxValue >= 2 ? foreign2 / (4.0F * boxValue) : 0.0F;
        float livedIn = 0.0F;
        if (scan.player != null) {
            if (scan.sleeps(zones)) clue |= HomeGuess.Clue.SPENDS_NIGHT.bit();
            livedIn = (float)(1.0 - Math.exp(-scan.seconds(zones) / HomeGuess.LIVED_IN_BEHIND));
        }
        return new HomeGuess.Features(clue, share, area, nature, livedIn, foreign);
    }

    static LongArrayList places(HomeSurvey.Scan scan, Zones.Zone zones, double growth) {
        Interior room = new Interior(scan, zones, new LongOpenHashSet());
        LongArrayList places = new LongArrayList();
        LongArrayList passages = new LongArrayList();
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        while (!room.queue.isEmpty() && room.look.size() < 16384) {
            long pos = room.queue.dequeueLong();
            int x = PackedPosition.getX(pos);
            int y = PackedPosition.getY(pos);
            int z = PackedPosition.getZ(pos);
            if (!scan.loaded(x, z)) continue;
            int hit = room.expand(x, y, z);
            if (hit == -2 || !scan.standable(x, y, z, growth)) continue;
            if (hit < 0) {
                passages.add(pos);
            } else {
                places.add(pos);
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                y0 = Math.min(y0, y);
                y1 = Math.max(y1, y);
                z0 = Math.min(z0, z);
                z1 = Math.max(z1, z);
            }
        }
        for (int i = 0; i < passages.size(); i++) {
            long pos = passages.getLong(i);
            int x = PackedPosition.getX(pos);
            int y = PackedPosition.getY(pos);
            int z = PackedPosition.getZ(pos);
            if (x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1) places.add(pos);
        }
        return places;
    }

    private static boolean exit(HomeSurvey.Scan scan, Zones.Zone zones, long fromWhere, LongOpenHashSet wentAround) {
        LongArrayList queue = new LongArrayList();
        queue.add(fromWhere);
        wentAround.add(fromWhere);
        int bypassed = 0;

        while (!queue.isEmpty()) {
            if (++bypassed > 4096) {
                return true;
            }

            long toward = queue.removeLong(queue.size() - 1);
            int x = PackedPosition.getX(toward);
            int y = PackedPosition.getY(toward);
            int z = PackedPosition.getZ(toward);

            for (int side = 0; side < 4; side++) {
                int nx = x + DX[side];
                int nz = z + DZ[side];
                boolean outside = !nearby(zones, nx + 0.5, nz + 0.5, 3);

                for (int dy = -1; dy <= 1; dy++) {
                    int ny = y + dy;
                    scan.feet.set(nx, ny, nz);
                    scan.head.set(nx, ny + 1, nz);
                    if (outside) {
                        if (HomeSurvey.passed(scan.level, scan.feet, scan.head)) {
                            return true;
                        }
                    } else {
                        long with = scan.feet.asLong();
                        if (ny >= zones.lower() - 1 - 3 && ny <= zones.top() && !wentAround.contains(with) && HomeSurvey.passed(scan.level, scan.feet, scan.head)) {
                            wentAround.add(with);
                            queue.add(with);
                        }
                    }
                }

                scan.feet.set(nx, y, nz);
                scan.head.set(nx, y + 1, nz);
                if (!HomeSurvey.hard(scan.level, scan.feet) && !HomeSurvey.hard(scan.level, scan.head)) {
                    for (int k = 2; k <= 3; k++) {
                        int ny = y - k;
                        scan.feet.set(nx, ny, nz);
                        scan.head.set(nx, ny + 1, nz);
                        if (HomeSurvey.hard(scan.level, scan.head)) {
                            break;
                        }

                        if (HomeSurvey.passed(scan.level, scan.feet, scan.head)) {
                            if (outside) {
                                return true;
                            }

                            long with = scan.feet.asLong();
                            if (ny >= zones.lower() - 1 - 3 && wentAround.add(with)) {
                                queue.add(with);
                            }
                            break;
                        }
                    }
                }
            }
        }

        return false;
    }

    private static int round(HomeSurvey.Scan scan, Zones.Zone zones, LongOpenHashSet cell2, int tolerance) {
        int natural = 0;
        int foreign2 = 0;
        int past = 0;

        for (int side = 0; side < 4; side++) {
            boolean springy2 = false;

            for (int step2 = 0; step2 < 256; step2++) {
                scan.ray.set(scan.head.getX() + DX[side] * (step2 + 1), scan.head.getY(), scan.head.getZ() + DZ[side] * (step2 + 1));
                if (!nearby(zones, scan.ray.getX() + 0.5, scan.ray.getZ() + 0.5, 5)) {
                    break;
                }

                if (HomeSurvey.hard(scan.level, scan.ray)) {
                    springy2 = true;
                    if (!cell2.contains(scan.ray.asLong())) {
                        natural++;
                        if (!HomeSurvey.nature(HomeSurvey.block(scan.level, scan.ray))) {
                            foreign2++;
                        }
                    }
                    break;
                }
            }

            if (!springy2) {
                if (++past > tolerance) {
                    return -1;
                }
            }
        }

        return natural + 8 * foreign2;
    }

    private static boolean roof(HomeSurvey.Scan scan, Zones.Zone zones, LongOpenHashSet cell2) {
        int toSummary = scan.head.getY() + 3;
        for (int y = scan.head.getY() + 1; y <= Math.max(zones.top(), toSummary); y++) {
            scan.ray.set(scan.head.getX(), y, scan.head.getZ());
            if (HomeSurvey.hard(scan.level, scan.ray) && (y <= zones.top() || !cell2.contains(scan.ray.asLong()) && y <= toSummary)) {
                return true;
            }
        }
        return false;
    }

    static boolean nearby(Zones.Zone zones, double px, double pz, int radius) {
        if (inside(zones, px, pz)) {
            return true;
        }

        double[] x = zones.x();
        double[] z = zones.z();
        int n = x.length;
        double nearest = Double.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double dx = x[j] - x[i];
            double dz = z[j] - z[i];
            double length = dx * dx + dz * dz;
            double t = length == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, ((px - x[i]) * dx + (pz - z[i]) * dz) / length));
            double qx = x[i] + t * dx - px;
            double qz = z[i] + t * dz - pz;
            nearest = Math.min(nearest, qx * qx + qz * qz);
        }

        return nearest <= radius * radius;
    }

}
