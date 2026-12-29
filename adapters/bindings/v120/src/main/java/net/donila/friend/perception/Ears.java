package net.donila.friend.perception;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public final class Ears extends Hearing {
    public Ears(Entity who) {
        super(who);
    }

    @Override
    public boolean handleGameEvent(ServerLevel world, GameEvent event, Context emitter, Vec3 emitterPos) {
        return heard(world, event, emitter, emitterPos, Sound::new);
    }

    public static String word(GameEvent what) {
        return eventName(BuiltInRegistries.GAME_EVENT.getKey(what));
    }

    @FunctionalInterface
    public interface Match {
        boolean thisName(GameEvent expected);
    }

    public record Sound(GameEvent what, Vec3 where, Entity who2, long whenName, MinecartTNT placedCart) implements Match {
        public boolean thisName(GameEvent which2) {
            return this.what == which2;
        }
    }
}
