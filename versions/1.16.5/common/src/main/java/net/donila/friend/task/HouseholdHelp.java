package net.donila.friend.task;

import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.FriendshipChests;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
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
final class HouseholdHelp implements Task {
    private final HelpApproach approach = new HelpApproach();
    private HomeMemory.Home home;
    private BlockPos target;
    private BlockEntity selected;
    private BlockState state;
    private long nextScan;
    private int source;

    public String name() { return "Помощь по хозяйству"; }
    public int rank() { return 8; }
    public boolean done(BoryaEntity who) { return target == null; }
    public void begin(BoryaEntity who) { approach.begin(who); }
    public void end(BoryaEntity who) {
        target = null;
        selected = null;
        home = null;
        state = null;
    }

    private static double[] coordinates(float[] values) {
        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++) result[i] = values[i];
        return result;
    }

    private static boolean visible(BoryaEntity who, BlockPos target) {
        Vec3d eye = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        BlockHitResult hit = who.getEntityWorld().raycast(new RaycastContext(eye, Vec3d.ofCenter(target),
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who));
        return hit.getType() == HitResult.Type.MISS || target.equals(hit.getBlockPos());
    }

    private static boolean allowed(BoryaEntity who) {
        return who.byHome() && HouseholdChests.mayWork(who)
            && FriendshipProgress.active(FriendshipRules.HOUSEHOLD_HELP, who, FriendshipOwner.owner(who));
    }

    public boolean claims(BoryaEntity who) {
        if (!(who.getEntityWorld() instanceof ServerWorld) || !approach.ready(who)
                || !FriendshipProgress.learned(FriendshipRules.HOUSEHOLD_HELP)) return false;
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (world.getTime() < nextScan || !allowed(who)) return false;
        nextScan = world.getTime() + 200;
        home = who.home().home();
        if (home == null || home.cornerX().length < 3 || home.cornerX().length != home.cornerZ().length) return false;
        Zones.Zone area = new Zones.Zone(coordinates(home.cornerX()), coordinates(home.cornerZ()), home.lower(), home.top(), 0);
        BlockPos center = new BlockPos(home.x(), who.getY(), home.z());
        for (BlockPos pos : BlockPos.iterate(center.add(-12, -3, -12), center.add(12, 3, 12))) {
            if (pos.getY() < home.lower() || pos.getY() > home.top() || !loaded(world, pos)) continue;
            BlockState block = world.getBlockState(pos);
            if (!storage(block) && !block.isOf(Blocks.FURNACE) && !block.isOf(Blocks.BLAST_FURNACE)
                    && !block.isOf(Blocks.SMOKER) && !(block.getBlock() instanceof DoorBlock)
                    && !(block.getBlock() instanceof FenceGateBlock)) continue;
            if (!HomeGuess.inside(area, pos.getX() + 0.5, pos.getZ() + 0.5)) continue;
            BlockEntity entity = world.getBlockEntity(pos);
            source = -1;
            if (entity instanceof Inventory && unlocked(entity)) {
                boolean furnace = entity instanceof AbstractFurnaceBlockEntity;
                if (!furnace && !storage(block)) continue;
                for (int i = furnace ? 0 : 2; i < BoryaSkills.bagSlots(); i++) {
                    ItemStack stack = who.bag().getStack(i);
                    if (stack.isEmpty()) continue;
                    if (furnace ? canFuel((Inventory) entity, stack) : FriendshipChests.accepts(world, pos, stack)) {
                        source = i;
                        break;
                    }
                }
                if (source < 0) continue;
            } else if (!canClose(world, pos, block, who)) continue;
            target = pos.toImmutable();
            state = block;
            selected = entity;
            return true;
        }
        end(who);
        return false;
    }

    private static boolean loaded(ServerWorld world, BlockPos pos) {
        return world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static boolean storage(BlockState block) {
        return block.isOf(Blocks.BARREL) || block.isOf(Blocks.CHEST) && block.get(Properties.CHEST_TYPE) == ChestType.SINGLE;
    }

    private static boolean unlocked(BlockEntity entity) {
        NbtCompound data = entity.writeNbt(new NbtCompound());
        return !data.contains("LootTable") && data.getString("Lock").isEmpty();
    }

    private static boolean canClose(ServerWorld world, BlockPos pos, BlockState block, BoryaEntity who) {
        boolean door = block.getBlock() instanceof DoorBlock && !block.isOf(Blocks.IRON_DOOR)
            && block.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        return (door || block.getBlock() instanceof FenceGateBlock) && block.get(Properties.OPEN)
            && !block.get(Properties.POWERED) && !world.isReceivingRedstonePower(pos)
            && (!door || !world.isReceivingRedstonePower(pos.up()))
            && world.getEntitiesByClass(LivingEntity.class, new Box(pos).expand(1.0), e -> e != who && e.isAlive()).isEmpty();
    }

    private static boolean canFuel(Inventory furnace, ItemStack stack) {
        return !furnace.getStack(0).isEmpty() && furnace.getStack(1).isEmpty() && furnace.isValid(1, stack)
            && !stack.hasTag() && FriendshipRules.safeFurnaceFuel(Registry.ITEM.getId(stack.getItem()).toString(), stack.getCount());
    }

    public void tick(BoryaEntity who) {
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (target == null || !allowed(who) || home != who.home().home() || !loaded(world, target)
                || state != world.getBlockState(target) || selected != world.getBlockEntity(target)) {
            end(who);
            return;
        }
        double x = target.getX() + 0.5, y = target.getY(), z = target.getZ() + 0.5;
        if (who.squaredDistanceTo(x, y, z) > 6.25
                || !visible(who, target)) {
            if (!approach.advance(who, x, y, z, 1.0)) end(who);
            return;
        }
        if (source == -1) {
            if (canClose(world, target, state, who)) world.setBlockState(target, state.with(Properties.OPEN, false), 3);
        } else if (source < BoryaSkills.bagSlots() && unlocked(selected)) {
            ItemStack stack = who.bag().getStack(source);
            Inventory into = (Inventory) selected;
            if (selected instanceof AbstractFurnaceBlockEntity) {
                fuel(world, target, (AbstractFurnaceBlockEntity) selected, stack);
            } else if (FriendshipChests.accepts(world, target, stack)) {
                for (int slot = 0; slot < into.size() && !stack.isEmpty(); slot++)
                    transfer(into, slot, stack, stack.getCount());
            }
            who.bag().markDirty();
        }
        end(who);
    }

    static void fuel(ServerWorld world, BlockPos pos, AbstractFurnaceBlockEntity furnace, ItemStack stack) {
        if (furnace != null && loaded(world, pos) && world.getBlockEntity(pos) == furnace
                && unlocked(furnace) && canFuel(furnace, stack)) transfer(furnace, 1, stack, 1);
    }

    static void transfer(Inventory into, int slot, ItemStack source, int limit) {
        ItemStack old = into.getStack(slot);
        if (!into.isValid(slot, source) || !old.isEmpty() && !net.donila.friend.entity.BoryaSack.canMerge(old, source)) return;
        int before = old.getCount();
        int room = Math.min(into.getMaxCountPerStack(), source.getMaxCount()) - before;
        int amount = Math.min(room, Math.min(source.getCount(), limit));
        if (amount <= 0) return;
        ItemStack next = source.copy();
        next.setCount(before + amount);
        into.setStack(slot, next);
        ItemStack actual = into.getStack(slot);
        if (net.donila.friend.entity.BoryaSack.canMerge(actual, source)) source.decrement(Math.max(0, Math.min(amount, actual.getCount() - before)));
        into.markDirty();
    }
}
