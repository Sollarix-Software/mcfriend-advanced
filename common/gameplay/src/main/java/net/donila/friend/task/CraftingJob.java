package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.LinkedHashMap;
import net.donila.friend.task.CraftingOrder.Slot;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;

/** Owner, station, timing and atomic execution of one batch of the current order.
 * W and U are the server world and requester, I and S the item and stack, T text, P position. */
public abstract class CraftingJob<W, U, I, S, T, P, C> implements Task {
    abstract W server(BoryaEntity who);
    abstract U ownerPlayer(W level);
    abstract boolean inWorld(W level, U player);
    abstract double range(BoryaEntity who, U player);

    private U findRequester(W level, BoryaEntity who) {
        U player = ownerPlayer(level);
        return player != null && inWorld(level, player) && range(who, player) <= 64 * 64 ? player : null;
    }
    abstract void work(BoryaEntity who, W level, U player);
    abstract void finished(U player);

    private U requester(BoryaEntity who) {
        if (!active() || !ErrandWorld.server(who) || MinePort.now(who) < retryAt) return null;
        if (!net.donila.friend.entity.SharedAccess.orders(who, owner)) return null;
        U player = findRequester(server(who), who);
        return player != null && HouseholdChests.mayWork(who) ? player : null;
    }

    @Override public boolean claims(BoryaEntity who) {
        return requester(who) != null;
    }

