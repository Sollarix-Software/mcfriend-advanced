package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.minecraft.resources.ResourceLocation;
import net.donila.friend.face.Eyes;
import net.donila.friend.talk.Bubble;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.item.ItemStack;

/** Accessors are allocated by the binding in wire order. Their initial values are shared. */
final class CompanionDefaults {
    static final ResourceLocation SHIELD_SLOW = McFriend.id("shield_slow");

    private CompanionDefaults() {}

    interface Sink {
        <T> void define(EntityDataAccessor<T> key, T value);
    }

    static void apply(Sink sink, EntityDataAccessor<Boolean> fallen) {
        sink.define(CompanionBindings.OWNER, java.util.Optional.empty());
        if (fallen != null) sink.define(fallen, false);
        sink.define(CompanionBindings.COAT, -1);
        sink.define(CompanionBindings.BASE_SKIN, -1);
        sink.define(CompanionBindings.FACE, Eyes.began());
        sink.define(CompanionBindings.SAYS, Bubble.began());
        sink.define(CompanionBindings.VEIN, 0);
        sink.define(CompanionBindings.SCARF, -1);
        sink.define(CompanionBindings.VEIN_HOLD, 0.0F);
        sink.define(CompanionBindings.LIE, -1);
        sink.define(CompanionBindings.SHOWS, false);
        sink.define(CompanionBindings.HUNT, 0.0F);
        sink.define(CompanionBindings.LOOKS, false);
        sink.define(CompanionBindings.TIGHT, false);
        sink.define(CompanionBindings.HAND_LIGHT, ItemStack.EMPTY);
        sink.define(CompanionBindings.EAR_STYLE, EarStyle.AUTO);
        sink.define(CompanionBindings.EAR_POSE, EarStyle.IDLE);
    }
}
