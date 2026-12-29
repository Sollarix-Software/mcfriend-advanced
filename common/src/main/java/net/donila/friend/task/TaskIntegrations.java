package net.donila.friend.task;

public abstract class TaskIntegrations extends TaskOrders {
    public final KitchenOrder kitchen = new KitchenOrder();
    public final LootrOrder lootr = new LootrOrder();
}
