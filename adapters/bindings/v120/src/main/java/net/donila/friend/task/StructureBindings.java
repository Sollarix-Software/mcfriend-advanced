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

    static StructureStart trials(ServerLevel level, BlockPos pos) {
        // Only inspect structure references in the current chunk, not the entire registry.
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Structure structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
            var key = structures.getResourceKey(structure).orElse(null);
            if (key == null || !"trial_chambers".equals(key.location().getPath())
                    || !TrialContent.provider(key.location().getNamespace())) continue;
            // The structure bounding box includes gaps between rooms.
            StructureStart start = Buildings.building2(level, pos, key);
            if (start != null) return start;
        }
        return null;
    }

    static boolean nativeTrials() { return false; }
}
