package net.donila.friend.client.okno;

public final class OrbitAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        CameraOrbit.Motion motion = new CameraOrbit.Motion();
        check(motion.frame(1000, 39) == 0 && motion.turns() == 179, "initial camera");
        check(motion.frame(1400, -319) == .1F && motion.turns() > 179 && motion.turns() < 181, "shortest arc");
        motion.dragging(true);
        motion.drag(.5, 1);
        check(motion.tilt() == 80, "upper clamp");
        motion.dragging(false);
        motion.frame(1500, 39);
        check(motion.tilt() > 15 && motion.tilt() < 80, "spring return");
        motion.clear();
        check(motion.frame(2000, 0) == 0 && motion.tilt() == 15 && motion.brightness(15, 0) == 1, "reset");
        check(CameraOrbit.cutout(0, 0, 2, 0, 0, 4, -2), "occluding object");
        check(!CameraOrbit.cutout(0, 0, 3.8, 0, 0, 4, -2), "actor margin");
        check(!CameraOrbit.cutout(0, 0, 2, 0, 0, 4, -1), "floor");
        CameraClimate climate = new CameraClimate();
        check(climate.haze(0, 22, 0, 5) == 0 && climate.haze(0, 26, 0, 5) == .5F
                && climate.haze(0, 30, 0, 5) == 1, "haze curve");
        int[] index = {0};
        CameraOrbit.cells((x, y, z) -> check(index[0]++ == (y * 16 + z) * 16 + x, "section order"));
        check(index[0] == 4096, "section size");
        int[] layer = {-1};
        CameraOrbit.layers(java.util.Arrays.asList(false, true, false), true, v -> v, i -> layer[0] = i);
        check(layer[0] == 1, "transparent pass");
    }
}
