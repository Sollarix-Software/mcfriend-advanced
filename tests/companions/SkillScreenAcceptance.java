package net.donila.friend.client.skills;

import java.util.Arrays;
import net.donila.friend.client.glow.GlowPalette;
import net.donila.friend.glow.GlowSettings;

public final class SkillScreenAcceptance extends SkillReveal {
    private int calls;
    private final SkillTree.Node node;

    private SkillScreenAcceptance(boolean mining) {
        super(mining);
        node = mining ? MineTree.TREE.node("к1") : FightTree.TREE.node("м1");
    }

    boolean request(String id) { calls++; return true; }
    void syncTree() {}
    void reject() {}
    void soundCall() {}
    void soundOpens(double elapsed) {}
    void soundTake(double elapsed) {}
    void soundUnlock(double elapsed) {}
    SkillTree.Node hovered() { return found(node.cx(), node.cy()); }

    private void checkTree() {
        clock(100);
        if (under != null || openShort != 100) throw new AssertionError("opening input lock");
        openShort = -1;
        clock(110);
        if (under != node || hintTextWith != 110) throw new AssertionError("hover start");
        if (found(node.cx() + 17, node.cy()) != node) throw new AssertionError("hover hysteresis");
        if (found(node.cx() + 20, node.cy()) != null) throw new AssertionError("hover exit");
        clock(280);
        if (move2(node).v < 0.99) throw new AssertionError("hover animation");
        if (SkillSelection.ringShape2(2).size() <= SkillSelection.ringShape2(0).size()) throw new AssertionError("ring growth");
        take = new Taking(node, 300);
        take2(node, 301);
        clock(400);
        if (!take.flared || calls != 0 || take.spark.size() != 12) throw new AssertionError("duplicate purchase");
    }

    private static void checkLighting() {
        int[] saved = new int[3];
        GlowPalette colors = new GlowPalette(0x102030, 0x010203, (glow, marker) -> {
            saved[0] = glow;
            saved[1] = marker;
            saved[2]++;
        });
        if (colors.glowColor() != 0x102030 || colors.markerColor() != 0x010203) throw new AssertionError("RGB unpack");
        colors.change(1, GlowPalette.value(0.5));
        colors.change(5, GlowPalette.value(1.0));
        if (!Arrays.equals(saved, new int[]{0x108030, 0x0102FF, 2})) throw new AssertionError("independent RGB updates");
        colors.reset();
        if (!Arrays.equals(saved, new int[]{GlowSettings.DEFAULT_GLOW, GlowSettings.DEFAULT_MARKER, 3})) {
            throw new AssertionError("both lighting defaults");
        }

        LanternMotion motion = new LanternMotion();
        motion.step(100, -1, 36, 37);
        if (motion.hit(-1, false, 36, 37) != 0 || motion.hit(-1, false, 340, 37) != 1
            || motion.hit(10, false, 36, 37) != -1 || motion.hit(-1, true, 36, 37) != -1) {
            throw new AssertionError("lantern picking and input lock");
        }
        motion.grip = 0;
        motion.step(120, -1, 200, 30);
        LanternMotion.Place left = LanternMotion.placeLantern(0, 0, 376, 250)[0];
        double[] glass = LanternMotion.glassLantern(left, motion.lantern[0]);
        if (!motion.lantern[0].hold || !(glass[0] > left.px()) || Math.hypot(glass[0] - left.px(), glass[1] - left.py()) > 18.001) {
            throw new AssertionError("drag constrained by chain");
        }
        motion.grip = -1;
        motion.step(500, -1, 36, 37);
        if (motion.lantern[0].hold || !Double.isFinite(motion.lantern[0].span)) throw new AssertionError("lantern release");
    }

    public static void verify() {
        checkLighting();
        if (!BranchHints.wrap("aa bb ccc", 5, String::length).equals(Arrays.asList("aa bb", "ccc"))
                || !BranchHints.wrap("", 5, String::length).isEmpty()
                || !BranchHints.pointHint("friendship").equals(BranchHints.pointHint("friend"))
                || !BranchHints.pointHint("friend").equals("проведи время вместе с Борей")) {
            throw new AssertionError("skill hint layout and friendship points");
        }
        net.donila.friend.client.okno.WindowAcceptance.verify();
        new SkillScreenAcceptance(false).checkTree();
        new SkillScreenAcceptance(true).checkTree();
        System.out.println("CI_SKILL_SCREEN_OK");
    }
}
