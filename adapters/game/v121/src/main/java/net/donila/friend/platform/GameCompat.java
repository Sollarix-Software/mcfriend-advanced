package net.donila.friend.platform;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

public final class GameCompat {
    private GameCompat() {}

    public static boolean same(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }

    public static boolean playing(JukeboxBlockEntity box) {
        return box.getSongPlayer().isPlaying();
    }

    public static int dataId(EntityDataAccessor<?> key) {
        return key.id();
    }

    public static MobEffect effect(MobEffectInstance instance) {
        return instance.getEffect().value();
    }

    public static net.minecraft.util.RandomSource random(net.minecraft.world.entity.Entity who) {
        return who.getRandom();
    }

    public static boolean torch(Block block) {
        return block instanceof net.minecraft.world.level.block.BaseTorchBlock;
    }

    public static void thrower(net.minecraft.world.entity.item.ItemEntity item, LivingEntity owner) {
        item.setThrower(owner);
    }

    public static boolean transparent(Block block) {
        return block instanceof net.minecraft.world.level.block.TransparentBlock;
    }

    public static net.minecraft.world.level.ClipContext blockRay(net.minecraft.world.phys.Vec3 start,
                                                                net.minecraft.world.phys.Vec3 end) {
        return new net.minecraft.world.level.ClipContext(start, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty());
    }

    public static Block shortGrass() {
        return Blocks.SHORT_GRASS;
    }

    public static void wearMainHand(ItemStack stack, LivingEntity who) {
        stack.hurtAndBreak(1, who, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }

    public static boolean edible(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.FOOD);
    }

    public static int stackLimit(Item item) {
        return item.getDefaultMaxStackSize();
    }

    public static void unpackLoot(net.minecraft.world.level.block.entity.BlockEntity block) {
        if (block instanceof net.minecraft.world.RandomizableContainer container) {
            container.unpackLootTable(null);
        }
    }
}
