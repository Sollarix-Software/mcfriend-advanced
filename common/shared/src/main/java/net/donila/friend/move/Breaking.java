package net.donila.friend.move;

import net.donila.friend.item.Enchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Breaking extends BreakCost {
    private Breaking() {
    }

    public static double ticks(BlockGetter level, BlockPos pos, BlockState state, ItemStack tool) {
        return ticks(level, pos, state, tool, 0.0, 1.0, true);
    }

    public static double ticks(BlockGetter level, BlockPos pos, BlockState state, LivingEntity holder) {
        return ticks(level, pos, state, holder.getMainHandItem(), mining(holder), haste(holder), holder.onGround());
    }

    public static double ticksHowOnPrepGround(BlockGetter level, BlockPos pos, BlockState state, LivingEntity holder) {
        return ticks(level, pos, state, holder.getMainHandItem(), mining(holder), haste(holder), true);
    }

    /** Extra speed independent of the selected tool. Plans may swap the main hand. */
    public static double mining(LivingEntity holder) {
        return BreakSpeed.mining(holder);
    }

    public static double bonus(ItemStack tool, double holderBonus) {
        return Math.max(0.0, holderBonus + Enchantments.efficiency(tool));
    }

    public static double haste(LivingEntity holder) {
        // Vanilla chooses the strongest of Haste and Conduit Power. The attribute
        // is an independent multiplier, not a replacement for the effects.
        int amplifier = MobEffectUtil.hasDigSpeed(holder) ? MobEffectUtil.getDigSpeedAmplification(holder) : -1;
        return haste(amplifier, BreakSpeed.blockSpeed(holder));
    }

    static double haste(int amplifier, double attribute) {
        return attribute * (1.0 + (amplifier + 1) * 0.2);
    }

    public static double ticks(BlockGetter level, BlockPos pos, BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
        if (state.isAir()) {
            return 0.0;
        }

        if (net.donila.friend.module.delight.DelightModule.protectedFood(state) || state.getBlock() instanceof LiquidBlock) {
            return IMPOSSIBLE;
        }

        double hardness = state.getDestroySpeed(level, pos);
        return cost(hardness, hardness > 0.0 ? perHardness(state, tool, efficiency, haste, onGround) : 0.0);
    }

    public static double perHardness(BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
        double speed = tool.isEmpty() ? 1.0 : tool.getDestroySpeed(state);
        return speedCost(speed, speed > 1.0 ? bonus(tool, efficiency) : 0.0, haste, onGround, withMines(state, tool));
    }

    public static boolean withMines(BlockState state, ItemStack tool) {
        return !state.requiresCorrectToolForDrops() || !tool.isEmpty() && tool.isCorrectToolForDrops(state);
    }

    public static boolean breakable(BlockGetter level, BlockPos pos, BlockState state) {
        return !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && state.getDestroySpeed(level, pos) >= 0.0;
    }
}
