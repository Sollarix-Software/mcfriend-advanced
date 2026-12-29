package net.donila.friend.food;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public final class Food {
    public static final double SCALE = 2.0;

    private Food() {
    }

    /** Stock classification includes drinks that Borya will not eat. */
    public static boolean hasProperties(ItemStack stack) { return MealProperties.get(stack) != null; }

    public static boolean edible(ItemStack stack) { return FoodData.edible(stack); }
    public static boolean brew(ItemStack stack) { return FoodData.brew(stack); }
    public static double restores(ItemStack stack) { return FoodData.restores(stack); }

    private static final Rations<Container, ItemStack> PORTIONS = new Rations<Container, ItemStack>() {
        protected ItemStack empty() { return ItemStack.EMPTY; }
        protected int size(Container bag) { return bag.getContainerSize(); }
        protected ItemStack get(Container bag, int slot) { return bag.getItem(slot); }
        protected boolean edible(ItemStack stack) { return Food.edible(stack); }
        protected double nutrition(ItemStack stack) { return Food.restores(stack); }
        protected int count(ItemStack stack) { return stack.getCount(); }
        protected boolean consumeLast(ItemStack stack) {
            stack.shrink(1);
            return stack.isEmpty();
        }
        protected void clear(Container bag, int slot) { bag.setItem(slot, ItemStack.EMPTY); }
        protected void changed(Container bag) { bag.setChanged(); }
    };

    public static ItemStack best(Container bag, double room) {
        return PORTIONS.choose(bag, room, false);
    }

    public static ItemStack modest(Container bag, double room) {
        return PORTIONS.choose(bag, room, true);
    }

    public static ItemStack modest(Container bag, double room, java.util.function.Predicate<ItemStack> allowed) {
        return PORTIONS.choose(bag, room, true, allowed);
    }

    public static double stock(Container bag, java.util.function.Predicate<ItemStack> allowed) {
        return PORTIONS.stock(bag, allowed);
    }

    public static ItemStack smallest(Container bag) {
        return modest(bag, Double.POSITIVE_INFINITY);
    }

    public static int chewTicks(ItemStack stack) { return FoodData.chewTicks(stack); }

    public static double eat(Container bag, ItemStack stack) {
        return PORTIONS.eat(bag, stack);
    }
}
