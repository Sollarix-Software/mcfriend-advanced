/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Gaze;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class ShowsOre extends OreDisplay<PlayerEntity, Vec3d, BlockPos> {
    static final int RANK = 11;
    @Override PlayerEntity your(BoryaEntity who) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
    }
    @Override Vec3d position(PlayerEntity player) { return ErrandWorld.position(player); }
    @Override boolean moved(PlayerEntity player, Vec3d from) { return position(player).distanceTo(from) > 0.6; }
    @Override void send(BoryaEntity who, BlockPos cell) { ErrandWorld.send(who, cell); }
    @Override boolean close(BoryaEntity who, BlockPos cell) {
        return ErrandWorld.position(who).distanceTo(ErrandWorld.bottom(cell)) <= 1.2;
    }
    @Override void look(BoryaEntity who, boolean player) { Gaze.at(who, player ? ErrandWorld.eyes(you) : show.point()); }
    @Override boolean lost(BoryaEntity who) { return !you.isAlive() || who.distanceTo(you) > 16.0; }
    @Override BlockPos offset(int x, int y, int z) { return show.where().add(x, y, z); }
    @Override boolean safe(BoryaEntity who, BlockPos cell) { return Terrain.standable(who.getEntityWorld(), cell, who.getHeight()); }
    @Override double distance(BoryaEntity who, BlockPos cell) { return ErrandWorld.distanceSquared(cell, ErrandWorld.block(who)); }
}
