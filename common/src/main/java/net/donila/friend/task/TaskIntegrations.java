package net.donila.friend.task;

public abstract class TaskIntegrations extends TaskOrders {
    static final boolean OPTIONAL_ORDERS = true;
    public final KitchenOrder kitchen = new KitchenOrder();
    public final LootrOrder lootr = new LootrOrder();

    @Override Task cooking() { return kitchen; }
    @Override Task looting() { return lootr; }
}
