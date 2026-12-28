package net.donila.friend.task;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class StructureBindings {
    private StructureBindings() {}
    static final boolean HALL_ENTRANCE = true;

    static StructureStart find(ServerLevel world3, BlockPos where, ResourceKey<Structure> which) {
        return world3.structureManager().getStructureWithPieceAt(where, h -> h.is(which));
    }

    static StructureStart trials(ServerLevel level, BlockPos pos) {
        return Buildings.building2(level, pos, BuiltinStructures.TRIAL_CHAMBERS);
    }

    static boolean spawner(BlockState s) { return s.is(Blocks.TRIAL_SPAWNER); }
    static boolean vault(BlockState s) { return s.is(Blocks.VAULT); }
    static boolean breeze(EntityType<?> type) { return type == EntityType.BREEZE; }

    static boolean decoration(BlockState s) {
        return s.is(Blocks.WAXED_COPPER_BULB)
                || s.is(Blocks.WAXED_OXIDIZED_COPPER_BULB)
                || s.is(Blocks.WAXED_CHISELED_COPPER)
                || s.is(Blocks.CHISELED_TUFF)
                || s.is(Blocks.CHISELED_TUFF_BRICKS);
    }

    static Boolean active(BlockState s, boolean isTrial) {
        if (isTrial && s.is(Blocks.TRIAL_SPAWNER)) return s.getValue(TrialSpawnerBlock.STATE) == TrialSpawnerState.ACTIVE;
        if (!isTrial && s.is(Blocks.VAULT)) return s.getValue(VaultBlock.STATE) == VaultState.UNLOCKING;
        return null;
    }
}
