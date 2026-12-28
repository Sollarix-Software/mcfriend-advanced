package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

@ClientOnly
final class CameraClimate {
    private float waterTick;
    float waterOffFrom;
    float waterTo;

    void clear() {
        waterTick = waterOffFrom = waterTo = 0;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static float lerp(float progress, float start, float end) {
        return start + progress * (end - start);
    }

    static float[] sky(int color2, float cosine, float rain, float storm, float opens) {
        float yar = 0.18F + 0.82F * clamp(cosine * 2.0F + 0.5F, 0.0F, 1.0F);
        float r = (color2 >> 16 & 0xFF) / 255.0F * yar;
        float g = (color2 >> 8 & 0xFF) / 255.0F * yar;
        float b = (color2 & 0xFF) / 255.0F * yar;
        if (rain > 0.0F) {
            float grey = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.6F;
            float k = 1.0F - rain * 0.75F;
            r = r * k + grey * (1.0F - k);
            g = g * k + grey * (1.0F - k);
            b = b * k + grey * (1.0F - k);
        }

        if (storm > 0.0F) {
            float grey = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.2F;
            float k = 1.0F - storm * 0.75F;
            r = r * k + grey * (1.0F - k);
            g = g * k + grey * (1.0F - k);
            b = b * k + grey * (1.0F - k);
        }

        float cave = 0.035F;
        return new float[]{lerp(opens, cave, r), lerp(opens, cave, g), lerp(opens, cave * 1.25F, b)};
    }

    float share(double distance) {
        return waterTo > waterOffFrom ? clamp((float)((distance - waterOffFrom) / (waterTo - waterOffFrom)), 0, 1) : 0;
    }

    float[] water(boolean inWater, float dt, int color2) {
        float tick2 = dt * 20.0F;
        waterTick = inWater ? Math.min(600.0F, waterTick + tick2) : Math.max(0.0F, waterTick - 10.0F * tick2);
        if (!inWater) {
            waterTo = 0.0F;
            waterOffFrom = 0.0F;
            return null;
        }

        float vision = waterTick >= 600.0F
            ? 1.0F
            : clamp(waterTick / 100.0F, 0.0F, 1.0F) * 0.6F
                + (waterTick < 100.0F ? 0.0F : clamp((waterTick - 100.0F) / 500.0F, 0.0F, 1.0F)) * 0.39999998F;
        waterOffFrom = -8.0F;
        waterTo = 96.0F * Math.max(0.25F, vision);
        float r = (color2 >> 16 & 0xFF) / 255.0F;
        float g = (color2 >> 8 & 0xFF) / 255.0F;
        float b = (color2 & 0xFF) / 255.0F;
        if (r > 0.0F && g > 0.0F && b > 0.0F) {
            float w = Math.min(1.0F / r, Math.min(1.0F / g, 1.0F / b));
            r = r * (1.0F - vision) + r * w * vision;
            g = g * (1.0F - vision) + g * w * vision;
            b = b * (1.0F - vision) + b * w * vision;
        }

        return new float[]{r, g, b};
    }

    float haze(double dx, double dy, double dz, double distance) {
        double d = Math.max(Math.sqrt(dx * dx + dz * dz), Math.abs(dy));
        double q = Math.max(0, Math.min(1, (d - CameraOrbit.FOG_OFF_FROM)
                / (CameraOrbit.FOG_TO - CameraOrbit.FOG_OFF_FROM)));
        return Math.max((float)(q * q * (3 - 2 * q)), share(distance));
    }

    float particleStart() { return waterTo > waterOffFrom ? waterOffFrom : CameraOrbit.FOG_OFF_FROM + CameraOrbit.FAR; }
    float particleEnd() {
        float far = CameraOrbit.FOG_TO + CameraOrbit.FAR;
        return waterTo > waterOffFrom ? Math.min(waterTo, far) : far;
    }
    static boolean clear(float share) { return share <= .001F; }
    static float fixedFogEnd(float share) { return Math.max(.001F, CameraOrbit.FOG_TO * (1 - share)); }
}
