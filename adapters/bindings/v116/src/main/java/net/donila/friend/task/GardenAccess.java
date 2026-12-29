package net.donila.friend.task;
import net.donila.friend.task.Farming.Work;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Уход за грядками (1.16.5): сбор урожая, арбузов/тыкв и тростника, посев и вскапывание мотыгой. */
abstract class GardenAccess extends GardenPlan<ServerWorld,BlockPos,BlockState,Direction> {
    static final Predicate<ItemStack> THIS_SEEDS = s -> !s.isEmpty() && culture(s.getItem()) != null;
    static final Predicate<ItemStack> THIS_HOE = s -> !s.isEmpty() && s.getItem() instanceof HoeItem;

    record Goal(BlockPos where, Work task2) {}

    static Goal supplies(BoryaEntity who, Work task) {
        BlockPos chest = HouseholdChests.foundChest(who, HouseholdAccess.world(who), task == Work.SEEDS_FROM_CHEST ? THIS_SEEDS : THIS_HOE);
        return chest == null ? null : new Goal(chest, task);
    }

    static double distance(BoryaEntity who, BlockPos p) { return who.getPos().squaredDistanceTo(Vec3d.ofCenter(p)); }
    static void toward(Parcel parcel, BoryaEntity who, BlockPos p, double range) { parcel.toward(who, p, Vec3d.ofCenter(p), range); }

    ServerWorld world(BoryaEntity who) { return HouseholdAccess.world(who); }
    BlockPos center(BoryaEntity who) { return HouseholdChests.center(who); }
    BlockPos position(Goal goal) { return goal.where(); }
    Goal target(BlockPos p, Work work) { return new Goal(p, work); }
    BlockPos up(BlockPos p) { return p.up(); }
    BlockPos down(BlockPos p) { return p.down(); }
    BlockPos fixed(BlockPos p) { return p.toImmutable(); }
    int y(BlockPos p) { return p.getY(); }
    int height(ServerWorld world3) { return world3.getHeight(); }
    Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    BlockPos adjacent(BlockPos p, Direction side) { return p.offset(side); }
    Iterable<BlockPos> area(BlockPos p, int r, int below, int above) {
        return BlockPos.iterate(p.getX()-r, p.getY()-below, p.getZ()-r, p.getX()+r, p.getY()+above, p.getZ()+r);
    }
    double range(BoryaEntity who, BlockPos p) { return distance(who, p); }
    boolean loaded(ServerWorld world3, BlockPos p) { return world3.isChunkLoaded(p); }
    BlockState state(ServerWorld world, BlockPos p) { return world.getBlockState(p); }
    boolean water(ServerWorld world, BlockPos p) { return world.getFluidState(p).isIn(FluidTags.WATER); }
    boolean field(BlockState s) { return s.getBlock() instanceof FarmlandBlock; }
    boolean soil(BlockState s) { return s.isOf(Blocks.DIRT) || s.isOf(Blocks.GRASS_BLOCK); }
    boolean air(BlockState s) { return s.isAir(); }
    boolean stem(BlockState s) { return s.getBlock() instanceof AttachedStemBlock; }
    boolean fruit(BlockState s) { return s.isOf(Blocks.MELON) || s.isOf(Blocks.PUMPKIN); }
    boolean cane(BlockState s) { return s.isOf(Blocks.SUGAR_CANE); }
    boolean ripe(BlockState s) { return ripeHarvest(s); }
    boolean seed(BoryaEntity who, ServerWorld world, BlockPos p) { return !plantableSeed(who, world, p).isEmpty(); }

    Action action(ServerWorld world, BlockPos p, BlockState s, BoryaEntity who) { return new Action(world, p, s, who); }

    static final class Action {
        private final ServerWorld world3;
        private final BlockPos p;
        private final BlockState st;
        private final BoryaEntity who;
        List<ItemStack> loot;
        ItemStack seed;
        private Block crop;

        Action(ServerWorld world3, BlockPos p, BlockState st, BoryaEntity who) {
            this.world3 = world3;
            this.p = p;
            this.st = st;
            this.who = who;
        }

        void drops(boolean hoe) {
            ItemStack tool = hoe ? new ItemStack(Items.IRON_HOE) : ItemStack.EMPTY;
            loot = Block.getDroppedStacks(st, world3, p, null, who, tool);
        }

        boolean harvest() { return world3.breakBlock(p, false, who); }
        boolean selectSeed() {
            seed = plantableSeed(who, world3, p);
            crop = seed.isEmpty() ? null : culture(seed.getItem());
            return crop != null;
        }
        boolean plant() { return world3.setBlockState(p, crop.getDefaultState(), 3); }
        boolean till() { return world3.setBlockState(p, Blocks.FARMLAND.getDefaultState(), 3); }

        void cropEffect() {
            world3.playSound(null, p, SoundEvents.BLOCK_CROP_BREAK, SoundCategory.BLOCKS, 0.9f, 1.0f);
            world3.spawnParticles((ParticleEffect)ParticleTypes.COMPOSTER, (double)p.getX() + 0.5, (double)p.getY() + 0.3, (double)p.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.02);
        }
        void fruitEffect() {
            world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, (double)p.getX() + 0.5, (double)p.getY() + 0.4, (double)p.getZ() + 0.5, 5, 0.25, 0.2, 0.25, 0.02);
        }
        void plantEffect() {
            world3.playSound(null, p, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 0.8f, 1.0f);
            world3.spawnParticles((ParticleEffect)ParticleTypes.COMPOSTER, (double)p.getX() + 0.5, (double)p.getY() + 0.2, (double)p.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
        }
        void tillEffect() {
            world3.playSound(null, p, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 0.9f, 1.0f);
            world3.spawnParticles((ParticleEffect)ParticleTypes.COMPOSTER, (double)p.getX() + 0.5, (double)p.getY() + 1.05, (double)p.getZ() + 0.5, 5, 0.25, 0.1, 0.25, 0.02);
        }
    }

    private static ItemStack plantableSeed(BoryaEntity who, ServerWorld level, BlockPos pos) {
        return HouseholdChests.firstInSack(who, stack -> {
            if (stack.isEmpty()) return false;
            Block crop = culture(stack.getItem());
            return crop != null && SeasonalWork.canPlant(level, pos, crop);
        });
    }

    boolean harvestDelight(ServerWorld level, BoryaEntity who, Goal goal) { return false; }

    private static Block culture(Item item) {
        if (item == Items.WHEAT_SEEDS) return Blocks.WHEAT;
        if (item == Items.CARROT) return Blocks.CARROTS;
        if (item == Items.POTATO) return Blocks.POTATOES;
        if (item == Items.BEETROOT_SEEDS) return Blocks.BEETROOTS;
        if (item == Items.MELON_SEEDS) return Blocks.MELON_STEM;
        if (item == Items.PUMPKIN_SEEDS) return Blocks.PUMPKIN_STEM;
        return null;
    }

    private static boolean ripeHarvest(BlockState st) {
        if (st.getBlock() instanceof CropBlock) {
            return ((CropBlock)st.getBlock()).isMature(st);
        }
        return false;
    }

}
