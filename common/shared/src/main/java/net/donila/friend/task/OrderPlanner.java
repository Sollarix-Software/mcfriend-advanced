package net.donila.friend.task;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.crafting.RecipeManager;
import java.util.stream.Stream;
import net.donila.friend.platform.GameCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;

final class OrderPlanner extends RecipeAssembly<Item, ItemStack, OrderPlanner.Entry, Ingredient,
        OrderPlanner.Debit, OrderPlanner.Step> {
    record Entry(String id, Recipe<?> recipe) {}
    record Debit(int slot, ItemStack stack) {}
    record Step(Entry recipe, List<Debit> debits, ItemStack output,
                List<ItemStack> remainders, int ticks, int heat, boolean target) implements CraftingPlan.Operation<ItemStack> {}
    record Plan(Step step, Item missing, boolean fuelMissing) {}

    private final ServerLevel level;
    // Datapack reload installs a new RecipeManager. Keep planning budgets and stock per request.
    private static final Map<RecipeManager, Map<Item, List<Entry>>> INDEX = new java.util.WeakHashMap<>();
    private final Map<Item, List<Entry>> recipes;
    private final PlanningRecipes api;

    OrderPlanner(ServerLevel level) {
        this(level, BlockPos.ZERO);
    }

    OrderPlanner(ServerLevel level, BlockPos origin) {
        this.level = level;
        api = new PlanningRecipes(origin);
        recipes = index(level);
    }

    static Stream<Entry> entries(RecipeManager manager) {
        return manager.getRecipes().stream()
            .map(holder -> new Entry(RecipeInputs.id(holder), RecipeInputs.value(holder)));
    }

    static synchronized void clearIndex() {
        INDEX.clear();
    }

    private static synchronized Map<Item, List<Entry>> index(ServerLevel level) {
        var manager = level.getRecipeManager();
        var cached = INDEX.get(manager);
        if (cached != null) return cached;
        Map<Item, List<Entry>> recipes = byOutput(entries(manager),
            entry -> entry.recipe() instanceof ShapedRecipe
                || entry.recipe() instanceof ShapelessRecipe || entry.recipe() instanceof SmeltingRecipe,
            Entry::id, entry -> {
                ItemStack result = PlanningRecipes.preview(entry.recipe(), level);
                return result.isEmpty() ? null : result.getItem();
            });
        INDEX.put(manager, recipes);
        return recipes;
    }

    Plan plan(Item item, List<ItemStack> stock, int heat) {
        Step step = first(item, stock, heat);
        return new Plan(step, missing, fuelMissing);
    }

    @Override protected List<Entry> options(Item item) {
        return recipes.getOrDefault(item, java.util.Collections.emptyList());
    }

    @Override protected List<Ingredient> ingredients(Entry holder) { return PlanningRecipes.ingredients(holder.recipe()); }
    @Override protected boolean blank(Ingredient ingredient) { return PlanningRecipes.blank(ingredient); }
    @Override protected Iterable<ItemStack> candidates(Ingredient ingredient) {
        return PlanningRecipes.candidates(ingredient);
    }
    @Override protected boolean accepts(Ingredient ingredient, ItemStack stack) { return ingredient.test(stack); }
    @Override protected boolean equivalent(ItemStack other, ItemStack stack) {
        return GameCompat.same(other, stack);
    }
    @Override protected Item itemOf(ItemStack stack) { return stack.getItem(); }
    @Override protected boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override protected ItemStack emptySlot() { return ItemStack.EMPTY; }
    @Override protected ItemStack copy(ItemStack stack) { return stack.copy(); }
    @Override protected ItemStack splitOne(ItemStack stack) { return stack.split(1); }
    @Override protected Debit debit(int slot, ItemStack stack) { return new Debit(slot, stack); }
    @Override protected int duration(ItemStack stack) {
        return api.duration(level, stack);
    }
    @Override protected ItemStack fuelRemainder(ItemStack unit) {
        return PlanningRecipes.fuelRemainder(unit);
    }

    @Override Step step(Entry holder, List<Debit> debits, ItemStack result, List<ItemStack> remains,
            int ticks, int heat, boolean target) {
        return new Step(holder, debits, result, remains, ticks, heat, target);
    }

    @Override
    protected Step assemble(Entry holder, State state, List<Debit> debits,
                          List<ItemStack> inputs, boolean target) {
        if (holder.recipe() instanceof SmeltingRecipe furnace) {
            var input = RecipeInputs.furnace(inputs.get(0));
            if (!furnace.matches(input, level)) return null;
            List<ItemStack> remainders = new ArrayList<>(
                RecipeInputs.remainders(furnace, input).stream().filter(stack -> !stack.isEmpty()).toList());
            return smelt(holder, state, debits, target, PlanningRecipes.cookingTime(furnace), remainders,
                () -> RecipeInputs.smelt(furnace, input, level));
        }

        if (!(holder.recipe() instanceof CraftingRecipe crafting) || inputs.isEmpty()) return null;
        ShapedRecipe shaped = crafting instanceof ShapedRecipe ? (ShapedRecipe) crafting : null;
        Grid grid = rectangle(inputs, shaped == null ? null : shaped.getWidth(), shaped == null ? null : shaped.getHeight());
        var input = RecipeInputs.grid(grid.width, grid.height, inputs);
        if (!crafting.matches(input, level)) return null;
        return new Step(holder, debits, RecipeInputs.assemble(crafting, input, level),
            crafting.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList(),
            0, state.heat(), target);
    }
}
