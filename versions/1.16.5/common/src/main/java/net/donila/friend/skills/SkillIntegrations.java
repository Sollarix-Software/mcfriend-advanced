package net.donila.friend.skills;

final class SkillIntegrations {
    private SkillIntegrations() {}

    static boolean available(String id) {
        return BoryaSkills.bit(id) == 0 && !BoryaSkills.TACZ_SINGLE.equals(id)
            && !BoryaSkills.TACZ_RELOAD.equals(id) && !BoryaSkills.TACZ_SEQUENCE.equals(id);
    }
}
