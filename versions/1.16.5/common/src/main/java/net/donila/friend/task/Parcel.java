/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Parcel extends DeliveryPath<BlockPos, Vec3d> {
    @Override double distance(Vec3d first, Vec3d second) { return first.distanceTo(second); }
    @Override boolean send(BoryaEntity who, BlockPos goal) { return ErrandWorld.send(who, goal); }
    @Override boolean reaim(BoryaEntity who, BlockPos goal) { return who.reaim(goal, false); }
}
