package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.face.Clip;
import net.donila.friend.face.Face;
import net.donila.friend.face.Eyes;

import java.util.List;

/** Clipping, pupil tracking and mesh generation independent of Minecraft vertex formats. */
@ClientOnly
final class EyeMesh {
    interface Vertex {
        void emit(float x, float y, float z, float u, float v, int light, float nx, float ny, float nz);
    }

    interface Line {
        void emit(float x, float y, float z, int r, int g, float dx, float dy, float dz);
    }

    private final Vertex vertices;

    EyeMesh(Vertex vertices) {
        this.vertices = vertices;
    }

    record Eye(Clip.Rect bounds, Clip.Rect pupil, float up, float upTilt, float down, float downTilt) {
    }

    /** A world-free gaze for the title screen, using the same eye geometry and texture. */
    void preview(float x, float y, long millis) {
        Eye[] eyes = previewEyes(x, y, millis);
        drawEye(Face.CALM, eyes[0], true);
        drawEye(Face.CALM, eyes[1], false);
    }

    static Eye[] previewEyes(float x, float y, long millis) {
        Eye[] eyes = new Eye[2];
        Face face = Face.CALM;
        float phase = (millis % 4300L) / (float)Face.BLINK_MILLIS;
        float blink = phase < 1 ? Face.BLINK_DEPTH * (float)Math.sin(phase * Math.PI) : 0;
        for (int i = 0; i < 2; i++) {
            Clip.Rect eye = face.eye(i == 0);
            Clip.Rect pupil = Clip.pupil(eye, 45 * x, -90 * y, face.pupilW(), face.pupilH());
            eyes[i] = new Eye(eye, pupil, 6 + blink, 0, 4, 0);
        }
        return eyes;
    }

    static Eye[] frame(Face face, Eyes eye2, float blink, float[] goals2L, float[] goals2P) {
        Eye[] eyes = new Eye[2];
        double scale = face.spread() / 900.0;
        eye2.leadPupil(goals2L[0], goals2L[1], goals2P[0], goals2P[1], face.eyeSpeed(), face.sweep());
        eye2.leadSize(face.pupilW(), face.pupilH(), face.pupilTime());
        eye2.leadEyelid(face, face.lidTime());
        eye2.leadAntic2(face);
        eye2.leadSwim(face);

        for (int e = 0; e < 2; e++) {
            boolean left = e == 0;
            Clip.Rect eye = face.eye(left);
            float up = Math.min(100.0F, eye2.eyelidTop(left) + eye2.anticTop(left) + blink);
            float upTilt = eye2.tiltTop(left) + eye2.anticTiltTop(left);
            float down = eye2.eyelidLower(left) + eye2.anticLower(left);
            float downTilt = eye2.tiltLower(left) + eye2.anticTiltLower(left);
            double launch = scale > 0.0 ? face.flare() / scale : 0.0;
            float move2X = eye2.pupilH(left) + (eye2.swimAside2() + eye2.anticAside()) * face.sweep();
            if (face.aiming()) {
                move2X = heldDown(move2X, face);
            }

            float move2By = eye2.pupilBy(left) + (eye2.swimAloft2() + eye2.anticAloft()) * face.sweep();
            float GAP_N = eye2.anticGapN();
            float pupilSh = eye2.widthPupil() + (28.0F - eye2.widthPupil()) * GAP_N;
            float pupilIn = eye2.heightPupil() + (293.0F - eye2.heightPupil()) * GAP_N;
            float width = 1.0F + 0.35F * eye2.anticWidth();
            pupilSh *= width;
            pupilIn *= width;
            Clip.Rect pupil = Clip.pupil(eye, move2X, move2By, pupilSh, pupilIn, launch * face.reach(), left);
            eyes[e] = new Eye(eye, pupil, up, upTilt, down, downTilt);
        }
        return eyes;
    }

