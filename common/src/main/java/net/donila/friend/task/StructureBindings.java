package net.donila.friend.task;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class StructureBindings {
    private StructureBindings() {}

    static StructureStart find(ServerLevel world3, BlockPos where, ResourceKey<Structure> which) {
        return world3.structureManager().getStructureWithPieceAt(where, h -> h.is(which));
    }

    static StructureStart trials(ServerLevel level, BlockPos pos) {
        return Buildings.building2(level, pos, BuiltinStructures.TRIAL_CHAMBERS);
    }

    static boolean nativeTrials() { return true; }
}
