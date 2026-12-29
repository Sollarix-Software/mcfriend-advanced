package net.donila.friend.client.skills;

import java.util.List;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.SkillSync;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Version-specific skill packets, sound registry entries and item components. */
@ClientOnly
abstract class SkillApi {
    static final boolean CLEAR_AFTER_BLUR = false;

    static SoundEvent shutter() { return SoundEvents.VAULT_OPEN_SHUTTER; }
    static SoundEvent chain() { return SoundEvents.ARMOR_EQUIP_CHAIN.value(); }
    static void glint(ItemStack icon) { icon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); }

    // The server already includes tree presentation in the snapshot.
    static final boolean SEND_TREE = false;
    static void sendTree(String branch, List<Integer> walls, List<String> nodes) {}
    static void sendPickaxe() {}
    static void sendOpen() { SkillSync.mineView(false); }
    static boolean buy(String branch, String id) { return SkillSync.request(branch, id); }
}
