package net.donila.friend.client.skills;

import net.donila.friend.skills.OpenSkills;

public final class SkillPlatformProbe {
    private SkillPlatformProbe() {}

    public static void verify() {
        // Invalid dimensions must return before accessing any native drawing surface.
        SkillPanel.sprite(null, null, 0, 0, -1, 1);
        SkillPanel.sprite(null, null, 0, 0, 1, 0);
        if (SkillPanel.progressPixels(-1) != 0 || SkillPanel.progressPixels(0) != 0
                || SkillPanel.progressPixels(0.5F) != 91 || SkillPanel.progressPixels(1) != 182
                || SkillPanel.progressPixels(1.5F) != 182) {
            throw new AssertionError("skill progress must stay within the bar");
        }
        if (!OpenSkills.GARDEN.equals(SkillPlatform.purchaseBranch(OpenSkills.GARDEN))
                || !OpenSkills.HERD.equals(SkillPlatform.purchaseBranch(OpenSkills.HERD))
                || !OpenSkills.BORYA.equals(SkillPlatform.purchaseBranch(OpenSkills.BORYA))
                || !OpenSkills.BORYA.equals(SkillPlatform.purchaseBranch("tacz"))) {
            throw new AssertionError("skill page charged the wrong branch");
        }
    }
}
