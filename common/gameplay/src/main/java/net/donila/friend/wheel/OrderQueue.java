package net.donila.friend.wheel;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ErrandQueue;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Pastimes;
import net.donila.friend.wheel.WheelShow.Answer;
import net.donila.friend.wood.Request;

/** Re-enter the normal wheel checks when a pending errand reaches the front. */
public final class OrderQueue {
    private final ErrandQueue waiting = new ErrandQueue();
    private UUID farm;
    private boolean starting;

    private static boolean queueable(String id) {
        return "дерево".equals(id) || id.startsWith("дерево:") || "еды".equals(id)
            || "грядки".equals(id) || "звери".equals(id) || id.startsWith("в_шахту")
            || "lootr_collect".equals(id) || "kitchen_stew".equals(id)
            || id.startsWith("fun_fish_") && !"fun_fish_stop".equals(id);
    }

    private UUID currentErrand(BoryaEntity who) {
        UUID extra = WheelExtras.extraRequester(who);
        if (extra != null) return extra;
        UUID storage = who.tasks().storageVisit.requester();
        if (storage != null) return storage;
        UUID fishing = Pastimes.angler(who);
        if (fishing != null) return fishing;
        if (who.ownMine().preparing() || who.ownMine().inTrip()) return who.ownMine().requesterId();
        Request wood = who.firewood();
        if (wood != null && !wood.oneself && wood.go2()) return wood.whose;
        if (who.foundFood() != null) return who.foundFood();
        if (farm != null && (who.askedBed2() || who.askedBeast2())) return farm;
        return null;
    }

    private UUID active(BoryaEntity who) {
        UUID actor = currentErrand(who);
        if (actor != null) return actor;
        // A saved batch owns its materials even while its requester is offline. CraftingJob
        // checks access again before working. A paused order must not block other errands.
        UUID crafter = who.tasks().craftingOrder().activeRequester();
        return crafter != null && SharedAccess.orders(who, crafter) && Wheel.Session.online(who, crafter) != null
            ? crafter : null;
    }

    public boolean busy(BoryaEntity who) {
        return active(who) != null || !starting && !waiting.empty();
    }

    public void farm(UUID player) { farm = player; }
    public void disconnected(UUID actor) { waiting.remove(actor); }

    static void options(Wheel.Session session, BoryaEntity who, List<Answer> options) {
        OrderQueue queue = who.tasks().queue;
        if (!who.sharedCompanion() || queue.starting) return;
        UUID active = queue.active(who);
        boolean manager = SharedAccess.manager(who, session.owner);
        if (active == null && queue.waiting.empty()) return;
        String folder = "Очередь";
        if (active != null) {
            if (manager || session.owner.equals(active)) {
                options.add(new Answer("queue_stop_" + active, "Остановить поручение", true, "", folder));
            }
            if (!session.owner.equals(active)) {
                options.removeIf(o -> o.id().startsWith("дрова_") || o.id().equals("хватит_вести")
                    || o.id().equals("fun_fish_stop") || o.id().equals("иди") || o.id().equals("домой")
                    || o.id().equals("не_ходи") || o.id().equals("вести_домой"));
            }
        }
        queue.waiting.visit((id, kind) -> {
            if (manager || session.owner.equals(id)) {
                Wheel.Session requester = Wheel.Session.online(who, id);
                String name = requester == null ? id.toString().substring(0, 8) : requester.player.getName().getString();
                options.add(new Answer("queue_drop_" + id, name, true, "", folder + "/Снять с очереди"));
            }
        });
        List<Answer> pending = new ArrayList<>();
        boolean available = queue.waiting.available(session.owner);
        String reason = available ? "" : "Мест нет или вы уже в очереди";
        for (Answer option : options) {
            if (!queueable(option.id())) continue;
            if (!option.may() && !"еды".equals(option.id()) && !"дерево".equals(option.id())) continue;
            String group = folder + "/Добавить поручение";
            if (option.id().startsWith("дерево:")) group += "/Добудь дерева";
            pending.add(new Answer("queue_add_" + option.id(), option.text(), available, reason, group));
        }
        if (who.firewood() != null && pending.stream().noneMatch(o -> o.id().equals("queue_add_еды"))) {
            pending.add(new Answer("queue_add_еды", "Найди еды", available, reason, folder + "/Добавить поручение"));
        }
        if (Pastimes.angler(who) != null && Pastimes.maySendFishing(who) && pending.stream().noneMatch(o -> o.id().equals("queue_add_fun_fish_ten"))) {
            pending.add(new Answer("queue_add_fun_fish_ten", "Налови десять рыб", available, reason, folder + "/Добавить поручение"));
        }
        options.removeIf(o -> queueable(o.id()));
        options.addAll(pending);
    }

