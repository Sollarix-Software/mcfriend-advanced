/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;
import net.donila.friend.shim.ServerValues;
import net.minecraft.item.PickaxeItem;

import java.util.EnumSet;
import net.donila.friend.entity.FriendEntity;
import net.donila.friend.perception.Eyes;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class MineGoal extends Goal implements MineAction.Worker<BlockPos, BlockState> {
    static final double REACH = MineAction.REACH;
    private final FriendEntity friend;
    private final MineAction<BlockPos, BlockState> action = new MineAction<>(this);

    public MineGoal(FriendEntity friend) {
        this.friend = friend;
        this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
    }

    public boolean canStart() { return action.canStart(); }
    public boolean shouldContinue() { return action.canContinue(); }
    public void start() { action.start(); }
    public void stop() { action.stop(); }
    public boolean shouldRunEveryTick() { return true; }
    public void tick() { action.tick(); }

    public boolean hasTool() { return friend.hasPickaxe(); }
    public BlockPos wanted() { return friend.getMiningTarget(); }
    public boolean reachable(BlockPos pos) { return friend.canWalkTo(pos); }
    public void forget(BlockPos pos) { friend.forgetMiningTarget(pos); }
    public boolean ore(BlockPos pos) { return Eyes.isOre(state(pos)); }
    public void halt() { friend.getNavigation().stop(); }
    public boolean stuck() { return friend.getNavigation().isNearPathStartPos(); }
    public BlockState state(BlockPos pos) { return friend.getEntityWorld().getBlockState(pos); }

    public double distance(BlockPos target) {
        return new Vec3d(friend.getX(), friend.getEyeY(), friend.getZ()).distanceTo(Vec3d.ofCenter(target));
    }

    public void look(BlockPos target) {
        Vec3d centre = Vec3d.ofCenter(target);
        friend.getLookControl().lookAt(centre.x, centre.y, centre.z);
    }

    public void walkIfIdle(BlockPos target) {
        if (friend.getNavigation().isIdle()) {
            Vec3d centre = Vec3d.ofCenter(target);
            friend.getNavigation().startMovingTo(centre.x, centre.y, centre.z, 1.0);
        }
    }

    public void swing(BlockPos target, BlockState state) {
        this.friend.swingHand(Hand.MAIN_HAND);
        BlockSoundGroup sound = state.getSoundGroup();
        this.friend.getEntityWorld().playSound(null, target, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
        spitChips(target, state);
    }

    public void cracks(BlockPos target, int stage) {
        friend.getEntityWorld().setBlockBreakingInfo(friend.getEntityId(), target, stage);
    }

    public void mine(BlockPos target) {
        friend.getEntityWorld().breakBlock(target, true, friend);
        friend.onMined(target);
    }

    public double speed(BlockPos target, BlockState state) {
        float hardness = state.getHardness((BlockView)this.friend.getEntityWorld(), target);
        ItemStack tool = this.friend.getEquippedStack(EquipmentSlot.MAINHAND);
        float speed = tool.getMiningSpeedMultiplier(state);
        boolean right = tool.isSuitableFor(state);
        return MineAction.step(hardness, speed, right);
    }

    private void spitChips(BlockPos target, BlockState state) {
        World world = this.friend.getEntityWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld level = (ServerWorld)world;
        Vec3d centre = Vec3d.ofCenter((Vec3i)target);
        Vec3d toFriend = new Vec3d(this.friend.getX(), this.friend.getEyeY(), this.friend.getZ()).subtract(centre);
        Direction face = Direction.getFacing((double)toFriend.x, (double)toFriend.y, (double)toFriend.z);
        Vec3d spot = centre.add((double)face.getOffsetX() * 0.55, (double)face.getOffsetY() * 0.55, (double)face.getOffsetZ() * 0.55);
        level.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, state), spot.x, spot.y, spot.z, 6, 0.12, 0.12, 0.12, 0.02);
    }

    public static boolean isPickaxe(ItemStack stack) {
        return stack.getItem() instanceof PickaxeItem;
    }
}

