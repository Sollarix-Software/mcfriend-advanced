package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.platform.Client;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;

/** Store draw commands on the state for their own frame, across the two render threads. */
public record LevelSubmits(ClientLevel world, Camera camera, LevelRenderer levelRenderer,
                           List<Consumer<Draw>> commands) implements Client.WorldRender {
    private static final List<Consumer<LevelSubmits>> listeners = new ArrayList<>();

    public record Draw(PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {}

    public interface Batch {
        void mcfriend$setCommands(List<Consumer<Draw>> commands);
        List<Consumer<Draw>> mcfriend$commands();
    }

    public static void register(Consumer<? super LevelSubmits> action) { listeners.add(action::accept); }
    public void submit(Consumer<Draw> action) { commands.add(action); }

    public static void extract(ClientLevel world, Camera camera, LevelRenderer renderer, LevelRenderState state) {
        var frame = new LevelSubmits(world, camera, renderer, new ArrayList<>());
        if (world != null) {
            for (var listener : listeners) listener.accept(frame);
        }
        ((Batch) (Object) state).mcfriend$setCommands(List.copyOf(frame.commands));
    }

    public static void draw(LevelRenderState state, PoseStack stack, SubmitNodeCollector collector) {
        var frame = new Draw(stack, collector);
        for (var command : ((Batch) (Object) state).mcfriend$commands()) command.accept(frame);
    }
}
