package net.donila.friend.talk;
import net.donila.friend.platform.Platform;

import net.donila.friend.McFriend;
import net.donila.friend.task.Buildings;
import net.minecraft.entity.Entity;
import net.minecraft.util.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

public final class Sounds {
    private static final VoiceBank<SoundEvent> VOICES = new VoiceBank<>();
    public static final String DAMAGE = "урон";
    public static final String PURR = "мурчит";

    private Sounds() {
    }

    public static void register() {
        VOICES.register(file -> {
            Identifier name = McFriend.id(file);
            return (SoundEvent)Platform.get().registry().register((Registry)Registry.SOUND_EVENT, (Identifier)name, new SoundEvent((Identifier)name));
        });
    }

    public static boolean know(String mood) {
        return VOICES.knows(mood);
    }

    public static void ow(Entity who) {
        who.getEntityWorld().playSoundFromEntity(null, who, SoundEvents.ENTITY_CAT_HURT, SoundCategory.NEUTRAL, Buildings.quiet(who), 1.0f);
    }

    public static void voice(Entity who, String mood) {
        SoundEvent sound = VOICES.spoken(mood, SoundEvents.ENTITY_CAT_HURT, bound -> who.getEntityWorld().random.nextInt(bound));
        if (sound != null) who.getEntityWorld().playSoundFromEntity(null, who, sound, SoundCategory.NEUTRAL, Buildings.quiet(who), 1.0F);
    }

    public static void meow(Entity who, String mood) {
        SoundEvent sound = VOICES.local(mood, SoundEvents.ENTITY_CAT_HURT, SoundEvents.ENTITY_CAT_PURR, bound -> (int)(Math.random() * bound));
        if (sound != null) who.getEntityWorld().playSoundFromEntity(null, who, sound, SoundCategory.NEUTRAL, Buildings.quiet(who), 1.0f);
    }
}
