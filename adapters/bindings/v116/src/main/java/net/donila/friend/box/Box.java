/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.box;
import net.donila.friend.shim.Stacks;
import java.util.function.Predicate;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.TrappedChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Box {
    public static boolean mineAccessible(net.minecraft.server.world.ServerWorld level, BlockPos pos) {
        net.minecraft.block.entity.BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) return false;
        net.minecraft.nbt.NbtCompound tag = entity.writeNbt(new net.minecraft.nbt.NbtCompound());
        return !tag.contains("Lock") && !tag.contains("LootTable");
    }

    private Box() {
    }

    public static Inventory at(net.minecraft.server.world.ServerWorld level, net.donila.friend.home.HomeMemory.Home home, BlockPos pos) {
        return HomeStorage.allowed(level, pos, home) ? at(level, pos) : null;
    }

    public static Inventory at(World level, BlockPos where) {
        Inventory box;
        if (Box.trapped(level, where)) {
            return null;
        }
        BlockState state = level.getBlockState(where);
        Block block = state.getBlock();
        if (block instanceof ChestBlock) {
            ChestBlock chest = (ChestBlock)block;
            return ChestBlock.getInventory((ChestBlock)chest, (BlockState)state, (World)level, (BlockPos)where, (boolean)true);
        }
        BlockEntity entity = level.getBlockEntity(where);
        return entity instanceof Inventory ? (box = (Inventory)entity) : null;
    }

    public static boolean trapped(World level, BlockPos where) {
        return level.getBlockState(where).getBlock() instanceof TrappedChestBlock;
    }

    public static boolean visible(World level, Vec3d eyes, BlockPos where) {
        BlockHitResult hit = level.raycast(new RaycastContext(eyes, Vec3d.ofCenter((Vec3i)where), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (net.minecraft.entity.Entity)null));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(where);
    }

    public static void open(World level, BlockPos where) {
        Box.lid(level, where, true);
    }

    public static void close(World level, BlockPos where) {
        Box.lid(level, where, false);
    }

    private static void lid(World level, BlockPos where, boolean open) {
        BlockState state = level.getBlockState(where);
        if (state.getBlock() instanceof ChestBlock) {
            level.addSyncedBlockEvent(where, state.getBlock(), 1, open ? 1 : 0);
            Direction other = ChestBlock.getFacing((BlockState)state);
            if (state.get((Property)Properties.CHEST_TYPE) != ChestType.SINGLE) {
                BlockPos half = where.offset(other);
                level.addSyncedBlockEvent(half, level.getBlockState(half).getBlock(), 1, open ? 1 : 0);
            }
            Box.sound(level, where, open ? SoundEvents.BLOCK_CHEST_OPEN : SoundEvents.BLOCK_CHEST_CLOSE);
            return;
        }
        if (state.getBlock() instanceof BarrelBlock) {
            // У бочки крышка - свойство OPEN блока, а не blockEvent, как у сундука; ставим его так же, как сама бочка, когда её открывает игрок.
            if (state.get(BarrelBlock.OPEN) != open) {
                level.setBlockState(where, (BlockState)state.with((Property)BarrelBlock.OPEN, (Comparable)Boolean.valueOf(open)), 3);
            }
            Box.sound(level, where, open ? SoundEvents.BLOCK_BARREL_OPEN : SoundEvents.BLOCK_BARREL_CLOSE);
        }
    }

    private static void sound(World level, BlockPos where, SoundEvent what) {
        level.playSound(null, (double)where.getX() + 0.5, (double)where.getY() + 0.5, (double)where.getZ() + 0.5, what, SoundCategory.BLOCKS, 0.5f, level.getRandom().nextFloat() * 0.1f + 0.9f);
    }

    public static int capacity(Inventory box, ItemStack stack) {
        return StorageMoves.limit(stack.getMaxCount(), box.getMaxCountPerStack());
    }

    private static final StorageMoves<Inventory, ItemStack> MOVES = new StorageMoves<Inventory, ItemStack>() {
        int size(Inventory box) { return box.size(); }
        ItemStack get(Inventory box, int slot) { return box.getStack(slot); }
        int count(ItemStack stack) { return stack.getCount(); }
        int capacity(Inventory box, ItemStack stack) { return Box.capacity(box, stack); }
        boolean accepts(Inventory box, int slot, ItemStack item) { return box.isValid(slot, item); }
        boolean compatible(ItemStack first, ItemStack second) { return HomeStorage.same(first, second); }
        ItemStack copy(ItemStack stack, int amount) { return Stacks.copyWithCount(stack, amount); }
        void set(Inventory box, int slot, ItemStack stack) { box.setStack(slot, stack.isEmpty() ? ItemStack.EMPTY : stack); }
        void add(ItemStack stack, int amount) { stack.increment(amount); }
        void changed(Inventory box) { box.markDirty(); }
    };

    public static int moveOne(Inventory from, Inventory into, Predicate<ItemStack> fits) {
        return MOVES.move(from, into, fits, Integer.MAX_VALUE, true);
    }

    public static int count(Inventory box, Predicate<ItemStack> fits) {
        return MOVES.matching(box, fits, false);
    }

    public static boolean has(Inventory box, Predicate<ItemStack> fits) {
        return MOVES.matching(box, fits, true) > 0;
    }

    public static int move(Inventory from, Inventory into, Predicate<ItemStack> fits, int howMany) {
        return MOVES.move(from, into, fits, howMany, false);
    }
}
