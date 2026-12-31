package net.donila.friend.task;

import java.util.List;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.move.Walking;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;

/** The real selector, with deterministic claims independent of the Minecraft world. */
public final class TaskAcceptance {
    private static final class Candidate implements Task {
        final int rank;
        int checks;
        Candidate(int rank) { this.rank = rank; }
        public int rank() { return rank; }
        public String name() { return "test"; }
        public boolean claims(BoryaEntity who) { checks++; return true; }
        public boolean hold2(BoryaEntity who) { return true; }
        public boolean done(BoryaEntity who) { return false; }
        public void begin(BoryaEntity who) {}
        public void end(BoryaEntity who) {}
        public void tick(BoryaEntity who) {}
    }

    private static void movement() {
        if (Walking.runsFrom(10) || !Walking.runsFrom(10.01) || Walking.ticksPerBlock(0) != Double.MAX_VALUE)
            throw new AssertionError("walking speed thresholds");
        Move walk = new Move(null, null, 1, Move.Kind.WALK);
        Move jump = new Move(null, null, 2, Move.Kind.JUMP);
        Move bridge = new Move(null, null, 4, Move.Kind.BRIDGE);
        Route route = new Route(List.of(walk, jump, walk, bridge, walk), true, 5, false, 0);
        if (!Walking.needsAir(bridge) || Walking.needsAir(walk))
            throw new AssertionError("underwater work");
        if (Walking.hold(route, 0, walk, m -> true) || Walking.hold(route, 1, jump, m -> true))
            throw new AssertionError("jump run-up interrupted");
        if (!Walking.hold(route, 2, walk, m -> false) || !Walking.hold(route, 3, bridge, m -> false))
            throw new AssertionError("no slowdown at bridge");
        if (Walking.hold(route, 4, walk, m -> false) || !Walking.hold(route, 4, walk, m -> m == walk))
            throw new AssertionError("ice on final step");
        System.out.println("CI_WALKING_OK");
    }

    private static void fishing() {
        CompanionTag save = new CompanionTag();
        Angling first = new Angling();
        first.load(save);
        if (first.level() != 0 || first.favorite() != -1) throw new AssertionError("legacy fishing defaults");
        first.lessons = 3;
        first.catchItem(2, 1);
        first.catchItem(5, -1);
        first.water = "minecraft:overworld";
        first.x = -23;
        first.y = 63;
        first.z = 100;
        first.wins = 2;
        first.invited = 1234;
        first.save(save);
        Angling restored = new Angling();
        restored.load(save);
        if (restored.level() != 2 || restored.treasure != 1 || restored.wins != 2 || restored.favorite() != 1
                || !first.water.equals(restored.water) || restored.x != -23 || restored.y != 63 || restored.z != 100
                || restored.invited != 0) throw new AssertionError("fishing progress and lake round trip");
        CompanionTag invalid = save.child("CompanionFishing");
        invalid.putIntArray("Shore", new int[]{1});
        invalid.putIntArray("Kinds", new int[]{-1});
        invalid.putInt("Lessons", -1);
        invalid.putInt("Treasure", 12);
        save.put("CompanionFishing", invalid);
        restored.load(save);
        if (restored.level() != 0 || !restored.water.isEmpty() || restored.favorite() != -1
                || restored.treasure > restored.catches) throw new AssertionError("invalid fishing data");
    }