    static boolean choose(Wheel.Session session, BoryaEntity who, String id) {
        OrderQueue queue = who.tasks().queue;
        if (id.startsWith("queue_add_")) {
            String kind = id.substring("queue_add_".length());
            if (!queueable(kind) || !queue.waiting.offer(session.owner, kind)) return false;
            session.message(PlayerLanguage.tr(session.player, "Поручение добавлено в очередь"));
            return true;
        }
        if (id.startsWith("queue_drop_")) return queue.waiting.remove(UUID.fromString(id.substring("queue_drop_".length())));
        if (!id.startsWith("queue_stop_")) return false;
        UUID actor = queue.active(who);
        if (actor == null || !("queue_stop_" + actor).equals(id)) return false;
        if (queue.currentErrand(who) == null) who.tasks().craftingOrder().cancel(actor);
        else queue.cancel(who, actor);
        return true;
    }

    private void cancel(BoryaEntity who, UUID actor) {
        WheelExtras.cancelExtra(who, actor);
        if (actor.equals(who.tasks().storageVisit.requester())) who.tasks().storageVisit.end(who);
        if (actor.equals(Pastimes.angler(who))) Pastimes.cancel(who);
        if (who.ownMine().canFinish(actor)) who.ownMine().finish(who, actor);
        if (who.firewood() != null && actor.equals(who.firewood().whose)) who.firewood().throwName = "хватит";
        if (actor.equals(who.foundFood())) who.foundFoodCalledOver2();
        if (actor.equals(farm)) {
            who.resetRequestWordBed();
            who.resetRequestWordBeast();
            farm = null;
        }
    }

    public void tick(BoryaEntity who) {
        if (!who.sharedCompanion()) return;
        UUID actor = currentErrand(who);
        if (actor != null && (!SharedAccess.orders(who, actor) || Wheel.Session.online(who, actor) == null)) {
            cancel(who, actor);
        }
        if (waiting.empty()) return;
        waiting.retain(player -> SharedAccess.orders(who, player) && Wheel.Session.online(who, player) != null);
        if (waiting.empty() || active(who) != null || !who.tasks().withoutDoes() || who.isSleeping() || who.inFaint()
            || who.perished() || who.angry() || Tiredness.tired(who) || Foe.nearbyDangerous(who)
            || who.meters().value("сытость") < 5.0 || !Wheel.wait(who).isEmpty()) return;
        waiting.next((player, action) -> {
            Wheel.Session session = Wheel.Session.online(who, player);
            if (session == null) return;
            starting = true;
            try {
                if (!session.sameWorld(who) || session.distanceSquared(who) > WheelRules.BORYA_FAR * WheelRules.BORYA_FAR
                        || !WheelMenu.choose(session, new WheelPick(action, Long.MIN_VALUE), who)) {
                    session.message(PlayerLanguage.tr(session.player, "Поручение из очереди сейчас недоступно"));
                }
            } finally {
                starting = false;
            }
        });
    }

    public void write(CompanionTag tag) {
        if (farm != null) tag.putUuid("FarmRequester", farm);
        List<CompanionTag> items = new ArrayList<>();
        waiting.visit((id, action) -> {
            CompanionTag entry = new CompanionTag();
            entry.putUuid("Player", id);
            entry.putString("Action", action);
            items.add(entry);
        });
        if (!items.isEmpty()) tag.putChildren("QueuedErrands", items);
    }

    public void read(CompanionTag tag) {
        farm = tag.uuid("FarmRequester");
        waiting.retain(id -> false);
        for (CompanionTag item : tag.children("QueuedErrands")) {
            String action = item.getString("Action");
            if (queueable(action)) waiting.offer(item.uuid("Player"), action);
        }
    }
}
