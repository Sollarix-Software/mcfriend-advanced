/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import net.donila.friend.item.Enchantments;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

public final class Breaking extends BreakCost {
    private Breaking() {
    }

    public static double ticks(BlockView level, BlockPos pos, BlockState state, ItemStack tool) {
        return Breaking.ticks(level, pos, state, tool, 0.0, 1.0, true);
    }

    public static double ticks(BlockView level, BlockPos pos, BlockState state, LivingEntity holder) {
        return Breaking.ticks(level, pos, state, holder.getMainHandStack(), Breaking.mining(holder), Breaking.haste(holder), holder.isOnGround());
    }

    public static double ticksHowOnPrepGround(BlockView level, BlockPos pos, BlockState state, LivingEntity holder) {
        return Breaking.ticks(level, pos, state, holder.getMainHandStack(), Breaking.mining(holder), Breaking.haste(holder), true);
    }

    public static double mining(LivingEntity holder) {
        return 0.0; // 1.16.5: PLAYER_MINING_EFFICIENCY (1.21+) нет
    }

    public static double haste(LivingEntity holder) {
        return 1.0; // 1.16.5: PLAYER_BLOCK_BREAK_SPEED (1.21+) нет
    }

    public static double ticks(BlockView level, BlockPos pos, BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
        if (state.isAir()) {
            return 0.0;
        }
        if (state.getBlock() instanceof FluidBlock) {
            return IMPOSSIBLE;
        }
        double hardness = state.getHardness(level, pos);
        return cost(hardness, hardness > 0.0 ? perHardness(state, tool, efficiency, haste, onGround) : 0.0);
    }

    public static double perHardness(BlockState state, ItemStack tool, double efficiency, double haste, boolean onGround) {
        double speed = tool.isEmpty() ? 1.0 : tool.getMiningSpeedMultiplier(state);
        return speedCost(speed, speed > 1.0 ? Enchantments.efficiency(tool) : 0.0, haste, onGround, withMines(state, tool));
    }

    public static boolean withMines(BlockState state, ItemStack tool) {
        return !state.isToolRequired() || !tool.isEmpty() && tool.isSuitableFor(state);
    }

    public static boolean breakable(BlockView level, BlockPos pos, BlockState state) {
        return !state.isAir() && !(state.getBlock() instanceof FluidBlock) && (double)state.getHardness(level, pos) >= 0.0;
    }
}

