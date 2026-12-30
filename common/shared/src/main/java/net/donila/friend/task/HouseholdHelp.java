package net.donila.friend.task;
import net.donila.friend.box.Box;
import net.donila.friend.platform.FurnaceData;
import net.donila.friend.platform.GameCompat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.FriendshipChests;
import net.donila.friend.skills.FriendshipLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Топливо в печи, закрытие дверей и раскладка по помеченным сундукам. */
final class HouseholdHelp extends ChoreRoutine<BlockPos> {
    @Override double x(BlockPos pos) { return pos.getX(); }
    @Override double y(BlockPos pos) { return pos.getY(); }
    @Override double z(BlockPos pos) { return pos.getZ(); }
    @Override double distance(BoryaEntity who, double x, double y, double z) { return who.distanceToSqr(x, y, z); }

    @Override Iterable<BlockPos> around(BoryaEntity who, int radius) {
        BlockPos center = BlockPos.containing(home.x(), who.getY(), home.z());
        return BlockPos.betweenClosed(center.offset(-radius, -3, -radius), center.offset(radius, 3, radius));
    }

    @Override boolean loaded(BoryaEntity who, BlockPos pos) {
        return HouseholdAccess.world(who).hasChunkAt(pos) && net.donila.friend.home.BoryaBed.inHome(home, pos);
    }
    @Override boolean canClose(BoryaEntity who, BlockPos pos) {
        ServerLevel world = HouseholdAccess.world(who);
        return canClose(who, world, pos, world.getBlockState(pos));
    }
    @Override void release() {}
    @Override BlockPos remember(BoryaEntity who, BlockPos pos) { return pos.immutable(); }
    @Override Stove stove(BoryaEntity who, BlockPos pos) {
        ServerLevel world = HouseholdAccess.world(who);
        return world.getBlockState(pos).hasBlockEntity() && world.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace
            ? new Stove(world, pos, furnace) : null;
    }
    @Override int sortable(BoryaEntity who, BlockPos pos, int best) { return -1; }
    @Override boolean tracksSlot() { return false; }
    @Override boolean unlockedTarget() { return true; }
    @Override BlockPos center(BoryaEntity who) { return BlockPos.containing(home.x(), who.getY(), home.z()); }
    @Override boolean unchanged(BoryaEntity who) { return true; }
    @Override void close(BoryaEntity who) { close(who, HouseholdAccess.world(who), target); }
    @Override void sortContents(BoryaEntity who) { sort(who, HouseholdAccess.world(who)); }

    static boolean rescued(BoryaEntity who, int slot) { return FriendshipLoot.rescued(who, slot); }
    static void fuel(BoryaEntity who, ServerLevel world, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        new Stove(world, pos, furnace).refillFromBag(who);
    }

    private static boolean powered(ServerLevel world, BlockPos pos, BlockState state) {
        return state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED)
            || world.hasNeighborSignal(pos)
            || state.getBlock() instanceof DoorBlock && world.hasNeighborSignal(pos.above());
    }

    private static boolean canClose(BoryaEntity who, ServerLevel world, BlockPos pos, BlockState state) {
        boolean door = state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                && !state.is(net.minecraft.world.level.block.Blocks.IRON_DOOR);
        return closable(door, state.getBlock() instanceof FenceGateBlock,
                () -> state.getValue(BlockStateProperties.OPEN), () -> powered(world, pos, state),
                () -> world.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 3.0, p -> true) == null
                        && world.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                                new net.minecraft.world.phys.AABB(pos).inflate(3.0), mob -> mob != who && mob.isAlive()).isEmpty());
    }

    private static void close(BoryaEntity who, ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        closeDoor(state, block -> block.hasProperty(BlockStateProperties.OPEN) && block.getValue(BlockStateProperties.OPEN),
            () -> powered(world, pos, state),
            () -> world.setBlock(pos, state.setValue(BlockStateProperties.OPEN, false), 3),
            block -> block.getBlock() instanceof DoorBlock,
            () -> {
                BlockPos upper = pos.above();
                BlockState up = world.getBlockState(upper);
                if (up.hasProperty(BlockStateProperties.OPEN)) world.setBlock(upper, up.setValue(BlockStateProperties.OPEN, false), 3);
            }, () -> who.friendshipState().lastDoorClose = world.getGameTime());
    }

    @Override boolean visible(BoryaEntity who, BlockPos target) {
        BlockHitResult hit = who.level().clip(new ClipContext(who.getEyePosition(), Vec3.atCenterOf(target),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
        return hit.getType() == HitResult.Type.MISS || target.equals(hit.getBlockPos());
    }

    private static void sort(BoryaEntity who, ServerLevel world) {
        HomeMemory.Home home = who.home().home();
        BlockPos center = BlockPos.containing(home.x(), who.getY(), home.z());
        var candidates = FriendshipChests.candidates(world, center, home);
        sortBag(who, Excess.ACCESS, who.bag(), stack -> FriendshipChests.find(world, home, candidates, stack));
    }

    static final class Stove extends Refuelling<ItemStack, Container> {
        private final ServerLevel world;
        private final BlockPos pos;

        Stove(ServerLevel world, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
            super(Excess.ACCESS, furnace, false);
            this.world = world;
            this.pos = pos.immutable();
        }

        boolean present() { return world.hasChunkAt(pos) && world.getBlockEntity(pos) == furnace; }
        boolean unlocked() { return Box.unlocked(world, (AbstractFurnaceBlockEntity)furnace); }
        boolean burning() { return FurnaceData.burnTime(world, (AbstractFurnaceBlockEntity)furnace) > 0; }
        boolean protectedFuel(BoryaEntity who, int slot, ItemStack stack) { return rescued(who, slot); }
        boolean coalBlock(ItemStack stack) { return stack.is(net.minecraft.world.item.Items.COAL_BLOCK); }
        boolean same(ItemStack a, ItemStack b) { return GameCompat.same(a, b); }
        String key(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }
    }
}
