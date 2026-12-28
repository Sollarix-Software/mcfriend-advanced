package net.donila.friend.task;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.WoodenThings;
import net.donila.friend.task.IronThings;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import java.util.function.Predicate;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;

abstract class ProductionSite extends ToolProduction<ServerWorld, BlockPos, PlayerEntity, Vec3d> {
    BlockPos indicated;

    static final class Visit {
        final Inventory box;
        Visit(Inventory box) { this.box = box; }
        int size() { return box.size(); }
        ItemStack stack(int index) { return box.getStack(index); }
        int move(BoryaEntity who, int index, int amount) {
            ItemStack source = stack(index);
            ItemStack remainder = who.stow(source.split(amount));
            if (!remainder.isEmpty()) source.increment(remainder.getCount());
            return amount - remainder.getCount();
        }
        void changed() { box.markDirty(); }
    }

    static final class Target {
        final BlockPos pos;
        Target(BlockPos pos) { this.pos = pos; }
    }

    abstract void hintPlacement();
    abstract void show(PlayerEntity you, boolean on);
    abstract BlockPos byOneself(BoryaEntity who, ServerWorld world3, HomeMemory.Home home);
    abstract BlockPos onPrepStreet(BoryaEntity who, ServerWorld world3, HomeMemory.Home home);
    abstract void takeReady(BoryaEntity who, Inventory boxN);
    abstract void takeTree(BoryaEntity who, Inventory boxN);
    abstract void placedTree(BoryaEntity who, Inventory boxN);
    abstract void takeStone(BoryaEntity who, Inventory boxN);
    abstract void takeIron(BoryaEntity who, Inventory boxN);
    abstract void takeFuel(BoryaEntity who, Inventory boxN);
    abstract boolean alongWillReach(BoryaEntity who, ServerWorld world3, BlockPos whereTo, double nearest);

    BlockPos chest, craftingTable, furnace;
    BlockPos street, withStone, nearby;

    static boolean tableExists(ServerWorld level, BlockPos pos) {
        return level.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) && level.getBlockState(pos).isOf(Blocks.CRAFTING_TABLE);
    }

    static boolean stoneFits(BoryaEntity who) { return bagTakes(who, new ItemStack(Items.COBBLESTONE)); }

    static BlockPos ready(BoryaEntity who, ServerWorld world, WoodenThings.Order order) {
        List<ItemStack> mine = WoodenThings.my(who, order.thing2());
        return readyAt(WoodenThings.chestHome(who, world), pos -> {
            Inventory box = Box.at(world, who.home().home(), pos);
            if (box == null) return false;
            ItemStack tool = WoodenThings.readyIn(box, order.thing2(), mine, order.tier());
            return !tool.isEmpty() && bagTakes(who, tool);
        });
    }

    static BlockPos craftingTableHome(BoryaEntity who, ServerWorld world3, HomeMemory.Home home) {
        return WoodenThings.craftingTableNearby(world3, home == null ? who.getBlockPos() : new BlockPos((double)home.x(), (double)home.lower(), (double)home.z()));
    }

    static ItemStack tableStack() { return new ItemStack(Items.CRAFTING_TABLE); }
    static ItemStack sticks(int amount) { return new ItemStack(Items.STICK, amount); }
    static ItemStack product(WoodenThings.Product product) { return new ItemStack(product.object()); }
    static ItemStack furnaceStack() { return new ItemStack(Items.FURNACE); }
    static ItemStack ingotStack() { return new ItemStack(Items.IRON_INGOT); }

    static boolean craftingTableHome(BoryaEntity who, ServerWorld world3, HomeMemory.Home home, BlockPos except) {
        BlockPos center = new BlockPos((double)home.x(), (double)home.lower(), (double)home.z());
        BlockPos in = WoodenThings.craftingTableNearby(world3, center);
        return in != null && !in.equals(except) && BoryaBed.inHome(home, in);
    }

    static boolean bagTakes(BoryaEntity who, ItemStack s) {
        return who.bag() instanceof BoryaSack && ((BoryaSack) who.bag()).canInsert(s);
    }

    // Примет ли мешок сделанную вещь made, если на неё уйдут howMany штук spent: место есть уже сейчас или
    // освободится, когда takeOut (тот же порядок клеток) выберет стек целиком.
    static boolean bagTakesAfter(BoryaEntity who, ItemStack made, Predicate<ItemStack> spent, int howMany) {
        if (!(who.bag() instanceof BoryaSack)) {
            return false;
        }

        BoryaSack sack = (BoryaSack) who.bag();
        if (sack.canInsert(made)) {
            return true;
        }

        return afterDebit(sack.size(), howMany, i -> {
            ItemStack stack = sack.getStack(i);
            return spent.test(stack) ? stack.getCount() : -1;
        }, i -> BoryaSack.availableSlot(i) && BoryaSack.fit(i, made));
    }

    static final class Smelting {
        BlockPos with, candidate, other;
        AbstractFurnaceBlockEntity block;
        PlayerEntity player;
    }

    static BlockPos centerOf(HomeMemory.Home home) {
        return new BlockPos(home.x(), home.lower(), home.z());
    }

    static boolean loaded(HouseholdAccess.Area area, BlockPos pos) {
        return pos != null && area.world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    static boolean fuel(ItemStack s) {
        return IronThings.coal(s) || WoodenThings.log(s) || WoodenThings.plank(s);
    }

    static boolean underRain(BoryaEntity who, ServerWorld world3, HomeMemory.Home home, BlockPos furnace) {
        return Wood.rain(world3, who) && !BoryaBed.inHome(home, furnace) && world3.isSkyVisible(furnace.up());
    }

    static boolean ingotNowhere(BoryaEntity who, AbstractFurnaceBlockEntity furnace2, IronStock emph) {
        return noIngotSpace(who, Furnace.ingot(furnace2), emph);
    }

    static boolean visibleOwner(BoryaEntity who, PlayerEntity player) { return who.canSee(player); }
    static boolean tableAt(ServerWorld world, BlockPos pos) { return world.getBlockState(pos).isOf(Blocks.CRAFTING_TABLE); }
}
