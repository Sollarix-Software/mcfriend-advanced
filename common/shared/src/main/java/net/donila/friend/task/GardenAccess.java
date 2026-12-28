package net.donila.friend.task;
import net.donila.friend.task.Farming.Work;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.donila.friend.module.delight.DelightModule;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Уход за грядками: сбор урожая, арбузов/тыкв и тростника, посев и вскапывание мотыгой. */
abstract class GardenAccess extends GardenPlan<ServerLevel,BlockPos,BlockState,Direction> {
    private static final Map<Item, Block> SOWING = Map.of(
        Items.WHEAT_SEEDS, Blocks.WHEAT,
        Items.CARROT, Blocks.CARROTS,
        Items.POTATO, Blocks.POTATOES,
        Items.BEETROOT_SEEDS, Blocks.BEETROOTS,
        Items.MELON_SEEDS, Blocks.MELON_STEM,
        Items.PUMPKIN_SEEDS, Blocks.PUMPKIN_STEM,
        Items.TORCHFLOWER_SEEDS, Blocks.TORCHFLOWER_CROP,
        Items.PITCHER_POD, Blocks.PITCHER_CROP
    );

    static final Predicate<ItemStack> THIS_SEEDS = s -> !s.isEmpty() && SOWING.containsKey(s.getItem());
    static final Predicate<ItemStack> THIS_HOE = s -> !s.isEmpty() && s.getItem() instanceof HoeItem;

    record Goal(BlockPos where, Work task2) {}

    static Goal supplies(BoryaEntity who, Work task) {
        BlockPos chest = HouseholdChests.foundChest(who, HouseholdAccess.world(who), task == Work.SEEDS_FROM_CHEST ? THIS_SEEDS : THIS_HOE);
        return chest == null ? null : new Goal(chest, task);
    }

    static double distance(BoryaEntity who, BlockPos p) { return who.distanceToSqr(Vec3.atCenterOf(p)); }
    static void toward(Parcel parcel, BoryaEntity who, BlockPos p, double range) { parcel.toward(who, p, Vec3.atCenterOf(p), range); }

