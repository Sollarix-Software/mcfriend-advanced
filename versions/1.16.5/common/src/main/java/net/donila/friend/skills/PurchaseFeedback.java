package net.donila.friend.skills;

import net.minecraft.text.TranslatableText;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PurchaseFeedback {
    private PurchaseFeedback() {}

    public static void rejected(ServerPlayerEntity player, String branch, String id) {
        String reason;
        if (!player.isAlive() || player.isSpectator()) reason = "mcfriend.skill.denied.player";
        else if (OpenSkills.opens(branch, id)) reason = "mcfriend.skill.denied.learned";
        else if (points(branch) == 0) reason = "mcfriend.skill.denied.points";
        else reason = "mcfriend.skill.denied.locked";
        player.sendMessage(new TranslatableText(reason), false);
    }

    private static int points(String branch) {
        return switch (branch) {
            case OpenSkills.BORYA -> BoryaProgress.points();
            case OpenSkills.FIGHT -> FightProgress.points();
            case OpenSkills.MINE -> MineProgress.points();
            case BuildingProgress.BRANCH -> BuildingProgress.points();
            case FriendshipRules.BRANCH -> FriendshipProgress.points();
            case OpenSkills.GARDEN, OpenSkills.HERD -> BranchPoints.points(branch);
            default -> -1;
        };
    }
}
