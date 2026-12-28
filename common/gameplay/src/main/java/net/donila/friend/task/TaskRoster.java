package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import net.donila.friend.nodes.built.Built;

final class TaskRoster {
    private TaskRoster() {}
    private static List<Task> firstTasks() {
        List<Task> tasks = new ArrayList<>();
        Collections.addAll(tasks, new Fallen(), new Faint(), new GoesOut(), new Fight(), new Foe(), new WalledIn());
        return tasks;
    }

    static List<Task> legacy(HomeBuilding building, HomeRepair repair) {
        List<Task> tasks = legacy();
        Collections.addAll(tasks, new MinePrep(), repair, building);
        return tasks;
    }

    static List<Task> legacy() {
        List<Task> tasks = firstTasks();
        Collections.addAll(tasks, new Unload(), new WalkHome(), new LeadHome());
        return complete(tasks, true);
    }

    // Tasks.select uses the first match for equal priorities. Keep the saved-world
    // behaviour of both original registries even when an integration is absent.
    static List<Task> create(HomeBuilding building, HomeRepair repair, Task recovery,
                             Task fog, boolean recoveryFirst) {
        List<Task> tasks = firstTasks();
        tasks.add(new LeadHome());
        if (recoveryFirst) tasks.add(recovery);
        Collections.addAll(tasks, new MinePrep(), repair, building, new Unload());
        if (!recoveryFirst) tasks.add(recovery);
        Collections.addAll(tasks, new WalkHome(), fog);
        return complete(tasks, false);
    }

    private static List<Task> complete(List<Task> tasks, boolean legacyOrder) {
        Collections.addAll(tasks,
                new LearnsToDig(),
                new PickaxeGrief(),
                new NewPickaxe(),
                new OreForYou(),
                new AfterSleep(),
                new GivesWay(),
                new Flower(),
                new ShowsOre(),
                new PicksUpOre(),
                new Mines(),
                new Listens(),
                new GivesOre(),
                new LooksOver(),
                new PlaysWithCrystals(),
                new Berries(),
                new HoldsFish(),
                new ForGift(),
                new Received(),
                new BringBack(),
                new Tool(),
                new HoldsValuable(),
                new Eat());
        if (legacyOrder) Collections.addAll(tasks, new Farming(), new Husbandry());
        Collections.addAll(tasks,
                new AsksForPiece(),
                new AsksIntoMine(),
                new AsksByDay(),
                new AsksByNight(),
                new LootGuard());
        if (legacyOrder) tasks.add(new HouseholdHelp());
        tasks.add(new ShareSupplies());
        if (legacyOrder) Collections.addAll(tasks, new CampRest(), new WalkGifts());
        Collections.addAll(tasks,
                new Follow(),
                new Boom(),
                new Ashore(),
                new Fear(),
                new Sleep(),
                new Pickup(),
                new BedCarry(),
                new Grumble(),
                new Tell(),
                new Hide(),
                new Wood(),
                new HimselfIntoMine(),
                new Afar(),
                new Dismantle(),
                new Unloading(),
                new OreIntoChest(),
                new ForSaplings(),
                new PlantsGrove(),
                new SaplingsIntoChest());
        if (!legacyOrder) Collections.addAll(tasks, new Farming(), new Husbandry());
        Collections.addAll(tasks,
                new DigsStone(),
                new Blocks(),
                new MakesThings());
        if (!legacyOrder) Collections.addAll(tasks, new CampRest(), new HouseholdHelp(), new WalkGifts());
        Collections.addAll(tasks,
                new HomeIdle(),
                new AtEntrance(),
                new NothingToDo());

        for (Task drawn : Built.all()) {
            if (!"Поесть".equals(drawn.name())) {
                tasks.add(drawn);
            }
        }

        return tasks;
    }
}