    static void laser(Line line, Clip.Rect eye, Clip.Rect pupil, double scale, float lift, float z, float sweep, boolean left) {
        double aside = sweep > 0.0F ? (pupil.midX() - eye.midX()) / sweep : 0.0;
        double upward = sweep > 0.0F ? (eye.midY() - pupil.midY()) / sweep : 0.0;
        double a = Math.toRadians(aside);
        double b = Math.toRadians(upward);
        float dx = (float)(Math.sin(a) * Math.cos(b));
        float dy = (float)(-Math.sin(b));
        float dz = (float)(-Math.cos(a) * Math.cos(b));
        float x0 = (float)((pupil.midX() - 450.0) * scale);
        float y0 = (float)((pupil.midY() - 210.0) * scale) + -4.0F - lift;
        int r = left ? 255 : 64;
        int g = left ? 64 : 255;
        line.emit(x0 / 16, y0 / 16, z / 16, r, g, dx, dy, dz);
        line.emit((x0 + dx * 640) / 16, (y0 + dy * 640) / 16, (z + dz * 640) / 16, r, g, dx, dy, dz);
    }

    void drawEye(Face face, Eye data, boolean left) {
        double scale = face.spread() / 900.0;
        int light = 15728880;
        Clip.Rect eye = data.bounds, pupil = data.pupil;
        float up = data.up, upTilt = data.upTilt, down = data.down, downTilt = data.downTilt;
        double launch = scale > 0.0 ? face.flare() / scale : 0.0;
        List<Clip.Point> window = Clip.window(eye, up, upTilt, down, downTilt);
        double stock = eye.h() * 0.5 / 100.0;
        List<Clip.Point> windowPupil = forPupil(window, Clip.window(eye, up - 0.5F, upTilt, down - 0.5F, downTilt), stock);
        if (window.size() >= 3) {
            float back = -4.0F - face.ahead();
            float z = back - face.thick();
            float zLedge = z - face.bump();
            this.fan(window, eye, 0.0F, 0.0F, 176.0F, 252.0F, scale, face.lift(), z, light);
            double edgeTrim = left ? eye.x() : eye.right();
            List<Clip.Point> wing = List.of();
            List<Clip.Point> wingPupil = List.of();
            if (launch > 0.0 && face.flareH() > 0.0F) {
                Clip.Rect fromTheSide = new Clip.Rect(left ? edgeTrim - launch : edgeTrim, eye.midY() - face.flareH() / 2.0F, launch, face.flareH());
                wing = Clip.window(fromTheSide, eye, up, upTilt, down, downTilt);
                wingPupil = forPupil(wing, Clip.window(fromTheSide, eye, up - 0.5F, upTilt, down - 0.5F, downTilt), stock);
            }

            Stair stair = wing.size() >= 3
                ? new Stair(edgeTrim, eye.midY() - face.flareH() / 2.0F, eye.midY() + face.flareH() / 2.0F, face.rimWhole())
                : null;
            if (face.thick() > 0.0F) {
                this.rim(window,
                    eye,
                    0.0F,
                    0.0F,
                    176.0F,
                    252.0F,
                    scale,
                    face.lift(),
                    z,
                    back,
                    light,
                    pupil,
                    face.rimPupil(),
                    z - 0.1F,
                    stair
                );
            }

            if (wing.size() >= 3) {
                this.fan(wing, eye, 0.0F, 0.0F, 176.0F, 252.0F, scale, face.lift(), z, light);
                this.rim(wing,
                    eye,
                    0.0F,
                    0.0F,
                    176.0F,
                    252.0F,
                    scale,
                    face.lift(),
                    z,
                    back,
                    light,
                    edgeTrim,
                    pupil,
                    face.rimPupil(),
                    z - 0.1F,
                    null
                );
            }

            double top = eye.midY() - face.band() / 2.0F;
            double lower = eye.midY() + face.band() / 2.0F;
            Clip.Rect lens = new Clip.Rect(
                pupil.x() - face.lensPad(), pupil.y() - face.lensPad(), pupil.w() + 2.0F * face.lensPad(), pupil.h() + 2.0F * face.lensPad()
            );
            boolean lift = face.bump() > 0.0F;
            List<Clip.Point> ledgeStep = List.of();
            List<Clip.Point> ledgeStepOnPrepFlight = List.of();
            if (lift && face.lensPupil()) {
                ledgeStep = Clip.inside(window, lens);
                ledgeStepOnPrepFlight = Clip.inside(wing, lens);
            } else if (lift && face.band() > 0.0F) {
                ledgeStep = Clip.strip(window, top, lower);
            }

            this.lifts(ledgeStep, eye, scale, face.lift(), zLedge, z, light, pupil, face.rimPupil(), zLedge - 0.1F);
            this.lifts(ledgeStepOnPrepFlight, eye, scale, face.lift(), zLedge, z, light, pupil, face.rimPupil(), zLedge - 0.1F);
            if (face.lensPupil() && lift) {
                this.pupilOnPrep(Clip.inside(windowPupil, pupil), pupil, scale, face.lift(), zLedge - 0.1F, light);
                this.pupilOnPrep(Clip.inside(wingPupil, pupil), pupil, scale, face.lift(), zLedge - 0.1F, light);
                this.shine2(windowPupil, wingPupil, pupil, face, scale, zLedge - 0.1F - 0.05F, light);
            } else {
                this.pupilOnPrep(Clip.inside(wingPupil, pupil), pupil, scale, face.lift(), z - 0.1F, light);
                List<Clip.Point> seen = Clip.inside(windowPupil, pupil);
                if (seen.size() >= 3) {
                    if (ledgeStep.isEmpty()) {
                        this.fan(seen, pupil, 176.0F, 0.0F, 80.0F, 80.0F, scale, face.lift(), z - 0.1F, light);
                        this.shine2(windowPupil, wingPupil, pupil, face, scale, z - 0.1F - 0.05F, light);
                    } else {
                        this.pupilOnPrep(Clip.strip(seen, top, lower), pupil, scale, face.lift(), zLedge - 0.1F, light);
                        this.pupilOnPrep(Clip.above(seen, top), pupil, scale, face.lift(), z - 0.1F, light);
                        this.pupilOnPrep(Clip.below(seen, lower), pupil, scale, face.lift(), z - 0.1F, light);
                        this.shine2(windowPupil, wingPupil, pupil, face, scale, zLedge - 0.1F - 0.05F, light);
                    }
                }
            }
        }

    }

