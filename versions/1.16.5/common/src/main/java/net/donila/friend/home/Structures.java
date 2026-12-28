/*
 * Decompiled with CFR 0.152, ported to 1.16.5 (StructureFeature API).
 * Логика поиска/классификации построек сохранена; ID структур — 1.16.5.
 */
package net.donila.friend.home;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.feature.StructureFeature;

public final class Structures {
    public static final String FOREIGN = "чужая постройка";
    public static final String CAVE = "подземелье";
    private static final StructureNames NAMES = new StructureNames(true);

    private Structures() {
    }

    public static Set<String> name() { return NAMES.keys(); }

    public static boolean know(Identifier name) {
        return "minecraft".equals(name.getNamespace()) && NAMES.knows(name.getPath());
    }

    // 1.16.5: программная постановка структуры не портирована (вызывающих нет).
    public static StructureStart<?> setDown2(net.minecraft.server.world.ServerWorld world3, Identifier name, BlockPos where) {
        return null;
    }

    public static Set<String> mark2() { return NAMES.marks(); }

    public static boolean existsParts(net.minecraft.server.world.ServerWorld world3, BlockPos where) {
        WorldChunk piece3 = world3.getChunk(where.getX() >> 4, where.getZ() >> 4);
        for (StructureFeature<?> building2 : piece3.getStructureReferences().keySet()) {
            StructureStart<?> began = world3.getStructureAccessor().getStructureAt(where, true, building2);
            if (began == null || !began.hasChildren()) continue;
            return true;
        }
        return false;
    }

    public static Building which(net.minecraft.server.world.ServerWorld world3, BlockPos where) {
        WorldChunk piece3 = world3.getChunk(where.getX() >> 4, where.getZ() >> 4);
        for (StructureFeature<?> building2 : piece3.getStructureReferences().keySet()) {
            StructureStart<?> began = world3.getStructureAccessor().getStructureAt(where, true, building2);
            if (began == null || !began.hasChildren()) continue;
            Identifier name = Registry.STRUCTURE_FEATURE.getId(building2);
            String path = name != null && "minecraft".equals(name.getNamespace()) ? name.getPath() : null;
            return NAMES.building(path, name == null ? "?" : name.toString(), parts2(began, where));
        }
        return Structures.seedbed(world3, where) ? new Building(CAVE, null, "") : null;
    }

    public static boolean byVillage(net.minecraft.server.world.ServerWorld world3, BlockPos where, int block) {
        int cx = where.getX() >> 4;
        int cz = where.getZ() >> 4;
        return StructureSurvey.byVillage(where.getX(), where.getZ(), block, (dx, dz, bounds) -> {
            if (!world3.isChunkLoaded(cx + dx, cz + dz)) return false;
            WorldChunk piece3 = world3.getChunk(cx + dx, cz + dz);
            for (Map.Entry<StructureFeature<?>, StructureStart<?>> recording : piece3.getStructureStarts().entrySet()) {
                if (!village(recording.getKey())) continue;
                StructureStart<?> began = recording.getValue();
                if (!began.hasChildren()) continue;
                for (StructurePiece parts2 : began.getChildren()) {
                    BlockBox r2 = parts2.getBoundingBox();
                    if (bounds.close(r2.minX, r2.minZ, r2.maxX, r2.maxZ)) {
                        return true;
                    }
                }
            }
            return false;
        });
    }

    private static boolean village(StructureFeature<?> building2) {
        return building2 == StructureFeature.VILLAGE;
    }

    private static String parts2(StructureStart<?> began, BlockPos where) {
        for (StructurePiece piece3 : began.getChildren()) {
            if (!piece3.getBoundingBox().contains((Vec3i) where)) continue;
            if (piece3 instanceof PoolStructurePiece) {
                PoolStructurePiece from = (PoolStructurePiece) piece3;
                String s = from.getPoolElement().toString();
                return StructureSurvey.part(s);
            }
            return piece3.getClass().getSimpleName();
        }
        return "";
    }

    private static boolean seedbed(net.minecraft.server.world.ServerWorld world3, BlockPos where) {
        BlockPos.Mutable p = new BlockPos.Mutable();
        return StructureSurvey.seedbed(where.getX(), where.getY(), where.getZ(), (x, y, z) -> {
            p.set(x, y, z);
            return world3.getChunkManager().getWorldChunk(p.getX() >> 4, p.getZ() >> 4) != null
                && world3.getBlockState(p).isOf(Blocks.SPAWNER);
        });
    }

    public record Building(String mark, String group, String parts2) {
        public Set<String> mark2() {
            return StructureNames.marks(mark, group);
        }
    }
}
