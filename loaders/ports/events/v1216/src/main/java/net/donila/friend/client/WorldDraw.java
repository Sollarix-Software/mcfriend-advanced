package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

public final class WorldDraw {
    private static final List<Consumer<LevelSubmits>> listeners = new ArrayList<>();
    private WorldDraw() {}

    static void afterEntities(Consumer<LevelSubmits> action) { listeners.add(action); }
    public static void draw(PoseStack matrices, MultiBufferSource buffers, Camera camera) {
        var frame = new LevelSubmits(matrices, buffers);
        float previous = com.mojang.blaze3d.systems.RenderSystem.getShaderLineWidth();
        try {
            for (var listener : listeners) listener.accept(frame);
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.lineWidth(previous);
        }
    }

    static VertexConsumer lines(LevelSubmits frame) { return frame.buffers().getBuffer(RenderType.lines()); }
    static VertexConsumer quads(LevelSubmits frame) { return frame.buffers().getBuffer(RenderType.debugQuads()); }
    static void width(VertexConsumer vertex, float width) { com.mojang.blaze3d.systems.RenderSystem.lineWidth(width); }
}
