package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Underground;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

abstract class BerryAccess {
    static final Map<BlockPos, Long> NOT_TOOK_OUT = new HashMap<>();
    BlockPos vine, lower, toward, next;
    PlayerEntity you;
    ItemEntity lying;
    ItemStack inSack = ItemStack.EMPTY;
    ItemStack costume = ItemStack.EMPTY;

    static boolean hungerTowardBerries(BoryaEntity who, ServerWorld world3) {
        return world3 != null && Berries.hungryNearPatch(who);
    }

    static boolean nearPlayer(BoryaEntity who, double range) {
        PlayerEntity player = Underground.you(who);
        return player != null && who.distanceTo(player) <= range;
    }

    static int random(BoryaEntity who, int bound) { return who.getEntityWorld().random.nextInt(bound); }
    static boolean grounded(net.minecraft.entity.Entity entity) { return entity.isOnGround(); }
    static float eyeHeight(BoryaEntity who) { return who.getStandingEyeHeight(); }
    static boolean berry(ItemStack stack) { return stack.getItem() == Items.SWEET_BERRIES; }
    static java.util.function.Predicate<ItemEntity> nearbyDrop(Vec3d from, double range) {
        return drop -> berry(drop.getStack()) && drop.getPos().distanceTo(from) <= range;
    }
    Vec3d center() { return Vec3d.ofCenter(vine); }
    double eyeDistance(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()).distanceTo(center()); }

    boolean ripe(BoryaEntity who) {
        return ripe(HouseholdAccess.world(who).getBlockState(vine));
    }

    private static boolean ripe(BlockState what) {
        return what.getBlock() instanceof SweetBerryBushBlock && what.get(SweetBerryBushBlock.AGE) >= 2;
    }

    void harvest(BoryaEntity who) {
        ServerWorld world3 = HouseholdAccess.world(who);
        BlockState what = world3.getBlockState(vine);
        // 1.16.5: светящихся ягод/пещерных лоз нет — аналог сладкие ягоды (куст).
        Block.dropStack((World)world3, (BlockPos)this.vine, new ItemStack(Items.SWEET_BERRIES, 1 + world3.getRandom().nextInt(2)));
        world3.setBlockState((BlockPos)this.vine, what.with(SweetBerryBushBlock.AGE, 1));
    }

    static void use(BoryaEntity who) { who.setCurrentHand(Hand.MAIN_HAND); }
    static void stopUsing(BoryaEntity who) { who.clearActiveItem(); }
    static void burp(BoryaEntity who) {
        HouseholdAccess.world(who).playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.NEUTRAL, 0.4F, 1.0F);
    }

    static ItemStack held(BoryaEntity who) { return who.getMainHandStack(); }
    static void hold(BoryaEntity who, ItemStack stack) { who.setStackInHand(Hand.MAIN_HAND, stack); }
    static void chance(BoryaEntity who, float chance) { who.setEquipmentDropChance(EquipmentSlot.MAINHAND, chance); }

    static BlockPos vine(ServerWorld world, BoryaEntity who) {
        return new Patch(world, who).find(NOT_TOOK_OUT, world.getTime());
    }

    BlockPos whereGettingUp(ServerWorld world, BoryaEntity who) { return new Patch(world, who).approach(vine); }
    BlockPos underVine(ServerWorld world, BoryaEntity who) { return new Patch(world, who).below(vine); }
    ItemEntity fallen(ServerWorld world, BoryaEntity who) { return new Patch(world, who).fallen(vine); }

    private static final class Patch extends BerrySearch<BlockPos,ItemEntity> {
        final ServerWorld world;
        final Vec3d eye;
        Patch(ServerWorld world, BoryaEntity who) {
            super(who);
            this.world = world;
            this.eye = ErrandWorld.eyes(who);
        }
        BlockPos origin() { return ErrandWorld.block(who); }
        BlockPos fixed(BlockPos p) { return p.toImmutable(); }
        Iterable<BlockPos> area(BlockPos p, int width, int below, int above) {
            return BlockPos.iterate(p.add(-width, -below, -width), p.add(width, above, width));
        }
        boolean ripe(BlockPos p) { return BerryAccess.ripe(world.getBlockState(p)); }
        double distance(BlockPos p) { return ErrandWorld.center(p).squaredDistanceTo(eye); }
        boolean visible(BlockPos p) {
            return world.raycast(new RaycastContext(eye, ErrandWorld.center(p), RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, who)).getType() == HitResult.Type.MISS;
        }
        BlockPos down(BlockPos p, int n) { return p.down(n); }
        boolean solid(BlockPos p) { return !world.getBlockState(p).getCollisionShape(world, p).isEmpty(); }
        boolean stand(BlockPos p) { return Terrain.standable(world, p, who.getHeight()); }
        double reach(BlockPos p, BlockPos vine) {
            return ErrandWorld.bottom(p).add(0.0, eyeHeight(who), 0.0).distanceTo(ErrandWorld.center(vine));
        }
        double walk(BlockPos p) { return ErrandWorld.distanceSquared(p, origin()); }
        Iterable<ItemEntity> drops(BlockPos vine, double range) {
            Vec3d center = ErrandWorld.center(vine);
            return world.getEntitiesByClass(ItemEntity.class, new Box(vine).expand(range),
                    drop -> drop.isAlive() && berry(drop.getStack()) && ErrandWorld.position(drop).distanceTo(center) <= range);
        }
        double distanceTo(ItemEntity drop) { return drop.squaredDistanceTo(who); }
    }
}
