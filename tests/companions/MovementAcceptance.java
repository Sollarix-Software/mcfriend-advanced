package net.donila.friend.entity;

public final class MovementAcceptance {
    private MovementAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void savedBag() {
        int[] slots = {-1, 4, 2, 1, 2, 2, 1, 0, 3};
        int[] items = {10, 11, 70, -1, 9, 3, 5, 0, 1};
        int[] bag = new int[4];
        java.util.List<Integer> retained = new java.util.ArrayList<>();
        SavedBag.restore(bag.length, slots.length, i -> i, i -> slots[i], i -> {
            if (items[i] == -1) throw new IllegalArgumentException("corrupt item tag");
            return items[i];
        }, (slot, count) -> count > 0 && count <= 64,
            (slot, count) -> bag[slot] = count, retained::add);
        check(java.util.Arrays.equals(bag, new int[] {0, 5, 9, 1}), "first valid saved stack wins");
        check(retained.equals(java.util.Arrays.asList(0, 1, 2, 3, 5, 7)), "preserve all rejected entries in order");
        check(BagLayout.mayEdit(true, false, true, true, true, 64.0, true), "bag at eight blocks");
        check(!BagLayout.mayEdit(true, false, true, true, true, 64.01, true), "bag too far");
        check(!BagLayout.mayEdit(true, false, true, true, true, 0, false), "foreign personal bag");
        check(!BagLayout.mayOpen(true, true, true), "spectator bag");
        java.util.List<Integer> cells = new java.util.ArrayList<>();
        BagLayout.AddSlot bagSlot = (slot, x, y) -> cells.add(slot);
        BagLayout.AddSlot other = (slot, x, y) -> cells.add(-1);
        BagLayout.install(bagSlot, other, other, bagSlot, other, other);
        check(cells.size() == 85 && BagLayout.PLAYER == 49, "menu size and boundary");
        check(cells.get(32) == 27 && cells.get(41) == 36 && cells.get(48) == 43,
            "equipment uses container index instead of menu index");
        check(BagLayout.transfer(48, 85, null, (start, end, reverse) -> start == 49 && end == 85 && reverse),
            "last stock slot goes to player inventory");
    }

