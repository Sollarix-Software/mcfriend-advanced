package net.donila.friend.task;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.function.Predicate;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

abstract class ProductionSite extends ToolProduction<ServerLevel, BlockPos, Player, Vec3> {
    BlockPos indicated;

    static final class Visit {
        final Container box;
        Visit(Container box) { this.box = box; }
        int size() { return box.getContainerSize(); }
        ItemStack stack(int index) { return box.getItem(index); }
        int move(BoryaEntity who, int index, int amount) {
            ItemStack source = stack(index);
            ItemStack remainder = who.stow(source.split(amount));
            if (!remainder.isEmpty()) source.grow(remainder.getCount());
            return amount - remainder.getCount();
        }
        void changed() { box.setChanged(); }
    }

    static final class Target {
        final BlockPos pos;
        Target(BlockPos pos) { this.pos = pos; }
    }

    abstract void hintPlacement();
    abstract void show(Player you, boolean on);
    abstract BlockPos byOneself(BoryaEntity who, ServerLevel world3, HomeMemory.Home home);
    abstract BlockPos onPrepStreet(BoryaEntity who, ServerLevel world3, HomeMemory.Home home);
    abstract void takeReady(BoryaEntity who, Container boxN);
    abstract void takeTree(BoryaEntity who, Container boxN);
    abstract void placedTree(BoryaEntity who, Container boxN);
    abstract void takeStone(BoryaEntity who, Container boxN);
    abstract void takeIron(BoryaEntity who, Container boxN);
    abstract void takeFuel(BoryaEntity who, Container boxN);
    abstract boolean alongWillReach(BoryaEntity who, ServerLevel world3, BlockPos whereTo, double nearest);

    BlockPos chest, craftingTable, furnace;
    BlockPos street, withStone, nearby;

    static boolean tableExists(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.CRAFTING_TABLE);
    }

    static boolean stoneFits(BoryaEntity who) { return bagTakes(who, new ItemStack(Items.COBBLESTONE)); }

    static BlockPos ready(BoryaEntity who, ServerLevel world, WoodenThings.Order order) {
        List<ItemStack> mine = WoodenThings.my(who, order.thing2());
        return readyAt(WoodenThings.chestHome(who, world), pos -> {
            Container box = Box.at(world, who.home().home(), pos);
            if (box == null) return false;
            ItemStack tool = WoodenThings.readyIn(box, order.thing2(), mine, order.tier());
            return !tool.isEmpty() && bagTakes(who, tool);
        });
    }

    static BlockPos craftingTableHome(BoryaEntity who, ServerLevel world3, HomeMemory.Home home) {
        return WoodenThings.craftingTableNearby(world3, home == null ? who.blockPosition() : BlockPos.containing(home.x(), home.lower(), home.z()));
    }

    // Верстак из 4 досок делать, только если мешок его примет: с полным мешком верстак падал на землю,
    // «верстак поставить не вышло», и в следующий раз он делал новый из следующих досок.
    static ItemStack tableStack() { return new ItemStack(Items.CRAFTING_TABLE); }
    static ItemStack sticks(int amount) { return new ItemStack(Items.STICK, amount); }
    static ItemStack product(WoodenThings.Product product) { return new ItemStack(product.object()); }
    static ItemStack furnaceStack() { return new ItemStack(Items.FURNACE); }
    static ItemStack ingotStack() { return new ItemStack(Items.IRON_INGOT); }

    static boolean craftingTableHome(BoryaEntity who, ServerLevel world3, HomeMemory.Home home, BlockPos except) {
        BlockPos center = BlockPos.containing(home.x(), home.lower(), home.z());
        BlockPos in = WoodenThings.craftingTableNearby(world3, center);
        return in != null && !in.equals(except) && BoryaBed.inHome(home, in);
    }

    static boolean bagTakes(BoryaEntity who, ItemStack s) {
        return who.bag() instanceof BoryaSack sack && sack.canAddItem(s);
    }

    // Примет ли мешок сделанную вещь made, если на неё уйдут howMany штук spent: место есть уже сейчас или
    // освободится, когда takeOut (тот же порядок клеток) выберет стек целиком.
    static boolean bagTakesAfter(BoryaEntity who, ItemStack made, Predicate<ItemStack> spent, int howMany) {
        if (!(who.bag() instanceof BoryaSack sack)) {
            return false;
        }

        if (sack.canAddItem(made)) {
            return true;
        }

        return afterDebit(sack.getContainerSize(), howMany, i -> {
            ItemStack stack = sack.getItem(i);
            return spent.test(stack) ? stack.getCount() : -1;
        }, i -> BoryaSack.availableSlot(i) && BoryaSack.fit(i, made));
    }

    static final class Smelting {
        BlockPos with, candidate, other;
        AbstractFurnaceBlockEntity block;
        Player player;
    }

    static BlockPos centerOf(HomeMemory.Home home) {
        return BlockPos.containing(home.x(), home.lower(), home.z());
    }

    static boolean loaded(HouseholdAccess.Area area, BlockPos pos) {
        return pos != null && area.world.isLoaded(pos);
    }

    static boolean fuel(ItemStack s) {
        return IronThings.coal(s) || WoodenThings.log(s) || WoodenThings.plank(s);
    }

    static boolean underRain(BoryaEntity who, ServerLevel world3, HomeMemory.Home home, BlockPos furnace) {
        return Wood.rain(world3, who) && !BoryaBed.inHome(home, furnace) && world3.canSeeSky(furnace.above());
    }

    // К печке за готовыми слитками идти, только если мешок их примет: с полным мешком он брал «0 слитков»
    // и через 2 с шёл снова.
    static boolean ingotNowhere(BoryaEntity who, AbstractFurnaceBlockEntity furnace2, IronStock emph) {
        return noIngotSpace(who, Furnace.ingot(furnace2), emph);
    }

    static boolean visibleOwner(BoryaEntity who, Player player) { return who.hasLineOfSight(player); }
    static boolean tableAt(ServerLevel world, BlockPos pos) { return world.getBlockState(pos).is(Blocks.CRAFTING_TABLE); }
}
