package net.donila.friend.debug;

import net.donila.friend.entity.WalkerEntity;

/** A measured horizontal track in block coordinates, shared by speed and jumping probes. */
abstract class MotionTrack {
    final ProbeWorld world;
    final Point start, axis;
    final double length;
    final float yaw;
    WalkerEntity walker;

    MotionTrack(ProbeWorld world) {
        this.world = world;
        start = new Point(world.from.getX() + 0.5, world.from.getY(), world.from.getZ() + 0.5);
        double x = world.to.getX() + 0.5 - start.x;
        double z = world.to.getZ() + 0.5 - start.z;
        length = Math.sqrt(x * x + z * z);
        axis = length < 1.0E-6 ? new Point(0, 0, 1) : new Point(x / length, 0, z / length);
        yaw = (float)Math.toDegrees(Math.atan2(axis.z, axis.x)) - 90.0F;
    }

    static final class Point {
        final double x, y, z;
        Point(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}
