package net.donila.friend.glow;

/** Camera angles in degrees, Minecraft yaw zero points south. */
public final class Locator {
    private Locator() {}

    public static double yaw(double dx, double dz, float facing) {
        double angle = (Math.toDegrees(Math.atan2(-dx, dz)) - facing) % 360;
        return angle >= 180 ? angle - 360 : angle < -180 ? angle + 360 : angle;
    }

    public static boolean inView(double dx, double dy, double dz, float facing, float pitch) {
        return Math.abs(yaw(dx, dz, facing)) <= 70
            && Math.abs(Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))) + pitch) <= 50;
    }

    public static int dot(double distance) {
        return distance < 128 ? 0 : distance >= 332 ? 3 : 1 + (int)((distance - 128) / 68);
    }

    public static int markerX(int width, double yaw) {
        return (int)Math.ceil((width - 9) / 2.0) + (int)Math.floor(yaw * 173 / 120);
    }
}
