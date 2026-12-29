package net.donila.friend.perception;
import net.donila.friend.shim.ServerValues;

import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.PositionSource;
import net.minecraft.world.event.EntityPositionSource;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.listener.GameEventListener;

public final class Ears extends NearbySounds<Entity> implements GameEventListener {
    private final PositionSource where;
    private static final List<RegistryEntry.Reference<GameEvent>> LISTEN = List.of(GameEvent.EXPLODE, GameEvent.PRIME_FUSE, GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_PLACE, GameEvent.CONTAINER_OPEN, GameEvent.BLOCK_OPEN, GameEvent.EAT);

    public Ears(Entity who) {
        this.where = new EntityPositionSource(who, 1.0f);
    }

    public PositionSource getPositionSource() {
        return this.where;
    }

    public int getRange() {
        return LISTEN2;
    }

    private static boolean listen(RegistryEntry<GameEvent> what) {
        for (RegistryEntry.Reference<GameEvent> which2 : LISTEN) {
            if (!what.matchesKey(which2.registryKey())) continue;
            return true;
        }
        return false;
    }

    @Override boolean server(Entity who) { return who.getEntityWorld() instanceof ServerWorld; }
    @Override long time(Entity who) { return who.getEntityWorld().getTime(); }
    @Override int id(Entity source) { return source.getEntityId(); }
    @Override boolean discarded(Entity source) { return source.removed; }

    @Override Sound explosion(Entity source, long now) {
        return new Sound(GameEvent.EXPLODE, source.getPos(), source, now);
    }

    @Override boolean isExplosion(Sound sound) { return sound.thisName(GameEvent.EXPLODE); }

    @Override Sound strike(Entity source, long now) {
        return new Sound(GameEvent.LIGHTNING_STRIKE, source.getPos(), source, now);
    }

    @Override int fuse(Entity entity) {
        if (entity instanceof TntEntity) return ((TntEntity)entity).getFuse();
        if (entity instanceof TntMinecartEntity && ((TntMinecartEntity)entity).isPrimed()) {
            return ServerValues.fuse((TntMinecartEntity)entity);
        }
        return Integer.MAX_VALUE;
    }

    @Override float swelling(Entity entity) {
        return entity instanceof CreeperEntity ? ServerValues.fuse((CreeperEntity)entity) : 0.0F;
    }

    @Override List<Entity> nearby(Entity who, int radius, Predicate<Entity> filter) {
        return who.getEntityWorld().getOtherEntities(who, who.getBoundingBox().expand(radius),
            e -> e.isAlive() && e.distanceTo(who) <= radius && filter.test(e));
    }

    @Override List<LightningEntity> bolts(Entity who, int radius) {
        return who.getEntityWorld().getEntitiesByClass(LightningEntity.class, who.getBoundingBox().expand(radius),
            e -> e.isAlive() && e.distanceTo(who) <= radius);
    }

    public boolean listen(ServerWorld world, RegistryEntry<GameEvent> event, GameEvent.Emitter emitter, Vec3d emitterPos) {
        if (!Ears.listen(event) || (event.matchesKey(GameEvent.EXPLODE.registryKey())
                && emitter.sourceEntity() instanceof FireworkRocketEntity)) {
            return false;
        }
        this.remember(new Sound(event, emitterPos, emitter.sourceEntity(), world.getTime()));
        return true;
    }

    public static String word(RegistryEntry<GameEvent> what) {
        return what.getKey().map(RegistryKey::getValue).map(Object::toString).orElse("?");
    }

    public record Sound(RegistryEntry<GameEvent> what, Vec3d where, Entity who2, long whenName) {
        public boolean thisName(RegistryEntry.Reference<GameEvent> which2) {
            return this.what.matchesKey(which2.registryKey());
        }
    }
}

