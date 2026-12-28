package net.donila.friend.task;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class CraftingPlanAcceptance extends CraftingPlan<String, String, String, String,
        Integer, CraftingPlanAcceptance.Step> {
    static final class Step implements Operation<String> {
        final String result;
        final List<Integer> slots;
        final int heat;
        final boolean target;

        Step(String result, List<Integer> slots, int heat, boolean target) {
            this.result = result;
            this.slots = slots;
            this.heat = heat;
            this.target = target;
        }

        public String output() { return result; }
        public List<String> remainders() { return Collections.emptyList(); }
        public int heat() { return heat; }
    }

    protected List<String> options(String item) {
        return Arrays.asList("tool", "iron", "loop", "pair").contains(item)
            ? Collections.singletonList(item) : Collections.emptyList();
    }

    protected List<String> ingredients(String recipe) {
        switch (recipe) {
            case "tool": return Arrays.asList("iron", "", "wood");
            case "iron": return Collections.singletonList("ore");
            case "pair": return Arrays.asList("wood|stone", "wood");
            default: return Collections.singletonList("loop");
        }
    }

    protected boolean blank(String ingredient) { return ingredient.isEmpty(); }
    protected Iterable<String> candidates(String ingredient) { return Arrays.asList(ingredient.split("[|]")); }
    protected boolean accepts(String ingredient, String stack) {
        return Arrays.asList(ingredient.split("[|]")).contains(stack);
    }
    protected boolean equivalent(String a, String b) { return a.equals(b); }
    protected String itemOf(String stack) { return stack; }
    // Each simulated stack contains one item. Only private copies can be consumed.
    private final java.util.Set<String> consumed =
        Collections.newSetFromMap(new java.util.IdentityHashMap<String, Boolean>());
    protected boolean empty(String stack) { return stack.isEmpty() || consumed.contains(stack); }
    protected String emptySlot() { return ""; }
    protected String copy(String stack) { return new String(stack); }
    protected String splitOne(String stack) { consumed.add(stack); return new String(stack); }
    protected Integer debit(int slot, String stack) { return slot; }
    protected int duration(String stack) { return stack.equals("coal") ? 8 : stack.equals("twig") ? 1 : 0; }
    protected String fuelRemainder(String unit) { return null; }

    protected Step assemble(String recipe, State state, List<Integer> slots, List<String> inputs, boolean target) {
        int heat = recipe.equals("iron") ? burn(state, slots, new java.util.ArrayList<>(), 5) : state.heat();
        return heat < 0 ? null : new Step(recipe, slots, heat, target);
    }

    public static void main(String[] args) {
        CraftingPlanAcceptance planner = new CraftingPlanAcceptance();
        if (planner.first("loop", Collections.emptyList(), 0) != null) throw new AssertionError("cycle");
        if (planner.first("iron", Arrays.asList("ore"), 0) != null || !planner.fuelMissing)
            throw new AssertionError("missing fuel");
        List<String> stock = Arrays.asList("ore", "twig", "coal", "wood");
        Step step = planner.first("tool", stock, 1);
        if (step == null || step.target || !step.output().equals("iron") || step.heat() != 4
                || !step.slots.equals(Arrays.asList(0, 2)) || planner.fuelMissing)
            throw new AssertionError("smelt intermediate");
        if (!stock.equals(Arrays.asList("ore", "twig", "coal", "wood"))) throw new AssertionError("stock");
        Step pair = planner.first("pair", Arrays.asList("wood", "stone"), 0);
        if (pair == null || !pair.target || !pair.slots.equals(Arrays.asList(1, 0)))
            throw new AssertionError("backtrack");
        if (planner.first("pair", Arrays.asList("wood"), 0) != null)
            throw new AssertionError("double spend");
        System.out.println("CI_CRAFTING_PLAN_OK");
    }
}
