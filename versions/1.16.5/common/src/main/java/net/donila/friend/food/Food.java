package net.donila.friend.food;

import net.minecraft.item.FoodComponent;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class Food {
    public static final double SCALE = 2.0;

    private Food() {
    }

    public static boolean edible(ItemStack stack) {
        return !stack.isEmpty() && !brew(stack) && stack.getItem().getFoodComponent() != null;
    }

    public static boolean brew(ItemStack stack) {
        return stack.getItem() == Items.POTION
            || stack.getItem() == Items.SPLASH_POTION
            || stack.getItem() == Items.LINGERING_POTION;
    }

    public static double restores(ItemStack stack) {
        FoodComponent food = stack.getItem().getFoodComponent();
        return food == null ? 0.0 : (double)food.getHunger() / 2.0;
    }

    private static final Rations<Inventory, ItemStack> PORTIONS = new Rations<Inventory, ItemStack>() {
        protected ItemStack empty() { return ItemStack.EMPTY; }
        protected int size(Inventory bag) { return bag.size(); }
        protected ItemStack get(Inventory bag, int slot) { return bag.getStack(slot); }
        protected boolean edible(ItemStack stack) { return Food.edible(stack); }
        protected double nutrition(ItemStack stack) { return Food.restores(stack); }
        protected int count(ItemStack stack) { return stack.getCount(); }
        protected boolean consumeLast(ItemStack stack) {
            stack.decrement(1);
            return stack.isEmpty();
        }
        protected void clear(Inventory bag, int slot) { bag.setStack(slot, ItemStack.EMPTY); }
        protected void changed(Inventory bag) { bag.markDirty(); }
    };

    public static ItemStack best(Inventory bag, double room) {
        return PORTIONS.choose(bag, room, false);
    }

    public static ItemStack modest(Inventory bag, double room) {
        return PORTIONS.choose(bag, room, true);
    }

    public static ItemStack modest(Inventory bag, double room, java.util.function.Predicate<ItemStack> allowed) {
        return PORTIONS.choose(bag, room, true, allowed);
    }

    public static double stock(Inventory bag, java.util.function.Predicate<ItemStack> allowed) {
        return PORTIONS.stock(bag, allowed);
    }

    public static ItemStack smallest(Inventory bag) {
        return modest(bag, Double.POSITIVE_INFINITY);
    }

    public static int chewTicks(ItemStack stack) {
        FoodComponent food = stack.getItem().getFoodComponent();
        if (food == null) {
            return 0;
        }
        // 1.16.5: у FoodComponent нет eatSeconds(); стандартное время еды — 32 тика.
        return 32;
    }

    public static double eat(Inventory bag, ItemStack stack) {
        return PORTIONS.eat(bag, stack);
    }
}
