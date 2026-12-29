package net.donila.friend.client.skills;

import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.skills.SkillSync;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;

/** Routes skill actions through the negotiated wire format. */
@ClientOnly
final class SkillPlatform extends SkillApi {
    private SkillPlatform() {}

    static String purchaseBranch(String page) {
        return BranchPoints.own2(page) ? page : OpenSkills.BORYA;
    }

    static boolean buy(String branch, String id) {
        return SkillSync.request(branch, id);
    }

    static boolean branch(String page, String id) {
        return buy(purchaseBranch(page), id);
    }

    static void mineOpened(boolean changed) {
        // The notice protocol expects every opening, even when the local timer is unchanged.
        if (PacketProtocol.NOTIFY_EVERY_MINE_OPEN || changed) SkillSync.mineView(false);
    }

    static void pickaxeShown(boolean changed) {
        if (changed) SkillSync.notice(SkillSync.MINE_PICKAXE_SHOWN);
    }

    static void syncFight() {
        if (PacketProtocol.SEND_TREE) SkillSync.showTree(OpenSkills.FIGHT, FightProgress.showWall(), FightProgress.showNode());
    }

    static void syncMine() {
        if (PacketProtocol.SEND_TREE) SkillSync.showTree(OpenSkills.MINE, MineProgress.showWall(), MineProgress.showNode());
    }
}
