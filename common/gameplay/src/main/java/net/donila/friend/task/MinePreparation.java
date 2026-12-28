package net.donila.friend.task;

import java.util.UUID;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;

/** A single pending expedition. Only the rain promise survives a world reload. */
public abstract class MinePreparation<P> {
    public static final String NEED_TORCHES = "Без факелов в шахту не пойду. Там темно.";
    enum Phase { IDLE, RAIN, PICK, FETCH, ASK }
    enum Supply { FOOD, TORCH, FUEL, STICK, IRON }

    Phase phase = Phase.IDLE;
    UUID requester;
    long since;
    OwnMine.Goal goal = OwnMine.Goal.ALL;
    int previous;
    P target;
    Object selected;
    Object second;
    Supply supply;
    final Set<P> tried = new HashSet<>();

    public boolean preparing() { return phase != Phase.IDLE; }
    public boolean waitRain() { return phase == Phase.RAIN; }
    public boolean awaitingPickaxe() { return phase == Phase.PICK; }
    public boolean fetchingTorches() { return phase == Phase.FETCH; }
    public boolean requestingTorches() { return phase == Phase.ASK; }
    public UUID torchRequester() { return requestingTorches() ? requester : null; }
    public P torchChest() { return target; }
    public long torchChestSince() { return since; }

    boolean ownsPreparation(UUID player) {
        return preparing() && requester != null && requester.equals(player);
    }

    void stage(Phase next, UUID player, long now, OwnMine.Goal order) {
        phase = next;
        requester = player;
        since = now;
        goal = order == null ? OwnMine.Goal.ALL : order;
        target = null;
        selected = second = null;
        supply = null;
        if (next != Phase.FETCH) tried.clear();
    }

    void clearPreparation() { stage(Phase.IDLE, null, -1, OwnMine.Goal.ALL); }

    public void afterRain(UUID player, long now, OwnMine.Goal order) {
        stage(Phase.RAIN, player, now, order);
    }

    public void cancelAfterRain() { if (waitRain()) clearPreparation(); }

    public void waitForPickaxe(UUID player, long now, OwnMine.Goal order) {
        stage(Phase.PICK, player, now, order == null ? OwnMine.Goal.DIAMOND : order);
    }

    public void cancelPickaxeWait() { if (awaitingPickaxe()) clearPreparation(); }

    public void fetchTorches(UUID player, long now, P chest, OwnMine.Goal order) {
        stage(Phase.FETCH, player, now, order);
        target = chest;
        supply = Supply.TORCH;
    }

    void ask(BoryaEntity who, UUID player, long now, OwnMine.Goal order) {
        stage(Phase.ASK, player, now, order);
        previous = OwnMine.carriedTorchCount(who);
        MinePort.look(who, player);
        who.bubble().say2("В шахте темно, а факелов не хватает… Поделишься факелами?");
    }

    String preparationStatus() {
        if (waitRain()) return "жду конца дождя";
        if (awaitingPickaxe()) return "готовлю железную кирку";
        if (requestingTorches()) return "жду факелы";
        return supply == Supply.FOOD ? "иду за едой" : "иду за припасами";
    }
}
