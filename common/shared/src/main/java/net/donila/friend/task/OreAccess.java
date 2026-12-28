package net.donila.friend.task;

import java.util.LinkedHashMap;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

abstract class OreAccess extends HouseholdAccess.ChestTarget {
    BlockPos chest;
    BlockPos opens;

    static boolean storage(ServerLevel world3, BlockPos p) {
        return world3.getBlockState(p).getBlock() instanceof ChestBlock || world3.getBlockState(p).getBlock() instanceof BarrelBlock;
    }

    static boolean loaded(ServerLevel world, BlockPos p) { return world.isLoaded(p); }
    static double distance(BoryaEntity who, BlockPos p) { return who.distanceToSqr(Vec3.atCenterOf(p)); }
    static BlockPos immutable(BlockPos p) { return p.immutable(); }

    static final class Cargo extends LinkedHashMap<Item, Integer> {
        BlockPos best;
        int type = Integer.MAX_VALUE;
        double nearest = Double.POSITIVE_INFINITY;
        Container box;

        Iterable<BlockPos> around(HomeMemory.Home home, int radius) {
            int x = (int) Math.floor(home.x());
            int z = (int) Math.floor(home.z());
            return BlockPos.betweenClosed(x - radius, home.lower() - 1, z - radius, x + radius, home.top() + 1, z + radius);
        }

        void open(BoryaEntity who, BlockPos p) { box = Box.at(HouseholdAccess.world(who), who.home().home(), p); }
        int sizeOfBox() { return box.getContainerSize(); }
        ItemStack item(int slot) { return box.getItem(slot); }
        int limit(int slot) { return item(slot).getMaxStackSize(); }
        int insert(BoryaEntity who, int slot, int amount) {
            ItemStack copy = HouseholdAccess.stack(who, slot).copyWithCount(amount);
            return amount - HopperBlockEntity.addItem(who.bag(), box, copy, Direction.UP).getCount();
        }
        void debit(BoryaEntity who, int slot, int amount) {
            ItemStack stack = HouseholdAccess.stack(who, slot);
            stack.shrink(amount);
            who.bag().setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        void changed(BoryaEntity who) {
            box.setChanged();
            who.bag().setChanged();
        }
    }
}
