package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Version-specific sound registry entries and item components. */
@ClientOnly
abstract class SkillApi {
    static final boolean CLEAR_AFTER_BLUR = true;

    static SoundEvent shutter() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }
    static SoundEvent chain() { return SoundEvents.ARMOR_EQUIP_CHAIN; }
    static void glint(ItemStack icon) { icon.enchant(Enchantments.UNBREAKING, 1); }
}
