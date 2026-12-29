package net.donila.friend.client.mixin;

import java.util.List;
import java.util.function.Consumer;
import net.donila.friend.client.LevelSubmits;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LevelRenderState.class)
abstract class WorldBatch implements LevelSubmits.Batch {
    @Unique private List<Consumer<LevelSubmits.Draw>> mcfriend$commands = List.of();

    public void mcfriend$setCommands(List<Consumer<LevelSubmits.Draw>> commands) { mcfriend$commands = commands; }
    public List<Consumer<LevelSubmits.Draw>> mcfriend$commands() { return mcfriend$commands; }
}
