package net.donila.friend.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.RenderType;

final class WorldDraw {
    private WorldDraw() {}

    static void afterEntities(Consumer<LevelSubmits> action) {
        WorldRenderEvents.AFTER_ENTITIES.register(frame -> {
            if (frame.matrices() == null || frame.consumers() == null) return;
            float previous = RenderSystem.getShaderLineWidth();
            try {
                action.accept(new LevelSubmits(frame.matrices(), frame.consumers()));
            } finally {
                RenderSystem.lineWidth(previous);
            }
        });
    }

    static VertexConsumer lines(LevelSubmits frame) { return frame.buffers().getBuffer(RenderType.lines()); }
    static VertexConsumer quads(LevelSubmits frame) { return frame.buffers().getBuffer(RenderType.debugQuads()); }
    static void width(VertexConsumer vertex, float width) { RenderSystem.lineWidth(width); }
}
