package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Native handles and world operations used by household tasks. */
final class HouseholdAccess {
    private HouseholdAccess() {}

    static class Area {
        final ServerLevel world;
        Area(ServerLevel world) { this.world = world; }
    }

    static class ChestTarget {
        BlockPos decision;
    }

    static class PickupTarget extends ChestTarget {
        ItemEntity thing2;
    }

    static ServerLevel world(BoryaEntity who) {
        return who.level() instanceof ServerLevel ? (ServerLevel) who.level() : null;
    }

    static String name(ItemEntity drop) { return drop.getItem().getHoverName().getString(); }
    static boolean meat(BoryaEntity who) { return Excess.hasMeatToStore(who); }
    static void look(BoryaEntity who, BlockPos pos) { Gaze.eye3(who, Vec3.atCenterOf(pos)); }
    static void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }
    static ItemStack stack(BoryaEntity who, int slot) { return who.bag().getItem(slot); }
    static void changed(BoryaEntity who) { who.bag().setChanged(); }
    static int size(BoryaEntity who) { return who.bag().getContainerSize(); }
}
