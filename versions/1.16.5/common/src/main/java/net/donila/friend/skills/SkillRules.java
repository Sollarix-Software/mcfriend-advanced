package net.donila.friend.skills;

/** The legacy packet also carries the home and friendship branches. */
final class SkillRules {
    private SkillRules() {}

    static boolean buy(String branch, String id) {
        return HomeSkillView.request(branch, id, true, false);
    }
}
