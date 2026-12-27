package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.platform.Client;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;

/** Bind each batch to the frame that supplied its world and camera. */
public record LevelSubmits(LevelExtractionContext context, List<Consumer<LevelSubmitContext>> commands)
        implements Client.WorldRender {
    public static void register(Consumer<Client.WorldRender> extract) {
        RenderStateDataKey<List<Consumer<LevelSubmitContext>>> key = RenderStateDataKey.create();
        LevelRenderEvents.END_EXTRACTION.register(frame -> {
            var commands = new ArrayList<Consumer<LevelSubmitContext>>();
            extract.accept(new LevelSubmits(frame, commands));
            ((FabricRenderState) (Object) frame.levelState()).setData(key, List.copyOf(commands));
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(frame -> {
            var commands = ((FabricRenderState) (Object) frame.levelState()).getData(key);
            if (commands != null) commands.forEach(command -> command.accept(frame));
        });
    }

    public ClientLevel world() { return context.level(); }
    public Camera camera() { return context.camera(); }
    public void submit(Consumer<LevelSubmitContext> command) { commands.add(command); }
}
