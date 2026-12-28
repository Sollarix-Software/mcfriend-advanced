package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import java.util.ArrayList;

import java.util.List;
import java.util.Map;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;

final class OrderPlanner extends RecipeAssembly<Item, ItemStack, Recipe<?>, Ingredient,
        OrderPlanner.Debit, OrderPlanner.Step> {
    record Debit(int slot, ItemStack stack) {}
    record Step(Recipe<?> recipe, List<Debit> debits, ItemStack output,
                List<ItemStack> remainders, int ticks, int heat, boolean target) implements CraftingPlan.Operation<ItemStack> {}
    record Plan(Step step, Item missing, boolean fuelMissing) {}

    private final ServerWorld level;
    // 1.16 reloads recipes in place. Check the indexed generation before planning.
    private static final Map<net.minecraft.recipe.RecipeManager, Map<Item, List<Recipe<?>>>> INDEX = new java.util.WeakHashMap<>();
    private final Map<Item, List<Recipe<?>>> recipes;
    private final Map<Item, Integer> fuels = AbstractFurnaceBlockEntity.createFuelTimeMap();

    OrderPlanner(ServerWorld level) {
        this.level = level;
        recipes = index(level);
    }

    static synchronized void clearIndex() {
        INDEX.clear();
    }

    private static synchronized Map<Item, List<Recipe<?>>> index(ServerWorld level) {
        net.minecraft.recipe.RecipeManager manager = level.getRecipeManager();
        Map<Item, List<Recipe<?>>> cached = INDEX.get(manager);
        if (cached != null && !cached.isEmpty()) {
            Recipe<?> sample = cached.values().iterator().next().get(0);
            if (manager.get(sample.getId()).orElse(null) == sample) return cached;
        }
        Map<Item, List<Recipe<?>>> recipes = byOutput(manager.values().stream(),
            holder -> holder instanceof ShapedRecipe
                || holder instanceof ShapelessRecipe || holder instanceof SmeltingRecipe,
            holder -> holder.getId().toString(), holder -> {
                ItemStack result = holder.getOutput();
                return result.isEmpty() ? null : result.getItem();
            });
        INDEX.put(manager, recipes);
        return recipes;
    }

    Plan plan(Item item, List<ItemStack> stock, int heat) {
        Step step = first(item, stock, heat);
        return new Plan(step, missing, fuelMissing);
    }

    @Override protected List<Recipe<?>> options(Item item) {
        return recipes.getOrDefault(item, java.util.Collections.emptyList());
    }

    @Override protected List<Ingredient> ingredients(Recipe<?> holder) { return holder.getIngredients(); }
    @Override protected boolean blank(Ingredient ingredient) { return ingredient.isEmpty(); }
    @Override protected Iterable<ItemStack> candidates(Ingredient ingredient) {
        return java.util.Arrays.asList(ServerValues.candidates(ingredient));
    }
    @Override protected boolean accepts(Ingredient ingredient, ItemStack stack) { return ingredient.test(stack); }
    @Override protected boolean equivalent(ItemStack other, ItemStack stack) {
        return net.donila.friend.entity.BoryaSack.canMerge(other, stack);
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
        Item remainder = unit.getItem().getRecipeRemainder();
        return remainder == null ? null : new ItemStack(remainder);
    }

    @Override Step step(Recipe<?> holder, List<Debit> debits, ItemStack result, List<ItemStack> remains,
            int ticks, int heat, boolean target) {
        return new Step(holder, debits, result, remains, ticks, heat, target);
    }

    @Override
    protected Step assemble(Recipe<?> holder, State state, List<Debit> debits,
                          List<ItemStack> inputs, boolean target) {
        if (holder instanceof SmeltingRecipe) {
            SmeltingRecipe furnace = (SmeltingRecipe) holder;
            SimpleInventory input = new SimpleInventory(inputs.get(0));
            if (!furnace.matches(input, level)) return null;
            List<ItemStack> remainders = new ArrayList<>(
                furnace.getRemainder(input).stream().filter(stack -> !stack.isEmpty()).collect(java.util.stream.Collectors.toList()));
            return smelt(holder, state, debits, target, furnace.getCookTime(), remainders,
                () -> furnace.craft(input));
        }

        if (!(holder instanceof CraftingRecipe) || inputs.isEmpty()) return null;
        CraftingRecipe crafting = (CraftingRecipe) holder;
        ShapedRecipe shaped = crafting instanceof ShapedRecipe ? (ShapedRecipe) crafting : null;
        Grid grid = rectangle(inputs, shaped == null ? null : shaped.getWidth(), shaped == null ? null : shaped.getHeight());
        net.minecraft.inventory.CraftingInventory input = RecipeGrid.rectangle(grid.width, grid.height);
        for (int i = 0; i < inputs.size(); i++) input.setStack(i, inputs.get(i));
        if (!crafting.matches(input, level)) return null;
        return new Step(holder, debits, crafting.craft(input),
            crafting.getRemainder(input).stream().filter(stack -> !stack.isEmpty()).collect(java.util.stream.Collectors.toList()),
            0, state.heat(), target);
    }
}
