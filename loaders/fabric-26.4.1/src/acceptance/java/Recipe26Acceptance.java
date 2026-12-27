package net.donila.friend.task;

import java.util.Map;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;

public final class Recipe26Acceptance {
    public static void verify() {
        var pattern = ShapedRecipePattern.of(Map.of('#', Ingredient.of(Items.STICK)), "# #", "###");
        var recipe = new ShapedRecipe(new Recipe.CommonInfo(true),
            new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
            pattern, new ItemStackTemplate(Items.BOWL, 3));
        var slots = FabricPortRecipes.ingredients(recipe);
        if (slots.size() != 6 || slots.get(1) != null ||
            !slots.get(2).test(new ItemStack(Items.STICK))) throw new AssertionError("shaped recipe hole");
        var output = FabricPortRecipes.preview(recipe);
        if (!output.is(Items.BOWL) || output.getCount() != 3) throw new AssertionError("display result");
        output.shrink(1);
        if (FabricPortRecipes.preview(recipe).getCount() != 3) throw new AssertionError("shared output");
        System.out.println("CI_RECIPES_26_OK");
    }
}
