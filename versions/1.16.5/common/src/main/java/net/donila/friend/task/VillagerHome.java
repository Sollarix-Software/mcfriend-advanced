package net.donila.friend.task;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;

import net.donila.friend.task.Enemies;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Eat;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import net.minecraft.world.chunk.WorldChunk;

final class VillagerHome extends VillageSearch {
    private VillagerHome() {}

    static boolean weather(ServerWorld world) { return favorable(world.isDay(), Sleep.nights(world), world.isRaining(), world.isThundering()); }

    static boolean angryNearby(ServerWorld world3, Vec3d where) {
        return !world3.getEntitiesByClass(MobEntity.class, new Box(where, where).expand(ANGRY), m -> Enemies.angry(m) && m.squaredDistanceTo(where) <= ANGRY * ANGRY).isEmpty();
    }

    static Chest found(BoryaEntity who, ServerWorld world, boolean button, Map<Long,Long> blocked, long now) {
        return find(who, new HouseholdAccess.Area(world), button, blocked, now);
    }

    static PlayerEntity closest(BoryaEntity who) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
    }

    static final class Site {
        private java.util.Iterator<BlockEntity> entities;
        private BlockEntity block;
        BlockPos pos;

        boolean load(ServerWorld world, int cx, int cz) {
            WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
            if (chunk == null) return false;
            entities = chunk.getBlockEntities().values().iterator();
            return true;
        }

        boolean next() {
            while (entities.hasNext()) {
                block = entities.next();
                if (block instanceof ChestBlockEntity) {
                    pos = block.getPos();
                    return true;
                }
            }
            return false;
        }

        BlockPos fixed() { return pos.toImmutable(); }
        double distance(BoryaEntity who) { return who.squaredDistanceTo(ErrandWorld.center(pos)); }
        void unpack() {
            if (block instanceof LootableContainerBlockEntity) ((LootableContainerBlockEntity)block).checkLootInteraction(null);
        }
        boolean food(ServerWorld world) {
            Inventory box = net.donila.friend.box.Box.at(world, pos);
            return box != null && net.donila.friend.box.Box.has(box, Eat::maySelf);
        }
    }

    record Chest(BlockPos where, boolean your) {}
}
