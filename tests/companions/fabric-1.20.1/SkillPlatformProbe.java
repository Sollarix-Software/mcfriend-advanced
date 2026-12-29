package net.donila.friend.client.skills;

import net.donila.friend.skills.OpenSkills;

public final class SkillPlatformProbe {
    private SkillPlatformProbe() {}

    public static void verify() {
        if (!OpenSkills.GARDEN.equals(SkillPlatform.purchaseBranch(OpenSkills.GARDEN))
                || !OpenSkills.HERD.equals(SkillPlatform.purchaseBranch(OpenSkills.HERD))
                || !OpenSkills.BORYA.equals(SkillPlatform.purchaseBranch(OpenSkills.BORYA))
                || !OpenSkills.BORYA.equals(SkillPlatform.purchaseBranch("tacz"))) {
            throw new AssertionError("skill page charged the wrong branch");
        }
    }
}
