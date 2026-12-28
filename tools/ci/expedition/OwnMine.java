package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.MinePreparation.Supply;

public final class OwnMine extends MinePreparation<Integer> {
    public enum Goal { ALL, TOP, DIAMOND }
    public enum Step { PLACE, DOWN, UP, FROM_GIVE, AT_MET }
    static final int KIND = Underground.Ore.values().length;
    static final class Expedition extends ExpeditionProgress {
        Goal goal() { return Goal.DIAMOND; }
    }
    boolean finished, resume;
    Expedition active;
    Expedition trip() { return active; }
    static int belt(int y) { return y >= 32 ? 0 : y >= 16 ? 1 : 2; }
    boolean exists() { return true; }
    void ended(boolean follow) { finished = true; resume = follow; }
    boolean inTrip() { return false; }
    static boolean hasDiamondMiningPick(BoryaEntity who) { return who.pick; }
    static boolean hasIronMiningPick(BoryaEntity who) { return true; }
    static boolean canCraftIronPickaxe(BoryaEntity who) { return who.homeIron || who.iron >= 3; }
    static int carriedTorchCount(BoryaEntity who) { return who.torches; }
    static boolean prepareTorchesFromBag(BoryaEntity who) { return who.torches >= 4; }
}

final class IronThings { static int ingotByHim(BoryaEntity who) { return who.iron; } }
final class HimselfIntoMine { static boolean existsFood(BoryaEntity who) { return who.food; } }
final class Underground {
    enum Ore {
        COAL, IRON, DIAMOND;
        final String mark = name();
    }
}
final class Parcel {
    void reset() {}
    boolean go2(BoryaEntity who) { return false; }
}
final class Mines {
    boolean done;
    void tick(BoryaEntity who) {}
    String doing() { return "dig"; }
    boolean done(BoryaEntity who) { return done; }
}
final class Excess {
    static boolean packed(BoryaEntity who) { return who.full; }
    static java.util.List<String> tossed(BoryaEntity who) { return java.util.Collections.emptyList(); }
}

final class MinePort {
    static UUID player(BoryaEntity who, UUID owner) { return valid(who, owner) ? owner : null; }
    static double recipientDistance(BoryaEntity who, UUID owner) {
        return valid(who, owner) ? who.distance : Double.POSITIVE_INFINITY;
    }
    static boolean valid(BoryaEntity who, UUID owner) { return who.online && who.owner.equals(owner); }
    static boolean near(BoryaEntity who, UUID owner) { return true; }
    static long now(BoryaEntity who) { return who.now; }
    static boolean raining(BoryaEntity who) { return who.rain; }
    static void look(BoryaEntity who, UUID owner) {}
    static void announce(BoryaEntity who, UUID owner, boolean rain) {}
    static boolean reached(BoryaEntity who) { return true; }
    static boolean plan(BoryaEntity who, UUID owner, OwnMine.Goal goal, Supply wanted) {
        if (!(wanted == Supply.FOOD && who.homeFood || wanted == Supply.IRON && who.homeIron)) return false;
        who.ownMine().fetchTorches(owner, who.now, 1, goal);
        who.ownMine().supply = wanted;
        return true;
    }
    static void collect(BoryaEntity who) {
        who.visits++;
        if (who.ownMine().supply == Supply.FOOD) who.food = true;
        if (who.ownMine().supply == Supply.IRON) who.iron = 3;
    }
    static void donate(BoryaEntity who, UUID owner) {
        who.torches += who.donation;
        who.donation = 0;
    }
}
