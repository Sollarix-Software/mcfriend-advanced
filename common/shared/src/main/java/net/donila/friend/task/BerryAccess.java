package net.donila.friend.task;
import java.util.HashMap;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

abstract class BerryAccess {
    static final Map<BlockPos, Long> NOT_TOOK_OUT = new HashMap<>();
    BlockPos vine, lower, toward, next;
    Player you;
    ItemEntity lying;
    ItemStack inSack = ItemStack.EMPTY;
    ItemStack costume = ItemStack.EMPTY;

    static boolean hungerTowardBerries(BoryaEntity who, ServerLevel world3) {
        return world3 != null && Berries.hungryNearPatch(who);
    }

    static boolean nearPlayer(BoryaEntity who, double range) {
        Player player = Underground.you(who);
        return player != null && who.distanceTo(player) <= range;
    }

    static int random(BoryaEntity who, int bound) { return who.getRandom().nextInt(bound); }
    static boolean grounded(net.minecraft.world.entity.Entity entity) { return entity.onGround(); }
    static float eyeHeight(BoryaEntity who) { return who.getEyeHeight(); }
    static boolean berry(ItemStack stack) { return stack.is(Items.GLOW_BERRIES); }
    static java.util.function.Predicate<ItemEntity> nearbyDrop(Vec3 from, double range) {
        return drop -> berry(drop.getItem()) && drop.position().distanceTo(from) <= range;
    }
    Vec3 center() { return Vec3.atCenterOf(vine); }
    double eyeDistance(BoryaEntity who) { return who.getEyePosition().distanceTo(center()); }

    boolean ripe(BoryaEntity who) {
        return ripe(HouseholdAccess.world(who).getBlockState(vine));
    }

    private static boolean ripe(BlockState what) {
        return what.getBlock() instanceof CaveVines && CaveVines.hasGlowBerries(what);
    }

    void harvest(BoryaEntity who) {
        ServerLevel world3 = HouseholdAccess.world(who);
        BlockState what = world3.getBlockState(vine);
        CaveVines.use(who, what, world3, this.vine);
    }

    static void use(BoryaEntity who) { who.startUsingItem(InteractionHand.MAIN_HAND); }
    static void stopUsing(BoryaEntity who) { who.stopUsingItem(); }
    static void burp(BoryaEntity who) {
        HouseholdAccess.world(who).playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.4F, 1.0F);
    }

    static ItemStack held(BoryaEntity who) { return who.getMainHandItem(); }
    static void hold(BoryaEntity who, ItemStack stack) { who.setItemInHand(InteractionHand.MAIN_HAND, stack); }
    static void chance(BoryaEntity who, float chance) { who.setDropChance(EquipmentSlot.MAINHAND, chance); }

    static BlockPos vine(ServerLevel world, BoryaEntity who) {
        return new Patch(world, who).find(NOT_TOOK_OUT, world.getGameTime());
    }

    BlockPos whereGettingUp(ServerLevel world, BoryaEntity who) { return new Patch(world, who).approach(vine); }
    BlockPos underVine(ServerLevel world, BoryaEntity who) { return new Patch(world, who).below(vine); }
    ItemEntity fallen(ServerLevel world, BoryaEntity who) { return new Patch(world, who).fallen(vine); }

    private static final class Patch extends BerrySearch<BlockPos,ItemEntity> {
        final ServerLevel world;
        final Vec3 eye;
        Patch(ServerLevel world, BoryaEntity who) {
            super(who);
            this.world = world;
            this.eye = ErrandWorld.eyes(who);
        }
        BlockPos origin() { return ErrandWorld.block(who); }
        BlockPos fixed(BlockPos p) { return p.immutable(); }
        Iterable<BlockPos> area(BlockPos p, int width, int below, int above) {
            return BlockPos.betweenClosed(p.offset(-width, -below, -width), p.offset(width, above, width));
        }
        boolean ripe(BlockPos p) { return BerryAccess.ripe(world.getBlockState(p)); }
        double distance(BlockPos p) { return ErrandWorld.center(p).distanceToSqr(eye); }
        boolean visible(BlockPos p) {
            return world.clip(new ClipContext(eye, ErrandWorld.center(p), Block.COLLIDER, Fluid.NONE, who)).getType() == Type.MISS;
        }
        BlockPos down(BlockPos p, int n) { return p.below(n); }
        boolean solid(BlockPos p) { return !world.getBlockState(p).getCollisionShape(world, p).isEmpty(); }
        boolean stand(BlockPos p) { return Terrain.standable(world, p, who.getBbHeight()); }
        double reach(BlockPos p, BlockPos vine) {
            return ErrandWorld.bottom(p).add(0.0, eyeHeight(who), 0.0).distanceTo(ErrandWorld.center(vine));
        }
        double walk(BlockPos p) { return ErrandWorld.distanceSquared(p, origin()); }
        Iterable<ItemEntity> drops(BlockPos vine, double range) {
            Vec3 center = ErrandWorld.center(vine);
            return world.getEntitiesOfClass(ItemEntity.class, new AABB(vine).inflate(range),
                    drop -> drop.isAlive() && berry(drop.getItem()) && ErrandWorld.position(drop).distanceTo(center) <= range);
        }
        double distanceTo(ItemEntity drop) { return drop.distanceToSqr(who); }
    }
}
