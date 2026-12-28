package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/** Native handles and world operations used by household tasks. */
final class HouseholdAccess {
    private HouseholdAccess() {}

    static class Area {
        final ServerWorld world;
        Area(ServerWorld world) { this.world = world; }
    }

    static class ChestTarget {
        BlockPos decision;
    }

    static class PickupTarget extends ChestTarget {
        ItemEntity thing2;
    }

    static ServerWorld world(BoryaEntity who) {
        return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld) who.getEntityWorld() : null;
    }

    static String name(ItemEntity drop) { return drop.getStack().getName().getString(); }
    static boolean meat(BoryaEntity who) { return false; }
    static void look(BoryaEntity who, BlockPos pos) { Gaze.eye3(who, Vec3d.ofCenter(pos)); }
    static void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }
    static ItemStack stack(BoryaEntity who, int slot) { return who.bag().getStack(slot); }
    static void changed(BoryaEntity who) { who.bag().markDirty(); }
    static int size(BoryaEntity who) { return who.bag().size(); }
}
