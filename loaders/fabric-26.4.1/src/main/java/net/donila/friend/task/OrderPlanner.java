package net.donila.friend.task;
import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;

final class OrderPlanner extends RecipeAssembly<Item, ItemStack, RecipeHolder<?>, Ingredient,
        OrderPlanner.Debit, OrderPlanner.Step> {
    record Debit(int slot, ItemStack stack) {}
    record Step(RecipeHolder<?> recipe, List<Debit> debits, ItemStack output,
                List<ItemStack> remainders, int ticks, int heat, boolean target) implements CraftingPlan.Operation<ItemStack> {}
    record Plan(Step step, Item missing, boolean fuelMissing) {}

    private final ServerLevel level;
    // Datapack reload installs a new RecipeManager. Keep planning budgets and stock per request.
    private static final Map<net.minecraft.world.item.crafting.RecipeManager, Map<Item, List<RecipeHolder<?>>>> INDEX = new java.util.WeakHashMap<>();
    private final Map<Item, List<RecipeHolder<?>>> recipes;
    private final FabricPortRecipes fuels;

    OrderPlanner(ServerLevel level, net.minecraft.core.BlockPos origin) { this.fuels = new FabricPortRecipes(origin);
        this.level = level;
        recipes = index(level);
    }

    static synchronized void clearIndex() {
        INDEX.clear();
    }

    private static synchronized Map<Item, List<RecipeHolder<?>>> index(ServerLevel level) {
        var manager = level.recipeAccess();
        var cached = INDEX.get(manager);
        if (cached != null) return cached;
        Map<Item, List<RecipeHolder<?>>> recipes = byOutput(manager.getRecipes().stream(),
            holder -> holder.value() instanceof ShapedRecipe
                || holder.value() instanceof ShapelessRecipe || holder.value() instanceof SmeltingRecipe,
            holder -> holder.id().toString(), holder -> {
                ItemStack result = FabricPortRecipes.preview(holder.value());
                return result.isEmpty() ? null : result.getItem();
            });
        INDEX.put(manager, recipes);
        return recipes;
    }

    Plan plan(Item item, List<ItemStack> stock, int heat) {
        Step step = first(item, stock, heat);
        return new Plan(step, missing, fuelMissing);
    }

    @Override protected List<RecipeHolder<?>> options(Item item) {
        return recipes.getOrDefault(item, java.util.Collections.emptyList());
    }

    @Override protected List<Ingredient> ingredients(RecipeHolder<?> holder) { return FabricPortRecipes.ingredients(holder.value()); }
    @Override protected boolean blank(Ingredient ingredient) { return ingredient == null; }
    @Override protected Iterable<ItemStack> candidates(Ingredient ingredient) {
        return ingredient.items().map(ItemStack::new).toList();
    }
    @Override protected boolean accepts(Ingredient ingredient, ItemStack stack) { return ingredient.test(stack); }
    @Override protected boolean equivalent(ItemStack other, ItemStack stack) {
        return ItemStack.isSameItemSameComponents(other, stack);
    }
    @Override protected Item itemOf(ItemStack stack) { return stack.getItem(); }
    @Override protected boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override protected ItemStack emptySlot() { return ItemStack.EMPTY; }
    @Override protected ItemStack copy(ItemStack stack) { return stack.copy(); }
    @Override protected ItemStack splitOne(ItemStack stack) { return stack.split(1); }
    @Override protected Debit debit(int slot, ItemStack stack) { return new Debit(slot, stack); }
    @Override protected int duration(ItemStack stack) {
        return fuels.duration(level, stack);
    }
    @Override protected ItemStack fuelRemainder(ItemStack unit) {
        var remainder = unit.getItem().getCraftingRemainder();
        return remainder == null ? null : remainder.create();
    }

    @Override Step step(RecipeHolder<?> holder, List<Debit> debits, ItemStack result, List<ItemStack> remains,
            int ticks, int heat, boolean target) {
        return new Step(holder, debits, result, remains, ticks, heat, target);
    }

    @Override
    protected Step assemble(RecipeHolder<?> holder, State state, List<Debit> debits,
                          List<ItemStack> inputs, boolean target) {
        if (holder.value() instanceof SmeltingRecipe furnace) {
            var input = new SingleRecipeInput(inputs.getFirst());
            if (!furnace.matches(input, level)) return null;
            List<ItemStack> remainders = new ArrayList<>();
            return smelt(holder, state, debits, target, furnace.cookingTime(), remainders,
                () -> furnace.assemble(input));
        }

        if (!(holder.value() instanceof CraftingRecipe crafting) || inputs.isEmpty()) return null;
        ShapedRecipe shaped = crafting instanceof ShapedRecipe ? (ShapedRecipe) crafting : null;
        Grid grid = rectangle(inputs, shaped == null ? null : shaped.getWidth(), shaped == null ? null : shaped.getHeight());
        var input = CraftingInput.of(grid.width, grid.height, inputs);
        if (!crafting.matches(input, level)) return null;
        return new Step(holder, debits, crafting.assemble(input),
            crafting.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList(),
            0, state.heat(), target);
    }
}
