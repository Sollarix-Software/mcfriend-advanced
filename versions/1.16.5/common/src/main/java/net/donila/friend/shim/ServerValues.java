package net.donila.friend.shim;

import net.donila.friend.mixin.CartTimerAccess;
import net.donila.friend.mixin.CreeperTimerAccess;
import net.donila.friend.mixin.EffectTypeAccess;
import net.donila.friend.mixin.HitSoundAccess;
import net.donila.friend.mixin.ItemAgeAccess;
import net.donila.friend.mixin.RecipeStacksAccess;
import net.donila.friend.mixin.SignLinesAccess;
import net.donila.friend.mixin.SwimPoseAccess;
import net.minecraft.block.Block;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.world.World;

/** Vanilla 1.16.5 exposes these values through getters only in the client jar. */
public final class ServerValues {
    private ServerValues() {}

    public static SoundEvent hit(BlockSoundGroup group) {
        return ((HitSoundAccess)(Object)group).mcfriend$hitSound();
    }

    public static int age(ItemEntity item) {
        return ((ItemAgeAccess)item).mcfriend$getItemAge();
    }

    public static float fuse(CreeperEntity creeper) {
        CreeperTimerAccess timer = (CreeperTimerAccess)creeper;
        return (float)timer.mcfriend$currentFuseTime() / (timer.mcfriend$fuseTime() - 2);
    }

    public static int fuse(TntMinecartEntity cart) {
        return ((CartTimerAccess)cart).mcfriend$fuseTicks();
    }

    public static StatusEffectType category(StatusEffect effect) {
        return ((EffectTypeAccess)effect).mcfriend$type();
    }

    public static boolean beneficial(StatusEffect effect) {
        return category(effect) == StatusEffectType.BENEFICIAL;
    }

    public static Text line(SignBlockEntity sign, int line) {
        return ((SignLinesAccess)sign).mcfriend$texts()[line];
    }

    public static ItemStack[] candidates(Ingredient ingredient) {
        RecipeStacksAccess stacks = (RecipeStacksAccess)(Object)ingredient;
        stacks.mcfriend$cacheMatchingStacks();
        return stacks.mcfriend$matchingStacks();
    }

    public static float swimPose(LivingEntity entity) {
        return ((SwimPoseAccess)entity).mcfriend$leaningPitch();
    }

    public static int phase(World world) {
        return world.getDimension().getMoonPhase(world.getLunarTime());
    }

    public static Text blockName(Block block) {
        return new TranslatableText(block.getTranslationKey());
    }
}
