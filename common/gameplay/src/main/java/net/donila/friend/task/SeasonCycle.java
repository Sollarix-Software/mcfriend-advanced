package net.donila.friend.task;
import net.donila.friend.platform.CompanionTag;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.SeasonAccess;
import net.donila.friend.talk.Remark;

public abstract class SeasonCycle implements FriendModule {
    static final String ID = "sereneseasons";
    private static final String MEMORY = "McFriendSeasons";
    private static final int RESERVE = 8;
    private static final Map<BoryaEntity, Mind> minds = new WeakHashMap<>();

    public static void register() {
        for (String part : new String[]{"behavior", "crops", "remarks", "diary"}) {
            FriendModules.define(ID + "." + part, "true");
        }
        FriendModules.register(ID, ID, SeasonalWork::new);
    }

    @Override public String id() { return ID; }
    @Override public void serverStarted() { SeasonAccess.reset(); }

    @Override
    public void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % 20 != 0 || !who.isAlive()) return;
        Mind mind = minds.computeIfAbsent(who, ignored -> new Mind());
        mind.local = "";
        LocalSeason local = SeasonalWork.localSeason(who);
        if (local == null) return;
        SeasonAccess.Calendar calendar = local.calendar;
        boolean tropical = local.tropical;
        String dimension = local.dimension;
        Memory memory = mind.dimensions.computeIfAbsent(dimension, ignored -> new Memory());
        mind.local = tropical ? calendar.tropical : calendar.season;
        mind.current = memory;
        if (memory.clock > calendar.clock) {
            memory.snow = false;
            memory.warning = false;
        }
        String previous = tropical ? memory.tropical : memory.season;
        if (!previous.isEmpty() && !previous.equals(mind.local)) {
            memory.pending = mind.local;
            if (option("diary")) {
                who.diary().write(ErrandWorld.time(who), "смена сезона", label(mind.local), "", 1, "Serene Seasons");
            }
        }
        memory.clock = calendar.clock;
        memory.season = calendar.season;
        memory.tropical = calendar.tropical;

        if (!idle(who)) return;
        if (memory.pending.equals(mind.local)
                && (!option("remarks") || Remark.say2(who, McFriend.id("season_" + mind.local.toLowerCase(Locale.ROOT)), null))) {
            memory.pending = "";
        }
        if ("AUTUMN".equals(mind.local)) prepare(who, memory, "LATE_AUTUMN".equals(calendar.subSeason));
    }

    private static boolean idle(BoryaEntity who) {
        Task task = who.tasks().current();
        return HouseholdChests.mayWork(who) && !ErrandWorld.riding(who) && !who.enemy().alert()
            && !who.angry() && !who.bubble().say() && !who.switched("ходить за мной")
            && (task == null || task instanceof NothingToDo || task instanceof HomeIdle);
    }

    private static void prepare(BoryaEntity who, Memory memory, boolean lateAutumn) {
        long now = ErrandWorld.time(who);
        if (now < memory.nextStockCheck) return;
        memory.nextStockCheck = now + 200;
        if (!(option("behavior") && who.firewood() == null) && !(lateAutumn && !memory.warning && option("remarks"))) return;
        Reserves reserves = SeasonalWork.reserves(who);
        int missingLogs = RESERVE - reserves.logs;
        if (lateAutumn && !memory.warning && option("remarks")) {
            int food = reserves.food;
            if (missingLogs > 0 || food < RESERVE) {
                String kind = missingLogs > 0 ? (food < RESERVE ? "supplies" : "wood") : "food";
                memory.warning = Remark.say2(who, McFriend.id("season_low_" + kind), null);
            }
        }
        if (missingLogs > 0 && option("behavior") && now >= memory.nextWood && who.firewood() == null
                && !who.bubble().say()) {
            SeasonalWork.requestWood(who, missingLogs);
            memory.nextWood = now + 2400;
        }
    }

    public static boolean season(BoryaEntity who, String season) {
        Mind mind = minds.get(who);
        return FriendModules.enabled(ID) && mind != null && season.equals(mind.local) && option("behavior");
    }

    public static boolean earlyHome(BoryaEntity who) {
        if (!season(who, "WINTER") || !idle(who)) return false;
        long day = Math.floorMod(SeasonalWork.dayTime(who), 24000L);
        return day >= 11542L && day < 12542L;
    }

    static void firstSnow(BoryaEntity who, long now) {
        if (!FriendModules.enabled(ID)) return;
        Mind mind = minds.get(who);
        if (mind == null || mind.current == null || mind.local.isEmpty() || mind.current.snow) return;
        mind.current.snow = true;
        if (option("diary")) who.diary().write(now, "первый снег", "Увидел первый снег", "", 1, "Serene Seasons");
    }

    static boolean option(String part) {
        return FriendModules.option(ID + "." + part, true);
    }

    private static String label(String phase) {
        switch (phase) {
            case "SPRING": return "Наступила весна";
            case "SUMMER": return "Наступило лето";
            case "AUTUMN": return "Наступила осень";
            case "WINTER": return "Наступила зима";
            case "DRY": return "Начался сухой сезон";
            case "WET": return "Начался сезон дождей";
            default: return phase;
        }
    }

    public static void saveSeasons(BoryaEntity who, CompanionTag tag) {
        Mind mind = minds.get(who);
        if (mind == null || mind.dimensions.isEmpty()) return;
        CompanionTag seasons = new CompanionTag();
        mind.dimensions.forEach((dimension, memory) -> {
            CompanionTag entry = new CompanionTag();
            entry.putInt("Clock", memory.clock);
            entry.putString("Season", memory.season);
            entry.putString("Tropical", memory.tropical);
            entry.putString("Pending", memory.pending);
            entry.putBoolean("Snow", memory.snow);
            entry.putBoolean("Warning", memory.warning);
            seasons.put(dimension, entry);
        });
        tag.put(MEMORY, seasons);
    }

    public static void loadSeasons(BoryaEntity who, CompanionTag tag) {
        minds.remove(who);
        CompanionTag seasons = tag.child(MEMORY);
        for (String dimension : seasons.keys()) {
            CompanionTag entry = seasons.child(dimension);
            Memory memory = new Memory();
            memory.clock = entry.getInt("Clock");
            memory.season = entry.getString("Season");
            memory.tropical = entry.getString("Tropical");
            memory.pending = entry.getString("Pending");
            memory.snow = entry.getBoolean("Snow");
            memory.warning = entry.getBoolean("Warning");
            minds.computeIfAbsent(who, ignored -> new Mind()).dimensions.put(dimension, memory);
        }
    }

    static final class Reserves {
        int logs;
        int food;

        boolean full() {
            return logs >= RESERVE && food >= RESERVE;
        }
    }

    private static final class Mind {
        final Map<String, Memory> dimensions = new HashMap<>();
        String local = "";
        Memory current;
    }

    private static final class Memory {
        int clock;
        String season = "";
        String tropical = "";
        String pending = "";
        boolean snow;
        boolean warning;
        long nextStockCheck;
        long nextWood;
    }

    static final class LocalSeason {
        final SeasonAccess.Calendar calendar;
        final boolean tropical;
        final String dimension;

        LocalSeason(SeasonAccess.Calendar calendar, boolean tropical, String dimension) {
            this.calendar = calendar;
            this.tropical = tropical;
            this.dimension = dimension;
        }
    }

    static void requestWood(BoryaEntity who, int missingLogs) {
        net.donila.friend.home.HomeMemory.Home home = who.home().home();
        net.donila.friend.wood.Request request = new net.donila.friend.wood.Request(ErrandWorld.id(who),
            home == null ? ErrandWorld.block(who) : ProductionSite.centerOf(home));
        request.oneself = true;
        request.howMany = missingLogs;
        request.changesWas = who.stockTree().changes();
        request.goFromWhere = ErrandWorld.position(who);
        who.firewood(request);
    }

    static <P, C, S> Reserves reserves(BoryaEntity who, java.util.function.Supplier<Iterable<P>> positions,
            java.util.function.Function<P, C> open, java.util.function.ToIntFunction<C> size,
            java.util.function.BiFunction<C, Integer, S> stack, java.util.function.Predicate<S> edible,
            java.util.function.Predicate<S> log, java.util.function.ToIntFunction<S> count) {
        Reserves result = new Reserves();
        result.logs = HouseholdChests.howManyInSack(who, WoodenThings::log);
        result.food = HouseholdChests.howManyInSack(who, net.donila.friend.food.Food::edible);
        if (result.full()) return result;
        // Count each half of a double chest exactly once.
        for (P pos : positions.get()) {
            C box = open.apply(pos);
            if (box == null) continue;
            for (int i = 0; i < size.applyAsInt(box) && !result.full(); i++) {
                S item = stack.apply(box, i);
                if (edible.test(item)) result.food += count.applyAsInt(item);
                if (log.test(item)) result.logs += count.applyAsInt(item);
            }
            if (result.full()) break;
        }
        return result;
    }

    static boolean plantingAllowed(java.util.function.BooleanSupplier fertile,
            java.util.function.Supplier<java.util.function.IntPredicate> greenhouse) {
        if (!FriendModules.enabled(ID) || !option("crops") || fertile.getAsBoolean()) return true;
        java.util.function.IntPredicate cover = greenhouse.get();
        if (cover == null) return false;
        for (int height = 1; height <= 16; height++) {
            if (cover.test(height)) return true;
        }
        return false;
    }
}
