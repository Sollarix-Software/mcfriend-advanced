package net.donila.friend.task;
import net.minecraft.entity.player.PlayerEntity;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;

public abstract class TaskCatalog extends TaskOrders {

    static List<Task> catalog(HomeBuilding building, HomeRepair repair) {
        return TaskRoster.legacy(building, repair);
    }

    static boolean hasPlayerPassenger(BoryaEntity who) {
        return who.getVehicle() != null && who.getVehicle().getPassengerList().stream()
            .anyMatch(passenger -> passenger instanceof PlayerEntity);
    }

    public PlayerEntity boatCompanion() {
        Follow follow = following();
        return follow == null ? null : follow.boatCompanion();
    }
}
