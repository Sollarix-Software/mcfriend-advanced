package net.donila.friend.skills;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.donila.friend.module.CompanionOwnership;

/** In-memory world for exercising the actual migration and skill purchase paths. */
abstract class SkillStorage {}

final class SkillIntegrations {
    static boolean available(String id) { return BoryaSkills.bit(id) == 0; }
}

final class WorldSkills extends SkillState {
    private static WorldSkills INSTANCE = new WorldSkills();
    static WorldSkills fresh() { return INSTANCE = new WorldSkills(); }
    int writes;

    static WorldSkills get() { return ACTIVE.get() == null ? INSTANCE : ACTIVE.get(); }
    void changed() { writes++; }
}

public final class GameplayAcceptance {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void layout(String version) {
        String[] ids = version.equals("legacy")
            ? new String[]{"bag_2", "bag_3", "build_fence", "build_wall", "build_unlock", "и1", "и2", "и3",
                           "и4", "и5", "бой", "шахта", "добыча", "грядка", "звери", "friendship_unlock"}
            : new String[]{"bag_2", "bag_3", "build_fence", "build_wall", "tacz_single", "tacz_reload",
                           "tacz_sequence", "build_unlock"};
        check(BoryaSkills.homeSkillCount() == ids.length, version);
        for (int i = 0; i < ids.length; i++) {
            check(ids[i].equals(BoryaSkills.homeSkill(i)), "saved bit " + i);
            check(BoryaSkills.homeSkillIndex(ids[i]) == i, ids[i]);
        }
        check(BoryaSkills.homeSkill(-1) == null && BoryaSkills.homeSkill(ids.length) == null, "bounds");
        check(BoryaSkills.homeSkillIndex("unknown") == -1, "unknown");
    }

    private static void skills() {
        WorldSkills world = WorldSkills.get();
        world.opens2 = List.of("borya.build_fence", "borya.build_wall", "borya.bag_2");
        world.pointsBoryaTake = 3;
        BuildingProgress.migrate(world);
        BuildingProgress.migrate(world);
        check(world.pointsBoryaTake == 2 && world.buildingPointsEarned == 2, "one migration");
        check(world.opens2.equals(List.of("borya.bag_2", "borya.build_unlock",
                "building.build_fence", "building.build_wall")), "preserved skills");
        check(BoryaSkills.bagSlots() == 18 && BuildingProgress.points() == 0, "progress");
        OpenSkills.opens2("borya", "bag_3");
        OpenSkills.opens2("borya", "bag_3");
        check(BoryaSkills.bagSlots() == 27 && world.writes == 1, "duplicate unlock");
        OpenSkills.closesBranch("building");
        check(!BuildingProgress.buy("build_wall"), "requires fence");
        check(BuildingProgress.buy("build_fence") && BuildingProgress.buy("build_wall"), "buy");
        check(!BuildingProgress.completedProject(), "cap");
    }

    private static void clock() {
        WorldSkills world = WorldSkills.fresh();
        BoryaProgress.tick(100, 100, false);
        check(world.livedThrough == -1, "no companion");
        BoryaProgress.boryaExists(100);
        BoryaProgress.tick(100, 100, false);
        BoryaProgress.tick(6000, 101, false);
        check(world.livedThrough == 1, "time set does not award points");
        BoryaProgress.timeAdded(6000);
        BoryaProgress.tick(12001, 102, true);
        check(world.livedThrough == 6002 && BoryaProgress.points() == 1, "time add");
        BoryaProgress.tick(24000, 103, false);
        check(world.livedThrough == 18001 && BoryaProgress.points() == 2, "sleep");
        check(!BoryaProgress.take2("unknown") && !BoryaProgress.take2("bag_3"), "invalid nodes");
        check(BoryaProgress.take2("bag_2") && BoryaProgress.take2("bag_3"), "bag upgrades");
        check(BoryaProgress.points() == 0 && !BoryaProgress.take2("бой"), "no overspending");
    }

