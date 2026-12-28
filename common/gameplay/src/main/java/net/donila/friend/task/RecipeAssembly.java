package net.donila.friend.task;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Recipe order, rectangular crafting grids and fuel payment are independent of the recipe API. */
abstract class RecipeAssembly<I, S, R, A, D, T extends CraftingPlan.Operation<S>> extends CraftingPlan<I, S, R, A, D, T> {
    static <R, I> Map<I, List<R>> byOutput(java.util.stream.Stream<R> source,
            Predicate<R> supported, Function<R, String> id, Function<R, I> output) {
        Map<I, List<R>> recipes = new HashMap<>();
        source.filter(supported).sorted(Comparator.comparing(id)).forEach(recipe -> {
            I item = output.apply(recipe);
            if (item != null) recipes.computeIfAbsent(item, key -> new ArrayList<>()).add(recipe);
        });
        return recipes;
    }

    abstract T step(R holder, List<D> debits, S result, List<S> remains, int ticks, int heat, boolean target);

    final T smelt(R holder, State state, List<D> debits, boolean target,
            int duration, List<S> remains, Supplier<S> output) {
        int ticks = Math.max(1, duration);
        int remaining = burn(state, debits, remains, ticks);
        return remaining < 0 ? null : step(holder, debits, output.get(), remains, ticks, remaining, target);
    }

    final Grid rectangle(List<S> inputs, Integer width, Integer height) {
        int columns = width == null ? Math.min(3, inputs.size()) : width;
        int rows = height == null ? (inputs.size() + columns - 1) / columns : height;
        while (inputs.size() < columns * rows) inputs.add(emptySlot());
        return new Grid(columns, rows);
    }

    static final class Grid {
        final int width;
        final int height;
        Grid(int width, int height) { this.width = width; this.height = height; }
    }
}
