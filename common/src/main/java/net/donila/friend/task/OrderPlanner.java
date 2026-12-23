package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

/** Plans one output batch against a private stock snapshot. Only the first operation is committed. */
final class OrderPlanner {
    private static final int SEARCH_LIMIT = 1024;
    private static final int MAX_DEPTH = 12;

    record Debit(int slot, ItemStack stack) {}
    record Step(RecipeHolder<?> recipe, List<Debit> debits, ItemStack output,
                List<ItemStack> remainders, int ticks, int heat, boolean target) {}
    record Plan(Step step, Item missing, boolean fuelMissing) {}

    private record State(List<ItemStack> stock, List<Step> steps, int heat) {
        State copy() {
            return new State(new ArrayList<>(stock.stream().map(ItemStack::copy).toList()),
                new ArrayList<>(steps), heat);
        }
    }

    private final ServerLevel level;
    private final Map<Item, List<RecipeHolder<?>>> recipes = new HashMap<>();
    private final Map<Item, Integer> fuels = AbstractFurnaceBlockEntity.getFuel();
    private final Set<Item> path = new HashSet<>();
    private int budget = SEARCH_LIMIT;
    private Item missing;
    private boolean fuelMissing;

    OrderPlanner(ServerLevel level) {
        this.level = level;
        level.getRecipeManager().getRecipes().stream()
            .filter(holder -> holder.value() instanceof ShapedRecipe
                || holder.value() instanceof ShapelessRecipe || holder.value() instanceof SmeltingRecipe)
            .sorted(Comparator.comparing(holder -> holder.id().toString()))
            .forEach(holder -> {
                ItemStack result = holder.value().getResultItem(level.registryAccess());
                if (!result.isEmpty()) {
                    recipes.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(holder);
                }
            });
    }

    Plan plan(Item item, List<ItemStack> stock, int heat) {
        var state = make(item, new State(stock, List.of(), heat), true);
        return new Plan(state == null ? null : state.steps().getFirst(), missing, fuelMissing);
    }

    private State make(Item item, State state, boolean target) {
        if (--budget < 0 || path.size() >= MAX_DEPTH || !path.add(item)) {
            missing = item;
            return null;
        }
        try {
            for (var holder : recipes.getOrDefault(item, List.of())) {
                if (--budget < 0) break;
                State next = state.copy();
                List<Debit> debits = new ArrayList<>();
                List<ItemStack> inputs = new ArrayList<>();
                boolean available = true;
                for (Ingredient ingredient : holder.value().getIngredients()) {
                    if (ingredient.isEmpty()) {
                        inputs.add(ItemStack.EMPTY);
                        continue;
                    }
                    int slot = find(next, ingredient);
                    if (slot < 0) {
                        for (ItemStack candidate : ingredient.getItems()) {
                            missing = candidate.getItem();
                            State made = make(candidate.getItem(), next, false);
                            if (made != null && find(made, ingredient) >= 0) {
                                next = made;
                                slot = find(next, ingredient);
                                break;
                            }
                        }
                    }
                    if (slot < 0) {
                        available = false;
                        break;
                    }
                    inputs.add(take(next, slot, debits));
                }
                if (!available) continue;

                Step step = assemble(holder, next, debits, inputs, target);
                if (step == null || !step.output().is(item)) continue;
                next.steps().add(step);
                next.stock().add(step.output().copy());
                step.remainders().forEach(stack -> next.stock().add(stack.copy()));
                return new State(next.stock(), next.steps(), step.heat());
            }
            if (missing == null) missing = item;
            return null;
        } finally {
            path.remove(item);
        }
    }

    private Step assemble(RecipeHolder<?> holder, State state, List<Debit> debits,
                          List<ItemStack> inputs, boolean target) {
        if (holder.value() instanceof SmeltingRecipe furnace) {
            var input = new SingleRecipeInput(inputs.getFirst());
            if (!furnace.matches(input, level)) return null;
            int ticks = Math.max(1, furnace.getCookingTime());
            int heat = state.heat();
            List<ItemStack> remainders = new ArrayList<>(
                furnace.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList());
            while (heat < ticks) {
                if (--budget < 0) return null;
                int fuel = -1;
                int duration = 0;
                for (int i = 0; i < state.stock().size(); i++) {
                    var stack = state.stock().get(i);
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
                Item remainder = take(state, fuel, debits).getItem().getCraftingRemainingItem();
                if (remainder != null) remainders.add(new ItemStack(remainder));
                heat += duration;
            }
            return new Step(holder, debits, furnace.assemble(input, level.registryAccess()),
                remainders, ticks, heat - ticks, target);
        }

        if (!(holder.value() instanceof CraftingRecipe crafting) || inputs.isEmpty()) return null;
        int width = Math.min(3, inputs.size());
        int height = (inputs.size() + width - 1) / width;
        if (crafting instanceof ShapedRecipe shaped) {
            width = shaped.getWidth();
            height = shaped.getHeight();
        }
        while (inputs.size() < width * height) inputs.add(ItemStack.EMPTY);
        var input = CraftingInput.of(width, height, inputs);
        if (!crafting.matches(input, level)) return null;
        return new Step(holder, debits, crafting.assemble(input, level.registryAccess()),
            crafting.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList(),
            0, state.heat(), target);
    }

    private static int find(State state, Ingredient ingredient) {
        for (int i = 0; i < state.stock().size(); i++) {
            ItemStack stack = state.stock().get(i);
            if (!stack.isEmpty() && ingredient.test(stack)) return i;
        }
        return -1;
    }

    private static ItemStack take(State state, int slot, List<Debit> debits) {
        ItemStack unit = state.stock().get(slot).split(1);
        debits.add(new Debit(slot, unit.copy()));
        return unit;
    }
}
