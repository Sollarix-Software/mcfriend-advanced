package net.donila.friend.client;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Read entities during extraction. Only the resulting markings cross into rendering. */
public final class WorldMarks {
    private WorldMarks() {}

    public static void register() {
        LevelRenderEvents.END_EXTRACTION.register(context -> {
            var marks = new SimpleGizmoCollector();
            try (var scope = Gizmos.withCollector(marks)) {
                Vec3 camera = context.camera().position();
                ChiselRenderer.render(camera);
                EyesDebugRenderer.render(camera);
                PathDebugRenderer.render(camera);
                BoxRenderer.render(camera);
                RouteDebugRenderer.render(camera);
                PlacedRenderer.render(camera);
            }
            if (!marks.getGizmos().isEmpty()) context.levelRenderer().addMainThreadGizmos(marks.drainGizmos());
        });
    }

    static int color(float r, float g, float b, float a) {
        return ARGB.colorFromFloat(a, r, g, b);
    }

    static void fill(AABB box, float r, float g, float b, float a) {
        Gizmos.cuboid(box, GizmoStyle.fill(color(r, g, b, a)));
    }

    static void outline(AABB box, float[] rgb) {
        Gizmos.cuboid(box, GizmoStyle.stroke(color(rgb[0], rgb[1], rgb[2], 1), 3)).setAlwaysOnTop();
    }

    static void strip(List<Vec3> path, int color, float width) {
        for (int i = 1; i < path.size(); i++) {
            Vec3 from = path.get(i - 1), to = path.get(i);
            if (from.distanceToSqr(to) > 1e-12) Gizmos.line(from, to, color, width);
        }
    }

    static void label(String label, double x, double y, double z, int color) {
        label(label, x, y, z, color, TextGizmo.Style.DEFAULT_SCALE);
    }

    static void label(String label, double x, double y, double z, int color, float scale) {
        Gizmos.billboardText(label, new Vec3(x, y, z), TextGizmo.Style.forColorAndCentered(color).withScale(scale));
    }
}
