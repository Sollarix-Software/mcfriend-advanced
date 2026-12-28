package net.donila.friend.task;

import java.util.function.BooleanSupplier;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;

/** Reserve one torch while the world changes. On failure restore the original
 * stack when possible, otherwise put the torch back in the bag or at the feet. */
abstract class TorchPayment<T> {
    abstract boolean available(BoryaEntity who);
    abstract T stack(BoryaEntity who, int i);
    abstract boolean torch(T stack);
    abstract T split(T stack);
    abstract int count(T stack);
    abstract int limit(T stack);
    abstract void increment(T stack);
    abstract void refund(BoryaEntity who, T stack);
    abstract void dirty(BoryaEntity who);

    int carried(BoryaEntity who) {
        int n = 0;
        for (int i = 0; i < BoryaSkills.bagSlots(); i++) {
            T stack = stack(who, i);
            if (torch(stack)) n += count(stack);
        }
        return n;
    }

    boolean place(BoryaEntity who, BooleanSupplier place) {
        if (!available(who)) return false;
        if (carried(who) == 0) TorchBatch.fill(who, 1);
        for (int i = 0; i < BoryaSkills.bagSlots(); i++) {
            T stack = stack(who, i);
            if (!torch(stack)) continue;
            T payment = split(stack);
            boolean placed = false;
            try {
                placed = place.getAsBoolean();
                return placed;
            } finally {
                if (!placed) {
                    if (stack(who, i) == stack && count(stack) < limit(payment)) increment(stack);
                    else refund(who, payment);
                }
                dirty(who);
            }
        }
        return false;
    }
}
