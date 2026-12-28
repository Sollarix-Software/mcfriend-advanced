/*
 * Порт 1.21.1 -> 1.16.5 (yarn), сверено javap:
 * - ServerLevel -> ServerWorld; LevelChunk -> WorldChunk; LevelChunkSection -> ChunkSection;
 *   PalettedContainer.write/read(buf) -> toPacket/fromPacket; getSerializedSize -> getPacketSize.
 * - getChunkSource().getChunkNow -> getChunkManager().getWorldChunk; getSection/getSectionIndexFromSectionY ->
 *   getSectionArray()[y] (нижняя секция 1.16.5 = 0); getMinSection/getMaxSection -> 0 / getHeight()>>4;
 *   getMinBuildHeight/getMaxBuildHeight -> 0 / getHeight() (низ мира 1.16.5 = 0, getBottomY ещё нет).
 * - new LevelChunkSection(container, biomes) -> SectionCopy.copy
 *   (в 1.16.5 секции НЕ хранят биомы); recalcBlockCounts -> calculateCounts.
 * - Blocks.DEEPSLATE (1.17+) нет: ветка by<0 в 1.16.5 недостижима (низ мира 0), сланец = камень.
 * - DataLayer -> ChunkNibbleArray (getData -> asByteArray); isDefinitelyHomogenous флага нет —
 *   однородность проверяется сканом байт (результат тот же: {v}); LayerLightEventListener -> ChunkLightingView
 *   (getDataLayerData -> getLightSection, getLightValue -> getLightLevel); LightLayer -> LightType.
 * - SectionPos -> ChunkSectionPos (blockToSectionCoord -> getSectionCoord, asLong -> asLong, of -> from,
 *   y -> unpackY, minBlockX/Y/Z -> getMinX/Y/Z); MutableBlockPos -> BlockPos.Mutable.
 * - isSolidRender -> isOpaqueFullCube; defaultBlockState -> getDefaultState; FriendlyByteBuf -> PacketByteBuf.
 * - ResourceKey<Level> -> RegistryKey<World>; dimension() -> getRegistryKey(); getGameTime -> getTime;
 *   blockPosition -> getBlockPos; BlockPos.containing(vec) -> new BlockPos(Vec3d); getEyePosition -> getCameraPosVec(1);
 *   getId -> getEntityId; getBlockX/Y/Z -> MathHelper.floor(getX/Y/Z); Mth.floor -> MathHelper.floor.
 */
package net.donila.friend.okno;

import io.netty.buffer.Unpooled;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.Blocks;
import net.donila.friend.shim.SectionCopy;
import net.minecraft.block.BlockState;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.light.ChunkLightingView;

public final class WorldAroundBorya extends WindowTerrain {
    // A loaded 1.16 chunk stores all-air sections as null. Keep them traversable
    // and send an empty section when previously visible blocks disappear.
    private static final ChunkSection[] AIR = new ChunkSection[16];
    static {
        for (int y = 0; y < AIR.length; y++) AIR[y] = new ChunkSection(y << 4);
    }

    private static ChunkSection sectionAt(WorldChunk chunk, int y) {
        ChunkSection section = chunk.getSectionArray()[y];
        return section == null ? AIR[y] : section;
    }

    private final ServerWorld world3;
    private final ChunkSection[] sections = new ChunkSection[COUNT];
    private final BlockPos.Mutable cursor = new BlockPos.Mutable();
    private WorldChunk chunk;
    private ChunkSection copy;

    private WorldAroundBorya(ServerWorld world3) {
        this.world3 = world3;
    }

    public static final class Sent extends Cache {}

    static final class Seen extends Visibility {
        Seen(int x0, int y0, int z0, int width, int height) {
            super(x0, y0, z0, width, height);
        }
    }

    public static boolean sawBorya(Sent viewer, double x, double y, double z) {
        WorldAroundBorya.Seen in = viewer.saw22;
        return in == null || in.saw(MathHelper.floor(x), MathHelper.floor(y), MathHelper.floor(z), false);
    }

