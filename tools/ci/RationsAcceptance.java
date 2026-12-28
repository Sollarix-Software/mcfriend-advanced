package net.donila.friend.food;

import net.donila.friend.perception.SoundMemory;

public final class RationsAcceptance {
    private static final class Stack {
        final int value;
        int count;
        Stack(int value, int count) { this.value = value; this.count = count; }
    }

    private static final class Bag extends Rations<Stack[], Stack> {
        int changes;
        protected Stack empty() { return null; }
        protected int size(Stack[] bag) { return bag.length; }
        protected Stack get(Stack[] bag, int slot) { return bag[slot]; }
        protected boolean edible(Stack stack) { return stack != null && stack.count > 0; }
        protected double nutrition(Stack stack) { return stack.value; }
        protected int count(Stack stack) { return stack.count; }
        protected boolean consumeLast(Stack stack) { return --stack.count == 0; }
        protected void clear(Stack[] bag, int slot) { bag[slot] = null; }
        protected void changed(Stack[] bag) { changes++; }
    }

    private static final class Hearing extends SoundMemory<Long> {
        Hearing() { super(t -> t); }

        void verify() {
            for (long i = 0; i <= 32; i++) remember(i);
            check(!exists(32, t -> t == 0));
            check(found(101, t -> true) == 1);
            check(take2(101, t -> t % 2 == 0) == 2);
            check(!exists(101, t -> t == 2));
            check(found(102, t -> true) == 3);
            check(take2(133, t -> true) == null);
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        Bag meals = new Bag();
        Stack small = new Stack(1, 2), large = new Stack(4, 1), spare = new Stack(4, 1);
        Stack[] bag = {null, small, large, spare};
        check(meals.choose(null, 10, true) == null);
        check(meals.choose(bag, 0, true) == null);
        check(meals.choose(bag, 3, false) == small);
        check(meals.choose(bag, 4, false) == large);
        check(meals.choose(bag, 4, true) == small);
        check(meals.choose(bag, 4, true, stack -> stack == spare) == spare);
        check(meals.stock(bag, meals::edible) == 10);
        check(meals.eat(bag, small) == 1 && bag[1] == small && small.count == 1);
        check(meals.eat(bag, spare) == 4 && bag[3] == null && bag[2] == large);
        check(meals.eat(bag, spare) == 0 && meals.changes == 2);
        new Hearing().verify();
        System.out.println("CI_RATIONS_AND_HEARING_OK");
    }
}
