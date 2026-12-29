package net.donila.friend.task;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;

/** A furnace stays bound to its owner while ore is being processed. */
abstract class FurnaceWork {
    public static final int FAR = 32;
    public static final int COBBLE = 8;
    static final int ENTRANCE = 0;
    static final int FUEL = 1;
    static final int EXIT = 2;
    static final int COAL_BURNS = 1600;
    static final int PLANK_BURNS = 300;

    static <P> P choose(P active, P own, Predicate<P> loaded, Predicate<P> present,
            Predicate<P> free, Runnable forget, Supplier<P> nearby) {
        if (active != null) return present.test(active) ? active : null;
        if (own != null && loaded.test(own)) {
            if (!present.test(own)) forget.run();
            else if (free.test(own)) return own;
        }
        return nearby.get();
    }

    static <D> boolean isolated(Furnace.Load load, D[] directions, Predicate<D> hopper) {
        if (load == null || !load.slot(ENTRANCE).isEmpty() || !load.slot(EXIT).isEmpty()) return false;
        for (D d : directions) if (hopper.test(d)) return false;
        return true;
    }

    static boolean craft(BoryaEntity who) {
        if (!WoodenThings.takeOutStone(who, COBBLE)) return false;
        keep(who, new Furnace.Reservation(ProductionSite.furnaceStack()));
        McFriend.LOGGER.info("Боря: железо — сделал печку из {} булыжника", COBBLE);
        return true;
    }

    static boolean place(BoryaEntity who, Furnace.Site site) {
        if (!WoodenThings.maySetDown(site.world, who, site.pos)) return false;
        Furnace.Reservation reserved = new Furnace.Reservation(Toss.take(who.bag(), ProductionSite.furnaceStack(), 1));
        if (reserved.stack.isEmpty()) return false;
        if (site.install(who)) return true;
        keep(who, reserved);
        return false;
    }

    static boolean retrieve(BoryaEntity who, Furnace.Site site) {
        if (!site.empty()) return false;
        HouseholdAccess.swing(who);
        if (!site.remove(who)) return false;
        keep(who, new Furnace.Reservation(ProductionSite.furnaceStack()));
        return true;
    }

    private static void keep(BoryaEntity who, Furnace.Reservation reserved) {
        reserved.stack = who.stow(reserved.stack);
        if (!reserved.stack.isEmpty()) reserved.drop(who);
    }

    static boolean existsThanHeatIt(BoryaEntity who) {
        return IronThings.cornerByHim(who) > 0 || WoodenThings.inSack(who).inPlank() > 0;
    }

    static boolean matchesDebt(IronStock.What what, boolean empty, boolean ingot, boolean ore, boolean same) {
        if (empty) return false;
        switch (what) {
            case INGOT: return ingot;
            case ORE: return ore;
            case FUEL: return same;
            default: throw new IllegalStateException();
        }
    }

    abstract static class Contents<S, C, I> {
        final StockTransfer<S,C,?,?> access;
        private final C box;
        I material;

        Contents(StockTransfer<S,C,?,?> access, C box) {
            this.access = access;
            this.box = box;
        }

        abstract I item(S stack);
        abstract S sample(I material);
        abstract S take(BoryaEntity who, S sample, int amount);
        abstract S stow(BoryaEntity who, S stack, int amount);
        abstract boolean ingot(S stack);
        abstract boolean ore(S stack);

        final S slot(int index) { return access.get(box, index); }
        final int oreCount() { return ore(slot(ENTRANCE)) ? access.count(slot(ENTRANCE)) : 0; }
        final int ingotCount() { return ingot(slot(EXIT)) ? access.count(slot(EXIT)) : 0; }

        final void select(BoryaEntity who, int index, Predicate<S> accepts) {
            S stack = slot(index);
            if (!access.empty(stack)) {
                material = accepts.test(stack) ? item(stack) : null;
                return;
            }
            Map<I, Integer> tally = new HashMap<>();
            for (int i = 0; i < HouseholdAccess.size(who); i++) {
                S candidate = access.bag(who, i);
                if (!access.empty(candidate) && accepts.test(candidate)) {
                    tally.merge(item(candidate), access.count(candidate), Integer::sum);
                }
            }
            material = tally.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        }

        final int fill(BoryaEntity who, int index, int count) {
            S current = slot(index);
            S sample = sample(material);
            int room = access.capacity(box, access.empty(current) ? sample : current) - access.count(current);
            if (room <= 0 || count <= 0) return 0;
            S take = take(who, sample, Math.min(count, room));
            if (access.empty(take)) return 0;
            if (access.empty(current)) access.set(box, index, take);
            else {
                access.add(current, access.count(take));
                access.changed(box);
            }
            if (index == FUEL) McFriend.LOGGER.info("Боря: железо — положил в печку топливо: {} × {}", access.count(take), material);
            return access.count(take);
        }

        final int collect(BoryaEntity who, int amount) {
            S exit = slot(EXIT);
            if (!ingot(exit) || amount <= 0) return 0;
            int n = Math.min(amount, access.count(exit));
            S remainder = stow(who, exit, n);
            if (!access.empty(remainder)) access.add(exit, access.count(remainder));
            access.changed(box);
            return n - access.count(remainder);
        }

        final void subtract(int amount) {
            if (box == null) return;
            S exit = slot(EXIT);
            if (ingot(exit)) {
                int n = Math.min(amount, access.count(exit));
                access.remove(exit, n);
                amount -= n;
            }
            S entrance = slot(ENTRANCE);
            if (amount > 0 && ore(entrance)) access.remove(entrance, Math.min(amount, access.count(entrance)));
            access.changed(box);
        }
    }
}
