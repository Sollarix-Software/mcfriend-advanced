package net.donila.friend.task;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class StructureBindings {
    private StructureBindings() {}

    static StructureStart find(ServerLevel world3, BlockPos where, ResourceKey<Structure> which) {
        return world3.structureManager().getStructureWithPieceAt(where, which);
    }

    static StructureStart trials(ServerLevel level, BlockPos pos) {
        // Only inspect structure references in the current chunk, not the entire registry.
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Structure structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
            ResourceLocation key = structures.getKey(structure);
            if (key == null || !key.getPath().equals("trial_chambers")) continue;
            StructureStart start = level.structureManager().getStructureAt(pos, structure);
            if (start.isValid()) return start;
        }
        return null;
    }

    static boolean spawner(BlockState s) { return block(s, "trial_spawner"); }
    static boolean vault(BlockState s) { return block(s, "vault"); }
    static boolean breeze(EntityType<?> type) { return creature(type, "breeze"); }

    static boolean trialNamespace(String namespace) {
        // Trial chambers on this version are supplied by backport mods.
        return true;
    }

    static Boolean active(BlockState s, boolean isTrial) {
        if (!block(s, isTrial ? "trial_spawner" : "vault")) return null;
        return (isTrial ? "active" : "unlocking").equals(state(s));
    }

    /** True when the block is the one with this registry name. */
    static boolean block(BlockState state, String name) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals(name);
    }

    /** True when the entity is the one with this registry name. */
    static boolean creature(EntityType<?> type, String name) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().equals(name);
    }

    /**
     * Value of the block's {@code state} property, or {@code null} when the block has none.
     *
     * <p>Blocks with a multi-step state (trial spawner, vault) describe it as a string property
     * named {@code state}, so tracking works without knowing the block class.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static String state(BlockState state) {
        for (Property propertyValue : state.getProperties()) {
            if (propertyValue.getName().equals("state")) {
                return String.valueOf(state.getValue(propertyValue));
            }
        }

        return null;
    }
}
