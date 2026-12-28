package net.donila.friend.home;

final class StructureSurvey {
    interface VillagePieces {
        boolean any(int dx, int dz, StructureSurvey bounds);
    }
    interface Spawners {
        boolean test(int x, int y, int z);
    }

    private final int x, z;
    private final double limit;

    private StructureSurvey(int x, int z, int radius) {
        this.x = x;
        this.z = z;
        this.limit = (double)radius * radius;
    }

    static boolean byVillage(int x, int z, int radius, VillagePieces pieces) {
        int around = (radius >> 4) + 1;
        StructureSurvey bounds = new StructureSurvey(x, z, radius);
        for (int dx = -around; dx <= around; dx++) {
            for (int dz = -around; dz <= around; dz++) {
                if (pieces.any(dx, dz, bounds)) return true;
            }
        }
        return false;
    }

    boolean close(int minX, int minZ, int maxX, int maxZ) {
        double dx = Math.max(Math.max(minX - x, 0), x - maxX);
        double dz = Math.max(Math.max(minZ - z, 0), z - maxZ);
        return dx * dx + dz * dz < limit;
    }

    static boolean seedbed(int x, int y, int z, Spawners spawners) {
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -8; dy <= 8; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    if (spawners.test(x + dx, y + dy, z + dz)) return true;
                }
            }
        }
        return false;
    }

    static String part(String source) {
        int start = source.indexOf("Left[");
        int end = start < 0 ? -1 : source.indexOf(']', start);
        return end < 0 ? source : source.substring(start + 5, end).replace("minecraft:", "");
    }
}
