package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.debug.BoxReport;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class BoxRenderer {
    private static final float[] EDGE = new float[]{1.0F, 0.82F, 0.15F};
    private static final float[] FIRST = new float[]{0.35F, 0.85F, 1.0F};
    private static final float[] SECOND = new float[]{1.0F, 0.45F, 0.35F};
    private static final double FAR = 192.0;
    private static BoxReport shown = BoxReport.none();

    private BoxRenderer() {
    }

    public static void accept(BoxReport report) {
        shown = report;
    }

    public static void forget() {
        shown = BoxReport.none();
    }

    public static void render(net.minecraft.world.phys.Vec3 camera) {
        BoxReport box = shown;
        if (box.hasA() || box.hasB()) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                if (box.hasA() && box.hasB()) {
                    AABB whole = whole(box.a(), box.b());
                    if (whole.getCenter().distanceTo(camera) < 192.0) {
                        WorldMarks.fill(whole.deflate(0.01), EDGE[0], EDGE[1], EDGE[2], 0.06F);
                    }
                }

                if (box.hasA()) {
                    WorldMarks.fill(new AABB(box.a()).inflate(0.01), FIRST[0], FIRST[1], FIRST[2], 0.55F);
                }

                if (box.hasB()) {
                    WorldMarks.fill(new AABB(box.b()).inflate(0.01), SECOND[0], SECOND[1], SECOND[2], 0.55F);
                }

                if (box.hasA() && box.hasB()) WorldMarks.outline(whole(box.a(), box.b()), EDGE);
            }
        }
    }

    private static AABB whole(BlockPos a, BlockPos b) {
        return new AABB(
            Math.min(a.getX(), b.getX()),
            Math.min(a.getY(), b.getY()),
            Math.min(a.getZ(), b.getZ()),
            Math.max(a.getX(), b.getX()) + 1.0,
            Math.max(a.getY(), b.getY()) + 1.0,
            Math.max(a.getZ(), b.getZ()) + 1.0
        );
    }
}
