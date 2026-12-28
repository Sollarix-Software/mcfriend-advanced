package net.donila.friend.client.okno;

import java.util.Random;
import net.donila.friend.platform.ClientOnly;

/** Weather columns used by the window's immediate-mode renderers. */
@ClientOnly
abstract class WeatherMesh {
    enum Kind { RAIN, SNOW, NONE }
    private static final int RANGE = 10;
    private static final float[] TRICKLE_X = new float[1024];
    private static final float[] TRICKLE_Z = new float[1024];

    static {
        for (int i = 0; i < 32; i++) {
            for (int j = 0; j < 32; j++) {
                float f = j - 16;
                float g = i - 16;
                float h = (float)Math.sqrt(f * f + g * g);
                TRICKLE_X[i << 5 | j] = h == 0 ? 1 : -g / h;
                TRICKLE_Z[i << 5 | j] = h == 0 ? 0 : f / h;
            }
        }
    }

    abstract Kind kind(int x, int y, int z, int bottom);
    abstract int light(int x, int y, int z);
    abstract void begin(boolean snow);
    abstract void vertex(float x, float y, float z, float u, float v, float alpha, int light);
    abstract void end();

    final void draw(WindowSections world, double cameraX, double cameraY, double cameraZ, float strength,
                    long ticks, float partial, boolean wrap) {
        int cx = (int)Math.floor(cameraX);
        int cy = (int)Math.floor(cameraY);
        int cz = (int)Math.floor(cameraZ);
        Kind batch = Kind.NONE;
        float time = ticks + partial;
        for (int z = cz - RANGE; z <= cz + RANGE; z++) {
            for (int x = cx - RANGE; x <= cx + RANGE; x++) {
                int surface = world.top(x, z);
                if (surface == Integer.MIN_VALUE) continue;
                int bottom = Math.max(cy - RANGE, surface);
                int top = Math.max(cy + RANGE, surface);
                if (bottom == top) continue;
                Kind kind = kind(x, cy, z, bottom);
                if (kind == Kind.NONE) continue;
                if (batch != kind) {
                    if (batch != Kind.NONE) end();
                    batch = kind;
                    begin(kind == Kind.SNOW);
                }
                int index = (z - cz + 16) * 32 + x - cx + 16;
                double rightX = TRICKLE_X[index] * 0.5;
                double rightZ = TRICKLE_Z[index] * 0.5;
                double dx = x + 0.5 - cameraX;
                double dz = z + 0.5 - cameraZ;
                float x1 = (float)(dx - rightX), x2 = (float)(dx + rightX);
                float z1 = (float)(dz - rightZ), z2 = (float)(dz + rightZ);
                float y1 = (float)(top - cameraY), y2 = (float)(bottom - cameraY);
                float far = (float)Math.sqrt(dx * dx + dz * dz) / RANGE;
                int packed = light(x, Math.max(surface, cy), z);
                int seedX = x * x * 3121 + x * 45238971;
                int seedZ = z * z * 418711 + z * 13761;
                Random random = new Random(seedX ^ seedZ);
                float u, v1, v2, alpha;
                if (kind == Kind.RAIN) {
                    int tick = (int)(wrap ? ticks & 0x1FFFFL : ticks);
                    int offset = (seedX + seedZ) & 255;
                    float shift = -(tick + offset + partial) / 32.0F * (3 + random.nextFloat()) % 32.0F;
                    u = 0;
                    v1 = bottom * 0.25F + shift;
                    v2 = top * 0.25F + shift;
                    alpha = ((1 - far * far) * 0.5F + 0.5F) * strength;
                } else {
                    float falls = -((wrap ? ticks & 511L : ticks) + partial) / 512.0F;
                    u = (float)(random.nextDouble() + time * 0.01 * (float)random.nextGaussian());
                    float down = (float)(random.nextDouble() + time * (float)random.nextGaussian() * 0.001);
                    v1 = bottom * 0.25F + falls + down;
                    v2 = top * 0.25F + falls + down;
                    alpha = ((1 - far * far) * 0.3F + 0.5F) * strength;
                    int sky = ((packed >>> 16) * 3 + 240) / 4;
                    int torch = ((packed & 65535) * 3 + 240) / 4;
                    packed = sky << 16 | torch;
                }
                vertex(x1, y1, z1, u, v1, alpha, packed);
                vertex(x2, y1, z2, u + 1, v1, alpha, packed);
                vertex(x2, y2, z2, u + 1, v2, alpha, packed);
                vertex(x1, y2, z1, u, v2, alpha, packed);
            }
        }
        if (batch != Kind.NONE) end();
    }
}
