package net.donila.friend.platform;

import java.util.function.Consumer;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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
        // Through 1.21.1 the companion fields were written directly next to vanilla fields.
        return input.read(KEY, CompoundTag.CODEC)
                .or(() -> input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)))
                .orElseGet(CompoundTag::new);
    }

    public static void restoreEquipment(ValueInput input, LivingEntity actor) {
        // Vanilla's equipment data fixer does not visit the mod's custom entity IDs.
        if (input.child(KEY).isPresent() || input.child("equipment").isPresent()) return;
        restore(input, actor, "HandItems", EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
        restore(input, actor, "ArmorItems", EquipmentSlot.FEET, EquipmentSlot.LEGS,
                EquipmentSlot.CHEST, EquipmentSlot.HEAD);
    }

    private static void restore(ValueInput input, LivingEntity actor, String key, EquipmentSlot... slots) {
        int index = 0;
        for (ItemStack stack : input.listOrEmpty(key, ItemStack.OPTIONAL_CODEC)) {
            if (index >= slots.length) break;
            EquipmentSlot slot = slots[index++];
            if (!stack.isEmpty() && actor.getItemBySlot(slot).isEmpty()) actor.setItemSlot(slot, stack);
        }
    }
}
