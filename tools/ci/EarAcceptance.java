package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.EarStyle;

public final class EarAcceptance {
    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    public static void main(String[] args) {
        check(EarStyle.shape(-1) == 0 && EarStyle.shape(10) == 0 && EarStyle.shape(32) == 0, "unknown shape");
        check(!EarStyle.valid(255) && !EarStyle.valid(26), "invalid wire value");
        check(EarStyle.toward(3, 0, 0) == EarStyle.LEFT && EarStyle.toward(3, 0, 180) == EarStyle.RIGHT,
            "direction relative to wearer");
        EarMotion motion = new EarMotion();
        for (int shape = 0; shape < EarStyle.COUNT; shape++) {
            for (int skin = 0; skin < CompanionLooks.SKINS; ++skin) {
                for (boolean moving : new boolean[]{true, false}) {
                    int style = EarStyle.encode(shape, moving);
                    check(EarStyle.valid(style) && EarStyle.shape(style) == shape
                        && EarStyle.moving(style) == moving, "style round trip");
                    int selected = EarMotion.selected(style, skin);
                    int visible = 0;
                    for (int i = 0; i < EarMotion.PARTS; i++) {
                        if (selected != EarMotion.shape(i)) continue;
                        visible++;
                        motion.pose(i, style, EarStyle.IDLE, 0);
                        float yaw = motion.yaw, pitch = motion.pitch, roll = motion.roll;
                        for (int pose = EarStyle.IDLE; pose < EarStyle.EXPRESSIONS; ++pose) {
                            motion.pose(i, style, pose, 15);
                            check(Float.isFinite(motion.pitch + motion.roll + motion.yaw), "finite ear pose");
                            if (!moving) check(motion.yaw == yaw && motion.pitch == pitch && motion.roll == roll, "disabled ear animation");
                        }
                        motion.pose(i, style, EarStyle.IDLE, 0);
                        check(motion.yaw == yaw, "pose reset for second companion");
                    }
                    check(visible == (shape == EarStyle.NONE ? 0 : 2), "exactly one matching pair");
                }
            }
        }
        for (int i = 0; i < EarMotion.PARTS; ++i) verifyGeometry(i);
        verifyExpressions();
        verifyDreams();
        System.out.println("CI_EARS_OK");
    }

    private static void verifyGeometry(int index) {
        List<float[]> fur = new ArrayList<>();
        List<float[]> inserts = new ArrayList<>();
        EarMotion.bake(index, (u, v, x, y, z, w, h, d, grow) -> {
            check(w > 0 && h > 0 && d > 0 && u >= 0 && v >= 0 && u + 2 * (w + d) <= 64
                && v + h + d <= 64, "solid ear geometry within skin bounds");
            float[] bounds = {x - grow, y - grow, z - grow, x + w + grow, y + h + grow, z + d + grow};
            if (u >= 40) {
                check(u == (EarMotion.side(index) < 0 ? 41 : 46) && v == 9
                    && 2 * (w + d) < 1 && h + d < 1, "all six faces sample the pink texel");
                inserts.add(bounds);
            } else {
                fur.add(bounds);
            }
        });
        check(!inserts.isEmpty(), "missing inner ear");
        for (float[] insert : inserts) {
            // Both pieces rotate together, so local separation holds throughout every animation.
            check(fur.stream().anyMatch(base -> insert[0] > base[0] && insert[3] < base[3]
                && insert[1] > base[1] && insert[4] < base[4] && insert[2] <= base[2] - .1F
                && insert[5] > base[2] && insert[5] < base[5]), "inner ear must straddle only the front of the fur");
        }
    }

    private static void verifyExpressions() {
        check(EarStyle.expression(EarStyle.LEFT, false, false, EarStyle.SAD, "спокойно") == EarStyle.SAD,
            "sad face takes priority over background sound");
        check(EarStyle.expression(EarStyle.RAIN, false, false, EarStyle.IDLE, "радость") == EarStyle.JOY,
            "joyful voice");
        check(EarStyle.expression(EarStyle.PET, false, false, EarStyle.FEAR, "") == EarStyle.FEAR,
            "startled during petting");
        check(EarStyle.expression(EarStyle.NIGHTMARE, true, false, EarStyle.SAD, "") == EarStyle.NIGHTMARE,
            "nightmare during sleep");
        check(EarStyle.expression(EarStyle.NIGHTMARE, false, true, EarStyle.IDLE, "") == EarStyle.INTEREST,
            "awake and inspecting");
        check(EarStyle.mood("урон") == EarStyle.FEAR && EarStyle.mood("злой") == EarStyle.ANGRY
            && EarStyle.mood("обида") == EarStyle.SAD && EarStyle.mood("") == EarStyle.IDLE, "voice mapping");
        EarMotion ears = new EarMotion();
        for (int tick = 0; tick < 100; tick++) {
            ears.pose(1, EarStyle.CLASSIC, EarStyle.IDLE, tick);
            float resting = ears.roll;
            ears.pose(1, EarStyle.CLASSIC, EarStyle.JOY, tick);
            check(ears.roll < resting, "ears perk up");
            ears.pose(1, EarStyle.CLASSIC, EarStyle.SAD, tick);
            check(ears.roll > resting + .6F, "ears droop");
            ears.pose(0, EarStyle.CLASSIC, EarStyle.SHY, tick);
            float right = Math.abs(ears.roll);
            ears.pose(1, EarStyle.CLASSIC, EarStyle.SHY, tick);
            check(ears.roll > right, "one ear dips");
        }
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
