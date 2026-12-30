package net.donila.friend.task;
import java.util.List;

/** Stateful orders belong to the companion, independent of optional integrations. */
public abstract class TaskOrders {
    // A failed task pauses the legacy roster for two seconds and newer rosters for thirty.
    static final int BROKEN_TICKS = IntegrationWorld.legacy() ? 40 : 600;
    public final net.donila.friend.wheel.OrderQueue queue = new net.donila.friend.wheel.OrderQueue();
    public final StorageVisit storageVisit = new StorageVisit();
    private final CraftingOrder craftingOrder = new CraftingOrder();

    public abstract Task current();

    public CraftingOrder craftingOrder() { return craftingOrder; }

    Task delivery() { return null; }
    Task cooking() { return null; }
    Task looting() { return null; }

    final void addOrders(List<Task> tasks) {
        Task delivery = delivery(), cooking = cooking(), looting = looting();
        if (delivery != null) tasks.add(0, delivery);
        tasks.add(storageVisit);
        if (cooking != null) tasks.add(cooking);
        tasks.add(craftingOrder);
        if (looting != null) tasks.add(looting);
    }

    final Follow following() {
        Task active = current();
        return active instanceof Follow ? (Follow)active : null;
    }
}
