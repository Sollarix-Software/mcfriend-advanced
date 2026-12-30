package net.donila.friend.task;

import net.donila.friend.entity.ModEntities;
import net.donila.friend.okno.BoryaWindowFigure;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class BedAccessAcceptance {
    public static void check(ServerWorld world) {
        var who = ModEntities.BORYA.create(world);
        var monster = EntityType.ZOMBIE.create(world);
        var head = new BlockPos(5, 180, 5);
        var foot = head.south();
        var bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
        var old = new java.util.LinkedHashMap<BlockPos, net.minecraft.block.BlockState>();
        for (BlockPos cell : new BlockPos[]{head, foot, head.east(), foot.east(), head.east().up(), foot.east().up()}) {
            if (!world.isAir(cell)) throw new IllegalStateException("bed fixture occupied");
            old.put(cell, world.getBlockState(cell));
        }
        try {
            world.setBlockState(foot, bed.with(BedBlock.PART, BedPart.FOOT), 2);
            world.setBlockState(head, bed.with(BedBlock.PART, BedPart.HEAD), 2);
            who.setPosition(7.5, 180, 5.5);
            monster.setPosition(7.5, 180, 5.5);
            if (BoryaWindowFigure.from(who).bed() != -1) throw new IllegalStateException("awake window pose");
            who.setSleepingPosition(head);
            who.setPose(EntityPose.SLEEPING);
            if (BoryaWindowFigure.from(who).bed() != Direction.NORTH.getHorizontal())
                throw new IllegalStateException("window lost bed facing");
            who.setPose(EntityPose.STANDING);
            who.clearSleepingPosition();
            who.setPose(EntityPose.SLEEPING);
            if (BoryaWindowFigure.from(who).bed() < 0) throw new IllegalStateException("window lost floor pose");
            who.setPose(EntityPose.STANDING);
            who.setPosition(7.5, 180, 5.5);
            for (boolean closed : new boolean[]{true, false}) {
                for (BlockPos cell : new BlockPos[]{head.east(), foot.east(), head.east().up(), foot.east().up()}) {
                    world.setBlockState(cell, (closed ? Blocks.STONE : Blocks.AIR).getDefaultState(), 2);
                }
                if (Sleep.nearby(who, head) == closed) throw new IllegalStateException("bed access, wall=" + closed);
                if (Sleep.exposedToBed(who, head, monster) == closed) throw new IllegalStateException("monster exposure, wall=" + closed);
            }
            System.out.println("CI_BED_ACCESS_OK");
        } finally {
            old.forEach((cell, state) -> world.setBlockState(cell, state, 2));
        }
    }
}