    private static List<Clip.Point> forPupil(List<Clip.Point> strict, List<Clip.Point> free, double stock) {
        if (strict.size() >= 3 && free.size() >= 3) {
            double top = Double.MAX_VALUE;
            double lower = -Double.MAX_VALUE;

            for (Clip.Point tr : strict) {
                top = Math.min(top, tr.y());
                lower = Math.max(lower, tr.y());
            }

            List<Clip.Point> out = Clip.below(free, top - stock);
            out = Clip.above(out, lower + stock);
            return out.size() < 3 ? strict : out;
        } else {
            return strict;
        }
    }

    private static double sizeShine(double widthPupil, double heightPupil, Face faceSkin) {
        double share2 = (widthPupil - faceSkin.glintFrom()) / 40.0;
        if (!(share2 <= 0.0) && !(faceSkin.glintSize() <= 0.0F)) {
            double size = widthPupil * faceSkin.glintSize() / 100.0 * Math.min(1.0, share2);
            return Math.min(size, Math.min(widthPupil, heightPupil) * 0.8);
        } else {
            return 0.0;
        }
    }

    private static Clip.Rect shine(Clip.Rect pupil, double size, Face faceSkin, boolean far) {
        double aside = faceSkin.glintX() * (far ? -1 : 1);
        double upward = faceSkin.glintY() * (far ? -1 : 1);
        double withX = pupil.midX() + aside * (pupil.w() - size) / 2.0;
        double withY = pupil.midY() + upward * (pupil.h() - size) / 2.0;
        return new Clip.Rect(withX - size / 2.0, withY - size / 2.0, size, size);
    }

    private void shine2(
        List<Clip.Point> window, List<Clip.Point> wing, Clip.Rect pupil, Face faceSkin, double scale, float z, int light
    ) {
        double size = sizeShine(pupil.w(), pupil.h(), faceSkin);
        if (!(size <= 0.0)) {
            double[] size2 = faceSkin.glintSecond() > 0.0F ? new double[]{size, size * faceSkin.glintSecond() / 100.0} : new double[]{size};

            for (int i = 0; i < size2.length; i++) {
                if (!(size2[i] <= 0.0)) {
                    Clip.Rect where = shine(pupil, size2[i], faceSkin, i == 1);
                    this.fan(Clip.inside(window, where), where, 176.0F, 80.0F, 40.0F, 40.0F, scale, faceSkin.lift(), z, light);
                    this.fan(Clip.inside(wing, where), where, 176.0F, 80.0F, 40.0F, 40.0F, scale, faceSkin.lift(), z, light);
                }
            }
        }
    }

