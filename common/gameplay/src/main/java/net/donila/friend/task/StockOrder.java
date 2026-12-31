package net.donila.friend.task;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.wheel.WheelShow;

/** Short-lived server order. Bind to the actual block entity, never just its coordinates. */
abstract class StockOrder<E> implements Task {
    private static final String FOLDER = Wheel.HOME_FOLDER + "/Склад…";
    E selected;
    UUID owner;
    String job;
    private int deadline;
    int trip = -1;

    abstract int age(BoryaEntity who);
    abstract boolean removed(E entity);

    final void options(List<WheelShow.Answer> answers, BoryaEntity who, StorageVisit.Stop stop) {
        if (selected != null || !net.donila.friend.entity.SharedAccess.manager(who, stop.id()) || who.tasks().queue.busy(who)
                || (!StorageVisit.supported(stop.level(), stop.pos) && !StorageVisit.vanilla(stop.level(), stop.pos))
                || !HomeStorage.allowed(stop.level(), stop.pos, who.home().home())) return;
        answers.add(new WheelShow.Answer("stock_food", "Взять еду", true, "", FOLDER));
        answers.add(new WheelShow.Answer("stock_tool", "Взять инструмент", true, "", FOLDER));
        answers.add(new WheelShow.Answer("stock_blocks", "Взять блоки", true, "", FOLDER));
        answers.add(new WheelShow.Answer("stock_deposit", "Разгрузить мешок", true, "", FOLDER));
    }

    final boolean choose(StorageVisit.Stop stop, BoryaEntity who, String id, java.util.function.Supplier<E> target) {
        if (HomeStorage.action(stop.player, who.home().home(), stop.pos) == null) return false;
        List<WheelShow.Answer> answers = new java.util.ArrayList<>();
        options(answers, who, stop);
        if (answers.stream().noneMatch(a -> a.id().equals(id))) return false;
        E entity = target.get();
        if (entity == null || selected != null) return false;
        selected = entity;
        owner = stop.id();
        deadline = age(who) + 600;
        job = id;
        return true;
    }

    public UUID requester() { return selected == null ? null : owner; }

    @Override public String name() { return "идёт на склад"; }
    @Override public int rank() { return 13; }
    @Override public boolean claims(BoryaEntity who) {
        if (selected != null && (age(who) > deadline || removed(selected))) end(who);
        return selected != null && HouseholdChests.mayWork(who) && !who.enemy().alert();
    }
    @Override public void begin(BoryaEntity who) {}

    abstract StorageVisit.Stop locate(BoryaEntity who);

    static int limit(String job) {
        switch (job) {
            case "stock_food": return 8;
            case "stock_tool": return 1;
            case "stock_blocks": return 64;
            default: return 0;
        }
    }

    @Override public void tick(BoryaEntity who) {
        if (selected == null || HouseholdAccess.world(who) == null) return;
        StorageVisit.Stop stop = claims(who) ? locate(who) : null;
        if (stop == null || !stop.player.isAlive() || stop.player.isSpectator() || !net.donila.friend.entity.SharedAccess.manager(who, stop.id())
                || who.home().home() == null || !owner.equals(who.home().home().whose())
                || !HomeStorage.allowed(HouseholdAccess.world(who), stop.pos, who.home().home())
                || selected != HouseholdAccess.world(who).getBlockEntity(stop.pos)) {
            end(who);
            return;
        }
        if (stop.distance(who) > 6.25) {
            if (age(who) % 20 == 0 && who.sendTo(stop.pos)) trip = who.trip();
            return;
        }
        HouseholdAccess.look(who, stop.pos);
        StorageVisit.Adapter store = StorageVisit.supported(HouseholdAccess.world(who), stop.pos)
            ? StorageVisit.adapter : StorageVisit.VANILLA;
        int moved;
        switch (job) {
            case "stock_food": moved = store.take(who, stop.player, stop.pos, Eat::maySelf, limit(job)); break;
            case "stock_tool": moved = store.take(who, stop.player, stop.pos, StorageVisit::tool, limit(job)); break;
            case "stock_blocks": moved = store.take(who, stop.player, stop.pos, BoryaSack::block, limit(job)); break;
            default: moved = deposit(store, stop, who);
        }
        stop.report(moved);
        end(who);
    }

    private static int deposit(StorageVisit.Adapter store, StorageVisit.Stop stop, BoryaEntity who) {
        int[] keep = Excess.own(who);
        int moved = 0;
        int slots = BoryaSkills.bagSlots();
        boolean overflow = who.hasBagOverflow();
        for (int i = overflow ? slots : 0; i < (overflow ? 27 : slots); i++) {
            int count = HouseholdAccess.stack(who, i).getCount() - (overflow ? 0 : keep[i]);
            if (count > 0 && !StorageVisit.reserved(who, HouseholdAccess.stack(who, i))) {
                moved += store.put(who, stop.player, stop.pos, i, count);
            }
        }
        return moved;
    }

    @Override public boolean done(BoryaEntity who) { return selected == null; }
    @Override public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        selected = null;
        owner = null;
        job = null;
    }
}
