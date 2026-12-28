package net.donila.friend.perception;

import net.minecraft.core.Holder.Reference;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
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

    public boolean handleGameEvent(ServerLevel world, Holder<GameEvent> event, Context emitter, Vec3 emitterPos) {
        return heard(world, emitter, new Sound(event, emitterPos, emitter.sourceEntity(), world.getGameTime()));
    }

    public static String word(Holder<GameEvent> what) {
        return what.unwrapKey().<ResourceLocation>map(ResourceKey::location).map(Object::toString).orElse("?");
    }

    public record Sound(Holder<GameEvent> what, Vec3 where, Entity who2, long whenName, MinecartTNT placedCart) {
        public Sound(Holder<GameEvent> what, Vec3 where, Entity who2, long whenName) {
            this(what, where, who2, whenName, null);
        }

        public boolean thisName(Reference<GameEvent> which2) {
            return this.what.is(which2.key());
        }
    }
}