    private static void activity() {
        WorldSkills shared = WorldSkills.fresh();
        WorldSkills first = new WorldSkills();
        WorldSkills second = new WorldSkills();
        UUID owner = UUID.randomUUID();
        try (WorldSkills.Scope outer = new WorldSkills.Scope(first)) {
            OpenSkills.opens2("borya", FriendshipRules.UNLOCK);
            FriendshipActivity activity = new FriendshipActivity();
            check(!activity.walk(owner, 0, 0) && !activity.walk(owner, 500, 0), "teleport");
            for (int i = 1; i < 120; i++) check(!activity.walk(owner, 500 + i, 0), "early walk");
            check(!activity.walk(UUID.randomUUID(), 620, 0), "owner changed");
            for (int i = 0; i < 120; i++) check(!activity.walk(owner, i, 0), "walk after handoff");
            check(activity.walk(owner, 120, 0), "walk threshold");
            for (int time : new int[]{20, 40}) {
                activity.tick(owner, 120, 0, 13000, time, 0, 5, true, true, false, true, 0,
                    () -> true, () -> true, () -> true);
            }
            check(first.friendshipDayXp == FriendshipRules.XP_NIGHT + FriendshipRules.XP_CAMPFIRE
                + FriendshipRules.XP_FIGHT + FriendshipRules.XP_CHORES, "activity cooldowns");
            check(!SkillPurchases.buyHome("invalid") && !SkillPurchases.buyFriendship("invalid"), "unknown purchase");
            HomeSkillView.client = HomeSkillView.capture();
            check(!HomeSkillView.learned("invalid") && HomeSkillView.slots() == 9, "skill masks");
            HomeSkillView.client = null;
            try (WorldSkills.Scope inner = new WorldSkills.Scope(second)) {
                check(!FriendshipProgress.unlocked() && WorldSkills.get().friendshipDayXp == 0, "personal isolation");
            }
            check(WorldSkills.get() == first, "scope restored");
        }
        check(WorldSkills.get() == shared && shared.writes == 0, "shared save unaffected");
    }

    private static void activityScans() {
        WorldSkills world = WorldSkills.fresh();
        OpenSkills.opens2("borya", FriendshipRules.UNLOCK);
        FriendshipActivity activity = new FriendshipActivity();
        UUID owner = UUID.randomUUID();
        int[] calls = new int[3];
        java.util.function.LongConsumer tick = now -> activity.tick(owner, 0, 0, now, now, 0,
            5, true, true, false, false, 0, () -> ++calls[0] > 0, () -> ++calls[1] > 0, () -> ++calls[2] > 0);
        tick.accept(0);
        tick.accept(20);
        check(java.util.Arrays.equals(calls, new int[]{1, 1, 1}), "skip probes on cooldown");
        tick.accept(FriendshipRules.CD_FIGHT);
        check(java.util.Arrays.equals(calls, new int[]{1, 2, 2}), "independent cooldowns");
        world.friendshipDayXp = FriendshipRules.DAILY_XP_CAP - 1;
        tick.accept(FriendshipRules.CD_CAMPFIRE);
        check(world.friendshipDayXp == FriendshipRules.DAILY_XP_CAP, "last partial reward");
        tick.accept(FriendshipRules.DAY_TICKS - 20);
        check(java.util.Arrays.equals(calls, new int[]{2, 2, 2}), "stop at daily cap within the tick");
        tick.accept(FriendshipRules.DAY_TICKS);
        check(java.util.Arrays.equals(calls, new int[]{3, 3, 3}), "resume on new day");
        world.earnedFriendship = FriendshipRules.MAX_POINTS;
        tick.accept(2L * FriendshipRules.DAY_TICKS);
        check(java.util.Arrays.equals(calls, new int[]{3, 3, 3}), "skip probes at maximum level");
    }

    private static void friendship() {
        WorldSkills world = WorldSkills.fresh();
        check(!FriendshipProgress.award(0, 10, 60, "walk", 20), "locked friendship");
        OpenSkills.opens2("borya", "friendship_unlock");
        check(FriendshipProgress.award(0, 10, 60, "walk", 20), "walk");
        check(!FriendshipProgress.award(0, 29, 1, "walk", 20), "cooldown");
        check(FriendshipProgress.award(0, 30, 120, "walk", 20), "partial daily award");
        check(world.friendshipDayXp == 120 && FriendshipProgress.earned() == 1, "daily cap");
        FriendshipProgress.grantNight(0, 31);
        check(world.friendshipNightDay == -1, "no night credit at cap");
        FriendshipProgress.grantNight(1, 100);
        int writes = world.writes;
        FriendshipProgress.grantNight(1, 101);
        check(world.writes == writes && world.friendshipDayXp == FriendshipRules.XP_NIGHT, "one night");
        world.earnedFriendship = FriendshipRules.MAX_POINTS;
        check(!FriendshipProgress.award(2, 200, 1, "walk", 10) && world.writes == writes, "max level");
    }

