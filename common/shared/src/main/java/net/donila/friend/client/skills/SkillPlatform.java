package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;

/** Routes skill actions while the native API supplies packet and rendering operations. */
@ClientOnly
final class SkillPlatform extends SkillApi {
    private SkillPlatform() {}

    static String purchaseBranch(String page) {
        return BranchPoints.own2(page) ? page : OpenSkills.BORYA;
    }

    static boolean branch(String page, String id) {
        return buy(purchaseBranch(page), id);
    }

    static void mineOpened(boolean changed) {
        // The notice protocol expects every opening, even when the local timer is unchanged.
        if (SEND_TREE || changed) sendOpen();
    }

    static void pickaxeShown(boolean changed) {
        if (changed) sendPickaxe();
    }

    static void syncFight() {
        if (SEND_TREE) sendTree(OpenSkills.FIGHT, FightProgress.showWall(), FightProgress.showNode());
    }

    static void syncMine() {
        if (SEND_TREE) sendTree(OpenSkills.MINE, MineProgress.showWall(), MineProgress.showNode());
    }
}
