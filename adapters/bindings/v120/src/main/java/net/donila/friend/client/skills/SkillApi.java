package net.donila.friend.client.skills;

import java.util.List;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.SkillSync;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Version-specific skill packets, sound registry entries and item components. */
@ClientOnly
abstract class SkillApi {
    static final boolean CLEAR_AFTER_BLUR = true;

    static SoundEvent shutter() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }
    static SoundEvent chain() { return SoundEvents.ARMOR_EQUIP_CHAIN; }
    static void glint(ItemStack icon) { icon.enchant(Enchantments.UNBREAKING, 1); }

    static final boolean SEND_TREE = true;
    static void sendTree(String branch, List<Integer> walls, List<String> nodes) {
        SkillSync.showTree(branch, walls, nodes);
    }
    static void sendPickaxe() { SkillSync.notice(SkillSync.MINE_PICKAXE_SHOWN); }
    static void sendOpen() { SkillSync.notice(SkillSync.MINE_WINDOW_OPENED); }
    static boolean buy(String branch, String id) { return SkillSync.buy(branch, id); }
}
