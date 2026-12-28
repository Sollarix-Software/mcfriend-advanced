package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.donila.friend.entity.BoryaSack;

final class HouseholdChests extends HouseholdStock<ServerLevel, BlockPos, ItemStack> {
    static final HouseholdChests STOCK = new HouseholdChests();
    private HouseholdChests() {}

    static Player playerNearby(BoryaEntity who, double far) { return who.nearbyOwner(far); }
    static BlockPos center(BoryaEntity who) { return STOCK.workCenter(who); }
    static boolean existsInSack(BoryaEntity who, Predicate<ItemStack> filter) { return STOCK.findSlot(who, filter) >= 0; }
    static int howManyInSack(BoryaEntity who, Predicate<ItemStack> filter) { return STOCK.available(who, filter); }
    static ItemStack firstInSack(BoryaEntity who, Predicate<ItemStack> filter) { return STOCK.first(who, filter); }
    static boolean spendConsumable(BoryaEntity who, Predicate<ItemStack> filter, int amount) {
        return STOCK.consume(who, filter, amount);
    }
    static void wearTool(BoryaEntity who, Predicate<ItemStack> filter) { STOCK.wear(who, filter); }
    static BlockPos foundChest(BoryaEntity who, ServerLevel level, Predicate<ItemStack> filter) {
        return STOCK.search(who, level, filter);
    }
    static int takeFromBoxN(BoryaEntity who, Container box, Predicate<ItemStack> filter, int max) {
        return Box.move(box, who.bag(), filter, max);
    }
    static void placedDrop(BoryaEntity who, List<ItemStack> loot) { STOCK.storeAll(who, loot); }
    static void placedThing(BoryaEntity who, ItemStack stack) { STOCK.store(who, stack); }

    BlockPos nearOwner(BoryaEntity who, double radius) {
        Player player = playerNearby(who, radius);
        return player == null ? null : player.blockPosition();
    }
    BlockPos position(double x, double y, double z) { return BlockPos.containing(x, y, z); }
    ItemStack read(BoryaEntity who, int slot) { return who.bag().getItem(slot); }
    int count(ItemStack stack) { return stack.isEmpty() ? 0 : stack.getCount(); }
    ItemStack empty() { return ItemStack.EMPTY; }
    void spend(BoryaEntity who, int slot, ItemStack stack, int amount) {
        stack.shrink(amount);
        who.bag().setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
    }
    void damage(BoryaEntity who, int slot, ItemStack stack) {
        GameCompat.wearMainHand(stack, who);
        if (stack.isEmpty()) who.bag().setItem(slot, ItemStack.EMPTY);
    }
    void dirty(BoryaEntity who) { who.bag().setChanged(); }
    ItemStack insert(BoryaEntity who, ItemStack stack) { return ((BoryaSack) who.bag()).addItem(stack); }
    void drop(BoryaEntity who, ItemStack stack) { Toss.underFeet(who, stack, who.position()); }
    Iterable<BlockPos> area(int x, int z, int radius, int minY, int maxY) {
        return BlockPos.betweenClosed(x - radius, minY, z - radius, x + radius, maxY, z + radius);
    }
    boolean chest(ServerLevel level, BlockPos pos, HomeMemory.Home home) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return (state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock)
            && !Box.trapped(level, pos) && (home == null || BoryaBed.inHome(home, pos));
    }
    boolean contains(ServerLevel level, BlockPos pos, HomeMemory.Home home, Predicate<ItemStack> filter) {
        Container box = Box.at(level, home, pos);
        return box != null && Box.has(box, filter);
    }
    double distance(BoryaEntity who, BlockPos pos) { return who.distanceToSqr(Vec3.atCenterOf(pos)); }
    BlockPos freeze(BlockPos pos) { return pos.immutable(); }
}
