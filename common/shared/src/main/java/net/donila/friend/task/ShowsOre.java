package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ShowsOre extends OreDisplay<Player, Vec3, BlockPos> {
    static final int RANK = 11;
    @Override Player your(BoryaEntity who) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive());
    }
    @Override Vec3 position(Player player) { return ErrandWorld.position(player); }
    @Override boolean moved(Player player, Vec3 from) { return position(player).distanceTo(from) > 0.6; }
    @Override void send(BoryaEntity who, BlockPos cell) { ErrandWorld.send(who, cell); }
    @Override boolean close(BoryaEntity who, BlockPos cell) {
        return ErrandWorld.position(who).distanceTo(ErrandWorld.bottom(cell)) <= 1.2;
    }
    @Override void look(BoryaEntity who, boolean player) { Gaze.at(who, player ? ErrandWorld.eyes(you) : show.point()); }
    @Override boolean lost(BoryaEntity who) { return !you.isAlive() || who.distanceTo(you) > 16.0; }
    @Override BlockPos offset(int x, int y, int z) { return show.where().offset(x, y, z); }
    @Override boolean safe(BoryaEntity who, BlockPos cell) { return Terrain.standable(who.level(), cell, who.getBbHeight()); }
    @Override double distance(BoryaEntity who, BlockPos cell) { return ErrandWorld.distanceSquared(cell, ErrandWorld.block(who)); }
}
