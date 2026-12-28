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
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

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
    private final Map<Item, Integer> fuels = AbstractFurnaceBlockEntity.getFuel();

    OrderPlanner(ServerLevel level) {
        this.level = level;
        recipes = index(level);
    }

    static synchronized void clearIndex() {
        INDEX.clear();
    }

    private static synchronized Map<Item, List<RecipeHolder<?>>> index(ServerLevel level) {
        var manager = level.getRecipeManager();
        var cached = INDEX.get(manager);
        if (cached != null) return cached;
        Map<Item, List<RecipeHolder<?>>> recipes = byOutput(manager.getRecipes().stream(),
            holder -> holder.value() instanceof ShapedRecipe
                || holder.value() instanceof ShapelessRecipe || holder.value() instanceof SmeltingRecipe,
            holder -> holder.id().toString(), holder -> {
                ItemStack result = holder.value().getResultItem(level.registryAccess());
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

    @Override protected List<Ingredient> ingredients(RecipeHolder<?> holder) { return holder.value().getIngredients(); }
    @Override protected boolean blank(Ingredient ingredient) { return ingredient.isEmpty(); }
    @Override protected Iterable<ItemStack> candidates(Ingredient ingredient) {
        return java.util.Arrays.asList(ingredient.getItems());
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
        return fuels.getOrDefault(stack.getItem(), 0);
    }
    @Override protected ItemStack fuelRemainder(ItemStack unit) {
        Item remainder = unit.getItem().getCraftingRemainingItem();
        return remainder == null ? null : new ItemStack(remainder);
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
            List<ItemStack> remainders = new ArrayList<>(
                furnace.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList());
            return smelt(holder, state, debits, target, furnace.getCookingTime(), remainders,
                () -> furnace.assemble(input, level.registryAccess()));
        }

        if (!(holder.value() instanceof CraftingRecipe crafting) || inputs.isEmpty()) return null;
        ShapedRecipe shaped = crafting instanceof ShapedRecipe ? (ShapedRecipe) crafting : null;
        Grid grid = rectangle(inputs, shaped == null ? null : shaped.getWidth(), shaped == null ? null : shaped.getHeight());
        var input = CraftingInput.of(grid.width, grid.height, inputs);
        if (!crafting.matches(input, level)) return null;
        return new Step(holder, debits, crafting.assemble(input, level.registryAccess()),
            crafting.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList(),
            0, state.heat(), target);
    }
}