    static boolean opens(ServerWorld world3, BlockState what, BlockPos where) {
        return what.isAir() || !what.getFluidState().isEmpty() || !what.isOpaqueFullCube(world3, where);
    }

    public static BoryaWindowWorld what(Sent was, BoryaEntity borya) {
        if (!(borya.getEntityWorld() instanceof ServerWorld)) return null;
        ServerWorld world3 = (ServerWorld)borya.getEntityWorld();
        BlockPos feet = borya.getBlockPos();
        BlockPos eyes = new BlockPos(borya.getCameraPosVec(1.0F));
        return new WorldAroundBorya(world3).capture(was, borya.getEntityId(), world3.getRegistryKey(), world3.getTime(), feet.asLong(),
            feet.getX(), feet.getY(), feet.getZ(), eyes.getX(), eyes.getY(), eyes.getZ());
    }

    @Override void column(int x, int z) {
        chunk = world3.getChunkManager().getWorldChunk(x, z);
    }

    @Override boolean section(int index, int y) {
        if (chunk != null && y >= 0 && y < (world3.getHeight() >> 4)) {
            sections[index] = sectionAt(chunk, y);
        }
        return sections[index] != null;
    }

    @Override long key(int x, int y, int z) { return ChunkSectionPos.asLong(x, y, z); }

    @Override boolean opensAt(int index, int x, int y, int z) {
        ChunkSection section = sections[index];
        return section != null && opens(world3, section.getBlockState(x & 15, y & 15, z & 15), cursor.set(x, y, z));
    }

    @Override BoryaWindowWorld.Piece raw(int index, long where) {
        return sections[index] == null ? null : tookOff(world3, where, sections[index]);
    }

    @Override void mask(int index, int x, int y, int z, Seen seen) {
        ChunkSection section = sections[index];
        BlockState fill = Blocks.STONE.getDefaultState();
        BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
        if (state == fill || seen.saw(x, y, z, opens(world3, state, cursor.set(x, y, z)))) return;
        if (copy == null) copy = SectionCopy.copy(section);
        copy.setBlockState(x & 15, y & 15, z & 15, fill, false);
    }

    @Override BoryaWindowWorld.Piece masked(long where, BoryaWindowWorld.Piece original) {
        if (copy == null) return original;
        copy.calculateCounts();
        BoryaWindowWorld.Piece result = tookOff(world3, where, copy);
        copy = null;
        return result;
    }

    public static BoryaWindowWorld.Piece tookOff(ServerWorld world3, WorldChunk chunk, long where) {
        return tookOff(world3, where, sectionAt(chunk, ChunkSectionPos.unpackY(where)));
    }

    static BoryaWindowWorld.Piece tookOff(ServerWorld world3, long where, ChunkSection section) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer(section.getPacketSize()));
        byte[] block2;
        try {
            section.toPacket(buf);
            block2 = new byte[buf.readableBytes()];
            buf.readBytes(block2);
        } finally {
            buf.release();
        }
        ChunkSectionPos sp = ChunkSectionPos.from(where);
        return new BoryaWindowWorld.Piece(where, block2, lightN(world3, LightType.SKY, sp), lightN(world3, LightType.BLOCK, sp));
    }

    static byte[] lightN(ServerWorld world3, LightType layer2, ChunkSectionPos sp) {
        ChunkLightingView listener = world3.getLightingProvider().get(layer2);
        ChunkNibbleArray data = listener.getLightSection(sp);
        if (data != null) {
            return compact(data.copy().asByteArray());
        }
        if (layer2 == LightType.BLOCK) return new byte[]{0};
        BlockPos.Mutable p = new BlockPos.Mutable();
        return sky((x, z) -> listener.getLightLevel(p.set(sp.getMinX() + x, sp.getMinY(), sp.getMinZ() + z)));
    }
}
