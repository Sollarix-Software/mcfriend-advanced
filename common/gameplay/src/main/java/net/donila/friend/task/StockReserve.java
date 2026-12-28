package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.food.Food;
import net.donila.friend.skills.BoryaSkills;

/** Keep essential stock, then prefer small, low-nutrition portions when reserving food. */
public abstract class StockReserve {
    public static final int ROW = 9;
    static final double FOOD_ONESELF = 10.0;
    static final int SIMPLE = 0;
    static final int WITH_BEAST = 1;
    static final int STOCK = 2;
    static final int OTHER_STUFF = 3;
    static final int NEVER = -1;

    static boolean keepForWork(BoryaEntity who, Excess.Kind item) {
        return item.bed() || who.firewood() != null && item.log()
                || WoodenThings.mines2() && (WoodenThings.ownTree(item.stack) || IronThings.own(who, item.stack))
                || who.underGround().existsYour() && Underground.ore2(item.stack);
    }

    static boolean needed(Excess.Kind item, boolean mine) {
        return item.food() || item.log() || Underground.ore2(item.stack) || mine;
    }

    static int priority(Excess.Kind item) {
        if (item.food() || Valuables.mark(item.stack) != null || item.bed()) return NEVER;
        if (item.simple()) return SIMPLE;
        if (item.animal()) return WITH_BEAST;
        return item.armor() || BoryaSack.own2(item.stack) >= 0 || item.shovel() ? STOCK : OTHER_STUFF;
    }

    static int group(Excess.Kind item) {
        if (item.food()) return 1;
        if (item.log() || item.tree()) return 2;
        if (Underground.ore2(item.stack)) return 3;
        if (item.damageable()) return 4;
        return item.block() ? 5 : 6;
    }

    static int portions(double gathered, double nutrition, int count) {
        if (gathered >= FOOD_ONESELF) return 0;
        return Math.min(count, (int) Math.ceil((FOOD_ONESELF - gathered) / Math.max(0.1, nutrition)));
    }

    public static int[] own(BoryaEntity who) {
        int[] keep = new int[BoryaSack.USUALLY2];
        List<Integer> food = new ArrayList<>();
        for (int i = 0; i < keep.length; i++) {
            if (HouseholdAccess.stack(who, i).isEmpty()) continue;
            if (Excess.yourOrNeed(who, HouseholdAccess.stack(who, i))) keep[i] = HouseholdAccess.stack(who, i).getCount();
            else if (Eat.maySelf(HouseholdAccess.stack(who, i))) food.add(i);
        }
        food.sort(java.util.Comparator.comparingDouble(i -> Food.restores(HouseholdAccess.stack(who, i))));
        double gathered = 0.0;
        for (int i : food) {
            if (gathered >= FOOD_ONESELF) break;
            double nutrition = Math.max(0.1, Food.restores(HouseholdAccess.stack(who, i)));
            keep[i] = portions(gathered, nutrition, HouseholdAccess.stack(who, i).getCount());
            gathered += keep[i] * nutrition;
        }
        return keep;
    }

    public static int place(BoryaEntity who) {
        int[] keep = own(who);
        int slots = 0;
        for (int i = 0; i < keep.length; i++) if (HouseholdAccess.stack(who, i).getCount() > keep[i]) slots++;
        return slots;
    }

    public static boolean packed(BoryaEntity who) {
        for (int i = 0; i < BoryaSkills.bagSlots(); i++) if (HouseholdAccess.stack(who, i).isEmpty()) return false;
        return true;
    }

    static int discardSlot(BoryaEntity who) {
        int[] keep = own(who);
        int best = -1;
        int tier = Integer.MAX_VALUE;
        for (int i = 0; i < keep.length; i++) {
            if (keep[i] > 0 || HouseholdAccess.stack(who, i).isEmpty() || Excess.reserved(who, i)) continue;
            int value = Excess.tier(HouseholdAccess.stack(who, i));
            if (value != -1 && (value < tier || value == tier && HouseholdAccess.stack(who, i).getCount() < HouseholdAccess.stack(who, best).getCount())) {
                best = i;
                tier = value;
            }
        }
        return best;
    }

    static int unload(BoryaEntity who, boolean overflow, IntBinaryOperator transfer) {
        int[] keep = own(who);
        int slots = BoryaSkills.bagSlots();
        int placed = 0;
        for (int i = overflow ? slots : 0; i < (overflow ? keep.length : slots); i++) {
            int amount = HouseholdAccess.stack(who, i).getCount() - (overflow ? 0 : keep[i]);
            if (amount > 0 && !Excess.reserved(who, i)) placed += transfer.applyAsInt(i, amount);
        }
        return placed;
    }

    /** Slot order is stable. Merge before opening a new stack. */
    static abstract class Destination {
        abstract int size();
        abstract int remaining();
        abstract boolean empty(int slot);
        abstract boolean valid(int slot);
        abstract boolean compatible(int slot);
        abstract int room(int slot);
        abstract void store(int slot, int amount, boolean vacant);

        final void fill() {
            for (int pass = 0; pass < 2; pass++) {
                boolean vacant = pass == 1;
                for (int slot = 0; slot < size() && remaining() > 0; slot++) {
                    if (empty(slot) != vacant || !vacant && !compatible(slot) || !valid(slot)) continue;
                    int count = Math.min(remaining(), room(slot));
                    if (count > 0) store(slot, count, vacant);
                }
            }
        }
    }
}
