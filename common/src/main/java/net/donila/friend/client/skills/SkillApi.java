package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Version-specific sound registry entries and item components. */
@ClientOnly
abstract class SkillApi {
    static final boolean CLEAR_AFTER_BLUR = false;

    static SoundEvent shutter() { return SoundEvents.VAULT_OPEN_SHUTTER; }
    static SoundEvent chain() { return SoundEvents.ARMOR_EQUIP_CHAIN.value(); }
    static void glint(ItemStack icon) { icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); }
}
