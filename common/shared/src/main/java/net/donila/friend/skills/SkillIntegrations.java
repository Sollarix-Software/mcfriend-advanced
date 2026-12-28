package net.donila.friend.skills;

import net.donila.friend.module.recovery.RecoveryModule;

final class SkillIntegrations {
    private SkillIntegrations() {}

    static boolean available(String id) {
        if (BoryaSkills.bit(id) != 0 && !RecoveryModule.available(id)) return false;
        if (BoryaSkills.TACZ_SINGLE.equals(id)
            && (!net.donila.friend.task.TaczCombat.available() || FightProgress.levelN() < 1)) return false;
        if (BoryaSkills.TACZ_RELOAD.equals(id)
            && (!net.donila.friend.task.TaczCombat.available() || !BoryaSkills.learned(BoryaSkills.TACZ_SINGLE))) return false;
        if (BoryaSkills.TACZ_SEQUENCE.equals(id)
            && (!net.donila.friend.task.TaczCombat.available() || !BoryaSkills.learned(BoryaSkills.TACZ_RELOAD))) return false;
        return true;
    }
}
