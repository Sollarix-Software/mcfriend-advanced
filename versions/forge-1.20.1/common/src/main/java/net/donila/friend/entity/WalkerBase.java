package net.donila.friend.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;

abstract class WalkerBase extends PathfinderMob {
    WalkerBase(EntityType<? extends WalkerEntity> type, Level level) {
        super(type, level);
    }

    public static Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27738461538461534);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean causedByPlayer) {
        super.dropCustomDeathLoot(source, looting, causedByPlayer);
        dropWalkerBag();
    }

    abstract void dropWalkerBag();

    final void saveBagItem(ListTag list, ItemStack stack, CompoundTag one) {
        list.add(stack.save(one));
    }

    final ItemStack readBagItem(CompoundTag one) {
        return ItemStack.of(one);
    }

    static int stackLimit(SimpleContainer bag, ItemStack stack) {
        return Math.min(bag.getMaxStackSize(), stack.getMaxStackSize());
    }

    static float heightOf(EntityDimensions size) {
        return size.height;
    }

    static float widthOf(EntityDimensions size) {
        return size.width;
    }

    final double stepHeightValue() {
        return this.maxUpStep();
    }

    final void pressButton(ButtonBlock button, BlockState state, BlockPos pos) {
        button.press(state, this.level(), pos);
    }

    final void pullLever(LeverBlock lever, BlockState state, BlockPos pos) {
        lever.pull(state, this.level(), pos);
    }

    static boolean campfire(DamageSource source) {
        return false;
    }
}
