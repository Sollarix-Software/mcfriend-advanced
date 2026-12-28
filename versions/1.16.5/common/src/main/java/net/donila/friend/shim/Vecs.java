package net.donila.friend.shim;
import net.minecraft.util.math.MathHelper;

import net.minecraft.util.math.Vec3d;

/** 1.16.5: Vecs.lerp(Vec3d, Vec3d, double) отсутствует. */
public final class Vecs {
    private Vecs() {}

    public static Vec3d lerp(Vec3d from, Vec3d to, double delta) {
        return from.add(to.subtract(from).multiply(delta));
    }

    /** Same lookup-table precision and axis convention as vanilla's client view vector. */
    public static Vec3d fromPolar(float pitch, float yaw) {
        float radians = (float)Math.PI / 180.0F;
        float heading = -yaw * radians - (float)Math.PI;
        float tilt = -pitch * radians;
        float scale = -MathHelper.cos(tilt);
        return new Vec3d(MathHelper.sin(heading) * scale, MathHelper.sin(tilt), MathHelper.cos(heading) * scale);
    }
}
