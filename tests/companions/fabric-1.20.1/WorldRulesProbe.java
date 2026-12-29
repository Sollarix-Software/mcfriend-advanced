package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.donila.friend.food.FoodSafety;
import net.donila.friend.module.recovery.RecoveryTask;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class WorldRulesProbe {
    private WorldRulesProbe() {}

    public static void verify() {
        check(StorageVisit.tool(new ItemStack(Items.SHEARS)), "shears");
        check(StorageVisit.tool(new ItemStack(Items.IRON_SWORD)), "sword");
        check(StorageVisit.tool(new ItemStack(Items.WOODEN_AXE)), "axe");
        check(!StorageVisit.tool(new ItemStack(Items.STONE)), "stone");
        ItemStack chicken = new ItemStack(Items.CHICKEN);
        check(StockTools.food(chicken) && FoodSafety.poisons(chicken) && !Eat.bad(chicken), "raw chicken exception");
        check(!StockTools.food(new ItemStack(Items.STONE)), "non-food");
        check(FoodSafety.poisons(new ItemStack(Items.POISONOUS_POTATO)), "harmful effect");
        check(!FoodSafety.poisons(new ItemStack(Items.APPLE)), "ordinary food");
        trials();
        order();
    }

    private static void trials() {
        var registered = Set.of(ResourceIds.of("port", "trial_spawner"), ResourceIds.of("port", "vault"),
            ResourceIds.of("storage", "vault"), ResourceIds.of("other", "trial_spawner"));
        check(TrialContent.provider("port", registered::contains), "complete backport");
        check(!TrialContent.provider("storage", registered::contains), "unrelated vault");
        check(!TrialContent.provider("other", registered::contains), "mixed namespaces");

        var generic = BooleanProperty.create("state");
        var trial = BooleanProperty.create("trial_spawner_state");
        var vault = BooleanProperty.create("vault_state");
        check(TrialContent.stateProperty(List.of(generic), false) == generic, "legacy state");
        check(TrialContent.stateProperty(List.of(generic, trial), true) == trial, "spawner state");
        check(TrialContent.stateProperty(List.of(generic, vault), false) == vault, "vault state");
        check(TrialContent.stateProperty(List.of(trial), false) == null, "wrong property");
        check(Boolean.TRUE.equals(TrialContent.active("active", true)), "trial started");
        check(Boolean.FALSE.equals(TrialContent.active("active", false)), "vault ready");
        check(Boolean.TRUE.equals(TrialContent.active("unlocking", false)), "vault opening");
        check(TrialContent.active("unknown", false) == null && TrialContent.active((String)null, true) == null,
            "unknown transitions must not reset history");
    }

    private static void order() {
        var building = new HomeBuilding();
        var repair = new HomeRepair();
        List<Task> current = TaskCatalog.catalog(building, repair);
        Task recovery = current.stream().filter(RecoveryTask.class::isInstance).findFirst().orElseThrow();
        Task unload = current.stream().filter(Unload.class::isInstance).findFirst().orElseThrow();
        Task prep = current.stream().filter(MinePrep.class::isInstance).findFirst().orElseThrow();
        var before = new ArrayList<>(current);
        before.remove(recovery);
        before.add(before.indexOf(unload) + 1, recovery);
        var priority = Comparator.comparingInt(Task::rank).reversed();
        current.sort(priority);
        before.sort(priority);
        check(current.equals(before), "legacy recovery order after sorting");
        check(current.indexOf(recovery) < current.indexOf(repair) && current.indexOf(prep) < current.indexOf(building),
            "recovery priority and stable tie order");
    }

    private static void check(boolean passed, String reason) {
        if (!passed) throw new AssertionError(reason);
    }
}
