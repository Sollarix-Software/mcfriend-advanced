package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

@ClientOnly
final class SkillEffects {
    private SkillEffects() {}
    static final SoundEvent CAT_PURREOW = SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds().purreowSound().orElseThrow().value();
    static final SoundEvent CHICKEN_AMBIENT = SoundEvents.CHICKEN_SOUNDS.get(net.minecraft.world.entity.animal.chicken.ChickenSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().orElseThrow().value();
    static final SoundEvent EXPERIENCE_ORB_PICKUP = SoundEvents.EXPERIENCE_ORB_PICKUP;
    static final SoundEvent GENERIC_EAT = SoundEvents.GENERIC_EAT.value();
    static final SoundEvent HOE_TILL = SoundEvents.HOE_TILL.value();
    static final SoundEvent ITEM_BREAK = SoundEvents.ITEM_BREAK.value();
    static final SoundEvent ITEM_PICKUP = SoundEvents.ITEM_PICKUP;
    static final SoundEvent NOTE_BLOCK_BASS = SoundEvents.NOTE_BLOCK_BASS.value();
    static final SoundEvent NOTE_BLOCK_HAT = SoundEvents.NOTE_BLOCK_HAT.value();
    static final SoundEvent PLAYER_ATTACK_CRIT = SoundEvents.PLAYER_ATTACK_CRIT;
    static final SoundEvent PLAYER_ATTACK_STRONG = SoundEvents.PLAYER_ATTACK_STRONG;
    static final SoundEvent PLAYER_ATTACK_SWEEP = SoundEvents.PLAYER_ATTACK_SWEEP;
    static final SoundEvent PLAYER_ATTACK_WEAK = SoundEvents.PLAYER_ATTACK_WEAK;
    static final SoundEvent PLAYER_LEVELUP = SoundEvents.PLAYER_LEVELUP;
    static final SoundEvent SMITHING_TABLE_USE = SoundEvents.SMITHING_TABLE_USE;
    static final SoundEvent STONE_BREAK = SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.stone.break"));
    static final SoundEvent WARDEN_HEARTBEAT = SoundEvents.WARDEN_HEARTBEAT;
}
