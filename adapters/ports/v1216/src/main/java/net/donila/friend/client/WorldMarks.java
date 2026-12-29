package net.donila.friend.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draw debug geometry while the world render callback owns the vertex consumers. */
public final class WorldMarks {
    private static LevelSubmits frame;
    private WorldMarks() {}

    public static void register() {
        WorldDraw.afterEntities(active -> {
            LevelSubmits previous = frame;
            frame = active;
            try {
                Vec3 camera = active.camera().position();
                ChiselRenderer.render(camera);
                EyesDebugRenderer.render(camera);
                PathDebugRenderer.render(camera);
                BoxRenderer.render(camera);
                RouteDebugRenderer.render(camera);
                PlacedRenderer.render(camera);
            } finally {
                frame = previous;
            }
        });
    }

    static int color(float r, float g, float b, float a) { return ARGB.colorFromFloat(a, r, g, b); }

    private static Vec3 corner(AABB box, int index) {
        return new Vec3((index & 1) == 0 ? box.minX : box.maxX, (index & 2) == 0 ? box.minY : box.maxY,
                        (index & 4) == 0 ? box.minZ : box.maxZ);
    }

    private static final int[] FACES = {
        0, 4, 6, 2, 1, 3, 7, 5, 0, 1, 5, 4, 2, 6, 7, 3, 0, 2, 3, 1, 4, 5, 7, 6
    };

    static void fill(AABB box, float r, float g, float b, float a) {
        var brush = WorldDraw.quads(frame);
        var pose = frame.poseStack().last();
        Vec3 eye = frame.camera().position();
        for (int index : FACES) {
            Vec3 v = corner(box, index).subtract(eye);
            brush.addVertex(pose, (float)v.x, (float)v.y, (float)v.z).setColor(r, g, b, a);
        }
    }

    private static final int[] EDGES = {
        0,1, 2,3, 4,5, 6,7, 0,2, 1,3, 4,6, 5,7, 0,4, 1,5, 2,6, 3,7
    };

    static void outline(AABB box, float[] rgb) {
        int color = color(rgb[0], rgb[1], rgb[2], 1);
        for (int i = 0; i < EDGES.length; i += 2)
            line(corner(box, EDGES[i]), corner(box, EDGES[i + 1]), color, 3);
    }

    static void strip(List<Vec3> path, int color, float width) {
        for (int i = 1; i < path.size(); i++) line(path.get(i - 1), path.get(i), color, width);
    }

    static void line(Vec3 from, Vec3 to, int color, float width) {
        if (from.distanceToSqr(to) <= 1e-12) return;
        var pose = frame.poseStack().last();
        var brush = WorldDraw.lines(frame);
        Vec3 normal = to.subtract(from).normalize();
        Vec3 eye = frame.camera().position();
        for (Vec3 point : List.of(from, to)) {
            Vec3 v = point.subtract(eye);
            var vertex = brush.addVertex(pose, (float)v.x, (float)v.y, (float)v.z).setColor(color)
                .setNormal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
            WorldDraw.width(vertex, width);
        }
    }

    static void label(String label, double x, double y, double z, int color) {
        label(label, x, y, z, color, 0.025F);
    }

    static void label(String label, double x, double y, double z, int color, float scale) {
        var stack = frame.poseStack();
        var font = Minecraft.getInstance().font;
        var eye = frame.camera().position();
        stack.pushPose();
        try {
            stack.translate(x - eye.x, y - eye.y, z - eye.z);
            stack.mulPose(frame.camera().rotation());
            stack.scale(scale, -scale, scale);
            font.drawInBatch(label, -font.width(label) / 2F, 0, color, false, stack.last().pose(),
                frame.buffers(), Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        } finally {
            stack.popPose();
        }
    }
}
