package net.donila.friend.place;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;

/** Ownership is assigned at the end of the tick, only for a newly placed container. */
abstract class ContainerWatch {
    private static final List<Watch.Pending> waiting = new ArrayList<>();

    static void watch(Watch.Pending one) {
        if (Watch.box(one.level(), one.where()) == null) waiting.add(one);
    }

    static void look() {
        for (Watch.Pending one : waiting) {
            if (Watch.box(one.level(), one.where()) == null) continue;
            Book.of(one.level()).own(one.where(), Book.Whose.OWN);
            McFriend.LOGGER.info("Места: {} поставил ящик в {} — теперь он хозяйский", one.who().getName().getString(), PositionText.format(one.where()));
        }
        waiting.clear();
    }
}
