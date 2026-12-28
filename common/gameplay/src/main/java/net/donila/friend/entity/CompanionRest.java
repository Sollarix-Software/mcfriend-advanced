package net.donila.friend.entity;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.donila.friend.McFriend;

/** Selecting a horizontal sleeping pose when there is no bed. */
abstract class CompanionRest<D,B,S> {
    abstract B box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ);
    abstract int dx(D direction);
    abstract int dz(D direction);
    abstract boolean free(B box);
    abstract Iterable<S> collisions(B box);
    abstract boolean empty(S shape);
    abstract String name(D direction);
    abstract void move(double x, double y, double z);

    static void pose(BoryaEntity who, boolean sleeping, boolean bed, IntSupplier current,
            IntSupplier select, IntConsumer update) {
        if (who.clientWorld()) return;
        if (!sleeping) update.accept(-1);
        else if (!who.inBed && !bed && current.getAsInt() < 0) update.accept(select.getAsInt());
    }

    static <D> D orientation(D bed, boolean sleeping, boolean occupied, IntSupplier current, IntFunction<D> direction) {
        if (bed != null || !sleeping || occupied) return bed;
        int value = current.getAsInt();
        return value >= 0 ? direction.apply(value) : null;
    }

    final D choose(double eyeHeight, double x, double y, double z, D forward, D backward, D right, D left) {
        java.util.List<D> order = java.util.Arrays.asList(forward, backward, right, left);
        for (double margin : new double[]{0.0, 0.1}) {
            for (int attempt = 0; attempt < 2; attempt++) {
                double px = attempt == 0 ? x : Math.floor(x) + 0.5;
                double pz = attempt == 0 ? z : Math.floor(z) + 0.5;
                for (D facing : order) {
                    if (!free(body(eyeHeight, px, y, pz, facing, margin))) continue;
                    if (attempt != 0) {
                        move(px, y, pz);
                        McFriend.LOGGER.info("Боря: лёг — сдвинулся на середину клетки");
                    }
                    return facing;
                }
            }
        }
        D best = forward;
        int least = Integer.MAX_VALUE;
        for (D facing : order) {
            int count = 0;
            for (S shape : collisions(body(eyeHeight, x, y, z, facing, 0.1))) if (!empty(shape)) count++;
            if (count < least) {
                best = facing;
                least = count;
            }
        }
        McFriend.LOGGER.info("Боря: лёг — тесно со всех сторон, головой на {} (упёрся в {})", name(best), least);
        return best;
    }

    private B body(double eyeHeight, double x, double y, double z, D facing, double margin) {
        double back = eyeHeight - 0.1;
        double from = -back + 0.05;
        double to = 2.0 - back - margin;
        int dx = dx(facing), dz = dz(facing);
        double x1 = x + (dx == 0 ? -0.35 : dx * from);
        double x2 = x + (dx == 0 ? 0.35 : dx * to);
        double z1 = z + (dz == 0 ? -0.35 : dz * from);
        double z2 = z + (dz == 0 ? 0.35 : dz * to);
        return box(Math.min(x1, x2), y + 0.1, Math.min(z1, z2), Math.max(x1, x2), y + 0.25, Math.max(z1, z2));
    }
}
