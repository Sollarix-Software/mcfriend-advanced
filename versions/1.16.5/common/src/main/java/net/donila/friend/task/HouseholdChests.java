package net.donila.friend.task;

import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.entity.BoryaSack;

final class HouseholdChests extends HouseholdStock<ServerWorld, BlockPos, ItemStack> {
    static final HouseholdChests STOCK = new HouseholdChests();
    private HouseholdChests() {}

    static PlayerEntity playerNearby(BoryaEntity who, double far) { return who.nearbyOwner(far); }
    static BlockPos center(BoryaEntity who) { return STOCK.workCenter(who); }
    static boolean existsInSack(BoryaEntity who, Predicate<ItemStack> filter) { return STOCK.findSlot(who, filter) >= 0; }
    static int howManyInSack(BoryaEntity who, Predicate<ItemStack> filter) { return STOCK.available(who, filter); }
    static ItemStack firstInSack(BoryaEntity who, Predicate<ItemStack> filter) { return STOCK.first(who, filter); }
    static boolean spendConsumable(BoryaEntity who, Predicate<ItemStack> filter, int amount) {
        return STOCK.consume(who, filter, amount);
    }
    static void wearTool(BoryaEntity who, Predicate<ItemStack> filter) { STOCK.wear(who, filter); }
    static BlockPos foundChest(BoryaEntity who, ServerWorld level, Predicate<ItemStack> filter) {
        return STOCK.search(who, level, filter);
    }
    static int takeFromBoxN(BoryaEntity who, Inventory box, Predicate<ItemStack> filter, int max) {
        return Box.move(box, who.bag(), filter, max);
    }
    static void placedDrop(BoryaEntity who, List<ItemStack> loot) { STOCK.storeAll(who, loot); }
    static void placedThing(BoryaEntity who, ItemStack stack) { STOCK.store(who, stack); }

    BlockPos nearOwner(BoryaEntity who, double radius) {
        PlayerEntity player = playerNearby(who, radius);
        return player == null ? null : player.getBlockPos();
    }
    BlockPos position(double x, double y, double z) { return new BlockPos(x, y, z); }
    ItemStack read(BoryaEntity who, int slot) { return who.bag().getStack(slot); }
    int count(ItemStack stack) { return stack.isEmpty() ? 0 : stack.getCount(); }
    ItemStack empty() { return ItemStack.EMPTY; }
    void spend(BoryaEntity who, int slot, ItemStack stack, int amount) {
        stack.decrement(amount);
        who.bag().setStack(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
    }
    void damage(BoryaEntity who, int slot, ItemStack stack) {
        stack.damage(1, who, e -> {});
        if (stack.isEmpty()) who.bag().setStack(slot, ItemStack.EMPTY);
    }
    void dirty(BoryaEntity who) { who.bag().markDirty(); }
    ItemStack insert(BoryaEntity who, ItemStack stack) { return ((BoryaSack) who.bag()).addStack(stack); }
    void drop(BoryaEntity who, ItemStack stack) { Toss.underFeet(who, stack, who.getPos()); }
    Iterable<BlockPos> area(int x, int z, int radius, int minY, int maxY) {
        return BlockPos.iterate(x - radius, minY, z - radius, x + radius, maxY, z + radius);
    }
    boolean chest(ServerWorld level, BlockPos pos, HomeMemory.Home home) {
        if (!level.isChunkLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return (state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock)
            && !Box.trapped(level, pos) && (home == null || BoryaBed.inHome(home, pos));
    }
    boolean contains(ServerWorld level, BlockPos pos, HomeMemory.Home home, Predicate<ItemStack> filter) {
        Inventory box = Box.at(level, home, pos);
        return box != null && Box.has(box, filter);
    }
    double distance(BoryaEntity who, BlockPos pos) { return who.getPos().squaredDistanceTo(Vec3d.ofCenter(pos)); }
    BlockPos freeze(BlockPos pos) { return pos.toImmutable(); }
}
