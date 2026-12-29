package net.donila.friend.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;

final class WorldDraw {
    private WorldDraw() {}

    static void afterEntities(Consumer<LevelSubmits> action) {
        WorldRenderEvents.AFTER_ENTITIES.register(frame -> {
            if (frame.matrices() != null && frame.consumers() != null)
                action.accept(new LevelSubmits(frame.matrices(), frame.consumers()));
        });
    }

    static VertexConsumer lines(LevelSubmits frame) { return frame.buffers().getBuffer(RenderTypes.lines()); }
    static VertexConsumer quads(LevelSubmits frame) { return frame.buffers().getBuffer(RenderTypes.debugQuads()); }
    static void width(VertexConsumer vertex, float width) { vertex.setLineWidth(width); }
}
