package net.donila.friend.talk;

import net.donila.friend.platform.GameCompat;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.task.Buildings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class Sounds {
    private static final VoiceBank<SoundEvent> VOICES = new VoiceBank<>();
    public static final String DAMAGE = "урон";
    public static final String PURR = "мурчит";

    private Sounds() {
    }

    public static void register() {
        VOICES.register(file -> {
            ResourceLocation name = McFriend.id(file);
            return (SoundEvent)Platform.get().registry().register(BuiltInRegistries.SOUND_EVENT, name, SoundEvent.createVariableRangeEvent(name));
        });
    }

    public static boolean know(String mood) {
        return VOICES.knows(mood);
    }

    public static void ow(Entity who) {
        who.level().playSound(null, who, SoundEvents.CAT_HURT, SoundSource.NEUTRAL, Buildings.quiet(who), 1.0F);
    }

    public static void voice(Entity who, String mood) {
        SoundEvent sound = VOICES.spoken(mood, SoundEvents.CAT_HURT, bound -> GameCompat.random(who).nextInt(bound));
        if (sound != null) who.level().playSound(null, who, sound, SoundSource.NEUTRAL, Buildings.quiet(who), 1.0F);
    }

    public static void meow(Entity who, String mood) {
        SoundEvent sound = VOICES.local(mood, SoundEvents.CAT_HURT, SoundEvents.CAT_PURR, bound -> (int)(Math.random() * bound));
        if (sound != null) who.level().playLocalSound(who.getX(), who.getY(0.0), who.getZ(), sound, SoundSource.NEUTRAL, Buildings.quiet(who), 1.0F, false);
    }
}
