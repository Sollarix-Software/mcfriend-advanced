package net.donila.friend.client;

import net.donila.friend.entity.EarStyle;

/** Per-model scratch. Every rotation is recomputed for the current wearer. */
final class EarMotion {
    private static final float RAD = (float) Math.PI / 180F;
    static final int PARTS = (EarStyle.COUNT - EarStyle.CLASSIC) * 2;
    float pitch, yaw, roll;

    static int shape(int index) { return index / 2 + EarStyle.CLASSIC; }
    static int side(int index) { return (index & 1) == 0 ? -1 : 1; }
    static String name(int index) { return (side(index) == 1 ? "left_ear_" : "right_ear_") + shape(index); }

    static int selected(int style, int skin) {
        int shape = EarStyle.shape(style);
        if (shape != EarStyle.AUTO) return shape;
        switch (skin) {
            case 1: return EarStyle.TUFTED;
            case 2: return EarStyle.FLUFFY;
            case 4: return EarStyle.LARGE;
            default: return EarStyle.CLASSIC;
        }
    }

    interface Box {
        void add(int u, int v, float x, float y, float z, float w, float h, float d, float grow);

        default void add(int u, int v, float x, float y, float z, float w, float h, float d) {
            add(u, v, x, y, z, w, h, d, 0F);
        }
    }

    /**
     * A zero-depth cube draws two coincident faces with different UVs on a two-sided player skin.
     * Fit the whole cube net inside the pink texel, then inflate the geometry only. The front sits
     * 1/8 model unit above the fur and the back is buried inside the same ear segment.
     */
    private static void inset(Box box, int pink, float center, float top, float furZ, float width, float height) {
        float grow = (width - .25F) * .5F;
        box.add(pink, 9, center - .125F, top + grow, furZ - .125F + grow,
            .25F, height - 2F * grow, .1875F, grow);
    }

    /** Sample the two sides of the head and the matching inner-ear pixel on the 64x64 skin. */
    static void bake(int index, Box box) {
        int shape = shape(index);
        int side = side(index);
        int u = side < 0 ? 1 : 16;
        int pink = side < 0 ? 41 : 46;
        boolean bent = shape == EarStyle.BENT && side == 1;
        boolean notch = shape == EarStyle.NOTCHED && side == -1;
        float half = shape == EarStyle.SMALL ? 1.05F : shape == EarStyle.LARGE ? 1.65F : 1.4F;
        float base = shape == EarStyle.LARGE ? 2.45F : 1.8F;
        float y = .4F - base;
        box.add(u, 8, -half, y, -.95F, half * 2F, base, 1.9F);
        inset(box, pink, 0F, y + .14F, -.95F, 1F, 1F);
        if (shape == EarStyle.SMALL) return;
        if (shape == EarStyle.FOLDED || bent) {
            box.add(u, 9, -1.02F, y - .55F, -1.75F, 2.04F, .75F, 2.04F);
            box.add(u, 8, -.68F, y - .15F, -1.95F, 1.36F, .96F, .65F);
            return;
        }
        float rise = shape == EarStyle.LARGE ? 1.5F : 1F;
        float center = side * .24F;
        box.add(u, 9, center - (notch ? .22F : .99F), y - rise, -.78F,
            notch ? 1.21F : 1.98F, rise, 1.56F);
        if (!notch) inset(box, pink, center, y - .92F, -.78F, .8F, .84F);
        box.add(u, 8, side * .48F - .54F, y - rise - .8F, -.63F, 1.08F, .8F, 1.26F);
        if (shape == EarStyle.TUFTED) {
            box.add(u, 9, side * .72F - .28F, y - rise - 1.9F, -.2F, .56F, 1.16F, .56F);
            box.add(u, 9, side - .24F, y - rise - 1.42F, -.08F, .48F, .7F, .48F);
        } else if (shape == EarStyle.FLUFFY) {
            box.add(u, 8, side * 1.32F - .48F, -.94F, -.8F, .96F, 1.16F, 1.6F);
            box.add(u, 9, side * 1.21F - .36F, -1.96F, -.62F, .72F, .91F, 1.24F);
            box.add(u, 8, side * -.86F - .28F, -1.1F, -1.13F, .56F, 1.1F, .42F);
        }
    }

    void pose(int index, int style, int expression, float age) {
        int side = side(index);
        float forward = 0F, turn = 11F, spread = 8F;
        if (shape(index) == EarStyle.FOLDED) forward = 29F;
        if (EarStyle.moving(style)) {
            float phase = age + (side > 0 ? 17F : 0F);
            float twitch = Math.max(0F, (float) Math.sin(.052F * phase) - .974F) * 360F;
            turn += twitch;
            forward += 2.4F * (float) Math.sin(.12F * phase);
            switch (expression) {
                case EarStyle.JOY:
                    // Both perk up together, then flick a little out of sync.
                    spread -= 7F + 5F * (float) Math.sin(.58F * age + .5F * side);
                    forward += 5F * (float) Math.sin(.29F * age);
                    turn -= 7F;
                    break;
                case EarStyle.ALERT: spread -= 10F; forward += 8F; break;
                case EarStyle.INTEREST: forward += 19F; turn -= 9F; break;
                case EarStyle.FEAR: forward -= 52F; spread += 43F; break;
                case EarStyle.ANGRY: forward -= 31F; turn += 44F; break;
                case EarStyle.SAD:
                    spread += 44F + 4F * (float) Math.sin(.09F * age);
                    forward -= 12F;
                    turn -= twitch;
                    break;
                case EarStyle.SHY:
                    spread += side > 0 ? 34F : 8F;
                    forward -= side > 0 ? 16F : 5F;
                    break;
                case EarStyle.PET:
                    forward -= 36F + 7F * (float) Math.sin(.32F * age);
                    spread += 25F;
                    break;
                case EarStyle.SLEEP: forward -= 24F; spread += 31F; break;
                case EarStyle.NIGHTMARE:
                    forward -= 39F;
                    spread += 36F + 6F * (float) Math.sin(phase * 1.3F);
                    break;
                case EarStyle.RAIN: turn += 16F * (float) Math.sin(phase * 1.5F); break;
                case EarStyle.LEFT: case EarStyle.RIGHT:
                    if ((expression == EarStyle.LEFT) == (side > 0)) turn += 56F;
                    else turn -= 23F;
                    break;
                default: break;
            }
        }
        pitch = forward * RAD;
        yaw = -side * turn * RAD;
        roll = side * spread * RAD;
    }
}
