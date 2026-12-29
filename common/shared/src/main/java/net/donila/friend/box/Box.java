package net.donila.friend.box;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Box {
    public static boolean mineAccessible(ServerLevel level, BlockPos pos) {
        if (trapped(level, pos) || !unlocked(level, level.getBlockEntity(pos))) return false;
        BlockPos second = HomeStorage.other(level, pos);
        return pos.equals(second) || level.hasChunkAt(second) && !trapped(level, second)
            && unlocked(level, level.getBlockEntity(second));
    }

    public static boolean unlocked(ServerLevel level, BlockEntity entity) {
        if (entity == null) return false;
        CompoundTag tag = ContainerAccess.snapshot(entity, level);
        return !ContainerProtection.locked(tag::contains);
    }

    private Box() {
    }

    public static Container at(net.minecraft.server.level.ServerLevel level, net.donila.friend.home.HomeMemory.Home home, BlockPos pos) {
        return HomeStorage.allowed(level, pos, home) && mineAccessible(level, pos) ? at(level, pos) : null;
    }

    public static Container at(Level level, BlockPos where) {
        if (trapped(level, where)) {
            return null;
        } else {
            BlockState state = level.getBlockState(where);
            if (state.getBlock() instanceof ChestBlock chest) {
                return ChestBlock.getContainer(chest, state, level, where, true);
            } else {
                return level.getBlockEntity(where) instanceof Container box ? box : null;
            }
        }
    }

    public static boolean trapped(Level level, BlockPos where) {
        var block = level.getBlockState(where).getBlock();
        return block instanceof TrappedChestBlock
            || "lootr".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace());
    }

    public static boolean visible(Level level, Vec3 eyes, BlockPos where) {
        BlockHitResult hit = level.clip(net.donila.friend.platform.GameCompat.blockRay(eyes, Vec3.atCenterOf(where)));
        return hit.getType() == Type.MISS || hit.getBlockPos().equals(where);
    }

    public static void open(Level level, BlockPos where) {
        lid(level, where, true);
    }

    public static void close(Level level, BlockPos where) {
        lid(level, where, false);
    }

    private static void lid(Level level, BlockPos where, boolean open) {
        BlockState state = level.getBlockState(where);
        if (state.getBlock() instanceof ChestBlock) {
            level.blockEvent(where, state.getBlock(), 1, open ? 1 : 0);
            Direction other = ChestBlock.getConnectedDirection(state);
            if (state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) {
                BlockPos half = where.relative(other);
                level.blockEvent(half, level.getBlockState(half).getBlock(), 1, open ? 1 : 0);
            }

            sound(level, where, open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE);
        } else {
            if (state.getBlock() instanceof BarrelBlock) {
                // У бочки крышка - свойство OPEN блока, а не blockEvent, как у сундука; ставим его так же, как сама бочка, когда её открывает игрок.
                if (state.getValue(BarrelBlock.OPEN) != open) {
                    level.setBlock(where, state.setValue(BarrelBlock.OPEN, open), 3);
                }

                sound(level, where, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE);
            }
        }
    }

    private static void sound(Level level, BlockPos where, SoundEvent what) {
        level.playSound(
            null, where.getX() + 0.5, where.getY() + 0.5, where.getZ() + 0.5, what, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F
        );
    }

    public static int capacity(Container box, ItemStack stack) {
        return StorageMoves.limit(stack.getMaxStackSize(), ContainerAccess.stackLimit(box, stack));
    }

    private static final StorageMoves<Container, ItemStack> MOVES = new StorageMoves<Container, ItemStack>() {
        int size(Container box) { return box.getContainerSize(); }
        ItemStack get(Container box, int slot) { return box.getItem(slot); }
        int count(ItemStack stack) { return stack.getCount(); }
        int capacity(Container box, ItemStack stack) { return Box.capacity(box, stack); }
        boolean accepts(Container box, int slot, ItemStack item) { return box.canPlaceItem(slot, item); }
        boolean compatible(ItemStack first, ItemStack second) { return HomeStorage.same(first, second); }
        ItemStack copy(ItemStack stack, int amount) { return stack.copyWithCount(amount); }
        void set(Container box, int slot, ItemStack stack) { box.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack); }
        void add(ItemStack stack, int amount) { stack.grow(amount); }
        void changed(Container box) { box.setChanged(); }
    };

    public static int moveOne(Container from, Container into, Predicate<ItemStack> fits) {
        return MOVES.move(from, into, fits, Integer.MAX_VALUE, true);
    }

    public static int count(Container box, Predicate<ItemStack> fits) {
        return MOVES.matching(box, fits, false);
    }

    public static boolean has(Container box, Predicate<ItemStack> fits) {
        return MOVES.matching(box, fits, true) > 0;
    }

    public static int move(Container from, Container into, Predicate<ItemStack> fits, int howMany) {
        return MOVES.move(from, into, fits, howMany, false);
    }
}
