package net.donila.friend.face;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EyeWand extends Item {
    private static final WandTarget<Entity, Vec3> TARGET = new WandTarget<>();

    public EyeWand(Properties properties) {
        super(properties);
    }

    public static Vec3 target(Level level) {
        return TARGET.target(level.dimension(), entity ->
            !entity.isRemoved() && entity.level() == level ? entity.getEyePosition() : null);
    }

    public static boolean alive() { return TARGET.alive(entity -> !entity.isRemoved()); }

    public static void forget() { TARGET.clear(); }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Vec3 target = context.getClickLocation();
        TARGET.select(level.dimension(), target, null);
        say2(context.getPlayer(), String.format("[глаза] смотрит сюда: %.1f %.1f %.1f", target.x, target.y, target.z));
        return InteractionResult.CONSUME;
    }

    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
        Level level = user.level();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        TARGET.select(level.dimension(), entity.getEyePosition(), entity);
        say2(user, "[глаза] смотрит на " + entity.getName().getString() + " — цель живая, плавание слабее");
        return InteractionResult.CONSUME;
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        if (!world.isClientSide) {
            forget();
            say2(user, "[глаза] отпустил, взгляд снова по ползункам");
        }

        return InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), world.isClientSide);
    }

    private static void say2(Player whomDat, String what) {
        if (whomDat != null) {
            whomDat.displayClientMessage(Component.literal(what).withStyle(ChatFormatting.GRAY), true);
        }
    }

    public static float[] aim(Vec3 eye, Vec3 at, float headYaw, float headPitch, float sweep) {
        return Aim.pupil(eye.x, eye.y, eye.z, at.x, at.y, at.z, headYaw, headPitch, sweep);
    }
}
