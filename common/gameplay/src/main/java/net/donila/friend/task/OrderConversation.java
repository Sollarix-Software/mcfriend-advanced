package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.CraftingOrderRequest.Action;

/** Authorize the selected companion before changing an order or handing over saved items. */
abstract class OrderConversation<P> {
    abstract BoryaEntity selection(P player);
    abstract double distance(P player, BoryaEntity who);
    abstract boolean refuses(BoryaEntity who, P player);
    abstract void refund(CraftingOrder order, UUID owner, P player);
    abstract void collect(CraftingOrder order, P player);
    abstract boolean start(CraftingOrder order, UUID owner, UUID resident, String item, int count);
    abstract void respond(P player, String key);
    abstract void status(P player, CraftingOrder order);

    static boolean foreign(UUID owner, UUID resident) {
        return resident != null && !resident.equals(owner);
    }

    final void handle(P player, UUID owner, boolean spectator, boolean alive, Action action, String item, int count) {
        if (spectator || !alive) return;
        BoryaEntity who = selection(player);
        if (who == null || distance(player, who) > 64) {
            respond(player, "mcfriend.order.nearby");
            return;
        }
        // A previous resident must be able to recover their own materials even after a move.
        CraftingOrder order = who.tasks().craftingOrder();
        if (order.hasRefund(owner)) {
            if (action == Action.COLLECT) refund(order, owner, player);
            respond(player, order.hasRefund(owner) ? "mcfriend.order.refund" : "mcfriend.order.collected");
            return;
        }
        if (action != Action.START && order.occupied() && !order.belongsTo(owner)) {
            respond(player, "mcfriend.order.busy");
            return;
        }
        switch (action) {
            case START:
                HomeMemory.Home home = who.home().home();
                UUID resident = home == null ? null : home.whose();
                if (who.perished() || who.inFaint() || refuses(who, player) || order.belongsTo(owner)
                        || foreign(owner, resident)) {
                    respond(player, "mcfriend.order.busy");
                    return;
                }
                if (!start(order, owner, resident, item, count)) {
                    respond(player, "mcfriend.order.invalid");
                    return;
                }
                break;
            case CANCEL:
                order.cancel(owner);
                break;
            case COLLECT:
                boolean occupied = order.occupied();
                collect(order, player);
                if (occupied && !order.occupied()) {
                    respond(player, "mcfriend.order.collected");
                    return;
                }
                break;
            case STATUS:
                break;
        }
        status(player, order);
    }
}
