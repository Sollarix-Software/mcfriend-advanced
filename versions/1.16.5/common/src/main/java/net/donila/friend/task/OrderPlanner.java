package net.donila.friend.task;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

/** Plans one output batch against a private stock snapshot. Only the first operation is committed. */
final class OrderPlanner {
    private static final int SEARCH_LIMIT = 1024;
    private static final int MAX_DEPTH = 12;

    record Debit(int slot, ItemStack stack) {}
    record Step(Recipe<?> recipe, List<Debit> debits, ItemStack output,
                List<ItemStack> remainders, int ticks, int heat, boolean target) {}
    record Plan(Step step, Item missing, boolean fuelMissing) {}

    private record State(List<ItemStack> stock, List<Step> steps, int heat) {
        State copy() {
            return new State(new ArrayList<>(stock),
                new ArrayList<>(steps), heat);
        }
    }

    private final ServerWorld level;
    // 1.16 reloads recipes in place. Check the indexed generation before planning.
    private static final Map<net.minecraft.recipe.RecipeManager, Map<Item, List<Recipe<?>>>> INDEX = new java.util.WeakHashMap<>();
    private final Map<Item, List<Recipe<?>>> recipes;
    private final Map<Item, Integer> fuels = AbstractFurnaceBlockEntity.createFuelTimeMap();
    private final Set<Item> path = new HashSet<>();
    private int budget = SEARCH_LIMIT;
    private Item missing;
    private boolean fuelMissing;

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
        Map<Item, List<Recipe<?>>> recipes = new HashMap<>();
        manager.values().stream()
            .filter(holder -> holder instanceof ShapedRecipe
                || holder instanceof ShapelessRecipe || holder instanceof SmeltingRecipe)
            .sorted(Comparator.comparing(holder -> holder.getId().toString()))
            .forEach(holder -> {
                ItemStack result = holder.getOutput();
                if (!result.isEmpty()) {
                    recipes.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(holder);
                }
            });
        INDEX.put(manager, recipes);
        return recipes;
    }

    Plan plan(Item item, List<ItemStack> stock, int heat) {
        State state = make(item, new State(stock, List.of(), heat), true);
        return new Plan(state == null ? null : state.steps().get(0), missing, fuelMissing);
    }

    private State make(Item item, State state, boolean target) {
        if (--budget < 0 || path.size() >= MAX_DEPTH || !path.add(item)) {
            return null;
        }
        try {
            for (Recipe<?> holder : recipes.getOrDefault(item, List.of())) {
                if (--budget < 0) break;
                List<Ingredient> ingredients = holder.getIngredients();
                State next = fill(item, holder, ingredients, state, List.of(), List.of(), target);
                if (next != null) return next;
            }
            if (missing == null) missing = item;
            return null;
        } finally {
            path.remove(item);
        }
    }

    private State fill(Item item, Recipe<?> holder, List<Ingredient> ingredients,
                       State state, List<Debit> debits, List<ItemStack> inputs, boolean target) {
        if (--budget < 0) return null;
        int index = inputs.size();
        if (index == ingredients.size()) {
            State next = state.copy();
            Step step = assemble(holder, next, new ArrayList<>(debits), new ArrayList<>(inputs), target);
            if (step == null || step.output().getItem() != item) return null;
            next.steps().add(step);
            next.stock().add(step.output());
            for (ItemStack remainder : step.remainders()) next.stock().add(remainder);
            return new State(next.stock(), next.steps(), step.heat());
        }

        Ingredient ingredient = ingredients.get(index);
        if (ingredient.isEmpty()) {
            List<ItemStack> nextInputs = new ArrayList<>(inputs);
            nextInputs.add(ItemStack.EMPTY);
            return fill(item, holder, ingredients, state, debits, nextInputs, target);
        }

        // Slot order prefers the order's own intermediates, then the bag and then home storage.
        List<ItemStack> tried = new ArrayList<>();
        for (int slot = 0; slot < state.stock().size() && budget > 0; slot++) {
            ItemStack stack = state.stock().get(slot);
            if (stack.isEmpty() || !ingredient.test(stack)
                || tried.stream().anyMatch(other -> net.donila.friend.entity.BoryaSack.canMerge(other, stack))) continue;
            tried.add(stack);
            State next = withInput(item, holder, ingredients, state, debits, inputs, target, slot);
            if (next != null) return next;
        }
        for (ItemStack candidate : ingredient.getMatchingStacksClient()) {
            if (budget <= 0) break;
            if (path.contains(candidate.getItem())) continue;
            if (missing == null) missing = candidate.getItem();
            State made = make(candidate.getItem(), state, false);
            if (made == null) continue;
            int slot = find(made, ingredient, state.stock().size());
            if (slot < 0) continue;
            State next = withInput(item, holder, ingredients, made, debits, inputs, target, slot);
            if (next != null) return next;
        }
        return null;
    }

    private State withInput(Item item, Recipe<?> holder, List<Ingredient> ingredients,
                            State state, List<Debit> debits, List<ItemStack> inputs, boolean target, int slot) {
        State next = state.copy();
        List<Debit> nextDebits = new ArrayList<>(debits);
        List<ItemStack> nextInputs = new ArrayList<>(inputs);
        nextInputs.add(take(next, slot, nextDebits));
        return fill(item, holder, ingredients, next, nextDebits, nextInputs, target);
    }

    private Step assemble(Recipe<?> holder, State state, List<Debit> debits,
                          List<ItemStack> inputs, boolean target) {
        if (holder instanceof SmeltingRecipe) {
            SmeltingRecipe furnace = (SmeltingRecipe) holder;
            SimpleInventory input = new SimpleInventory(inputs.get(0));
            if (!furnace.matches(input, level)) return null;
            int ticks = Math.max(1, furnace.getCookTime());
            int heat = state.heat();
            List<ItemStack> remainders = new ArrayList<>(
                furnace.getRemainder(input).stream().filter(stack -> !stack.isEmpty()).collect(java.util.stream.Collectors.toList()));
            while (heat < ticks) {
                if (--budget < 0) return null;
                int fuel = -1;
                int duration = 0;
                for (int i = 0; i < state.stock().size(); i++) {
                    ItemStack stack = state.stock().get(i);
                    int burns = stack.isEmpty() ? 0 : fuels.getOrDefault(stack.getItem(), 0);
                    if (burns > duration) {
                        duration = burns;
                        fuel = i;
                    }
                }
                if (fuel < 0) {
                    fuelMissing = true;
                    return null;
                }
                Item remainder = take(state, fuel, debits).getItem().getRecipeRemainder();
                if (remainder != null) remainders.add(new ItemStack(remainder));
                heat += duration;
            }
            return new Step(holder, debits, furnace.craft(input),
                remainders, ticks, heat - ticks, target);
        }

        if (!(holder instanceof CraftingRecipe) || inputs.isEmpty()) return null;
        CraftingRecipe crafting = (CraftingRecipe) holder;
        int width = Math.min(3, inputs.size());
        int height = (inputs.size() + width - 1) / width;
        if (crafting instanceof ShapedRecipe) {
            ShapedRecipe shaped = (ShapedRecipe) crafting;
            width = shaped.getWidth();
            height = shaped.getHeight();
        }
        while (inputs.size() < width * height) inputs.add(ItemStack.EMPTY);
        net.minecraft.inventory.CraftingInventory input = RecipeGrid.rectangle(width, height);
        for (int i = 0; i < inputs.size(); i++) input.setStack(i, inputs.get(i));
        if (!crafting.matches(input, level)) return null;
        return new Step(holder, debits, crafting.craft(input),
            crafting.getRemainder(input).stream().filter(stack -> !stack.isEmpty()).collect(java.util.stream.Collectors.toList()),
            0, state.heat(), target);
    }

    private static int find(State state, Ingredient ingredient, int firstSlot) {
        for (int i = firstSlot; i < state.stock().size(); i++) {
            ItemStack stack = state.stock().get(i);
            if (!stack.isEmpty() && ingredient.test(stack)) return i;
        }
        return -1;
    }

    private static ItemStack take(State state, int slot, List<Debit> debits) {
        ItemStack remaining = state.stock().get(slot).copy();
        ItemStack unit = remaining.split(1);
        state.stock().set(slot, remaining);
        debits.add(new Debit(slot, unit.copy()));
        return unit;
    }
}
