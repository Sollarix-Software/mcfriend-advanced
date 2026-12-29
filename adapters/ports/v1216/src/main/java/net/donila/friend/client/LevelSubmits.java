package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.donila.friend.platform.Client;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;

/** The world draw callback in 1.21 still owns the live matrix stack and buffers. */
public record LevelSubmits(PoseStack poseStack, MultiBufferSource buffers) implements Client.WorldRender {
    public static void register(Consumer<Client.WorldRender> draw) {
        WorldDraw.afterEntities(draw::accept);
    }

    public static void width(VertexConsumer vertex, float width) { WorldDraw.width(vertex, width); }

    public ClientLevel world() { return Minecraft.getInstance().level; }
    public Camera camera() { return Minecraft.getInstance().gameRenderer.getMainCamera(); }
    public void submit(Consumer<LevelSubmits> draw) { draw.accept(this); }
}
