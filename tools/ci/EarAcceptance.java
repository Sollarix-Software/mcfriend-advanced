package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.EarStyle;

public final class EarAcceptance {
    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    public static void main(String[] args) {
        check(EarStyle.shape(-1) == 0 && EarStyle.shape(10) == 0 && EarStyle.shape(32) == 0, "unknown shape");
        check(!EarStyle.validOptions(EarStyle.READ_ONLY, 10), "guest flag in update");
        check(!EarStyle.validOptions(EarStyle.options(1, 10), 10), "invalid scarf");
        check(EarStyle.toward(3, 0, 0) == EarStyle.LEFT && EarStyle.toward(3, 0, 180) == EarStyle.RIGHT,
            "direction relative to wearer");
        EarMotion motion = new EarMotion();
        for (int shape = 0; shape < EarStyle.COUNT; shape++) {
            for (int skin = 0; skin < CompanionLooks.SKINS; ++skin) {
                for (boolean moving : new boolean[]{true, false}) {
                    int style = EarStyle.encode(shape, moving);
                    for (int scarf = -1; scarf < 10; ++scarf) {
                        int options = EarStyle.options(style, scarf);
                        check(EarStyle.validOptions(options, 10) && EarStyle.scarf(options) == scarf
                            && EarStyle.ears(options) == style && EarStyle.moving(style) == moving, "style round trip");
                    }
                    int selected = EarMotion.selected(style, skin);
                    int visible = 0;
                    for (int i = 0; i < EarMotion.PARTS; i++) {
                        if (selected != EarMotion.shape(i)) continue;
                        visible++;
                        EarMotion.bake(i, (u, v, x, y, z, w, h, d) -> {
                            check(w > 0 && h > 0 && d >= 0 && u >= 0 && v >= 0 && u + 2 * (w+d) <= 64
                                && v + h + d <= 64, "skin bounds");
                        });
                        motion.pose(i, style, EarStyle.IDLE, 0);
                        float yaw = motion.yaw;
                        for (int pose = EarStyle.IDLE; pose <= EarStyle.RAIN; ++pose) {
                            motion.pose(i, style, pose, 15);
                            check(Float.isFinite(motion.pitch + motion.roll + motion.yaw), "finite ear pose");
                            if (!moving) check(motion.yaw == yaw, "disabled ear animation");
                        }
                        motion.pose(i, style, EarStyle.IDLE, 0);
                        check(motion.yaw == yaw, "pose reset for second companion");
                    }
                    check(visible == (shape == EarStyle.NONE ? 0 : 2), "exactly one matching pair");
                }
            }
        }
        verifyDreams();
        System.out.println("CI_EARS_OK");
    }

    private static void verifyDreams() {
        BodyMotion body = new BodyMotion();
        for (boolean legacy : new boolean[]{true, false}) {
            float calm = 0, startled = 0;
            for (int tick = 0; tick < 200; ++tick) {
                body.tail(0, 0, tick, 1, true, legacy, EarStyle.SLEEP);
                float paw = body.leftArmX, tip = body.tail3Z;
                calm += movement(body);
                body.tail(0, 0, tick, 1, true, legacy, EarStyle.NIGHTMARE);
                startled += movement(body);
                if (tick == 9) {
                    check(Math.abs(body.leftArmX - paw) > .15F && Math.abs(body.tail3Z - tip) > .01F, "nightmare");
                }
                body.tail(0, 0, tick, 1, true, legacy, EarStyle.SLEEP);
                check(body.leftArmX == paw && body.tail3Z == tip, "sleep pose leaked to another companion");
            }
            check(calm > 0 && startled > calm * 3 && Float.isFinite(startled), "sleep motion range");
        }
    }

    private static float movement(BodyMotion body) {
        return Math.abs(body.leftArmX) + Math.abs(body.rightArmX) + Math.abs(body.leftLegX) + Math.abs(body.rightLegX);
    }
}

/** Replacement for the game-specific sine lookup during the pure Java check. */
final class BoryaModel {
    static float sin(float angle) { return (float)Math.sin(angle); }
}
