package net.donila.friend.task;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.donila.friend.box.StockRouting;
import net.donila.friend.box.HomeStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.Vec3;

public final class Excess extends StockTransfer<ItemStack, Container, BlockPos, ServerLevel> {
    static final Excess ACCESS = new Excess();

    private Excess() {}

    static boolean reserved(BoryaEntity who, int slot) {
        return who.tasks().reservesCarcass(HouseholdAccess.stack(who, slot));
    }

    static final class Kind {
        final ItemStack stack;
        Kind(ItemStack stack) { this.stack = stack; }
        boolean food() { return StockTools.food(stack); }
        boolean bed() { return stack.is(ItemTags.BEDS); }
        boolean log() { return stack.is(ItemTags.LOGS); }
        boolean tree() { return stack.is(ItemTags.PLANKS) || stack.is(ItemTags.SAPLINGS); }
        boolean simple() {
            return stack.is(Items.GRAVEL)
                || stack.is(Items.SAND)
                || stack.is(Items.RED_SAND)
                || stack.is(Items.FLINT)
                || stack.is(ItemTags.SAPLINGS)
                || stack.is(Items.STICK)
                || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)
                || stack.is(Items.WHEAT_SEEDS)
                || BoryaSack.block(stack)
                || stack.is(Items.COBBLED_DEEPSLATE)
                || stack.is(Items.ANDESITE)
                || stack.is(Items.DIORITE)
                || stack.is(Items.GRANITE)
                || stack.is(Items.TUFF)
                || stack.is(Items.NETHERRACK)
                || stack.is(Items.DEAD_BUSH)
                || StockTools.grass(stack)
                || stack.is(Items.FERN)
                || stack.is(Items.CLAY_BALL)
                || stack.is(Items.STONE);
        }
        boolean animal() { return stack.is(Items.LEATHER) || stack.is(Items.FEATHER) || stack.is(ItemTags.WOOL); }
        boolean armor() { return stack.getItem() instanceof ArmorItem; }
        boolean shovel() { return stack.is(ItemTags.SHOVELS); }
        boolean damageable() { return stack.isDamageableItem(); }
        boolean block() { return stack.getItem() instanceof net.minecraft.world.item.BlockItem; }
    }

    static boolean yourOrNeed(BoryaEntity who, ItemStack stack) { return keepForWork(who, new Kind(stack)); }
    static int tier(ItemStack stack) { return priority(new Kind(stack)); }
    private static int category(ItemStack stack) { return group(new Kind(stack)); }

    public static ItemStack tossed(BoryaEntity who) {
        Vec3 gaze = who.getLookAngle();
        return ACCESS.discard(who, gaze.x, gaze.z);
    }

    @Override ItemStack nothing() { return ItemStack.EMPTY; }
    @Override void toss(BoryaEntity who, ItemStack stack, double dx, double dz) {
        Toss.underFeet(who, stack, who.position().add(dx, 0.0, dz));
    }

    public static BlockPos chest(BoryaEntity who, ServerLevel world3, double far) {
        return chest(who, world3, far, pos -> true);
    }

    static BlockPos chest(BoryaEntity who, ServerLevel world3, double far, java.util.function.Predicate<BlockPos> candidate) {
        return ACCESS.destination(who, world3, far, candidate, excess(who));
    }

    static List<BlockPos> stockPositions(ServerLevel level, int x, int z) {
        return ACCESS.positions(level, x, z);
    }

    static int rank(BoryaEntity who, BlockPos pos, Container box, ItemStack stack) {
        return StockRouting.rank(stack, HomeStorage.origin(who, pos, stack),
            box.getContainerSize(), box::getItem, ItemStack::isEmpty, HomeStorage::same, Excess::category);
    }

    static List<ItemStack> excess(BoryaEntity who) { return ACCESS.surplus(who); }

    static boolean placeExists(Container box, List<ItemStack> what, boolean meatStock) {
        return ACCESS.room(box, what, meatStock);
    }

    static boolean hasMeatToStore(BoryaEntity who) {
        return Butchercraft.option("meatStock") && excess(who).stream().anyMatch(Butchercraft::meat);
    }

    public static int placed2(BoryaEntity who, Container boxN) {
        return placed2(who, boxN, false);
    }

    static int placed2(BoryaEntity who, Container boxN, boolean meatStock) {
        return placed2(who, boxN, meatStock, null, 0);
    }

    static int placed2(BoryaEntity who, Container boxN, boolean meatStock, BlockPos target, double far) {
        return ACCESS.automatic(who, HouseholdAccess.world(who), boxN, meatStock, target, far);
    }

    static ItemStack inBoxN(Container box, ItemStack stack) { return ACCESS.fillBox(box, stack); }

    static boolean whole(BoryaEntity who, ServerLevel world3, BlockPos p) {
        return ACCESS.available(who, world3, p);
    }

    static boolean needDoes(BoryaEntity who, ItemEntity e) {
        return needed(new Kind(e.getItem()), e.getOwner() == who);
    }

    @Override void chunk(ServerLevel level, int cx, int cz, List<BlockPos> positions) {
        var chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk != null) positions.addAll(chunk.getBlockEntities().keySet());
    }

    @Override boolean loaded(ServerLevel world, BlockPos p) { return world.isLoaded(p); }
    @Override boolean atHome(HomeMemory.Home home, BlockPos p) { return BoryaBed.inHome(home, p); }
    @Override boolean trapped(ServerLevel world, BlockPos p) { return Box.trapped(world, p); }
    @Override boolean allowed(BoryaEntity who, ServerLevel world, BlockPos p) {
        return HomeStorage.allowed(world, p, who.home().home());
    }
    @Override boolean chestBlock(ServerLevel world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof ChestBlock; }
    @Override boolean barrel(ServerLevel world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof BarrelBlock; }
    @Override boolean meatBox(ServerLevel world, BlockPos p) { return Butchercraft.meatStock(world, p); }
    @Override boolean accepts(ItemStack stack, boolean meat) { return !Butchercraft.option("meatStock") || meat == Butchercraft.meat(stack); }
    @Override double distance(BoryaEntity who, BlockPos p) { return who.distanceToSqr(Vec3.atCenterOf(p)); }
    @Override BlockPos fixed(BlockPos p) { return p.immutable(); }
    @Override BlockPos other(ServerLevel world, BlockPos p) { return HomeStorage.other(world, p); }
    @Override boolean reachable(BoryaEntity who, ServerLevel world, BlockPos p) { return who.inventory().reachable(world, p); }
    @Override Container open(BoryaEntity who, ServerLevel world, BlockPos p) { return Box.at(world, who.home().home(), p); }
    @Override int preference(BoryaEntity who, BlockPos p, Container box, ItemStack stack) { return rank(who, p, box, stack); }
    @Override int size(Container box) { return box.getContainerSize(); }
    @Override int limit(Container box) { return box.getMaxStackSize(); }
    @Override ItemStack get(Container box, int i) { return box.getItem(i); }
    @Override void set(Container box, int i, ItemStack stack) { box.setItem(i, stack); }
    @Override boolean valid(Container box, int i, ItemStack stack) { return box.canPlaceItem(i, stack); }
    @Override boolean same(ItemStack a, ItemStack b) { return HomeStorage.same(a, b); }
    @Override int count(ItemStack stack) { return stack.getCount(); }
    @Override int max(ItemStack stack) { return stack.getMaxStackSize(); }
    @Override ItemStack copy(ItemStack stack, int n) { return stack.copyWithCount(n); }
    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override void add(ItemStack stack, int n) { stack.grow(n); }
    @Override void remove(ItemStack stack, int n) { stack.shrink(n); }
    @Override void changed(Container box) { box.setChanged(); }
    @Override ItemStack bag(BoryaEntity who, int i) { return HouseholdAccess.stack(who, i); }
    @Override ItemStack insert(BoryaEntity who, ItemStack stack) { return ((BoryaSack)who.bag()).addItem(stack); }
    @Override void clear(BoryaEntity who, int i) { who.bag().setItem(i, ItemStack.EMPTY); }
    @Override void remember(BoryaEntity who, BlockPos p, ItemStack stack) { HomeStorage.remember(who, p, stack); }
}
