package net.donila.friend.task;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

final class StructureBindings {
    private StructureBindings() {}

    static StructureStart find(ServerLevel world3, BlockPos where, ResourceKey<Structure> which) {
        return world3.structureManager().getStructureWithPieceAt(where, which);
    }

    static java.util.stream.Stream<ResourceKey<Structure>> candidates(ServerLevel level, BlockPos pos) {
        // Only inspect structure references in the current chunk.
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return level.structureManager().getAllStructuresAt(pos).keySet().stream()
            .map(structures::getResourceKey).flatMap(java.util.Optional::stream);
    }

    static boolean nativeTrials() { return false; }
}