    private void fan(
        List<Clip.Point> poly,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float z,
        int light
    ) {
        for (int i = 2; i < poly.size(); i++) {
            this.put(poly.get(0), from, u0, v0, uw, vh, scale, lift, z, light);
            this.put(poly.get(i - 1), from, u0, v0, uw, vh, scale, lift, z, light);
            this.put(poly.get(i), from, u0, v0, uw, vh, scale, lift, z, light);
            this.put(poly.get(i), from, u0, v0, uw, vh, scale, lift, z, light);
        }
    }

    static float heldDown(float aside, Face face) {
        float bound = face.pupilReach() * face.sweep();
        return Math.max(-bound, Math.min(bound, aside));
    }

    private static double bend(double what, double offFrom, double to) {
        if (what < offFrom) {
            return offFrom + (offFrom - what) * 0.05;
        } else {
            return what > to ? to - (what - to) * 0.05 : what;
        }
    }

    private void lifts(
        List<Clip.Point> piece3,
        Clip.Rect eye,
        double scale,
        float lift,
        float top,
        float lower,
        int light,
        Clip.Rect pupil,
        boolean pupilThatSame,
        float beforePupil
    ) {
        if (piece3.size() >= 3) {
            this.fan(piece3, eye, 0.0F, 0.0F, 176.0F, 252.0F, scale, lift, top, light);
            this.rim(piece3, eye, 0.0F, 0.0F, 176.0F, 252.0F, scale, lift, top, lower, light, pupil, pupilThatSame, beforePupil, null);
        }
    }

    private void pupilOnPrep(List<Clip.Point> piece3, Clip.Rect pupil, double scale, float lift, float z, int light) {
        if (piece3.size() >= 3) {
            this.fan(piece3, pupil, 176.0F, 0.0F, 80.0F, 80.0F, scale, lift, z, light);
        }
    }

    private void rim(
        List<Clip.Point> poly,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float front,
        float back,
        int light,
        Clip.Rect pupil,
        boolean pupilThatSame,
        float beforePupil,
        Stair stair
    ) {
        this.rim(poly, from, u0, v0, uw, vh, scale, lift, front, back, light, Double.NaN, pupil, pupilThatSame, beforePupil, stair);
    }

