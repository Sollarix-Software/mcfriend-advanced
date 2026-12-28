package net.donila.friend.task;
import net.donila.friend.shim.ItemOwner;
import net.minecraft.item.ShovelItem;
import net.donila.friend.shim.Stacks;
import net.donila.friend.box.StockRouting;
import net.donila.friend.box.HomeStorage;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Excess extends StockTransfer<ItemStack, Inventory, BlockPos, ServerWorld> {
    static final Excess ACCESS = new Excess();

    private Excess() {}

    static boolean reserved(BoryaEntity who, int slot) {
        return false;
    }

    static final class Kind {
        final ItemStack stack;
        Kind(ItemStack stack) { this.stack = stack; }
        boolean food() { return stack.getItem().isFood(); }
        boolean bed() { return stack.getItem().isIn(ItemTags.BEDS); }
        boolean log() { return stack.getItem().isIn(ItemTags.LOGS); }
        boolean tree() { return stack.getItem().isIn(ItemTags.PLANKS) || stack.getItem().isIn(ItemTags.SAPLINGS); }
        boolean simple() {
            return stack.getItem() == Items.GRAVEL
                || stack.getItem() == Items.SAND
                || stack.getItem() == Items.RED_SAND
                || stack.getItem() == Items.FLINT
                || stack.getItem().isIn(ItemTags.SAPLINGS)
                || stack.getItem() == Items.STICK
                || (stack.getItem() == Items.BEETROOT_SEEDS
                || stack.getItem() == Items.PUMPKIN_SEEDS
                || stack.getItem() == Items.MELON_SEEDS
                || stack.getItem() == Items.POTATO
                || stack.getItem() == Items.CARROT)
                || stack.getItem() == Items.WHEAT_SEEDS
                || BoryaSack.block(stack)
                || stack.getItem() == Items.ANDESITE
                || stack.getItem() == Items.DIORITE
                || stack.getItem() == Items.GRANITE
                || stack.getItem() == Items.NETHERRACK
                || stack.getItem() == Items.DEAD_BUSH
                || stack.getItem() == Items.GRASS
                || stack.getItem() == Items.FERN
                || stack.getItem() == Items.CLAY_BALL
                || stack.getItem() == Items.STONE;
        }
        boolean animal() { return stack.getItem() == Items.LEATHER || stack.getItem() == Items.FEATHER || stack.getItem().isIn(ItemTags.WOOL); }
        boolean armor() { return stack.getItem() instanceof ArmorItem; }
        boolean shovel() { return stack.getItem() instanceof ShovelItem; }
        boolean damageable() { return stack.isDamageable(); }
        boolean block() { return stack.getItem() instanceof net.minecraft.item.BlockItem; }
    }

    static boolean yourOrNeed(BoryaEntity who, ItemStack stack) { return keepForWork(who, new Kind(stack)); }
    static int tier(ItemStack stack) { return priority(new Kind(stack)); }
    private static int category(ItemStack stack) { return group(new Kind(stack)); }

    public static ItemStack tossed(BoryaEntity who) {
        Vec3d gaze = who.getRotationVector();
        return ACCESS.discard(who, gaze.x, gaze.z);
    }

    @Override ItemStack nothing() { return ItemStack.EMPTY; }
    @Override void toss(BoryaEntity who, ItemStack stack, double dx, double dz) {
        Toss.underFeet(who, stack, who.getPos().add(dx, 0.0, dz));
    }

    public static BlockPos chest(BoryaEntity who, ServerWorld world3, double far) {
        return chest(who, world3, far, pos -> true);
    }

    static BlockPos chest(BoryaEntity who, ServerWorld world3, double far, java.util.function.Predicate<BlockPos> candidate) {
        return ACCESS.destination(who, world3, far, candidate, excess(who));
    }

    static List<BlockPos> stockPositions(ServerWorld level, int x, int z) {
        return ACCESS.positions(level, x, z);
    }

    static int rank(BoryaEntity who, BlockPos pos, Inventory box, ItemStack stack) {
        return StockRouting.rank(stack, HomeStorage.origin(who, pos, stack),
            box.size(), box::getStack, ItemStack::isEmpty, HomeStorage::same, Excess::category);
    }

    static List<ItemStack> excess(BoryaEntity who) { return ACCESS.surplus(who); }

    static boolean placeExists(Inventory box, List<ItemStack> what) {
        return ACCESS.room(box, what, false);
    }

    public static int placed2(BoryaEntity who, Inventory boxN) {
        return placed2(who, boxN, null, 0);
    }

    static int placed2(BoryaEntity who, Inventory boxN, BlockPos target, double far) {
        return ACCESS.automatic(who, HouseholdAccess.world(who), boxN, false, target, far);
    }

    static ItemStack inBoxN(Inventory box, ItemStack stack) { return ACCESS.fillBox(box, stack); }

    static boolean whole(BoryaEntity who, ServerWorld world3, BlockPos p) {
        return ACCESS.available(who, world3, p);
    }

    static boolean needDoes(BoryaEntity who, ItemEntity e) {
        return needed(new Kind(e.getStack()), ItemOwner.of(e) == who);
    }

    @Override void chunk(ServerWorld level, int cx, int cz, List<BlockPos> positions) {
        if (!level.getChunkManager().isChunkLoaded(cx, cz)) return;
        net.minecraft.world.chunk.WorldChunk chunk = level.getChunk(cx, cz);
        if (chunk != null) positions.addAll(chunk.getBlockEntities().keySet());
    }

    @Override boolean loaded(ServerWorld world, BlockPos p) { return world.getChunkManager().isChunkLoaded(p.getX() >> 4, p.getZ() >> 4); }
    @Override boolean atHome(HomeMemory.Home home, BlockPos p) { return BoryaBed.inHome(home, p); }
    @Override boolean trapped(ServerWorld world, BlockPos p) { return Box.trapped(world, p); }
    @Override boolean allowed(BoryaEntity who, ServerWorld world, BlockPos p) {
        return HomeStorage.allowed(world, p, who.home().home());
    }
    @Override boolean chestBlock(ServerWorld world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof ChestBlock; }
    @Override boolean barrel(ServerWorld world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof net.minecraft.block.BarrelBlock; }
    @Override boolean meatBox(ServerWorld world, BlockPos p) { return false; }
    @Override boolean accepts(ItemStack stack, boolean meat) { return true; }
    @Override double distance(BoryaEntity who, BlockPos p) { return who.squaredDistanceTo(Vec3d.ofCenter(p)); }
    @Override BlockPos fixed(BlockPos p) { return p.toImmutable(); }
    @Override BlockPos other(ServerWorld world, BlockPos p) { return HomeStorage.other(world, p); }
    @Override boolean reachable(BoryaEntity who, ServerWorld world, BlockPos p) { return who.inventory().reachable(world, p); }
    @Override Inventory open(BoryaEntity who, ServerWorld world, BlockPos p) { return Box.at(world, who.home().home(), p); }
    @Override int preference(BoryaEntity who, BlockPos p, Inventory box, ItemStack stack) { return rank(who, p, box, stack); }
    @Override int size(Inventory box) { return box.size(); }
    @Override int limit(Inventory box) { return box.getMaxCountPerStack(); }
    @Override ItemStack get(Inventory box, int i) { return box.getStack(i); }
    @Override void set(Inventory box, int i, ItemStack stack) { box.setStack(i, stack); }
    @Override boolean valid(Inventory box, int i, ItemStack stack) { return box.isValid(i, stack); }
    @Override boolean same(ItemStack a, ItemStack b) { return HomeStorage.same(a, b); }
    @Override int count(ItemStack stack) { return stack.getCount(); }
    @Override int max(ItemStack stack) { return stack.getMaxCount(); }
    @Override ItemStack copy(ItemStack stack, int n) { return Stacks.copyWithCount(stack, n); }
    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override void add(ItemStack stack, int n) { stack.increment(n); }
    @Override void remove(ItemStack stack, int n) { stack.decrement(n); }
    @Override void changed(Inventory box) { box.markDirty(); }
    @Override ItemStack bag(BoryaEntity who, int i) { return HouseholdAccess.stack(who, i); }
    @Override ItemStack insert(BoryaEntity who, ItemStack stack) { return ((BoryaSack)who.bag()).addStack(stack); }
    @Override void clear(BoryaEntity who, int i) { who.bag().setStack(i, ItemStack.EMPTY); }
    @Override void remember(BoryaEntity who, BlockPos p, ItemStack stack) { HomeStorage.remember(who, p, stack); }
}
