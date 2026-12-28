package net.donila.friend.home;
import net.donila.friend.platform.NbtCompat;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

public final class Placed extends SavedData {
    private static final String NAME = "mcfriend_placed";
    public static final Factory<Placed> FACTORY = new Factory<>(Placed::new, Placed::load, null);
    private final PlacementLog marks = new PlacementLog(this::setDirty);
    public static final long REMEMBERS_FRESH = PlacementLog.REMEMBERS_FRESH;

    public static void placesBegan() { PlacementLog.placesBegan(); }
    public static void placesEnded() { PlacementLog.placesEnded(); }
    public static void reset() { PlacementLog.reset(); }

    public static Placed of(ServerLevel level) {
        return (Placed)level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_placed");
    }

    public static void shiftN(ServerLevel level, BlockPos pos, BlockState was, BlockState became) {
        if (was.getBlock() == became.getBlock()) return;
        if (was.hasBlockEntity()) net.donila.friend.box.HomeStorage.replaced(level, pos);
        of(level).marks.changed(pos.asLong(), level.getGameTime(), became.isAir(), became.getBlock() instanceof LiquidBlock,
            became.is(BlockTags.LOGS), was.is(BlockTags.SAPLINGS),
            () -> was.getCollisionShape(level, pos).isEmpty() || became.getCollisionShape(level, pos).isEmpty());
    }

    public boolean exists(BlockPos pos) { return marks.exists(pos.asLong()); }
    public boolean grow(BlockPos pos) { return marks.grow(pos.asLong()); }
    void remember(BlockPos pos, long whenName) { marks.remember(pos.asLong(), whenName); }
    public List<BlockPos> fresh(BlockPos center, int radius, long since) {
        return marks.fresh(center.asLong(), radius, since, BlockPos::of);
    }
    public boolean existsNearby(BlockPos center, int radius) { return marks.existsNearby(center.asLong(), radius); }
    public void noteDown(BlockPos pos) { marks.noteDown(pos.asLong()); }
    public void tookOff(BlockPos pos) { marks.tookOff(pos.asLong()); }
    public long[] nearby(BlockPos center, int radius) { return marks.nearby(center.asLong(), radius); }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        ListTag list2 = new ListTag();
        ObjectIterator var4 = marks.piece2.values().iterator();

        while (var4.hasNext()) {
            LongOpenHashSet cell2 = (LongOpenHashSet)var4.next();
            list2.add(new LongArrayTag(cell2.toLongArray()));
        }

        nbt.put("cells", list2);
        nbt.put("grown", new LongArrayTag(marks.grow.toLongArray()));
        return nbt;
    }

    public static Placed load(CompoundTag tag, Provider registries) {
        Placed mark = new Placed();
        ListTag list2 = NbtCompat.list(tag, "cells", 12);

        for (int i = 0; i < list2.size(); i++) {
            for (long toward : ((LongArrayTag)list2.get(i)).getAsLongArray()) {
                mark.noteDown(BlockPos.of(toward));
            }
        }

        for (long toward : tag.getLongArray("grown")) {
            mark.marks.grow.add(toward);
        }

        return mark;
    }
}
