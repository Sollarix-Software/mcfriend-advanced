package net.donila.friend.task;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipChests;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.donila.friend.box.HomeStorage;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.registry.Registry;

/** Действуем только внутри запомненного дома и перепроверяем цель после подхода. */
final class HouseholdHelp extends ChoreRoutine<BlockPos> {
    @Override double x(BlockPos pos) { return pos.getX(); }
    @Override double y(BlockPos pos) { return pos.getY(); }
    @Override double z(BlockPos pos) { return pos.getZ(); }
    @Override double distance(BoryaEntity who, double x, double y, double z) { return who.squaredDistanceTo(x, y, z); }

    @Override Iterable<BlockPos> around(BoryaEntity who, int radius) {
        BlockPos center = center(who);
        return BlockPos.iterate(center.add(-radius, -3, -radius), center.add(radius, 3, radius));
    }

    @Override boolean loaded(BoryaEntity who, BlockPos pos) {
        return loaded(HouseholdAccess.world(who), pos) && net.donila.friend.home.BoryaBed.inHome(home, pos);
    }
    @Override boolean canClose(BoryaEntity who, BlockPos pos) {
        ServerWorld world = HouseholdAccess.world(who);
        return canClose(world, pos, world.getBlockState(pos), who);
    }
    private BlockEntity selected;
    private BlockState state;

    @Override void release() { selected = null; state = null; }
    @Override BlockPos remember(BoryaEntity who, BlockPos pos) {
        ServerWorld world = HouseholdAccess.world(who);
        selected = world.getBlockEntity(pos);
        state = world.getBlockState(pos);
        return pos.toImmutable();
    }
    @Override Stove stove(BoryaEntity who, BlockPos pos) {
        ServerWorld world = HouseholdAccess.world(who);
        BlockState block = world.getBlockState(pos);
        if (!block.isOf(Blocks.FURNACE) && !block.isOf(Blocks.BLAST_FURNACE) && !block.isOf(Blocks.SMOKER)) return null;
        BlockEntity entity = world.getBlockEntity(pos);
        return entity instanceof AbstractFurnaceBlockEntity ? new Stove(world, pos, (AbstractFurnaceBlockEntity)entity) : null;
    }

    static boolean rescued(BoryaEntity who, int slot) { return false; } // 1.16.5 stores rescues outside the bag.

    @Override int sortable(BoryaEntity who, BlockPos pos, int best) {
        ServerWorld world = HouseholdAccess.world(who);
        if (!storage(world.getBlockState(pos))) return -1;
        BlockEntity entity = world.getBlockEntity(pos);
        if (!(entity instanceof Inventory) || !unlocked(entity)) return -1;
        Inventory box = storageAt(world, pos);
        if (box == null) return -1;
        return bestSlot(who, best, i -> FriendshipChests.rank(world, pos, who.bag().getStack(i)),
                i -> Excess.placeExists(box, java.util.Collections.singletonList(who.bag().getStack(i))));
    }
    @Override boolean tracksSlot() { return true; }
    @Override BlockPos center(BoryaEntity who) { return new BlockPos(home.x(), who.getY(), home.z()); }
    @Override boolean unchanged(BoryaEntity who) {
        ServerWorld world = HouseholdAccess.world(who);
        return state == world.getBlockState(target) && selected == world.getBlockEntity(target);
    }
    @Override void close(BoryaEntity who) {
        HouseholdAccess.world(who).setBlockState(target, state.with(Properties.OPEN, false), 3);
    }

    @Override boolean unlockedTarget() { return unlocked(selected); }

    @Override void sortContents(BoryaEntity who) {
        ServerWorld world = HouseholdAccess.world(who);
        ItemStack stack = who.bag().getStack(source);
        Inventory into = storageAt(world, target);
        placeSelected(who, Excess.ACCESS, into, stack, () -> FriendshipChests.rank(world, target, stack),
            net.donila.friend.entity.BoryaSack::canMerge);
    }

    @Override boolean visible(BoryaEntity who, BlockPos target) {
        Vec3d eye = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        BlockHitResult hit = who.getEntityWorld().raycast(new RaycastContext(eye, Vec3d.ofCenter(target),
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who));
        return hit.getType() == HitResult.Type.MISS || target.equals(hit.getBlockPos());
    }

    private static boolean loaded(ServerWorld world, BlockPos pos) {
        return world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static boolean storage(BlockState block) {
        return block.isOf(Blocks.BARREL) || block.isOf(Blocks.CHEST);
    }

    private Inventory storageAt(ServerWorld world, BlockPos pos) {
        if (!HomeStorage.allowed(world, pos, home)) return null;
        BlockEntity other = world.getBlockEntity(HomeStorage.other(world, pos));
        if (other == null || !unlocked(other)) return null;
        return net.donila.friend.box.Box.at(world, home, pos);
    }

    private static boolean unlocked(BlockEntity entity) {
        NbtCompound data = entity.writeNbt(new NbtCompound());
        return ChoreRoutine.unlocked(data.contains("LootTable"), data.getString("Lock"));
    }

    private static boolean canClose(ServerWorld world, BlockPos pos, BlockState block, BoryaEntity who) {
        boolean door = block.getBlock() instanceof DoorBlock && !block.isOf(Blocks.IRON_DOOR)
            && block.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        return closable(door, block.getBlock() instanceof FenceGateBlock, () -> block.get(Properties.OPEN),
                () -> block.get(Properties.POWERED) || world.isReceivingRedstonePower(pos)
                        || door && world.isReceivingRedstonePower(pos.up()),
                () -> world.getEntitiesByClass(LivingEntity.class, new Box(pos).expand(1.0), e -> e != who && e.isAlive()).isEmpty());
    }

    static void fuel(ServerWorld world, BlockPos pos, AbstractFurnaceBlockEntity furnace, ItemStack stack) {
        new Stove(world, pos, furnace).refillSelected(stack);
    }

    static void transfer(Inventory into, int slot, ItemStack source, int limit) {
        transferStack(Excess.ACCESS, into, slot, source, limit, net.donila.friend.entity.BoryaSack::canMerge, true);
    }

    static final class Stove extends Refuelling<ItemStack, Inventory> {
        private final ServerWorld world;
        private final BlockPos pos;

        Stove(ServerWorld world, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
            super(Excess.ACCESS, furnace, true);
            this.world = world;
            this.pos = pos;
        }

        boolean present() { return loaded(world, pos) && world.getBlockEntity(pos) == furnace; }
        boolean unlocked() { return HouseholdHelp.unlocked((AbstractFurnaceBlockEntity)furnace); }
        boolean burning() { return false; }
        boolean protectedFuel(BoryaEntity who, int slot, ItemStack stack) { return stack.hasTag(); }
        boolean coalBlock(ItemStack stack) { return stack.getItem() == net.minecraft.item.Items.COAL_BLOCK; }
        boolean same(ItemStack a, ItemStack b) { return net.donila.friend.entity.BoryaSack.canMerge(a, b); }
        String key(ItemStack stack) { return Registry.ITEM.getId(stack.getItem()).toString(); }
    }
}
