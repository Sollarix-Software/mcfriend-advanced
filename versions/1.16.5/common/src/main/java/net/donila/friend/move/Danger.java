/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import java.util.List;
import net.donila.friend.move.Hazard;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public record Danger(List<Vec3d> where) implements Hazard
{
    public static final Danger NONE = new Danger(List.of());
    public static final double RADIUS = ThreatDistance.RADIUS;
    static final double BEHIND_BLOCK = ThreatDistance.BEHIND_BLOCK;

    public boolean exists() { return !where.isEmpty(); }
    public double far(BlockPos feet) {
        return ThreatDistance.nearest(where, feet.getX(), feet.getZ(), point -> point.x, point -> point.z);
    }
    @Override public int body(BlockPos feet) { return (int)Math.floor(far(feet)); }
    @Override public double toll(BlockPos feet, double walkCost) {
        return ThreatDistance.cost(far(feet), walkCost);
    }
}
