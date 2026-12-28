package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillSync;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** Version-specific skill packets, sound registry entries and item components. */
@ClientOnly
final class SkillPlatform {
    private SkillPlatform() {}

    static final boolean FIXED_BRANCH_BUTTON = true;
    static final boolean CLEAR_AFTER_BLUR = true;

    static SoundEvent shutter() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }
    static SoundEvent chain() { return SoundEvents.ARMOR_EQUIP_CHAIN; }
    static void glint(ItemStack icon) { icon.enchant(Enchantments.UNBREAKING, 1); }

    static void mineOpened(boolean changed) {
        SkillSync.notice(SkillSync.MINE_WINDOW_OPENED);
    }

    static void pickaxeShown(boolean changed) {
        if (changed) SkillSync.notice(SkillSync.MINE_PICKAXE_SHOWN);
    }

    static boolean branch(String branch, String id) {
        return SkillSync.buy(BranchPoints.own2(branch) ? branch : OpenSkills.BORYA, id);
    }

    static boolean buy(String branch, String id) {
        return SkillSync.buy(branch, id);
    }

    static void syncFight() {
        SkillSync.showTree(OpenSkills.FIGHT, FightProgress.showWall(), FightProgress.showNode());
    }

    static void syncMine() {
        SkillSync.showTree(OpenSkills.MINE, MineProgress.showWall(), MineProgress.showNode());
    }
}