    private static void miningReminders() {
        WorldSkills.fresh();
        OpenSkills.opens2("borya", "шахта");
        for (int i = 0; i < MineProgress.LAST; i++) MineProgress.plusLevelN();
        for (String id : List.of("к2", "к3", "сам", "удача1", "к4", "удача2", "к5", "удача3")) {
            check(BranchPoints.spendableTotal() == MineProgress.points(), "available mining purchase");
            check(SkillPurchases.buy("mine", id), "buy " + id);
        }
        check(MineProgress.points() == 1 && SkillPurchases.mineReachable("находки"), "saved point and preview");
        check(BranchPoints.spendableTotal() == 0, "no reminder for preview-only mining node");
    }

    private static void trees() {
        miningReminders();
        WorldSkills world = WorldSkills.fresh();
        world.pointsFear = 3;
        check(!SkillPurchases.buy("fight", "м1"), "branch locked");
        OpenSkills.opens2("borya", "бой");
        check(SkillPurchases.buy("fight", "м1") && !SkillPurchases.buy("fight", "м2"), "fight wall");
        check(SkillPurchases.buy("fight", "б1") && SkillPurchases.buy("fight", "м2"), "fight wall open");
        check(world.pointsFear == 0, "fight cost");
        world.pointsMine = 1;
        OpenSkills.opens2("borya", "шахта");
        for (String id : List.of("к1", "к2", "к3")) OpenSkills.opens2("mine", id);
        check(!SkillPurchases.mineReachable("находки"), "mine wall");
        OpenSkills.opens2("mine", "удача1");
        check(SkillPurchases.mineReachable("находки"), "fourth tier preview");
        check(!SkillPurchases.buy("mine", "находки") && world.pointsMine == 1, "preview only");
        check(SkillPurchases.buy("mine", "сам") && !SkillPurchases.buy("mine", "сам"), "mine purchase");
        MineProgress.waitFirstDig();
        check(MineProgress.windowMineOpens() && MineProgress.inGame() && !MineProgress.inGame(), "mine return");
        check(!BranchPoints.award("garden", 1, 0), "garden locked");
        OpenSkills.opens2("borya", BoryaSkills.BED);
        check(BranchPoints.award("garden", 1, 0) && !BranchPoints.award("garden", 1, 1199), "garden cooldown");
        check(BranchPoints.award("garden", 1, 1200), "garden cooldown expired");
        check(!SkillPurchases.buy("garden", BranchPerks.HOE_STONE), "garden prerequisite");
        check(SkillPurchases.buy("garden", BranchPerks.HOE_TREE), "garden purchase");
        check(BranchPoints.nextReaction() == BranchPoints.Reaction.GARDEN_OPENS, "celebrate unlock");
        check(BranchPoints.nextReaction() == BranchPoints.Reaction.GARDEN_TIER, "celebrate purchase");
        check(BranchPoints.nextReaction() == BranchPoints.Reaction.NONE, "no repeated celebration");
    }

    @SuppressWarnings("unchecked")
    private static final class MemoryTag implements SkillTag {
        private final Map<String, Object> values = new HashMap<>();
        public boolean contains(String key) { return values.containsKey(key); }
        public int getInt(String key) { return (int) values.getOrDefault(key, 0); }
        public long getLong(String key) { return (long) values.getOrDefault(key, 0L); }
        public boolean getBoolean(String key) { return (boolean) values.getOrDefault(key, false); }
        public List<String> strings(String key) { return (List<String>) values.getOrDefault(key, List.of()); }
        public List<Integer> integers(String key) { return (List<Integer>) values.getOrDefault(key, List.of()); }
        public Map<String, Long> longs(String key) { return (Map<String, Long>) values.getOrDefault(key, Map.of()); }
        public void putInt(String key, int value) { values.put(key, value); }
        public void putLong(String key, long value) { values.put(key, value); }
        public void putBoolean(String key, boolean value) { values.put(key, value); }
        public void putStrings(String key, List<String> list) { values.put(key, List.copyOf(list)); }
        public void putIntegers(String key, List<Integer> list) { values.put(key, List.copyOf(list)); }
        public void putLongs(String key, Map<String, Long> map) { values.put(key, Map.copyOf(map)); }
    }