    private static void decisions() {
        java.util.UUID owner = java.util.UUID.randomUUID();
        DropOrigin<String> drop = new DropOrigin<>(owner, "stone");
        check(drop.owner("stone", String::equals).equals(owner) && drop.owner("dirt", String::equals) == null,
            "death origin belongs to the original item type");
        check(!DropOrigin.canMerge(owner, null) && DropOrigin.canMerge(null, null)
            && !DropOrigin.canMerge(owner, java.util.UUID.randomUUID()), "protect death drops from merging");
        check(RouteDoors.axial(1, 0) && !RouteDoors.axial(0, 0) && !RouteDoors.axial(1, 1), "axial door approach");
        check(RouteDoors.correction(-0.2) == -0.1 && RouteDoors.correction(0.03) == 0.03, "ladder correction");
        check(WalkCycle.needlessJump(true, 0.6, 0.6) && !WalkCycle.needlessJump(false, 0.5, 0.6), "ladder step");
        check(CompanionBehavior.damage(1, true, false) == 1 && CompanionBehavior.damage(5, true, false) == 2
            && CompanionBehavior.damage(1, false, true) == 0.4F, "potion and indirect damage");
        check(MobAttention.heard(true, true, 100, 100) && !MobAttention.heard(true, false, 90, 100), "attention expiry");
        check(!MobAttention.prefer(4, true, 4) && MobAttention.prefer(3, true, 4), "target ties");
        check(!MobAttention.recheck(12, 3) && MobAttention.recheck(13, 3), "retarget cooldown");
        check(!MobAttention.canLook(false, () -> { throw new AssertionError("unregistered look memory"); })
                && !MobAttention.canLook(true, () -> true) && MobAttention.canLook(true, () -> false),
            "look only when the mob is free and can track a target");
        check(HostileSpawning.playerNearby(-1, 0, -8, 8, false)
                && !HostileSpawning.playerNearby(-1, 0, -8, 8, true)
                && !HostileSpawning.playerNearby(-1, 0, 120, 8, false),
            "spectators and the boundary of the vanilla spawning radius");
        check(!CompanionRecovery.immediate(true, true, true, true, true, false, 16, false, 2), "last heart protected");
        check(CompanionRecovery.immediate(true, true, true, true, true, false, 16, true, 1), "creative revival");
        check(!CompanionRecovery.immediate(true, false, true, true, true, false, 16, true, 1), "foreign revival");
        check(CompanionBehavior.withinEscapeWindow(650, 50) && !CompanionBehavior.withinEscapeWindow(651, 50),
            "surface escape window");
        check(RouteWater.shoreBody(1, 8) == 1 && RouteWater.shoreBody(2, 7.99) == 0, "safe shore");
        check(RouteWater.surface(i -> i, i -> i == 64, i -> true) == 63, "surface distance from head");
        check(RouteWater.surface(i -> i, i -> i >= 3, i -> i != 3) == -1, "ceiling blocks ascent");
        check(RouteWater.bottom(i -> i, i -> i == 64, i -> false) == 64, "last door below");
        check(RouteWater.bottom(i -> i, i -> i == 3, i -> i == 2) == -1, "floor before door");
        check(!RouteBlocks.tower(1, 0, 0.3) && RouteBlocks.tower(1, 0.01, 0), "wait for apex");
        check(SearchGoal.delta(179, -179) == 2 && SearchGoal.delta(-179, 179) == -2, "shortest look turn");
        check(SearchGoal.pitch(0) == -8 && SearchGoal.pitch(1) == 30 && SearchGoal.pitch(2) == 14, "vertical scan");
        java.util.Set<Integer> ores = new java.util.HashSet<>(java.util.Arrays.asList(1, 3, 4, 25));
        java.util.Set<Integer> shelved = new java.util.HashSet<>(java.util.Arrays.asList(1, 3, 25));
        check(FriendWork.nextOre(ores, shelved, i -> i != 4, i -> i * i, i -> i == 3) == 3
            && ores.size() == 2 && shelved.equals(java.util.Collections.singleton(1)), "retry shelved ore and remove stale sightings");
        check(FriendWork.nextOre(ores, shelved, i -> true, i -> i * i, i -> false) == 3,
            "a newly selected target goes to the mining goal for its first path check");
    }

