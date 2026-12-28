package net.donila.friend.task;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;

public abstract class TaskCatalog extends TaskOrders {
    private final DeliverCarcass carcasses = new DeliverCarcass();

    static List<Task> catalog(HomeBuilding building, HomeRepair repair) {
        return TaskRoster.create(building, repair, new net.donila.friend.module.recovery.RecoveryTask(),
            new FogRetreat(), false);
    }

    @Override Task delivery() { return carcasses; }

    static boolean hasPlayerPassenger(BoryaEntity who) {
        return who.getVehicle() != null && who.getVehicle().getPassengers().stream()
            .anyMatch(passenger -> passenger instanceof Player);
    }

    public Player boatCompanion() {
        Follow follow = following();
        return follow == null ? null : follow.boatCompanion();
    }

    public boolean reservesCarcass(net.minecraft.world.item.ItemStack stack) {
        return this.carcasses.reserves(stack);
    }

    public void saveCarcasses(net.minecraft.nbt.CompoundTag tag) {
        this.carcasses.save(tag);
    }

    public void loadCarcasses(net.minecraft.nbt.CompoundTag tag) {
        this.carcasses.load(tag);
    }

    public static void registerIntegrations() {
        FogRetreat.register();
    }
}
