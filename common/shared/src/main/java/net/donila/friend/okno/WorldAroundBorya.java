package net.donila.friend.okno;

import io.netty.buffer.Unpooled;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.lighting.LayerLightEventListener;

public final class WorldAroundBorya extends WindowTerrain {

    private final ServerLevel world3;
    private final LevelChunkSection[] sections = new LevelChunkSection[COUNT];
    private final MutableBlockPos cursor = new MutableBlockPos();
    private LevelChunk chunk;
    private LevelChunkSection copy;

    private WorldAroundBorya(ServerLevel world3) {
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
        return in == null || in.saw(Mth.floor(x), Mth.floor(y), Mth.floor(z), false);
    }

    static boolean opens(ServerLevel world3, BlockState what, BlockPos where) {
        return what.isAir() || !what.getFluidState().isEmpty() || !what.isSolidRender(world3, where);
    }

    public static BoryaWindowWorld what(Sent was, BoryaEntity borya) {
        if (!(borya.level() instanceof ServerLevel world3)) return null;
        BlockPos feet = borya.blockPosition();
        BlockPos eyes = BlockPos.containing(borya.getEyePosition());
        return new WorldAroundBorya(world3).capture(was, borya.getId(), world3.dimension(), world3.getGameTime(), feet.asLong(),
            feet.getX(), feet.getY(), feet.getZ(), eyes.getX(), eyes.getY(), eyes.getZ());
    }

    @Override void column(int x, int z) {
        chunk = world3.getChunkSource().getChunkNow(x, z);
    }

    @Override boolean section(int index, int y) {
        if (chunk != null && y >= world3.getMinSection() && y < world3.getMaxSection()) {
            sections[index] = chunk.getSection(chunk.getSectionIndexFromSectionY(y));
        }
        return sections[index] != null;
    }

    @Override long key(int x, int y, int z) { return SectionPos.asLong(x, y, z); }

    @Override boolean opensAt(int index, int x, int y, int z) {
        LevelChunkSection section = sections[index];
        return section != null && opens(world3, section.getBlockState(x & 15, y & 15, z & 15), cursor.set(x, y, z));
    }

    @Override BoryaWindowWorld.Piece raw(int index, long where) {
        return sections[index] == null ? null : tookOff(world3, where, sections[index]);
    }

    @Override void mask(int index, int x, int y, int z, Seen seen) {
        LevelChunkSection section = sections[index];
        BlockState fill = y < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
        if (state == fill || seen.saw(x, y, z, opens(world3, state, cursor.set(x, y, z)))) return;
        if (copy == null) copy = new LevelChunkSection(own2(section.getStates()), section.getBiomes());
        copy.setBlockState(x & 15, y & 15, z & 15, fill, false);
    }

    @Override BoryaWindowWorld.Piece masked(long where, BoryaWindowWorld.Piece original) {
        if (copy == null) return original;
        copy.recalcBlockCounts();
        BoryaWindowWorld.Piece result = tookOff(world3, where, copy);
        copy = null;
        return result;
    }

    private static PalettedContainer<BlockState> own2(PalettedContainer<BlockState> was) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(was.getSerializedSize()));
        try {
            was.write(buf);
            PalettedContainer<BlockState> became = was.recreate();
            became.read(buf);
            return became;
        } finally {
            buf.release();
        }
    }

    public static BoryaWindowWorld.Piece tookOff(ServerLevel world3, LevelChunk chunk, long where) {
        return tookOff(world3, where, chunk.getSection(chunk.getSectionIndexFromSectionY(SectionPos.y(where))));
    }

    static BoryaWindowWorld.Piece tookOff(ServerLevel world3, long where, LevelChunkSection section) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(section.getSerializedSize()));
        byte[] block2;
        try {
            section.write(buf);
            block2 = new byte[buf.readableBytes()];
            buf.readBytes(block2);
        } finally {
            buf.release();
        }
        SectionPos sp = SectionPos.of(where);
        return new BoryaWindowWorld.Piece(where, block2, lightN(world3, LightLayer.SKY, sp), lightN(world3, LightLayer.BLOCK, sp));
    }

    static byte[] lightN(ServerLevel world3, LightLayer layer2, SectionPos sp) {
        LayerLightEventListener listener = world3.getLightEngine().getLayerListener(layer2);
        DataLayer data = listener.getDataLayerData(sp);
        if (data != null) {
            if (data.isDefinitelyHomogenous()) return new byte[]{(byte)data.get(0, 0, 0)};
            return compact(data.copy().getData());
        }
        if (layer2 == LightLayer.BLOCK) return new byte[]{0};
        MutableBlockPos p = new MutableBlockPos();
        return sky((x, z) -> listener.getLightValue(p.set(sp.minBlockX() + x, sp.minBlockY(), sp.minBlockZ() + z)));
    }
}
