package net.donila.friend.entity;

/** Stable shape IDs. The fifth bit disables motion independently of the shape. */
public final class EarStyle {
    public static final int NONE = 0, AUTO = 1, CLASSIC = 2, SMALL = 3, LARGE = 4,
        FOLDED = 5, TUFTED = 6, FLUFFY = 7, BENT = 8, NOTCHED = 9, COUNT = 10;
    public static final int IDLE = 0, JOY = 1, FEAR = 2, ANGRY = 3, INTEREST = 4, SLEEP = 5,
        NIGHTMARE = 6, PET = 7, ALERT = 8, SAD = 9, SHY = 10, LEFT = 11, RIGHT = 12, RAIN = 13;
    public static final int EXPRESSIONS = RAIN + 1;
    private static final int STATIC = 16;

    private EarStyle() {}

    public static boolean valid(int value) {
        return value >= 0 && (value & ~STATIC) < COUNT;
    }

    public static int encode(int shape, boolean moving) {
        return shape >= 0 && shape < COUNT ? shape | (moving ? 0 : STATIC) : NONE;
    }

    public static int shape(int value) { return valid(value) ? value & ~STATIC : NONE; }
    public static boolean moving(int value) { return (value & STATIC) == 0; }

    public static int toward(double dx, double dz, float headYaw) {
        double yaw = Math.toRadians(headYaw);
        double lateral = Math.cos(yaw) * dx + Math.sin(yaw) * dz;
        return Math.abs(lateral) < 0.4 ? ALERT : lateral > 0 ? LEFT : RIGHT;
    }

    /** The face is already synced, even when the speaker has a calm voice. */
    public static int expression(int pose, boolean sleeping, boolean inspecting, int face, String voice) {
        if (sleeping) return pose == NIGHTMARE || pose == PET ? pose : SLEEP;
        if (face == FEAR) return FEAR;
        // A deliberate interaction lasts until its timer expires. Background noises can wait.
        if (pose != IDLE && pose != NIGHTMARE && pose != LEFT && pose != RIGHT && pose != RAIN && pose != ALERT)
            return pose;
        if (face != IDLE) return face;
        int spoken = mood(voice);
        if (spoken != IDLE) return spoken;
        if (inspecting) return INTEREST;
        return pose == NIGHTMARE ? IDLE : pose;
    }

    public static int mood(String tone) {
        switch (tone) {
            case "радость": case "весело": return JOY;
            case "страх": case "испуг": case "урон": return FEAR;
            case "злость": case "злится": case "зло": case "ворчит": case "злой": case "недовольный": return ANGRY;
            case "вопрос": case "удивление": return INTEREST;
            case "грусть": case "грустно": case "обида": return SAD;
            case "настороженный": return ALERT;
            case "смущение": return SHY;
            case "мурчит": return PET;
            default: return IDLE;
        }
    }
}
