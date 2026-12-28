package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class Parcel extends DeliveryPath<BlockPos, Vec3> {
    @Override double distance(Vec3 first, Vec3 second) { return first.distanceTo(second); }
    @Override boolean send(BoryaEntity who, BlockPos goal) { return ErrandWorld.send(who, goal); }
    @Override boolean reaim(BoryaEntity who, BlockPos goal) { return who.reaim(goal, false); }
}
