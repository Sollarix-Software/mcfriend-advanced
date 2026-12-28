package net.donila.friend.task;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class StructureBindings {
    private StructureBindings() {}
    static final boolean HALL_ENTRANCE = false;

    static StructureStart find(ServerLevel world3, BlockPos where, ResourceKey<Structure> which) {
        return world3.structureManager().getStructureWithPieceAt(where, which);
    }

    static StructureStart trials(ServerLevel level, BlockPos pos) {
        return building2(level, pos, "trial_chambers");
    }

    static boolean spawner(BlockState s) { return block(s, "trial_spawner"); }
    static boolean vault(BlockState s) { return block(s, "vault"); }
    static boolean breeze(EntityType<?> type) { return creature(type, "breeze"); }

    static boolean decoration(BlockState s) {
        return block(s, "waxed_copper_bulb")
                || block(s, "waxed_oxidized_copper_bulb")
                || block(s, "waxed_chiseled_copper")
                || block(s, "chiseled_tuff")
                || block(s, "chiseled_tuff_bricks");
    }

    static Boolean active(BlockState s, boolean isTrial) {
        if (!block(s, isTrial ? "trial_spawner" : "vault")) return null;
        return (isTrial ? "active" : "unlocking").equals(state(s));
    }

    /**
     * Structure by its registry name.
     *
     * <p>Needed for the structures that only exist in later versions: the check stays as written
     * and simply finds nothing when the game has no such structure.
     */
    static StructureStart building2(ServerLevel world3, BlockPos where, String name) {
        for (Structure structure : world3.registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            ResourceLocation key = world3.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
            if (key != null && key.getPath().equals(name)) {
                StructureStart s = world3.structureManager().getStructureAt(where, structure);
                if (s.isValid()) {
                    return s;
                }
            }
        }

        return null;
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