    public static void verify() {
        fishing();
        class Pile {
            int amount;
            Pile(int count) { amount = count; }
        }
        OrderDelivery<Pile[], Pile> delivery = new OrderDelivery<Pile[], Pile>() {
            int size(Pile[] bag) { return bag.length; }
            Pile get(Pile[] bag, int slot) { return bag[slot]; }
            boolean empty(Pile item) { return item == null || item.amount == 0; }
            boolean same(Pile a, Pile b) { return true; }
            int limit(Pile item) { return 64; }
            int count(Pile item) { return item.amount; }
            void merge(Pile present, Pile item, int n) { present.amount += n; item.amount -= n; }
            void fill(Pile[] bag, int slot, Pile item, int n) {
                int used = Math.min(item.amount, n);
                bag[slot] = new Pile(used);
                item.amount -= used;
            }
        };
        Pile[] bag = {null, new Pile(60)};
        java.util.List<Pile> pending = new java.util.ArrayList<>();
        pending.add(new Pile(4));
        delivery.give(bag, pending);
        if (!pending.isEmpty() || bag[0] != null || bag[1].amount != 64)
            throw new AssertionError("order delivery merges before using a spare slot");
        pending.add(new Pile(64));
        pending.add(new Pile(1));
        delivery.give(bag, pending);
        if (pending.size() != 1 || pending.get(0).amount != 1 || bag[0].amount != 64)
            throw new AssertionError("overflow remains refundable");

        if (WorkshopMaterials.logsNeeded(0, 0) != 8 || WorkshopMaterials.logsNeeded(1, 32) != 1
                || WorkshopMaterials.logsNeeded(4, 36) != 0)
            throw new AssertionError("reserve eight logs and round up partial plank needs");

        if (CombatSession.threatReward(true, 90) != 5 || CombatSession.threatReward(false, 90) != 50)
            throw new AssertionError("golem reward and threat cap");
        if (!CombatSession.<Integer, Integer>blockedShot(java.util.Arrays.asList(1, 2), i -> i == 1,
                () -> { throw new AssertionError("blocked player line short-circuits"); }, i -> i == 2))
            throw new AssertionError("player blocks a shot");

        java.util.UUID resident = new java.util.UUID(0, 1);
        if (OrderConversation.foreign(resident, null) || OrderConversation.foreign(resident, resident)
                || !OrderConversation.foreign(resident, new java.util.UUID(0, 2)))
            throw new AssertionError("only a resident can start an order at an owned home");

        class Stage extends TorchInventory {
            int copies, writes;
            int size() { return 3; }
            void copySlot(int i) { copies++; }
            int amount(int i) { return i == 0 ? 10 : 1; }
            Part ingredient(int i) { return i == 1 ? Part.STICK : Part.FUEL; }
            boolean craft(Part part, int first, int second) { return first == 2 && second == 1; }
            void updateSlot(int i) { writes++; }
            void changed() { writes++; }
        }
        Stage stage = new Stage();
        stage.stage();
        if (stage.copies != 3 || !stage.batch(false) || stage.writes != 0 || !stage.batch(true) || stage.writes != 4)
            throw new AssertionError("torch staging, exact stacks and commit");

        int[] rays = {0};
        GatherBlocks.Ray obscured = (x, y, z) -> { rays[0]++; return false; };
        if (GatherBlocks.exposed(4.51, true, obscured) || !GatherBlocks.exposed(4.5, true, obscured)
                || GatherBlocks.exposed(4, false, obscured) || rays[0] != 15)
            throw new AssertionError("dig reach and face samples");

        class Corridor implements BranchWalk.Grid<Integer> {
            int length = 7;
            public boolean unexplored(Integer cell) { return true; }
            public Integer offset(Integer cell, int dx, int dy, int dz) { return cell + dx; }
            public boolean walkable(Integer from, Integer to, int dy) { return dy == 0 && to > 0 && to <= length; }
        }
        Corridor corridor = new Corridor();
        java.util.Set<Integer> visited = new java.util.HashSet<>();
        if (BranchWalk.explore(0, visited, true, corridor) != null || visited.size() != 8)
            throw new AssertionError("reject a short dead end");
        corridor.length++;
        if (!Integer.valueOf(3).equals(BranchWalk.explore(0, visited, true, corridor)) || visited.size() != 9)
            throw new AssertionError("approach a through passage");

        if (new LootGuard().rank() != 54 || !LootGuard.inReach(9.0) || LootGuard.inReach(9.01))
            throw new AssertionError("loot guard priority and radius");
        HelpApproach approach = new HelpApproach();
        approach.begin(100);
        if (approach.stalled(100, 25) || approach.stalled(159, 25) || !approach.stalled(160, 25)
                || approach.ready(359) || !approach.ready(360))
            throw new AssertionError("stalled guard yields navigation and retries later");
        approach.begin(360);
        if (approach.stalled(360, 60) || approach.stalled(410, 40) || approach.stalled(460, 30)
                || approach.stalled(510, 20) || !approach.stalled(560, 15))
            throw new AssertionError("approach deadline survives progress");

        movement();
        Candidate current = new Candidate(30), same = new Candidate(30);
        Candidate normal = new Candidate(59), urgent = new Candidate(60);
        if (Tasks.select(List.of(same), current, null, null) != null || same.checks != 0)
            throw new AssertionError("equal rank preempted the current task");
        if (Tasks.select(List.of(normal), current, null, null) != null)
            throw new AssertionError("hold ignored");
        if (Tasks.select(List.of(urgent, normal), current, null, null) != urgent)
            throw new AssertionError("urgent task blocked");
        if (Tasks.select(List.of(urgent, normal), null, urgent, null) != normal || urgent.checks != 1)
            throw new AssertionError("finished task reclaimed immediately");
        if (Tasks.select(List.of(current, same), null, null, null) != current)
            throw new AssertionError("tie order");
        System.out.println("CI_TASK_SELECTION_OK");
    }
}
