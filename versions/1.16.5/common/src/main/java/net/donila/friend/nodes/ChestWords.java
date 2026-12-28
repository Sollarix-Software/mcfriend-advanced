/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.nodes;

import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;

import net.donila.friend.nodes.Run;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class ChestWords extends ChestActions {
    private ChestWords() {}

    static Vec3d centre(BlockPos chest) { return Vec3d.ofCenter(chest); }
    static BlockPos origin(BoryaEntity who) { return who.getBlockPos(); }
    static void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }

    static final class Filter {
        final Predicate<ItemStack> rule;
        BlockPos chest;
        Inventory box;

        Filter(Predicate<ItemStack> rule) { this.rule = rule; }
    }

    static final class Target {
        Vec3d gaze;
        BlockPos chest, best, spot;

        double distance(BoryaEntity who) { return who.squaredDistanceTo(centre(chest)); }
        boolean visible(Run run) { return Box.visible(run.level, new Vec3d(run.who.getX(), run.who.getEyeY(), run.who.getZ()), chest); }
        void send(BoryaEntity who) { who.WalkTo(best); }

        double probe(Run run, int dx, int dy, int dz) {
            BoryaEntity who = run.who;
            spot = chest.add(dx, dy, dz);
            if (!Terrain.standable(run.level, spot, who.getHeight())) return Double.MAX_VALUE;
            Vec3d eyes = new Vec3d(spot.getX() + 0.5, spot.getY() + who.getStandingEyeHeight(), spot.getZ() + 0.5);
            return Box.visible(run.level, eyes, chest) ? spot.getSquaredDistance(who.getBlockPos()) : Double.MAX_VALUE;
        }
    }
}