    private void rim(
        List<Clip.Point> poly,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float front,
        float back,
        int light,
        double skip,
        Clip.Rect pupil,
        boolean pupilThatSame,
        float beforePupil,
        Stair stair
    ) {
        for (int i = 0; i < poly.size(); i++) {
            Clip.Point a = poly.get(i);
            Clip.Point b = poly.get((i + 1) % poly.size());
            double dx = b.x() - a.x();
            double dy = b.y() - a.y();
            double length = Math.hypot(dx, dy);
            if (!(length < 1.0E-6) && (Double.isNaN(skip) || !(Math.abs(a.x() - skip) < 1.0E-6) || !(Math.abs(b.x() - skip) < 1.0E-6))) {
                float nx = (float)(dy / length);
                float ny = (float)(-dx / length);
                if (stair != null && Math.abs(a.x() - stair.edgeTrim()) < 1.0E-6 && Math.abs(b.x() - stair.edgeTrim()) < 1.0E-6) {
                    this.step(a, b, stair, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny, pupil, pupilThatSame, beforePupil
                    );
                } else {
                    double[] piece3 = pupilThatSame && pupil != null ? Clip.onSegment(a, b, pupil) : null;
                    if (piece3 == null) {
                        this.wall(a, b, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                    } else {
                        Clip.Point with0 = Clip.along(a, b, piece3[0]);
                        Clip.Point with1 = Clip.along(a, b, piece3[1]);
                        if (piece3[0] > 1.0E-6) {
                            this.wall(a, with0, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                        }

                        this.wall(with0, with1, pupil, 176.0F, 0.0F, 80.0F, 80.0F, scale, lift, beforePupil, back, light, nx, ny);
                        if (piece3[1] < 0.999999) {
                            this.wall(with1, b, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                        }
                    }
                }
            }
        }
    }

    private void step(
        Clip.Point a,
        Clip.Point b,
        Stair with,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float front,
        float back,
        int light,
        float nx,
        float ny,
        Clip.Rect pupil,
        boolean pupilThatSame,
        float beforePupil
    ) {
        double[] stripe = Clip.band(a, b, with.top(), with.lower());

        for (double[] edge : new double[][]{{0.0, stripe[0]}, {stripe[1], 1.0}}) {
            if (!(edge[1] - edge[0] < 1.0E-6)) {
                Clip.Point p0 = Clip.along(a, b, edge[0]);
                Clip.Point p1 = Clip.along(a, b, edge[1]);
                double[] covered = pupilThatSame && pupil != null ? Clip.onSegment(p0, p1, pupil) : null;
                if (covered == null) {
                    this.wall(p0, p1, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                } else if (with.goals()) {
                    if (Clip.wholeOn(p0, p1, pupil)) {
                        this.wall(p0, p1, pupil, 176.0F, 0.0F, 80.0F, 80.0F, scale, lift, beforePupil, back, light, nx, ny);
                    } else {
                        this.wall(p0, p1, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                    }
                } else {
                    Clip.Point with0 = Clip.along(p0, p1, covered[0]);
                    Clip.Point with1 = Clip.along(p0, p1, covered[1]);
                    if (covered[0] > 1.0E-6) {
                        this.wall(p0, with0, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                    }

                    this.wall(with0, with1, pupil, 176.0F, 0.0F, 80.0F, 80.0F, scale, lift, beforePupil, back, light, nx, ny);
                    if (covered[1] < 0.999999) {
                        this.wall(with1, p1, from, u0, v0, uw, vh, scale, lift, front, back, light, nx, ny);
                    }
                }
            }
        }
    }

    private void wall(
        Clip.Point a,
        Clip.Point b,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float front,
        float back,
        int light,
        float nx,
        float ny
    ) {
        if (!(Math.hypot(b.x() - a.x(), b.y() - a.y()) < 1.0E-6)) {
            double inDeeper = 0.04 * Math.min(from.w(), from.h());
            Clip.Point aDeeper = new Clip.Point(a.x() - nx * inDeeper, a.y() - ny * inDeeper);
            Clip.Point bDeeper = new Clip.Point(b.x() - nx * inDeeper, b.y() - ny * inDeeper);
            this.put(a, a, from, u0, v0, uw, vh, scale, lift, front, light, nx, ny, 0.0F);
            this.put(b, b, from, u0, v0, uw, vh, scale, lift, front, light, nx, ny, 0.0F);
            this.put(b, bDeeper, from, u0, v0, uw, vh, scale, lift, back, light, nx, ny, 0.0F);
            this.put(a, aDeeper, from, u0, v0, uw, vh, scale, lift, back, light, nx, ny, 0.0F);
        }
    }

    private void put(
        Clip.Point point,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float z,
        int light
    ) {
        this.put(point, point, from, u0, v0, uw, vh, scale, lift, z, light, 0.0F, 0.0F, -1.0F);
    }

    private void put(
        Clip.Point place3,
        Clip.Point fromWhere,
        Clip.Rect from,
        float u0,
        float v0,
        float uw,
        float vh,
        double scale,
        float lift,
        float z,
        int light,
        float nx,
        float ny,
        float nz
    ) {
        float x = (float)((place3.x() - 450.0) * scale);
        float y = (float)((place3.y() - 210.0) * scale) + -4.0F - lift;
        double ux = bend(fromWhere.x(), from.x(), from.right());
        double uy = bend(fromWhere.y(), from.y(), from.bottom());
        float u = (u0 + (float)((ux - from.x()) / from.w()) * uw) / 256.0F;
        float v = (v0 + (float)((uy - from.y()) / from.h()) * vh) / 256.0F;
        vertices.emit(x / 16, y / 16, z / 16, u, v, light, nx, ny, nz);
    }

    @ClientOnly
    private record Stair(double edgeTrim, double top, double lower, boolean goals) {
    }
}
