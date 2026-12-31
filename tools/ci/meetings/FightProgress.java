package net.donila.friend.skills;
public final class FightProgress {
    public static boolean trained;
    public static boolean take(String key) { return trained && WorldSkills.active != null; }
}
