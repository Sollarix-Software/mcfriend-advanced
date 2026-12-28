package net.donila.friend.perception;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public final class Ears extends Hearing {
    private static final List<GameEvent> LISTEN = List.of(
        GameEvent.EXPLODE, GameEvent.PRIME_FUSE, GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_PLACE, GameEvent.ENTITY_PLACE, GameEvent.CONTAINER_OPEN, GameEvent.BLOCK_OPEN, GameEvent.EAT
    );

    public Ears(Entity who) {
        super(who);
    }

    private static boolean listen(GameEvent what) {
        return LISTEN.contains(what);
    }

    public boolean handleGameEvent(ServerLevel world, GameEvent event, Context emitter, Vec3 emitterPos) {
        if (event == GameEvent.EXPLODE && emitterPos.equals(FIREWORK_ORIGIN.get())) {
            return false;
        }
        if (!listen(event)) return false;
        if (event == GameEvent.ENTITY_PLACE) return placedCart(world, emitter, emitterPos);
        remember(new Sound(event, emitterPos, emitter.sourceEntity(), world.getGameTime()));
        return true;
    }

    public static String word(GameEvent what) {
        return BuiltInRegistries.GAME_EVENT.getKey(what).toString();
    }

    public record Sound(GameEvent what, Vec3 where, Entity who2, long whenName, MinecartTNT placedCart) {
        public Sound(GameEvent what, Vec3 where, Entity who2, long whenName) {
            this(what, where, who2, whenName, null);
        }

        public boolean thisName(GameEvent which2) {
            return this.what == which2;
        }
    }
}
