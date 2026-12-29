package net.donila.friend.client.skills;

public final class SkillSliceProbe {
    private SkillSliceProbe() {}

    public static void verify() {
        for (int pixels : new int[]{1, 91, 181, 182}) {
            SkillSlice single = SkillSlice.standalone(182, 5, pixels);
            near(single.u0(), 0.5 / 182);
            near(single.u1(), (pixels - 0.5) / 182);
            near(single.v0(), 0.1);
            near(single.v1(), 0.9);

            SkillSlice atlas = SkillSlice.atlas(0.25F, 0.125F, 0.75F, 0.25F, 364, 10, 182, pixels);
            near(atlas.u0(), 0.25 + 0.5 / 364 / 64);
            near(atlas.u1(), pixels == 182 ? 0.75 - 0.5 / 364 / 64 : 0.25 + 0.5 * pixels / 182);
            near(atlas.v0(), 0.125 + 0.125 / 10 / 64);
            near(atlas.v1(), 0.25 - 0.125 / 10 / 64);
        }
    }

    private static void near(double actual, double expected) {
        if (!(Math.abs(actual - expected) < 1E-10)) throw new AssertionError(actual + " != " + expected);
    }
}