    ServerLevel world(BoryaEntity who) { return HouseholdAccess.world(who); }
    BlockPos center(BoryaEntity who) { return HouseholdChests.center(who); }
    BlockPos position(Goal goal) { return goal.where(); }
    Goal target(BlockPos p, Work work) { return new Goal(p, work); }
    BlockPos up(BlockPos p) { return p.above(); }
    BlockPos down(BlockPos p) { return p.below(); }
    BlockPos fixed(BlockPos p) { return p.immutable(); }
    int y(BlockPos p) { return p.getY(); }
    int height(ServerLevel world3) { return world3.getMaxBuildHeight(); }
    Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
    BlockPos adjacent(BlockPos p, Direction side) { return p.relative(side); }
    Iterable<BlockPos> area(BlockPos p, int r, int below, int above) {
        return BlockPos.betweenClosed(p.getX()-r, p.getY()-below, p.getZ()-r, p.getX()+r, p.getY()+above, p.getZ()+r);
    }
    double range(BoryaEntity who, BlockPos p) { return distance(who, p); }
    boolean loaded(ServerLevel world3, BlockPos p) { return world3.isLoaded(p); }
    BlockState state(ServerLevel world, BlockPos p) { return world.getBlockState(p); }
    boolean water(ServerLevel world, BlockPos p) { return world.getFluidState(p).is(FluidTags.WATER); }
    boolean field(BlockState s) { return s.is(Blocks.FARMLAND); }
    boolean soil(BlockState s) { return s.is(Blocks.DIRT) || s.is(Blocks.GRASS_BLOCK); }
    boolean air(BlockState s) { return s.isAir(); }
    boolean stem(BlockState s) { return s.getBlock() instanceof AttachedStemBlock; }
    boolean fruit(BlockState s) { return s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN); }
    boolean cane(BlockState s) { return s.is(Blocks.SUGAR_CANE); }
    boolean ripe(BlockState s) { return ripeHarvest(s); }
    boolean seed(BoryaEntity who, ServerLevel world, BlockPos p) { return !plantableSeed(who, world, p).isEmpty(); }
    boolean tomato(BlockState s) { return DelightModule.ripeTomato(s); }
    boolean wild(BlockState s) { return DelightModule.wild(s); }
    boolean knifeRequired(BlockState s) { return DelightModule.knifeRequired(s); }
    boolean knife(BoryaEntity who) { return HouseholdChests.existsInSack(who, DelightModule::knife); }

    Action action(ServerLevel world, BlockPos p, BlockState s, BoryaEntity who) { return new Action(world, p, s, who); }

    static final class Action {
        private final ServerLevel world3;
        private final BlockPos p;
        private final BlockState st;
        private final BoryaEntity who;
        List<ItemStack> loot;
        ItemStack seed;
        private Block crop;

        Action(ServerLevel world3, BlockPos p, BlockState st, BoryaEntity who) {
            this.world3 = world3;
            this.p = p;
            this.st = st;
            this.who = who;
        }

        void drops(boolean hoe) {
            ItemStack tool = hoe ? new ItemStack(Items.IRON_HOE) : ItemStack.EMPTY;
            loot = Block.getDrops(st, world3, p, null, who, tool);
        }

        boolean harvest() { return world3.destroyBlock(p, false, who); }
        boolean selectSeed() {
            seed = plantableSeed(who, world3, p);
            crop = seed.isEmpty() ? null : SOWING.get(seed.getItem());
            return crop != null;
        }
        boolean plant() { return world3.setBlock(p, crop.defaultBlockState(), 3); }
        boolean till() { return world3.setBlock(p, Blocks.FARMLAND.defaultBlockState(), 3); }

        void cropEffect() {
            world3.playSound(null, p, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.9F, 1.0F);
            world3.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.02);
        }
        void fruitEffect() {
            world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 5, 0.25, 0.2, 0.25, 0.02);
        }
        void plantEffect() {
            world3.playSound(null, p, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1.0F);
            world3.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
        }
        void tillEffect() {
            world3.playSound(null, p, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 0.9F, 1.0F);
            world3.sendParticles(ParticleTypes.COMPOSTER, p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 5, 0.25, 0.1, 0.25, 0.02);
        }
    }

    private static ItemStack plantableSeed(BoryaEntity who, ServerLevel level, BlockPos pos) {
        return HouseholdChests.firstInSack(who, stack -> {
            if (stack.isEmpty()) return false;
            Block crop = SOWING.get(stack.getItem());
            return crop != null && SeasonalWork.canPlant(level, pos, crop);
        });
    }

    boolean harvestDelight(ServerLevel level, BoryaEntity who, Goal goal) {
        BlockPos pos = goal.where();
        BlockState before = level.getBlockState(pos);
        ItemStack knife = goal.task2() == Work.GATHER_WILD && DelightModule.knifeRequired(before)
            ? HouseholdChests.firstInSack(who, DelightModule::knife) : ItemStack.EMPTY;
        if (goal.task2() == Work.GATHER_WILD && DelightModule.knifeRequired(before) && knife.isEmpty()) return false;
        if (goal.task2() == Work.PICK_TOMATO && this.tomatoes == 0) {
            DelightModule.say(who, "delight_tomato_ready");
        }
        var bounds = new net.minecraft.world.phys.AABB(pos).inflate(1.0);
        var existingDrops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds);
        if (!DelightModule.act(who, level, pos, knife) || level.getBlockState(pos) == before) return false;
        int gathered = 0;
        var home = who.home().home();
        var owner = goal.task2() == Work.GATHER_WILD && home != null && home.whose() != null
            ? level.getPlayerByUUID(home.whose()) : null;
        boolean delivered = false;
        for (var drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds)) {
            if (existingDrops.contains(drop)) continue;
            gathered += drop.getItem().getCount();
            ItemStack collected = drop.getItem().copy();
            if (owner != null && !owner.isSpectator() && owner.distanceToSqr(who) <= 16) {
                int count = collected.getCount();
                owner.getInventory().add(collected);
                delivered |= collected.getCount() < count;
            }
            HouseholdChests.placedThing(who, collected);
            drop.discard();
        }
        who.swing(InteractionHand.MAIN_HAND);
        if (goal.task2() == Work.PICK_TOMATO) {
            this.tomatoes += gathered;
            DelightModule.say(who, "delight_tomatoes");
        } else {
            who.diary().write(level.getGameTime(), "собрал дикое растение", "", before.getBlock().getName().getString(), gathered,
                "Farmer’s Delight");
            if (delivered) {
                DelightModule.say(who, "delight_delivered");
            } else {
                String kind = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(before.getBlock()).getPath();
                DelightModule.say(who, switch (kind) {
                    case "wild_rice" -> "delight_rice";
                    case "wild_onions" -> "delight_onion";
                    default -> "delight_wild";
                });
            }
        }
        return true;
    }

    private static boolean ripeHarvest(BlockState st) {
        if (DelightModule.tomato(st)) return false;
        if (st.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(st);
        }
        return st.is(Blocks.PITCHER_CROP) && st.getValue(PitcherCropBlock.AGE) >= 4;
    }

}
