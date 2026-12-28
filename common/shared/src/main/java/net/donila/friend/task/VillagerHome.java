package net.donila.friend.task;
import net.donila.friend.platform.GameCompat;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class VillagerHome extends VillageSearch {
    private VillagerHome() {}

    static boolean weather(ServerLevel world) { return favorable(world.isDay(), Sleep.nights(world), world.isRaining(), world.isThundering()); }

    static boolean angryNearby(ServerLevel world3, Vec3 where) {
        return !world3.getEntitiesOfClass(Mob.class, new AABB(where, where).inflate(ANGRY), m -> Enemies.angry(m) && m.distanceToSqr(where) <= ANGRY * ANGRY).isEmpty();
    }

    static Chest found(BoryaEntity who, ServerLevel world, boolean button, Map<Long,Long> blocked, long now) {
        return find(who, new HouseholdAccess.Area(world), button, blocked, now);
    }

    static Player closest(BoryaEntity who) {
        return who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, who2 -> EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive());
    }

    static final class Site {
        private java.util.Iterator<BlockEntity> entities;
        private BlockEntity block;
        BlockPos pos;

        boolean load(ServerLevel world, int cx, int cz) {
            LevelChunk chunk = world.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) return false;
            entities = chunk.getBlockEntities().values().iterator();
            return true;
        }

        boolean next() {
            while (entities.hasNext()) {
                block = entities.next();
                if (block instanceof ChestBlockEntity) {
                    pos = block.getBlockPos();
                    return true;
                }
            }
            return false;
        }

        BlockPos fixed() { return pos.immutable(); }
        double distance(BoryaEntity who) { return who.distanceToSqr(ErrandWorld.center(pos)); }
        void unpack() {
            GameCompat.unpackLoot(block);
        }
        boolean food(ServerLevel world) {
            Container box = net.donila.friend.box.Box.at(world, pos);
            return box != null && net.donila.friend.box.Box.has(box, Eat::maySelf);
        }
    }

    record Chest(BlockPos where, boolean your) {}
}
