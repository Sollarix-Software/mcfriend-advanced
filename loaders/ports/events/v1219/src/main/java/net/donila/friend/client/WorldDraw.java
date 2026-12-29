package net.donila.friend.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.minecraft.client.renderer.RenderType;

public final class WorldDraw {
    private WorldDraw() {}

    static void afterEntities(Consumer<LevelSubmits> action) {
        EntityDraw.afterEntities(action);
    }

    static VertexConsumer lines(LevelSubmits frame) { return frame.buffers().getBuffer(RenderType.lines()); }
    static VertexConsumer quads(LevelSubmits frame) { return frame.buffers().getBuffer(RenderType.debugQuads()); }
    static void width(VertexConsumer vertex, float width) { com.mojang.blaze3d.systems.RenderSystem.lineWidth(width); }
}
