package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.debug.PathReport;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class PathDebugRenderer {
    private static final Map<Integer, PathReport> REPORTS = new HashMap<>();
    private static boolean enabled = false;

    private PathDebugRenderer() {
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void accept(PathReport report) {
        REPORTS.put(report.entityId(), report);
    }

    public static void forget() {
        REPORTS.clear();
    }

    public static void render(net.minecraft.world.phys.Vec3 camera) {
        if (enabled && !REPORTS.isEmpty()) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {

                for (Entry<Integer, PathReport> entry : REPORTS.entrySet()) {
                    Entity friend = client.level.getEntity(entry.getKey());
                    if (friend != null) {
                        PathReport report = entry.getValue();
                        labels(report);
                        Vec3 from = friend.position().add(0.0, 0.6, 0.0);
                        boxes(report);
                        route(report, from);
                        attempt(report, from);
                    }
                }
            }
        }
    }

    private static void boxes(PathReport report) {
        for (BlockPos pos : report.rejected()) {
            WorldMarks.fill(new AABB(pos).inflate(0.004), 1.0F, 0.15F, 0.15F, 0.4F);
        }

        for (BlockPos pos : report.queued()) {
            WorldMarks.fill(new AABB(pos).inflate(0.004), 1.0F, 0.9F, 0.2F, 0.3F);
        }

        if (report.target() != null) {
            WorldMarks.fill(new AABB(report.target()).inflate(0.02), 0.2F, 1.0F, 0.35F, 0.55F);
        }
    }

    private static void route(PathReport report, Vec3 from) {
        List<BlockPos> points = report.route();
        if (points.isEmpty()) {
            if (report.target() != null) {
                strip(List.of(from, Vec3.atCenterOf(report.target())), 0.2F, 1.0F, 0.35F);
            }
        } else {
            List<Vec3> line = new ArrayList<>();
            line.add(from);

            for (BlockPos pos : points) {
                line.add(step(pos));
            }

            strip(line, 0.2F, 1.0F, 0.35F);

            for (int i = 0; i < points.size(); i++) {
                boolean passed = i < report.nextNode();
                WorldMarks.fill(box(points.get(i)), 0.2F, 1.0F, 0.35F, passed ? 0.15F : 0.45F);
            }
        }
    }

    private static void attempt(PathReport report, Vec3 from) {
        List<BlockPos> points = report.attempt();
        if (!points.isEmpty()) {
            List<Vec3> line = new ArrayList<>();
            line.add(from);

            for (BlockPos pos : points) {
                line.add(step(pos));
            }

            strip(line, 1.0F, 0.45F, 0.05F);
            WorldMarks.fill(box(points.get(points.size() - 1)).deflate(0.28), 1.0F, 0.25F, 0.05F, 0.85F);
        }
    }

    private static Vec3 step(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5);
    }

    private static AABB box(BlockPos pos) {
        return new AABB(pos.getX() + 0.25, pos.getY() + 0.02, pos.getZ() + 0.25, pos.getX() + 0.75, pos.getY() + 0.1, pos.getZ() + 0.75);
    }

    private static void strip(List<Vec3> points, float r, float g, float b) {
        WorldMarks.strip(points, WorldMarks.color(r, g, b, 0.9F), 2.5F);
    }

    private static void labels(PathReport report) {
        if (report.target() != null) {
            text(Language.tr("ЦЕЛЬ"), report.target(), -13369515);
        }

        for (BlockPos pos : report.rejected()) {
            text(Language.tr("НЕТ ПУТИ"), pos, -48060);
        }

        for (BlockPos pos : report.queued()) {
            text(Language.tr("в очереди"), pos, -8909);
        }
    }

    private static void text(String label, BlockPos pos, int color) {
        WorldMarks.label(label, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, color);
    }
}