    private static void mixedBuildingSave() {
        MemoryTag old = new MemoryTag();
        old.putStrings("открытые", List.of("borya.build_fence", "borya.build_fence", "borya.build_unlock",
            "building.build_fence", "borya.bag_2", "retired.node"));
        old.putInt("buildingPointsEarned", 2);
        old.putInt("очкиБориВзято", 2);
        for (int load = 0; load < 2; load++) {
            WorldSkills world = WorldSkills.fresh();
            SkillCodec.read(world, old);
            check(BuildingProgress.points() == 1, "migration preserves unspent building point");
            check(world.opens2.equals(List.of("borya.build_unlock", "building.build_fence", "borya.bag_2",
                "retired.node")), "migrate duplicate old and current keys once");
            check(world.pointsBoryaTake == 2, "no extra refund");
            old = new MemoryTag();
            SkillCodec.write(world, old);
        }
        check(BuildingProgress.buy("build_wall"), "spend preserved point");

        old.putStrings("открытые", List.of("borya.build_fence", "borya.build_wall",
            "borya.build_fence", "borya.build_wall"));
        WorldSkills world = WorldSkills.fresh();
        SkillCodec.read(world, old);
        SkillCodec.write(world, old);
        SkillCodec.read(world, old);
        check(world.pointsBoryaTake == 1 && world.opens2.size() == 3, "refund old pair only once");
    }

    private static void persistence() {
        MemoryTag old = new MemoryTag();
        old.putStrings("открытые", List.of("borya.build_fence", "borya.и1"));
        old.putInt("уровеньБоя", 3);
        old.putLong("прожито", 12345678901L);
        old.putIntegers("стенкиПоказаны", List.of(1, 2));
        old.putLongs("friendshipCooldowns", Map.of("walk", 9000000000L));
        old.putInt("friendshipXp", -10);
        WorldSkills before = WorldSkills.fresh();
        before.friendshipCooldowns.put("expired", 42L);
        SkillCodec.read(before, old);
        check(before.friendshipDay == -1 && before.friendshipXp == 0, "missing or invalid fields");
        check(before.friendshipCooldowns.equals(old.longs("friendshipCooldowns")), "replace cooldowns");
        check(before.tierMineShow == null && before.wallMineShow == null, "absent optional fields");
        check(BuildingProgress.learned("build_fence") && OpenSkills.tool() == 1, "migration on read");
        before.timeAdded = 6000L;
        before.gameClockWas = 5000L;
        MemoryTag saved = new MemoryTag();
        SkillCodec.write(before, saved);
        WorldSkills after = WorldSkills.fresh();
        SkillCodec.read(after, saved);
        check(after.livedThrough == 12345678901L && after.levelNFear == 3, "world progression");
        check(after.wallShow.equals(List.of(1, 2)) && after.wallMineShow == null, "presentation");
        check(after.gameClockWas == -1 && after.timeAdded == 0, "transient clocks");
        MemoryTag again = new MemoryTag();
        SkillCodec.write(after, again);
        check(again.values.equals(saved.values), "stable second save");
    }

    private static void ownership() {
        UUID owner = new UUID(0, 1);
        UUID other = new UUID(0, 2);
        CompanionOwnership shared = new CompanionOwnership.Shared() {};
        CompanionOwnership personal = new CompanionOwnership() {
            public Optional<UUID> ownerId() { return Optional.of(owner); }
            public boolean sharedCompanion() { return false; }
        };
        check(shared.permitsControl(owner) && shared.permitsControl(other), "shared world");
        check(personal.permitsControl(owner) && !personal.permitsControl(other), "personal world");
        check(!shared.permitsControl(null) && !personal.permitsControl(null), "missing player");
    }

    public static void main(String[] args) {
        layout(args[0]);
        skills();
        clock();
        activity();
        friendship();
        activityScans();
        trees();
        persistence();
        mixedBuildingSave();
        ownership();
        System.out.println("CI_GAMEPLAY_OK " + args[0]);
    }
}
