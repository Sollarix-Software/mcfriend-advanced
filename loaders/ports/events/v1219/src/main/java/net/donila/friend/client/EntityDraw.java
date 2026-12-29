package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public final class EntityDraw {
    private EntityDraw() {}

    private static final java.util.List<Consumer<LevelSubmits>> listeners = new java.util.ArrayList<>();

    static void afterEntities(Consumer<LevelSubmits> action) {
        listeners.add(action);
    }

    public static void draw(PoseStack stack) {
        var frame = new LevelSubmits(stack, Minecraft.getInstance().renderBuffers().bufferSource());
        float previous = com.mojang.blaze3d.systems.RenderSystem.getShaderLineWidth();
        try {
            for (var listener : listeners) listener.accept(frame);
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.lineWidth(previous);
        }
    }

}
