package net.donila.friend.task;

final class OrderFactories {
    private OrderFactories() {}

    static WheelOrder kitchen() { return new KitchenOrder(); }
    static WheelOrder lootr() { return new LootrOrder(); }
}