    @Override public void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % RETRY_TICKS != 0) return;
        U player = requester(who);
        if (player == null) return;
        work(who, server(who), player);
        if (!active()) finished(player);
    }

    abstract T message(String key);
    abstract T shortage(OrderPlanner.Plan plan);
    abstract I missing(OrderPlanner.Plan plan);
    abstract long time(W level);
    abstract P locate(W level, BoryaEntity who, boolean smelting);
    abstract boolean usable(W level, U player, P pos, boolean smelting);
    abstract boolean inReach(W level, BoryaEntity who);
    abstract boolean approach(W level, BoryaEntity who);
    final boolean sameWork(OrderPlanner.Step previous, OrderPlanner.Step next) {
        if (previous == null || previous.recipe() != next.recipe() || previous.debits().size() != next.debits().size()
                || !CraftingOrder.equal(previous.output(), next.output())) return false;
        for (int i = 0; i < next.debits().size(); i++) {
            if (!CraftingOrder.equal(previous.debits().get(i).stack(), next.debits().get(i).stack())) return false;
        }
        return true;
    }

    final boolean refundTo(UUID requester, java.util.function.Consumer<List<S>> deliver) {
        List<S> pending = refunds.get(requester);
        if (pending == null) return false;
        deliver.accept(pending);
        if (pending.isEmpty()) refunds.remove(requester);
        return true;
    }

    interface StockQuery {
        void visit(int x, int z);
    }

    final void storageChunks(BoryaEntity who, net.donila.friend.home.HomeMemory.Home home, StockQuery query) {
        if (home == null || !owner.equals(home.whose()) || !who.byHome()) return;
        int x = (int)Math.floor(home.x());
        int z = (int)Math.floor(home.z());
        for (int cx = (x - 24) >> 4; cx <= (x + 24) >> 4; cx++) {
            for (int cz = (z - 24) >> 4; cz <= (z + 24) >> 4; cz++) query.visit(cx, cz);
        }
    }
    abstract boolean currentRecipe(W level, OrderPlanner.Step step);
    abstract void completed(W level, BoryaEntity who, boolean smelting);
    abstract void drop(BoryaEntity who, S stack);
    abstract void deliver(U player, List<S> stacks);
    abstract List<S> snapshot(List<Slot> slots);
    abstract boolean consume(S stack, OrderPlanner.Debit debit);
    abstract boolean empty(S stack);
    abstract void apply(Slot slot, S value);
    abstract S result(OrderPlanner.Step step);
    abstract void returnRemainders(OrderPlanner.Step step);

    private final I air;
    CraftingJob(I air, T initial) {
        this.air = item = air;
        this.wait = initial;
    }

    public static final int MAX_QUANTITY = 64;
    static final int RETRY_TICKS = 20;
    static final int MAX_BUFFER_STACKS = 128;
    static final String SAVE_KEY = "CraftingOrder";

    final List<S> supplies = new ArrayList<>();
    final List<S> products = new ArrayList<>();
    final Map<UUID, List<S>> refunds = new LinkedHashMap<>();
    UUID owner;

    boolean hasRefund(UUID requester) {
        return refunds.containsKey(requester);
    }

    boolean startForHome(UUID requester, UUID resident, I target, int count) {
        if (resident != null && !resident.equals(requester)) return false;
        return startAuthorized(requester, resident != null, target, count);
    }

    /** Permission has been checked against the selected companion before resolving the item. */
    boolean startAuthorized(UUID requester, boolean replace, I target, int count) {
        if (refunds.containsKey(requester) || target == air || count < 1 || count > MAX_QUANTITY) return false;
        if (owner != null) {
            if (!replace || owner.equals(requester)) return false;
            if (!products.isEmpty() || !supplies.isEmpty()) {
                if (refunds.size() >= 16 || refunds.containsKey(owner)) return false;
                List<S> pending = new ArrayList<>(products);
                pending.addAll(supplies);
                refunds.put(owner, pending);
                products.clear();
                supplies.clear();
            }
            owner = null;
            heating = null;
            station = null;
            trip = -1;
        }
        return start(requester, target, count);
    }
    I item;
    int quantity;
    int produced;
    int heat;
    boolean cancelled;
    T wait;
    long retryAt;
    int trip = -1;
    long reachBy;
    I missingMaterial;
    P station;
    OrderPlanner.Step heating;
    long readyAt;

    public boolean start(UUID requester, I target, int count) {
        if (owner != null || target == air || count < 1 || count > MAX_QUANTITY) return false;
        owner = requester;
        item = target;
        quantity = count;
        produced = 0;
        heat = 0;
        cancelled = false;
        retryAt = 0;
        wait = message("mcfriend.order.working");
        missingMaterial = null;
        return true;
    }

    boolean active() {
        return owner != null && !cancelled && produced < quantity;
    }

    public UUID activeRequester() { return active() ? owner : null; }

    public boolean recoverable(UUID requester) { return hasRefund(requester) || belongsTo(requester); }

    public boolean belongsTo(UUID requester) {
        return requester.equals(owner);
    }

    /** Optional supply integrations can inspect this while an order is waiting. */
    public I missingMaterial() {
        return active() ? missingMaterial : null;
    }

    public boolean occupied() {
        return owner != null;
    }

    public void cancel(UUID requester) {
        if (belongsTo(requester)) cancelled = true;
    }

    public void dropOnDeath(BoryaEntity who) {
        List<S> drops = new ArrayList<>(products);
        drops.addAll(supplies);
        refunds.values().forEach(drops::addAll);
        refunds.clear();
        products.clear();
        supplies.clear();
        owner = null;
        heating = null;
        for (S stack : drops) {
            if (!empty(stack)) drop(who, stack);
        }
    }

    final void collect(U player, UUID requester) {
        if (!belongsTo(requester) || !occupied()) return;
        deliver(player, products);
        if (!active()) {
            deliver(player, supplies);
            if (supplies.isEmpty() && products.isEmpty()) owner = null;
        }
    }

    @Override public String name() { return "Изготавливает заказ"; }
    @Override public int rank() { return 12; }

    @Override public void begin(BoryaEntity who) {}

    @Override
    public boolean done(BoryaEntity who) {
        return !claims(who);
    }

    @Override
    public void end(BoryaEntity who) {
        stopWalking(who);
        heating = null;
    }

    final void execute(BoryaEntity who, W level, U player, List<Slot> slots, OrderPlanner.Plan plan) {
        OrderPlanner.Step step = plan.step();
        if (step == null) {
            missingMaterial = plan.fuelMissing() ? null : missing(plan);
            pause(level, shortage(plan));
            return;
        }

        missingMaterial = null;
        boolean smelting = step.ticks() > 0;
        if (!usable(level, player, station, smelting)) {
            stopWalking(who);
            heating = null;
            station = locate(level, who, smelting);
        }
        if (!usable(level, player, station, smelting)) {
            pause(level, message(smelting ? "mcfriend.order.furnace" : "mcfriend.order.table"));
            return;
        }

        if (!inReach(level, who)) {
            heating = null;
            if (trip >= 0 && time(level) >= reachBy) {
                pause(level, message("mcfriend.order.unreachable"));
                return;
            }
            if (trip < 0 || who.trip() != trip) {
                if (!approach(level, who)) {
                    pause(level, message("mcfriend.order.unreachable"));
                } else {
                    trip = who.trip();
                    reachBy = time(level) + 1200;
                }
            }
            return;
        }
        stopWalking(who);
        if (smelting && !sameWork(heating, step)) {
            heating = step;
            readyAt = time(level) + step.ticks();
            wait = message("mcfriend.order.smelting");
            return;
        }
        if (smelting && time(level) < readyAt) return;

        if (!currentRecipe(level, step) || !commit(slots, step)) {
            pause(level, message("mcfriend.order.buffer"));
            return;
        }
        heating = null;
        wait = message("mcfriend.order.working");
        completed(level, who, smelting);
    }

    void pause(W level, T reason) {
        wait = reason;
        retryAt = time(level) + 100;
        heating = null;
    }

    void stopWalking(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
    }

    boolean commit(List<Slot> slots, OrderPlanner.Step step) {
        if (!active() || step.output().isEmpty()) return false;
        List<S> after = snapshot(slots);
        java.util.Set<Integer> changed = new java.util.LinkedHashSet<Integer>();
        for (OrderPlanner.Debit debit : step.debits()) {
            if (debit.slot() < 0 || debit.slot() >= slots.size()) return false;
            if (!consume(after.get(debit.slot()), debit)) return false;
            changed.add(debit.slot());
        }
        int retained = supplies.size();
        for (int slot : changed) {
            if (slots.get(slot).buffer() == supplies && empty(after.get(slot))) retained--;
        }
        if (retained + step.remainders().size() + (step.target() ? 0 : 1) > MAX_BUFFER_STACKS) return false;

        for (int slot : changed) apply(slots.get(slot), after.get(slot));
        supplies.removeIf(this::empty);
        returnRemainders(step);
        if (step.target()) {
            products.add(result(step));
            produced += step.output().getCount();
        } else {
            supplies.add(result(step));
        }
        heat = step.heat();
        return true;
    }

    interface StackTransfer<S> {
        void transfer(CompanionTag tag, String key, List<S> stacks);
    }

    abstract I itemByKey(String name);
    abstract String itemName();

    final void writeOrder(CompanionTag entity, StackTransfer<S> writer) {
        if (owner == null && refunds.isEmpty()) return;
        CompanionTag tag = new CompanionTag();
        List<CompanionTag> archived = new ArrayList<>();
        refunds.forEach((requester, stacks) -> {
            CompanionTag entry = new CompanionTag();
            entry.putUuid("Requester", requester);
            writer.transfer(entry, "Stacks", stacks);
            archived.add(entry);
        });
        tag.putChildren("Refunds", archived);
        entity.put(SAVE_KEY, tag);
        if (owner == null) return;
        tag.putUuid("Owner", owner);
        tag.putString("Item", itemName());
        tag.putInt("Quantity", quantity);
        tag.putInt("Produced", produced);
        tag.putInt("Heat", heat);
        tag.putBoolean("Cancelled", cancelled);
        writer.transfer(tag, "Supplies", supplies);
        writer.transfer(tag, "Products", products);
    }

    /** Attach a failed stack to its original requester or order even after the job ends. */
    static CompanionTag recoveryRecord(CompanionTag source) {
        CompanionTag recovery = new CompanionTag();
        UUID requester = source.uuid("Requester");
        UUID owner = source.uuid("Owner");
        if (requester != null) recovery.putUuid("Requester", requester);
        if (owner != null) recovery.putUuid("Owner", owner);
        if (source.contains("Item")) recovery.putString("Item", source.getString("Item"));
        return recovery;
    }

    final void readOrder(CompanionTag entity, StackTransfer<S> reader) {
        CompanionTag tag = entity.child(SAVE_KEY);
        supplies.clear();
        products.clear();
        refunds.clear();
        for (CompanionTag entry : tag.children("Refunds")) {
            UUID requester = entry.uuid("Requester");
            if (requester == null) continue;
            List<S> pending = new ArrayList<>();
            reader.transfer(entry, "Stacks", pending);
            if (!pending.isEmpty()) refunds.computeIfAbsent(requester, key -> new ArrayList<>()).addAll(pending);
        }
        owner = tag.uuid("Owner");
        if (owner == null) return;
        item = itemByKey(tag.getString("Item"));
        quantity = Math.min(MAX_QUANTITY, Math.max(1, tag.getInt("Quantity")));
        produced = Math.max(0, tag.getInt("Produced"));
        heat = Math.max(0, tag.getInt("Heat"));
        cancelled = item == air || tag.getBoolean("Cancelled");
        wait = message("mcfriend.order.working");
        reader.transfer(tag, "Supplies", supplies);
        reader.transfer(tag, "Products", products);
    }

    abstract int amount(S stack);
    abstract T progress(int ready, T state);
    public final T status() {
        if (owner == null) return message("mcfriend.order.empty");
        T state = cancelled ? message("mcfriend.order.cancelled") : active() ? wait : message("mcfriend.order.complete");
        int ready = 0;
        for (S stack : products) ready += amount(stack);
        return progress(ready, state);
    }

    abstract C bag(BoryaEntity who);
    abstract int bagLimit();
    abstract int size(C inventory);
    abstract S get(C inventory, int slot);
    abstract Slot slot(C inventory, int index, List<S> buffer);
    abstract Iterable<P> positions(W level, int cx, int cz);
    abstract boolean authorized(W level, U player, P pos, net.donila.friend.home.HomeMemory.Home home);
    abstract C storage(W level, P pos);

    final List<Slot> stock(BoryaEntity who, W level, U player) {
        List<Slot> slots = new ArrayList<>();
        addSupplies(slots);
        addSlots(slots, bag(who), bagLimit());
        net.donila.friend.home.HomeMemory.Home home = who.home().home();
        storageChunks(who, home, (cx, cz) -> {
            for (P pos : positions(level, cx, cz)) {
                if (!authorized(level, player, pos, home)) continue;
                C container = storage(level, pos);
                if (container != null) addSlots(slots, container, size(container));
            }
        });
        return slots;
    }

    final void addSupplies(List<Slot> slots) {
        for (int i = 0; i < supplies.size(); i++) slots.add(slot(null, i, supplies));
    }

    private void addSlots(List<Slot> slots, C container, int limit) {
        for (int i = 0; i < Math.min(limit, size(container)); i++) {
            if (!empty(get(container, i))) slots.add(slot(container, i, null));
        }
    }

    static boolean locked(boolean lock, boolean lootTable) { return net.donila.friend.box.ContainerProtection.locked(lock, lootTable); }
    static boolean closeEnough(double squared, java.util.function.BooleanSupplier visible) {
        return squared <= 9 && visible.getAsBoolean();
    }
}
