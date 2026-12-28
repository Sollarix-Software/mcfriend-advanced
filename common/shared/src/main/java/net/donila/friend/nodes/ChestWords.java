package net.donila.friend.nodes;

import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class ChestWords extends ChestActions {
    private ChestWords() {}

    static Vec3 centre(BlockPos chest) { return Vec3.atCenterOf(chest); }
    static BlockPos origin(BoryaEntity who) { return who.blockPosition(); }
    static void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }

    static final class Filter {
        final Predicate<ItemStack> rule;
        BlockPos chest;
        Container box;

        Filter(Predicate<ItemStack> rule) { this.rule = rule; }
    }

    static final class Target {
        Vec3 gaze;
        BlockPos chest, best, spot;

        double distance(BoryaEntity who) { return who.distanceToSqr(centre(chest)); }
        boolean visible(Run run) { return Box.visible(run.level, run.who.getEyePosition(), chest); }
        void send(BoryaEntity who) { who.sendTo(best); }

        double probe(Run run, int dx, int dy, int dz) {
            BoryaEntity who = run.who;
            spot = chest.offset(dx, dy, dz);
            if (!Terrain.standable(run.level, spot, who.getBbHeight())) return Double.MAX_VALUE;
            Vec3 eyes = new Vec3(spot.getX() + 0.5, spot.getY() + who.getEyeHeight(), spot.getZ() + 0.5);
            return Box.visible(run.level, eyes, chest) ? spot.distSqr(who.blockPosition()) : Double.MAX_VALUE;
        }
    }
}
