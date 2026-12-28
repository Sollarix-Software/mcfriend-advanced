package net.donila.friend.client.skills;

public final class SkillPaintingAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        check(SkillPainting.stageCracks(-1) == 0 && SkillPainting.stageCracks(345) == 5
                && SkillPainting.stageCracks(690) == 9, "crack timing");
        check(SkillPainting.align(1.75, 2) == 2 && SkillPainting.align(-1.25, 2) == -1, "pixel snapping");
        double[] mouse = SkillPainting.mouse(false, 99.9, 60, 1920, 1080, 960, 540, 3);
        check(mouse[0] == 66 && mouse[1] == 40, "scaled mouse");
        check(SkillPainting.mouse(true, 5, 5, 1, 1, 1, 1, 1)[0] < -1, "covered screen");
        SkillPainting.Basis basis = new SkillPainting.Basis(new double[]{1, 1, 1, 4, -1, 1});
        check(basis.width() == 3 && basis.height() == 2 && basis.angle() == Math.PI / 2, "sword basis");
        check(new SkillPainting.Basis(new double[6]).height() == 0, "collapsed sword");
    }
}
