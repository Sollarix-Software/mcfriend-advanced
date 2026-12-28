/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import net.minecraft.world.PersistentState;

public final class Placed
extends PersistentState {
    public Placed() { super(NAME); }
    private static final String NAME = "mcfriend_placed";
    private final PlacementLog marks = new PlacementLog(this::markDirty);
    public static final long REMEMBERS_FRESH = PlacementLog.REMEMBERS_FRESH;

    public static void placesBegan() { PlacementLog.placesBegan(); }
    public static void placesEnded() { PlacementLog.placesEnded(); }
    public static void reset() { PlacementLog.reset(); }

    public static Placed of(ServerWorld level) {
        return (Placed)level.getPersistentStateManager().getOrCreate(Placed::new, NAME);
    }

    public static void shiftN(ServerWorld level, BlockPos pos, BlockState was, BlockState became) {
        if (was.getBlock() == became.getBlock()) return;
        if (was.getBlock() instanceof net.minecraft.block.BlockEntityProvider) net.donila.friend.box.HomeStorage.replaced(level, pos);
        of(level).marks.changed(pos.asLong(), level.getTime(), became.isAir(), became.getBlock() instanceof FluidBlock,
            became.getBlock().isIn(BlockTags.LOGS), was.getBlock().isIn(BlockTags.SAPLINGS),
            () -> was.getCollisionShape(level, pos).isEmpty() || became.getCollisionShape(level, pos).isEmpty());
    }

    public boolean exists(BlockPos pos) { return marks.exists(pos.asLong()); }
    public boolean grow(BlockPos pos) { return marks.grow(pos.asLong()); }
    void remember(BlockPos pos, long whenName) { marks.remember(pos.asLong(), whenName); }
    public List<BlockPos> fresh(BlockPos center, int radius, long since) {
        return marks.fresh(center.asLong(), radius, since, BlockPos::fromLong);
    }
    public boolean existsNearby(BlockPos center, int radius) { return marks.existsNearby(center.asLong(), radius); }
    public void noteDown(BlockPos pos) { marks.noteDown(pos.asLong()); }
    public void tookOff(BlockPos pos) { marks.tookOff(pos.asLong()); }
    public long[] nearby(BlockPos center, int radius) { return marks.nearby(center.asLong(), radius); }

    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list2 = new NbtList();
        for (LongOpenHashSet cell2 : marks.piece2.values()) {
            list2.add(new NbtLongArray(cell2.toLongArray()));
        }
        nbt.put("cells", (NbtElement)list2);
        nbt.put("grown", (NbtElement)new NbtLongArray(marks.grow.toLongArray()));
        return nbt;
    }

    public void fromTag(NbtCompound tag) {
                NbtList list2 = tag.getList("cells", 12);
        for (int i = 0; i < list2.size(); ++i) {
            long[] lArray = ((NbtLongArray)list2.get(i)).getLongArray();
            int n = lArray.length;
            for (int j = 0; j < n; ++j) {
                long toward = lArray[j];
                this.noteDown(BlockPos.fromLong((long)toward));
            }
        }
        for (long toward : tag.getLongArray("grown")) {
            marks.grow.add(toward);
        }
        }
}
