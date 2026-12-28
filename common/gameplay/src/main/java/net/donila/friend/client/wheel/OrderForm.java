package net.donila.friend.client.wheel;

import java.util.function.Predicate;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.task.CraftingJob;
import net.donila.friend.task.CraftingOrderRequest;
import net.donila.friend.task.CraftingOrderRequest.Action;

/** Ordering panel coordinates and input constraints shared by each widget toolkit. */
@ClientOnly
final class OrderForm {
    static final String TITLE = "mcfriend.order.title";
    static final String ITEM = "mcfriend.order.item";
    static final String QUANTITY = "mcfriend.order.quantity";
    static final String EXAMPLE = "minecraft:piston";
    static final String DEFAULT_COUNT = "1";
    static final int ITEM_LIMIT = 128;
    static final int COUNT_LIMIT = 2;
    static final int WIDGET_HEIGHT = 20;
    static final int ITEM_WIDTH = 176;
    static final int COUNT_WIDTH = 48;
    private static final int WIDTH = 230;

    final int left;
    final int top;
    final int countX;
    final int inputY;
    final int labelY;
    final int previewY;
    final int titleY;

    OrderForm(int width, int height) {
        left = (width - WIDTH) / 2;
        top = (height - 135) / 2;
        countX = left + WIDTH - COUNT_WIDTH;
        inputY = top + 28;
        labelY = top + 16;
        previewY = top + 53;
        titleY = top - 8;
    }

    interface Buttons<B> {
        B add(Action action, String label, int x, int y, int width);
    }

    <B> B buttons(Buttons<B> buttons) {
        B start = buttons.add(Action.START, "mcfriend.order.start", left, top + 70, WIDTH);
        buttons.add(Action.STATUS, "mcfriend.order.status", left, top + 96, 74);
        buttons.add(Action.CANCEL, "mcfriend.order.cancel", left + 78, top + 96, 74);
        buttons.add(Action.COLLECT, "mcfriend.order.collect", left + 156, top + 96, 74);
        return start;
    }

    static boolean digits(String text) {
        return text.chars().allMatch(ch -> ch >= '0' && ch <= '9');
    }

    static boolean valid(String item, String quantity, Predicate<String> knownItem) {
        if (quantity.isEmpty() || quantity.length() > COUNT_LIMIT || !digits(quantity)) return false;
        int count = Integer.parseInt(quantity);
        return count >= 1 && count <= CraftingJob.MAX_QUANTITY
            && item.length() <= ITEM_LIMIT && knownItem.test(item.trim());
    }

    static CraftingOrderRequest request(Action action, String item, String quantity, Predicate<String> knownItem) {
        if (action != Action.START) return new CraftingOrderRequest(action, "", 0);
        if (!valid(item, quantity, knownItem)) return null;
        return new CraftingOrderRequest(action, item.trim(), Integer.parseInt(quantity));
    }
}
