package net.donila.friend.task;

/** Optional orders are per companion. A missing provider contributes no wheel action or task. */
public abstract class TaskIntegrations extends TaskOrders {
    public final WheelOrder kitchen = OrderFactories.kitchen();
    public final WheelOrder lootr = OrderFactories.lootr();
}
