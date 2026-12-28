package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

/** Motion, atmospheric visibility and section traversal for all window renderers. */
@ClientOnly
abstract class CameraOrbit {
    static final float HALF_TURN = 40.0F;
    static final float TILT = 15.0F;
    static final float TILT_MIN = -10.0F;
    static final float TILT_MAX = 80.0F;
    static final float FAR = 4.2F;
    static final float OVERVIEW = 50.0F;
    static final float FOG_OFF_FROM = 22.0F;
    static final float FOG_TO = 30.0F;
    static final float CUTOUT = 1.25F;
    static final float CUTOUT_NOT_ON_THE_WAY = 0.45F;
    static final float CUTOUT_HIGHER_FEET = 1.05F;
    static final float[] GROUND = new float[]{0.07F, 0.06F, 0.055F};
    static final float GLOW = 0.25F;
    static final int LIGHT_N_BORYA = 11;
    static final int LIGHT_N_THING = 9;
    static final int LIGHT_N_BEING = 9;
    static final int PRECIPITATION_AROUND = 10;
    static final long BUILDING_NS = 5000000L;
    static final float MOUSE_ASIDE = 240.0F;
    static final float MOUSE_UP = 120.0F;
    static final float WATER_OFF_FROM = -8.0F;
    static final float WATER_TO = 96.0F;

    static final class Motion {
        private float base = Float.NaN, sky = Float.NaN, sideways, vertical;
        private long previous;
        private boolean dragging;

        void clear() {
            base = sky = Float.NaN;
            sideways = vertical = 0;
            dragging = false;
            previous = 0;
        }

        void dragging(boolean value) { dragging = value; }

        void drag(double width, double height) {
            sideways += (float)(width * MOUSE_ASIDE);
            vertical = clamp(vertical + (float)(height * MOUSE_UP), TILT_MIN - TILT, TILT_MAX - TILT);
        }

        float frame(long now, float heading) {
            float dt = previous == 0 ? 0 : Math.min(.1F, (now - previous) / 1000F);
            previous = now;
            float target = heading + 180F - HALF_TURN;
            if (Float.isNaN(base)) base = target;
            else {
                float delta = (target - base) % 360;
                if (delta >= 180) delta -= 360;
                if (delta < -180) delta += 360;
                base += delta * (1 - (float)Math.exp(-dt / .5F));
            }
            if (!dragging) {
                float decay = (float)Math.exp(-dt / .25F);
                sideways *= decay;
                vertical *= decay;
            }
            return dt;
        }

        float turns() { return base + sideways; }
        float tilt() { return clamp(TILT + vertical, TILT_MIN, TILT_MAX); }

        float brightness(int light, float dt) {
            sky = Float.isNaN(sky) ? light : sky + (light - sky) * (1 - (float)Math.exp(-dt / .6F));
            return sky / 15;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    static float daylight(float cosine, float rain, float storm) {
        float day = 1 - clamp(1 - (cosine * 2 + .2F), 0, 1);
        day *= 1 - rain * 5 / 16;
        day *= 1 - storm * 5 / 16;
        return day * .8F + .2F;
    }

    static float tint(float darkness) { return darkness + .35F * (1 - darkness); }
    static float skyFactor(float darkness) { return darkness * .95F + .05F; }

    static float alphaCut(boolean mipped, boolean cutout, boolean tripwire) {
        return mipped ? .5F : cutout || tripwire ? .1F : 0F;
    }

    static boolean transparent(boolean translucent, boolean tripwire) { return translucent || tripwire; }

    static boolean cutout(double x, double y, double z, double tx, double ty, double tz, float feet) {
        double length = tx * tx + ty * ty + tz * tz;
        if (length < 1E-4 || y <= feet + CUTOUT_HIGHER_FEET) return false;
        double t = (x * tx + y * ty + z * tz) / length;
        if (t <= 0 || t >= 1 - CUTOUT_NOT_ON_THE_WAY / Math.sqrt(length)) return false;
        double dx = x - tx * t, dy = y - ty * t, dz = z - tz * t;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) < CUTOUT;
    }

    static boolean visible(float fog, java.util.function.BooleanSupplier clipped, java.util.function.BooleanSupplier solid) {
        return !(fog >= .999F) && !clipped.getAsBoolean() && !solid.getAsBoolean();
    }

    static boolean withinGrid(double distanceSquared) { return distanceSquared <= (FOG_TO + 16) * (FOG_TO + 16); }
    static boolean withinScene(double distanceSquared, float range) { return distanceSquared <= range * range; }
    static int visibility(boolean underwater) { return underwater ? 12 : (int)FOG_TO; }
    static int brightness(int level, int minimum) { return Math.max(level, minimum); }
    static int layerIndex(int index) { return Math.max(index, 0); }

    interface Cell { void visit(int x, int y, int z); }
    static void cells(Cell cell) {
        for (int y = 0; y < 16; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) cell.visit(x, y, z);
    }

    static <L> void layers(java.util.List<L> layers, boolean transparent,
            java.util.function.Predicate<L> through, java.util.function.IntConsumer draw) {
        for (int i = 0; i < layers.size(); i++) {
            if (through.test(layers.get(i)) == transparent) draw.accept(i);
        }
    }
}
