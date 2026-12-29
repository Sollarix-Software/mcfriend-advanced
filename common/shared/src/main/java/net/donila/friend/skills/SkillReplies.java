package net.donila.friend.skills;

/**
 * One counter per client connection. Each request gets an acknowledgement,
 * including rejected purchases. Time passing cannot make an older snapshot
 * current again. Unsolicited broadcasts with the same counter are valid.
 */
final class SkillReplies {
    private int minimum;

    void pending() {
        minimum++;
    }

    boolean accept(int answered) {
        if (answered < minimum) return false;
        minimum = answered;
        return true;
    }

    void reset() {
        minimum = 0;
    }
}
