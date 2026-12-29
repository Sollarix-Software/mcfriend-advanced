package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.platform.Client;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;

public final class WorldDraw {
    private static final List<Consumer<Client.WorldRender>> listeners = new ArrayList<>();
    private WorldDraw() {}

    public static void register(Consumer<Client.WorldRender> callback) { listeners.add(callback); }

    public static void draw(PoseStack matrices, MultiBufferSource buffers, Camera camera) {
        var frame = new Frame(matrices, buffers, camera, Minecraft.getInstance().level);
        for (var listener : listeners) listener.accept(frame);
    }

    private record Frame(PoseStack matrixStack, MultiBufferSource consumers, Camera camera,
                         ClientLevel world) implements Client.WorldRender {}
}
