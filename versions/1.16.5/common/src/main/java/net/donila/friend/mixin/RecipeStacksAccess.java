package net.donila.friend.mixin;

import net.minecraft.recipe.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Ingredient.class)
public interface RecipeStacksAccess {
    @Accessor("matchingStacks") net.minecraft.item.ItemStack[] mcfriend$matchingStacks();
    @Invoker("cacheMatchingStacks") void mcfriend$cacheMatchingStacks();
}