    public static void verify() {
        check(CompanionState.shieldWear(2.99F) == 0 && CompanionState.shieldWear(3.0F) == 4
            && CompanionState.shieldWear(4.75F) == 5, "shield threshold and rounded durability");
        savedBag();
        decisions();
        check(RouteRecovery.aim(true, false, false, true) == RouteRecovery.Aim.KEEP_EXIT, "preserve distant underground exit");
        check(RouteRecovery.aim(false, false, true, true) == RouteRecovery.Aim.REPLAN, "truncate completed route");
        check(RouteRecovery.aim(false, true, false, false) == RouteRecovery.Aim.RETARGET, "pending search may change goal");
        check(RouteRecovery.nearest(1, 3, i -> i == 0 ? 0 : 64) == 1, "skip previous steps, include eight blocks");
        check(RouteRecovery.nearest(0, 3, i -> 65) == -1, "reject a distant route");
        int[] walls = {1}, doors = {0};
        DryShaft<Integer> shaft = new DryShaft<Integer>() {
            boolean air(Integer p) { return p == 2; }
            boolean supported(Integer p) { return true; }
            boolean door(Integer p) { doors[0]++; return true; }
            void hold() {}
            void reroute() { throw new AssertionError(); }
            void approach(Integer p) { throw new AssertionError(); }
            boolean addWall(Integer p) { return walls[0]-- > 0; }
            void removeDoor(Integer p) {}
            boolean flooded(Integer p) { return doors[0] == 1; }
        };
        check(shaft.tick(1, 2) && shaft.tick(1, 2) && walls[0] == 1, "wait between placements");
        check(shaft.tick(1, 2) && walls[0] == 0 && shaft.tick(1, 2) && shaft.tick(1, 2), "close walls then remove door");
        check(shaft.tick(1, 1) && shaft.tick(1, 1) && doors[0] == 2, "leak retries the door");
        check(shaft.tick(1, 1) && !shaft.tick(1, 1) && !shaft.tick(2, 1), "dry cells allow excavation");

        check(!TravelState.lockFollow(false, 101, 100), "both must leave home");
        check(TravelState.lockFollow(false, 101, 101), "lock on distant trip");
        check(TravelState.lockFollow(true, 31, 33), "wait for companion");
        check(!TravelState.lockFollow(true, 32, 32), "release at home");
        TravelState.Space<Integer> corridor = new TravelState.Space<Integer>() {
            public boolean loaded(Integer here, int x, int z) { return here != -1; }
            public Integer footing(Integer here, int x, int y, int z) {
                if (y != 0 || z != 0 || here == 0) return null;
                return Math.max(1, here + x);
            }
        };
        check(TravelState.trapped(0, corridor), "no walkable neighbour");
        check(!TravelState.trapped(-1, corridor), "unloaded border is not a trap");
        check(!TravelState.trapped(1, corridor), "open passage");
        java.util.Set<Long> chunks = new java.util.LinkedHashSet<>();
        for (int i = 0; i < 289; i++) chunks.add((long)i);
        check(WalkerSafety.diveForAir(true, 30, 20, true, true), "breathing point on descending route");
        check(!WalkerSafety.diveForAir(false, 30, 20, true, true), "surface is closer");
        check(!WalkerSafety.diveForAir(true, 1000000, 1000000, false, false), "no floor to dive to");
        check(WalkerSafety.diveForAir(false, 30, 1000000, false, false), "only bottom is available");
        int[] attempts = {0};
        HostileSpawning.spawn(chunks, 70, 68, () -> 1, (chunk, count, limit) -> {
            check(limit == 70, "monster cap");
            attempts[0]++;
            count[0]++;
        });
        check(attempts[0] == 2, "respect existing monsters");
        HostileSpawning.spawn(chunks, 70, 70, () -> 1, (chunk, count, limit) -> {
            throw new AssertionError("spawn despite full cap");
        });
        check(WalkCycle.needsRunUp(0.16, 1, 5, 1, 1, 2), "lateral correction");
        check(!WalkCycle.needsRunUp(0, 5, 5, 1, 2, 2), "stop accelerating at edge");
        check(WalkCycle.launchSpeed(0, 4, 1, 2, 0.6) == 0, "vertical jump");
        check(WalkCycle.launchSpeed(1, 4, 1, 1, 0.6) == 0.5, "limited landing room");
        check(WalkCycle.launchSpeed(4, 4, 1, 1, 0.6) == 0.6, "speed cap");
        check(!WalkCycle.landed(true, false, 2, true), "launch grace period");
        check(!WalkCycle.landed(true, false, 3, false), "has not left the ground");
        check(WalkCycle.landed(false, true, 3, true), "landing in water");
        check(!CompanionBehavior.lostTarget(16.0, 200), "last chance to catch up");
        check(CompanionBehavior.lostTarget(16.1, 200) && CompanionBehavior.lostTarget(16.0, 201), "abandon pursuit");
        check(CompanionBehavior.waitAtHome(false, false, 0), "wait for departure");
        check(!CompanionBehavior.waitAtHome(true, false, 20), "return from outing");
        check(CompanionBehavior.waitAtHome(true, true, 61), "outside home radius");
        check(!CompanionBehavior.waitAtHome(true, true, 60), "inside home radius");
    }
}
