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
        return ItemStack.isSameItemSameTags(first, second);
    }

    public static boolean playing(JukeboxBlockEntity box) {
        return box.isRecordPlaying();
    }

    public static int dataId(EntityDataAccessor<?> key) {
        return key.getId();
    }

    public static MobEffect effect(MobEffectInstance instance) {
        return instance.getEffect();
    }

    public static net.minecraft.util.RandomSource random(net.minecraft.world.entity.Entity who) {
        return who instanceof LivingEntity alive ? alive.getRandom() : who.level().getRandom();
    }

    public static boolean torch(Block block) {
        return block instanceof net.minecraft.world.level.block.TorchBlock;
    }

    public static void thrower(net.minecraft.world.entity.item.ItemEntity item, LivingEntity owner) {
        item.setThrower(owner.getUUID());
    }

    public static boolean transparent(Block block) {
        return block instanceof net.minecraft.world.level.block.HalfTransparentBlock;
    }

    public static net.minecraft.world.level.ClipContext blockRay(net.minecraft.world.phys.Vec3 start,
                                                                net.minecraft.world.phys.Vec3 end) {
        return new net.minecraft.world.level.ClipContext(start, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, null);
    }

    public static Block shortGrass() {
        return Blocks.GRASS;
    }

    public static void wearMainHand(ItemStack stack, LivingEntity who) {
        Item item = stack.getItem();
        boolean held = stack == who.getMainHandItem() && !stack.isEmpty();
        stack.hurtAndBreak(1, who, entity -> {
            if (held) entity.broadcastBreakEvent(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        });
        if (held && stack.isEmpty() && who instanceof net.donila.friend.entity.BoryaEntity borya) {
            borya.toolConsumed(stack, item);
        }
    }

    public static boolean edible(ItemStack stack) {
        return stack.isEdible();
    }

    public static int stackLimit(Item item) {
        return item.getMaxStackSize();
    }

    public static void unpackLoot(net.minecraft.world.level.block.entity.BlockEntity block) {
        if (block instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity container) {
            container.unpackLootTable(null);
        }
    }
}
