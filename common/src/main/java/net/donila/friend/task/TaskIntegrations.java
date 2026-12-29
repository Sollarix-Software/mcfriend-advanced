package net.donila.friend.task;

public abstract class TaskIntegrations extends TaskOrders {
    static final boolean RECOVERY_FIRST = true;
    public final KitchenOrder kitchen = new KitchenOrder();
    public final LootrOrder lootr = new LootrOrder();
}
