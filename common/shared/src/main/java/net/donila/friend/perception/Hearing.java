package net.donila.friend.perception;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

abstract class Hearing extends NearbySounds<Entity> implements GameEventListener {
    static final ThreadLocal<Vec3> FIREWORK_ORIGIN = new ThreadLocal<>();
    private final PositionSource where;

    Hearing(Entity who) {
        this.where = new EntityPositionSource(who, 1.0F);
    }

    public PositionSource getListenerSource() {
        return this.where;
    }

    public int getListenerRadius() {
        return LISTEN2;
    }

    @Override boolean server(Entity who) { return who.level() instanceof ServerLevel; }
    @Override long time(Entity who) { return who.level().getGameTime(); }
    @Override int id(Entity source) { return source.getId(); }
    @Override boolean discarded(Entity source) { return source.getRemovalReason() == RemovalReason.DISCARDED; }

    @Override Ears.Sound explosion(Entity source, long now) {
        return new Ears.Sound(GameEvent.EXPLODE, source.position(), source, now, null);
    }

    static String eventName(Object key) { return java.util.Objects.toString(key, "?"); }

    private static boolean explosion(Ears.Match event) { return event.thisName(GameEvent.EXPLODE); }

    @Override boolean isExplosion(Ears.Sound sound) { return explosion(sound); }

    @Override Ears.Sound strike(Entity source, long now) {
        return new Ears.Sound(GameEvent.LIGHTNING_STRIKE, source.position(), source, now, null);
    }

    @Override int fuse(Entity entity) {
        if (entity instanceof PrimedTnt tnt) return tnt.getFuse();
        if (entity instanceof MinecartTNT cart && cart.isPrimed()) return cart.getFuse();
        return Integer.MAX_VALUE;
    }

    @Override float swelling(Entity entity) {
        return entity instanceof Creeper creeper ? creeper.getSwelling(1.0F) : 0.0F;
    }

    @Override List<Entity> nearby(Entity who, int radius, Predicate<Entity> filter) {
        return who.level().getEntities(who, who.getBoundingBox().inflate(radius),
            e -> e.isAlive() && e.distanceTo(who) <= radius && filter.test(e));
    }

    @Override List<LightningBolt> bolts(Entity who, int radius) {
        return ((ServerLevel)who.level()).getEntitiesOfClass(LightningBolt.class, who.getBoundingBox().inflate(radius),
            e -> e.isAlive() && e.distanceTo(who) <= radius);
    }

    public static void emitFirework(Ears.Match event, Vec3 position, Runnable emit) {
        if (!explosion(event)) {
            emit.run();
            return;
        }
        Vec3 previous = FIREWORK_ORIGIN.get();
        FIREWORK_ORIGIN.set(position);
        try {
            emit.run();
        } finally {
            if (previous == null) {
                FIREWORK_ORIGIN.remove();
            } else {
                FIREWORK_ORIGIN.set(previous);
            }
        }
    }

    final boolean placedCart(ServerLevel world, Context emitter, Vec3 emitterPos) {
        Entity source = emitter.sourceEntity();
        Entity placed = source instanceof AbstractMinecart ? source : world.getEntitiesOfClass(
                AbstractMinecart.class, new AABB(emitterPos, emitterPos).inflate(1.0),
                cart -> cart.isAlive() && cart.tickCount == 0 && cart.distanceToSqr(emitterPos) <= 1.0)
            .stream().min(Comparator.comparingDouble(cart -> cart.distanceToSqr(emitterPos))).orElse(null);
        if (!(placed instanceof MinecartTNT cart) || cart.isPrimed()) {
            return false;
        }
        this.remember(new Ears.Sound(GameEvent.ENTITY_PLACE, cart.position(), source, world.getGameTime(), cart));
        return true;
    }

    @FunctionalInterface
    interface SoundFactory<E> {
        Ears.Sound create(E event, Vec3 position, Entity source, long tick, MinecartTNT placedCart);
    }

    final <E> boolean heard(ServerLevel world, E event, Context emitter, Vec3 position, SoundFactory<E> factory) {
        Ears.Sound sound = factory.create(event, position, emitter.sourceEntity(), world.getGameTime(), null);
        if (explosion(sound)) {
            if (sound.where().equals(FIREWORK_ORIGIN.get())) return false;
        } else if (sound.thisName(GameEvent.ENTITY_PLACE)) {
            return placedCart(world, emitter, sound.where());
        } else if (!sound.thisName(GameEvent.PRIME_FUSE) && !sound.thisName(GameEvent.BLOCK_DESTROY)
                && !sound.thisName(GameEvent.BLOCK_PLACE) && !sound.thisName(GameEvent.CONTAINER_OPEN)
                && !sound.thisName(GameEvent.BLOCK_OPEN) && !sound.thisName(GameEvent.EAT)) {
            return false;
        }
        remember(sound);
        return true;
    }
}
