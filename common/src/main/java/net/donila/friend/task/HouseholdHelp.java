package net.donila.friend.task;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.FriendshipChests;
import net.donila.friend.skills.FriendshipLoot;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Топливо в печи, закрытие дверей и раскладка по помеченным сундукам. */
final class HouseholdHelp implements Task {
    private final HelpApproach approach = new HelpApproach();
    private long nextScan;
    private BlockPos target;
    private String mode;
    private AbstractFurnaceBlockEntity selectedFurnace;

    @Override
    public String name() {
        return "Помощь по хозяйству";
    }

    @Override
    public int rank() {
        return 8;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!approach.ready(who)) return false;
        if (!who.byHome() || !HouseholdChests.mayWork(who)
            || !FriendshipProgress.active(FriendshipRules.HOUSEHOLD_HELP, who, FriendshipOwner.owner(who))
            || !(who.level() instanceof ServerLevel world)) {
            return false;
        }
        long now = world.getGameTime();
        if (now < nextScan || now < who.friendshipState().lastHousehold + 400) {
            return false;
        }
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return false;
        }
        BlockPos center = BlockPos.containing(home.x(), who.getY(), home.z());
        nextScan = now + 100;
        BlockPos furnace = findFurnace(world, center);
        if (furnace != null) {
            this.target = furnace;
            this.selectedFurnace = (AbstractFurnaceBlockEntity) world.getBlockEntity(furnace);
            this.mode = "fuel";
            return true;
        }
        BlockPos door = findDoor(world, who, center);
        if (door != null && now >= who.friendshipState().lastDoorClose + 200) {
            this.target = door;
            this.mode = "door";
            return true;
        }
        if (hasSortable(who)) {
            this.target = center;
            this.mode = "sort";
            return true;
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.target == null || !(who.level() instanceof ServerLevel world)) {
            this.selectedFurnace = null;
            this.target = null;
            return;
        }
        if (who.distanceToSqr(this.target.getX() + 0.5, this.target.getY(), this.target.getZ() + 0.5) > 6.25
                || !visible(who, target)) {
            if (!approach.advance(who, this.target.getX() + 0.5, this.target.getY(), this.target.getZ() + 0.5, 1.0)) end(who);
            return;
        }
        switch (this.mode) {
            case "fuel" -> fuel(who, world, this.target, this.selectedFurnace);
            case "door" -> close(who, world, this.target);
            case "sort" -> sort(who, world);
            default -> {
            }
        }
        who.friendshipState().lastHousehold = world.getGameTime();
        this.selectedFurnace = null;
        this.target = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.selectedFurnace = null;
        this.target = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.target == null;
    }

    private static BlockPos findFurnace(ServerLevel world, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -3, -16), center.offset(16, 3, 16))) {
            if (world.hasChunkAt(pos) && world.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace
                && !furnace.getItem(0).isEmpty()
                && furnace.getItem(1).isEmpty()
                && furnace.saveWithoutMetadata(world.registryAccess()).getShort("BurnTime") <= 0) {
                return pos.immutable();
            }
        }
        return null;
    }

    static void fuel(BoryaEntity who, ServerLevel world, BlockPos pos, AbstractFurnaceBlockEntity furnace) {
        if (furnace == null || !world.hasChunkAt(pos) || world.getBlockEntity(pos) != furnace
            || furnace.getItem(0).isEmpty() || !HouseholdChests.mayWork(who)) {
            return;
        }
        BoryaSack bag = (BoryaSack) who.bag();
        for (int i = 0; i < 27; i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!FriendshipRules.safeFurnaceFuel(id, stack.getCount()) || FriendshipLoot.rescued(who, i)) {
                continue;
            }
            int put = stack.is(net.minecraft.world.item.Items.COAL_BLOCK) ? 1 : Math.min(8, stack.getCount());
            ItemStack current = furnace.getItem(1);
            if (!furnace.canPlaceItem(1, stack)
                || (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack))) {
                continue;
            }
            int limit = Math.min(furnace.getMaxStackSize(), stack.getMaxStackSize());
            put = Math.min(put, limit - current.getCount());
            if (put <= 0) return;
            int before = current.getCount();
            furnace.setItem(1, stack.copyWithCount(before + put));
            ItemStack result = furnace.getItem(1);
            if (!ItemStack.isSameItemSameComponents(result, stack)) return;
            stack.shrink(Math.clamp(result.getCount() - before, 0, put));
            furnace.setChanged();
            bag.setChanged();
            return;
        }
    }

    private static BlockPos findDoor(ServerLevel world, BoryaEntity who, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -3, -16), center.offset(16, 3, 16))) {
            if (!world.hasChunkAt(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock) {
                if (state.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) {
                    continue;
                }
                if (!state.getValue(BlockStateProperties.OPEN) || state.is(net.minecraft.world.level.block.Blocks.IRON_DOOR)
                    || world.hasNeighborSignal(pos)) {
                    continue;
                }
            } else if (state.getBlock() instanceof FenceGateBlock) {
                if (!state.getValue(BlockStateProperties.OPEN) || world.hasNeighborSignal(pos)) {
                    continue;
                }
            } else {
                continue;
            }
            if (world.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 3.0, p -> true) != null) {
                continue;
            }
            if (!world.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(pos).inflate(3.0)).isEmpty()) {
                continue;
            }
            return pos.immutable();
        }
        return null;
    }

    private static void close(BoryaEntity who, ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN)
            && !world.hasNeighborSignal(pos)) {
            world.setBlock(pos, state.setValue(BlockStateProperties.OPEN, false), 3);
            if (state.getBlock() instanceof DoorBlock) {
                BlockPos upper = pos.above();
                BlockState up = world.getBlockState(upper);
                if (up.hasProperty(BlockStateProperties.OPEN)) {
                    world.setBlock(upper, up.setValue(BlockStateProperties.OPEN, false), 3);
                }
            }
            who.friendshipState().lastDoorClose = world.getGameTime();
        }
    }

    private static boolean visible(BoryaEntity who, BlockPos target) {
        BlockHitResult hit = who.level().clip(new ClipContext(who.getEyePosition(), Vec3.atCenterOf(target),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
        return hit.getType() == HitResult.Type.MISS || target.equals(hit.getBlockPos());
    }

    private static boolean hasSortable(BoryaEntity who) {
        for (int i = 0; i < 27; i++) {
            if (!who.bag().getItem(i).isEmpty() && !FriendshipLoot.rescued(who, i) && i >= 2) {
                return true;
            }
        }
        return false;
    }

    private static void sort(BoryaEntity who, ServerLevel world) {
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return;
        }
        BlockPos center = BlockPos.containing(home.x(), who.getY(), home.z());
        var candidates = FriendshipChests.candidates(world, center);
        BoryaSack bag = (BoryaSack) who.bag();
        for (int i = 2; i < 27; i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty() || FriendshipLoot.rescued(who, i)) {
                continue;
            }
            Container chest = FriendshipChests.find(world, candidates, stack);
            if (chest == null) {
                continue;
            }
            ItemStack leftover = insert(chest, stack.copy());
            bag.setItem(i, leftover);
        }
        bag.setChanged();
    }

    private static ItemStack insert(Container container, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int i = 0; i < container.getContainerSize() && !remaining.isEmpty(); i++) {
            ItemStack there = container.getItem(i);
            if (there.isEmpty()) {
                container.setItem(i, remaining);
                remaining = ItemStack.EMPTY;
            } else if (ItemStack.isSameItemSameComponents(there, remaining)
                && there.getCount() < there.getMaxStackSize()) {
                int move = Math.min(remaining.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(move);
                remaining.shrink(move);
            }
        }
        container.setChanged();
        return remaining;
    }
}
