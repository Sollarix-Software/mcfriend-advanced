package net.donila.friend.entity;

import java.util.EnumSet;
import net.donila.friend.perception.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class MineGoal extends Goal implements MineAction.Worker<BlockPos, BlockState> {
    static final double REACH = MineAction.REACH;
    private final FriendEntity friend;
    private final MineAction<BlockPos, BlockState> action = new MineAction<>(this);

    public MineGoal(FriendEntity friend) {
        this.friend = friend;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public boolean canUse() { return action.canStart(); }
    public boolean canContinueToUse() { return action.canContinue(); }
    public void start() { action.start(); }
    public void stop() { action.stop(); }
    public boolean requiresUpdateEveryTick() { return true; }
    public void tick() { action.tick(); }

    public boolean hasTool() { return friend.hasPickaxe(); }
    public BlockPos wanted() { return friend.getMiningTarget(); }
    public boolean reachable(BlockPos pos) { return friend.canWalkTo(pos); }
    public void forget(BlockPos pos) { friend.forgetMiningTarget(pos); }
    public boolean ore(BlockPos pos) { return Eyes.isOre(state(pos)); }
    public void halt() { friend.getNavigation().stop(); }
    public boolean stuck() { return friend.getNavigation().isStuck(); }
    public BlockState state(BlockPos pos) { return friend.level().getBlockState(pos); }

    public double distance(BlockPos target) {
        return friend.getEyePosition().distanceTo(Vec3.atCenterOf(target));
    }

    public void look(BlockPos target) {
        Vec3 centre = Vec3.atCenterOf(target);
        friend.getLookControl().setLookAt(centre.x, centre.y, centre.z);
    }

    public void walkIfIdle(BlockPos target) {
        if (friend.getNavigation().isDone()) {
            Vec3 centre = Vec3.atCenterOf(target);
            friend.getNavigation().moveTo(centre.x, centre.y, centre.z, 1.0);
        }
    }

    public void swing(BlockPos target, BlockState state) {
        this.friend.swing(InteractionHand.MAIN_HAND);
        SoundType sound = state.getSoundType();
        this.friend.level().playSound(null, target, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
        spitChips(target, state);
    }

    public void cracks(BlockPos target, int stage) {
        friend.level().destroyBlockProgress(friend.getId(), target, stage);
    }

    public void mine(BlockPos target) {
        friend.level().destroyBlock(target, true, friend);
        friend.onMined(target);
    }

    public double speed(BlockPos target, BlockState state) {
        float hardness = state.getDestroySpeed(this.friend.level(), target);
        ItemStack tool = this.friend.getItemBySlot(EquipmentSlot.MAINHAND);
        float speed = tool.getDestroySpeed(state);
        boolean right = tool.isCorrectToolForDrops(state);
        return MineAction.step(hardness, speed, right);
    }

    private void spitChips(BlockPos target, BlockState state) {
        if (this.friend.level() instanceof ServerLevel level) {
            Vec3 var7 = Vec3.atCenterOf(target);
            Vec3 toFriend = this.friend.getEyePosition().subtract(var7);
            Direction face = Direction.getNearest(toFriend.x, toFriend.y, toFriend.z);
            Vec3 spot = var7.add(face.getStepX() * 0.55, face.getStepY() * 0.55, face.getStepZ() * 0.55);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), spot.x, spot.y, spot.z, 6, 0.12, 0.12, 0.12, 0.02);
        }
    }

    public static boolean isPickaxe(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES);
    }
}
