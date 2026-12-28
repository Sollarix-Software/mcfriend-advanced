package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.SkillSync;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Version-specific skill packets, sound registry entries and item components. */
@ClientOnly
final class SkillPlatform {
    private SkillPlatform() {}

    static final boolean FIXED_BRANCH_BUTTON = false;
    static final boolean CLEAR_AFTER_BLUR = false;

    static SoundEvent shutter() { return SoundEvents.VAULT_OPEN_SHUTTER; }
    static SoundEvent chain() { return SoundEvents.ARMOR_EQUIP_CHAIN.value(); }
    static void glint(ItemStack icon) { icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); }

    static void mineOpened(boolean changed) {
        if (changed) SkillSync.mineView(false);
    }

    static void pickaxeShown(boolean changed) {}

    static boolean branch(String branch, String id) {
        return SkillSync.request(branch, id);
    }

    static boolean buy(String branch, String id) {
        return SkillSync.request(branch, id);
    }

    // The server already includes these in the presentation snapshot.
    static void syncFight() {}
    static void syncMine() {}
}
