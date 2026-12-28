package net.donila.friend.home;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class Structures {
    public static final String FOREIGN = "чужая постройка";
    public static final String CAVE = "подземелье";
    private static final StructureNames NAMES = new StructureNames(false);

    private Structures() {
    }

    public static Set<String> name() { return NAMES.keys(); }

    public static boolean know(ResourceLocation name) {
        return "minecraft".equals(name.getNamespace()) && NAMES.knows(name.getPath());
    }

    public static StructureStart setDown2(ServerLevel world3, ResourceLocation name, BlockPos where) {
        Registry<Structure> registryRef = world3.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure building2 = (Structure)registryRef.get(name);
        if (building2 == null) {
            return null;
        }

        ChunkGenerator generator = world3.getChunkSource().getGenerator();
        StructureStart began = building2.generate(
            world3.registryAccess(),
            generator,
            generator.getBiomeSource(),
            world3.getChunkSource().randomState(),
            world3.getStructureManager(),
            world3.getSeed(),
            new ChunkPos(where),
            0,
            world3,
            biome -> true
        );
        if (!began.isValid()) {
            return null;
        }

        BoundingBox frameBox = began.getBoundingBox();
        ChunkPos offFrom = new ChunkPos(frameBox.minX() >> 4, frameBox.minZ() >> 4);
        ChunkPos to = new ChunkPos(frameBox.maxX() >> 4, frameBox.maxZ() >> 4);
        long domestic = began.getChunkPos().toLong();
        ChunkPos.rangeClosed(offFrom, to)
            .forEach(
                piece3 -> {
                    began.placeInChunk(
                        world3,
                        world3.structureManager(),
                        generator,
                        world3.getRandom(),
                        new BoundingBox(piece3.getMinBlockX(), world3.getMinBuildHeight(), piece3.getMinBlockZ(), piece3.getMaxBlockX(), world3.getMaxBuildHeight(), piece3.getMaxBlockZ()),
                        piece3
                    );
                    world3.getChunk(piece3.x, piece3.z).addReferenceForStructure(building2, domestic);
                }
            );
        world3.getChunk(began.getChunkPos().x, began.getChunkPos().z).setStartForStructure(building2, began);
        return began;
    }

    public static Set<String> mark2() { return NAMES.marks(); }

    public static boolean existsParts(ServerLevel world3, BlockPos where) {
        for (Structure building2 : world3.structureManager().getAllStructuresAt(where).keySet()) {
            StructureStart began = world3.structureManager().getStructureWithPieceAt(where, building2);
            if (began != null && began.isValid()) {
                return true;
            }
        }

        return false;
    }

    public static Structures.Building which(ServerLevel world3, BlockPos where) {
        Registry<Structure> registryRef = world3.registryAccess().registryOrThrow(Registries.STRUCTURE);

        for (Structure building2 : world3.structureManager().getAllStructuresAt(where).keySet()) {
            StructureStart began = world3.structureManager().getStructureWithPieceAt(where, building2);
            if (began != null && began.isValid()) {
                ResourceLocation name = registryRef.getKey(building2);
                String path = name != null && "minecraft".equals(name.getNamespace()) ? name.getPath() : null;
                return NAMES.building(path, name == null ? "?" : name.toString(), parts2(began, where));
            }
        }

        return seedbed(world3, where) ? new Structures.Building("подземелье", null, "") : null;
    }

    public static boolean byVillage(ServerLevel world3, BlockPos where, int block) {
        Registry<Structure> registryRef = world3.registryAccess().registryOrThrow(Registries.STRUCTURE);
        int cx = where.getX() >> 4;
        int cz = where.getZ() >> 4;
        return StructureSurvey.byVillage(where.getX(), where.getZ(), block, (dx, dz, bounds) -> {
            if (world3.hasChunk(cx + dx, cz + dz)) {
                for (StructureStart began : world3.structureManager()
                    .startsForStructure(new ChunkPos(cx + dx, cz + dz), building2 -> village(registryRef, building2))) {
                    if (began.isValid()) {
                        for (StructurePiece piece3 : began.getPieces()) {
                            BoundingBox r2 = piece3.getBoundingBox();
                            if (bounds.close(r2.minX(), r2.minZ(), r2.maxX(), r2.maxZ())) {
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        });
    }

    private static boolean village(Registry<Structure> registryRef, Structure building2) {
        ResourceLocation name = registryRef.getKey(building2);
        return name != null && "minecraft".equals(name.getNamespace()) && NAMES.village(name.getPath());
    }

    private static String parts2(StructureStart began, BlockPos where) {
        for (StructurePiece piece3 : began.getPieces()) {
            if (piece3.getBoundingBox().isInside(where)) {
                if (piece3 instanceof PoolElementStructurePiece from) {
                    String s = from.getElement().toString();
                    return StructureSurvey.part(s);
                }

                return piece3.getClass().getSimpleName();
            }
        }

        return "";
    }

    private static boolean seedbed(ServerLevel world3, BlockPos where) {
        MutableBlockPos p = new MutableBlockPos();

        return StructureSurvey.seedbed(where.getX(), where.getY(), where.getZ(), (x, y, z) -> {
            p.set(x, y, z);
            return world3.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null
                && world3.getBlockState(p).is(Blocks.SPAWNER);
        });
    }

    public record Building(String mark, String group, String parts2) {
        public Set<String> mark2() {
            return StructureNames.marks(mark, group);
        }
    }
}
