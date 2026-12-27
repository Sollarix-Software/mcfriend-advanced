package net.donila.friend.platform;

import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keep the full Walker/Borya state in one payload, separate from vanilla mob fields. */
public final class FabricPortEntitySave {
    private static final String KEY = "mcfriend:state";

    private FabricPortEntitySave() {}

    public static CompoundTag snapshot(Entity entity) {
        try (var problems = new ProblemReporter.ScopedCollector(entity.problemPath(), com.mojang.logging.LogUtils.getLogger())) {
            var output = TagValueOutput.createWithContext(problems, entity.registryAccess());
            entity.saveWithoutId(output);
            return output.buildResult();
        }
    }

    public static CompoundTag spawner(SpawnerBlockEntity spawner) {
        var level = spawner.getLevel();
        if (level == null) return new CompoundTag();
        try (var problems = new ProblemReporter.ScopedCollector(com.mojang.logging.LogUtils.getLogger())) {
            var output = TagValueOutput.createWithContext(problems, level.registryAccess());
            spawner.getSpawner().save(output);
            return output.buildResult();
        }
    }

    public static void write(ValueOutput output, Consumer<CompoundTag> writer) {
        CompoundTag tag = new CompoundTag();
        writer.accept(tag);
        output.store(KEY, CompoundTag.CODEC, tag);
    }

    public static CompoundTag read(ValueInput input) {
        return input.read(KEY, CompoundTag.CODEC).orElseGet(CompoundTag::new);
    }
}
