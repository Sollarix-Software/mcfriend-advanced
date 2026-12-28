package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.donila.friend.client.skills.SkillSelection.Point;
import net.donila.friend.client.skills.SkillHub.Place;
import net.donila.friend.client.skills.SkillHub.Arrangement;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;
import net.donila.friend.skills.BuildingProgress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/** One sequence of layers, coordinates, animations and texture updates for all GUI backends. */
@ClientOnly
abstract class SkillPainting<G, M> {
    private final SkillHub hub;
    private final SkillsScreen screen;
    private final boolean separateBlue;
    SkillArt art;

    SkillPainting(SkillsScreen screen, SkillHub hub, boolean separateBlue) {
        this.screen = screen;
        this.hub = hub;
        this.separateBlue = separateBlue;
    }

    abstract SkillArt.Picture portrait();
    abstract SkillArt.Picture vanilla(String path);
    abstract void push(G g);
    abstract void pop(G g);
    abstract void move(G g, float x, float y);
    abstract void scale(G g, float factor);
    abstract M matrix(G g);
    abstract M corner(M base, double[] vertices, double dx, double dy);
    abstract void quad(M matrix, SkillArt.Texture texture, float x0, float y0, float x1, float y1,
                       float red, float green, float blue, float alpha, boolean stack);
    abstract void multiply(G g, SkillArt.Texture texture, int x0, int y0, int x1, int y1);
    abstract void sprite(G g, String name, int x, int y, int width, int height);
    abstract void fill(G g, int x, int y, int x1, int y1, int color);
    abstract void centered(G g, String text, int x, int y, int color);
    abstract void text(G g, String text, int x, int y, int color);
    abstract int width(String text);
    abstract void flush(G g);
    abstract void beginLock(G g);
    abstract void drawLock(G g, int cx, int cy, int dx, int dy);
    abstract void shard(G g, double[] o, double timeOffset);
    abstract void opacity(float alpha);
    abstract SkillBadge badge(G g, Place m);

    final void clear() {
        shine2.clear();
        cracks.clear();
        cracksCircle.clear();
        cracksKey.clear();
        art = null;
    }

    final void layers(G g, Arrangement layout, double growth, long now, double[] mouse) {
        int light = (int)Math.round(46.0 * layout.K());
        sprite(g, "glow", layout.cx() - light, (int)Math.round(layout.footY() - 14 * layout.K()) - light,
                2 * light, 2 * light);
        int width = (int)Math.round(20.0 * layout.K() * growth);
        int height = Math.max(2, (int)Math.round(4.4 * layout.K() * growth));
        if (width >= 2) sprite(g, "shadow", layout.cx() - width / 2, layout.footY() - height / 2, width, height);
        for (Place m : layout.place2()) badge(g, m).particle(m, now);
        for (Place m : layout.place2()) mug(g, m, now);
        flush(g);
        for (Place m : layout.place2()) icon(g, m, now, mouse);
        for (Place m : layout.place2()) lockOnPrepMug(g, m, now);
        for (Place m : layout.place2()) badge(g, m).heartAndStars(m, now);
    }

    final void labels(G g, Arrangement layout, long now) {
        for (Place m : layout.place2()) label(g, m, now);
    }

    private static final float[] GOLD_SHINE = new float[]{1.25F, 1.05F, 0.5F};
    private static final List<List<Point>> RING_SHAPE = java.util.Arrays.asList(SkillSelection.ringShape2(0), SkillSelection.ringShape2(1), SkillSelection.ringShape2(2));
    private final Map<String, SkillArt.Picture> muzzle2 = new HashMap<>();
    double iconDx;
    double iconDy;
    private final Map<String, SkillArt.Texture> cracks = new HashMap<>();
    private final Map<String, SkillArt.Texture> cracksCircle = new HashMap<>();
    private final Map<String, String> cracksKey = new HashMap<>();
    private int[] textureShine;
    private final Map<String, boolean[]> mask = new HashMap<>();
    private final Map<String, SkillArt.Texture> shine2 = new HashMap<>();
    private final int[] pixelsShine = new int[1024];
    private int sizeShine = 128;
    private final Map<String, SkillArt.Picture> dimmer = new HashMap<>();
    private static final List<double[]> SHARD_LOCK = new ArrayList<>();
    private static final List<double[]> SPARK_LOCK = new ArrayList<>();
    private static final String[] LOCK_CELL = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};

    private void mug(G g, Place m, long now) {
        if (!this.hub.hidden(m)) {
            double[] d3 = this.hub.shift.get(m.branch().id());
            push(g);
            move(g, screen.alongPoint(m.x() + d3[0]) - m.x(), screen.alongPoint(m.y() + d3[1]) - m.y());
            this.mugOnPrepPlace(g, m, now);
            pop(g);
        }
    }

    private void mugOnPrepPlace(G g, Place m, long now) {
        SkillBranches.Branch in = m.branch();
        SkillHover h = this.hub.aim.get(in.id());
        boolean above = this.hub.above.get(in.id());
        int growth = h.growth(above);
        long[] tr = SkillSelection.shake(this.hub.shake, h, now);
        int x0 = m.x() - 24 + (int)tr[0];
        int y0 = m.y() - 24 + (int)tr[1];

        for (Point tr2 : RING_SHAPE.get(growth)) {
            int color2 = tr2.edge() ? (above ? -1 : -1728053248) : (tr2.share2() < SkillOverview.experience(in) ? 0xFF000000 | in.color2() : 1795162112);
            fill(g, x0 + tr2.x(), y0 + tr2.y(), x0 + tr2.x() + 1, y0 + tr2.y() + 1, color2);
        }

        boolean darker = SkillSelection.darker(h);
        String background = BuildingProgress.BRANCH.equals(in.id()) ? "borya" : in.id();
        String locket = background + "_" + h.saw() + "_" + growth;
        if (!darker && !this.hub.breaks(h, now)) {
            sprite(g, locket, x0, y0, 48, 48);
        } else {
            this.locketFear(g, locket, x0, y0, darker, SkillHub.pop(h, now), SkillHub.white(h, now));
        }

        if (h.pov != null && !h.pov.smashed && now - h.pov.t0 < 690L) {
            SkillArt.Texture tr3 = this.cracksCircle(in.id(), h.pov.old, growth, stageCracks(now - h.pov.t0));
            if (tr3 != null) {
                multiply(g, tr3, x0, y0, x0 + 48, y0 + 48);
            }
        }

        centered(g, in.name(), m.x(), m.y() + 15 + 7, above ? 16777045 : (darker ? 9079434 : 16777215));
        if (SkillOverview.locked(in.id()) && Boolean.TRUE.equals(this.hub.aboveLocked.get(in.id()))) {
            centered(g, Language.tr("Откроется позже"), m.x(), m.y() + 15 + 18, 11184810);
        }
    }

    private void label(G g, Place m, long now) {
        if (!this.hub.hidden(m)) {
            double[] d3 = this.hub.shift.get(m.branch().id());
            push(g);
            move(g, screen.alongPoint(m.x() + d3[0]) - m.x(), screen.alongPoint(m.y() + d3[1]) - m.y());
            this.labelOnPrepPlace(g, m, now);
            pop(g);
        }
    }

    private void labelOnPrepPlace(G g, Place m, long now) {
        SkillBranches.Branch in = m.branch();
        SkillHover h = this.hub.aim.get(in.id());
        if (!SkillOverview.locked(in.id())) {
            String ls = String.valueOf(SkillOverview.levelN(in));
            int bw = width(ls) + 5;
            int bx = m.x() + 5;
            int by = m.y() + 6;
            fill(g, bx - 1, by - 1, bx + bw + 1, by + 11, 0xFF000000 | in.color2());
            fill(g, bx, by, bx + bw, by + 10, -15987698);
            text(g, ls, bx + 3, by + 1, 8453920);
            if (SkillOverview.points(in) > 0) {
                int hop = Math.sin(now / 260.0) > 0.0 ? -1 : 0;
                sprite(g, "plus", m.x() - 4, m.y() - 15 - 13 - h.growth(this.hub.above.get(in.id())) + hop, 8, 8);
            }
        }
    }

    SkillArt.Picture pictureIcon(SkillBranches.Tier with, int tier) {
        if (!with.sprite()) {
            return vanilla("textures/item/" + with.texture2() + ".png");
        } else {
            return with.icon().startsWith("face_")
                ? this.muzzle(tier, false)
                : this.art.picture2(McFriend.id("textures/gui/sprites/skills/" + with.icon() + ".png"));
        }
    }

    SkillArt.Picture muzzle(int tier, boolean onlyCollar) {
        return this.muzzle2
            .computeIfAbsent(
                tier + (onlyCollar ? "о" : ""),
                k -> {
                    SkillArt.Picture hide = portrait();
                    return hide == null
                        ? null
                        : new SkillArt.Picture(64, 64, BoryaFace.sketch(hide.p(), hide.w(), tier, new double[2][2], 0.0, onlyCollar));
                }
            );
    }

    SkillArt.Texture iconAlongPoint(String key, SkillArt.Picture toward) {
        return toward == null ? null : this.art.texture2(key + "|т", toward, 1, 0, false);
    }

    SkillArt.Texture iconLarge(String key, SkillArt.Picture toward) {
        return toward == null ? null : this.art.texture2(key + "|к", toward, Math.max(1, 128 / toward.w()), 8, true);
    }

    private void icon(G g, Place m, long now, double[] mouse) {
        if (!this.hub.hidden(m)) {
            double[] d3 = this.hub.shift.get(m.branch().id());
            this.iconDx = d3[0];
            this.iconDy = d3[1];
            push(g);
            move(g, (float)d3[0], (float)d3[1]);
            double pop = SkillHub.pop(this.hub.aim.get(m.branch().id()), now);
            if (pop != 1.0) {
                move(g, m.x(), m.y());
                scale(g, (float)pop);
                move(g, -m.x(), -m.y());
            }

            badge(g, m).iconOnPrepPlace(m, now, mouse);
            pop(g);
        }
    }

    static int stageCracks(long tP) {
        return (int)Math.max(0.0, Math.min(9.0, Math.floor(10.0 * tP / 690.0)));
    }

    SkillArt.Picture oldIcon(SkillHover h) {
        int old = h.pov.old;
        return h.muzzle ? this.muzzle(old, true) : this.pictureIcon(h.branch.step().get(old - 1), old);
    }

    SkillArt.Texture cracksIcon(String id, String key, SkillArt.Picture icon, int stage) {
        SkillArt.Picture st = screen.stage(stage);
        if (icon != null && st != null) {
            String toward = key + "|" + stage;
            SkillArt.Texture tr = this.cracks.get(id);
            int large = Math.max(1, 128 / icon.w());
            if (tr == null) {
                tr = this.art.newName(SkillArt.cracks(icon, st), large, 8, true);
                this.cracks.put(id, tr);
            } else if (!toward.equals(this.cracksKey.get("з" + id))) {
                this.art.flood(tr, SkillArt.cracks(icon, st), large, 8, true);
            }

            this.cracksKey.put("з" + id, toward);
            return tr;
        } else {
            return null;
        }
    }

    private SkillArt.Texture cracksCircle(String id, int old, int growth, int stage) {
        SkillArt.Picture st = screen.stage(stage);
        SkillArt.Picture locket = this.art.picture2(McFriend.id("textures/gui/sprites/skills/" + id + "_" + old + "_" + growth + ".png"));
        if (st != null && locket != null) {
            String toward = old + "|" + growth + "|" + stage;
            SkillArt.Texture tr = this.cracksCircle.get(id);
            if (tr == null) {
                tr = this.art.newName(SkillArt.cracksCircle(st, locket), 1, 0, false);
                this.cracksCircle.put(id, tr);
            } else if (!toward.equals(this.cracksKey.get("к" + id))) {
                this.art.flood(tr, SkillArt.cracksCircle(st, locket), 1, 0, false);
            }

            this.cracksKey.put("к" + id, toward);
            return tr;
        } else {
            return null;
        }
    }

    final void shine(M m, SkillHover h, SkillBranches.Tier with, int tier, float x0, float y0, float x1, float y1, long now) {
        if (this.textureShine == null) {
            SkillArt.Picture tr = vanilla("textures/misc/enchanted_glint_item.png");
            if (tr == null || tr.w() != tr.h()) {
                return;
            }

            this.textureShine = SkillArt.underReadyShine(tr);
            this.sizeShine = tr.w();
        }

        String key = h.branch.id() + tier;
        boolean[] mask = this.mask.computeIfAbsent(key, k -> {
            SkillArt.Picture toward = h.muzzle ? this.muzzle(tier, true) : this.pictureIcon(with, tier);
            return toward == null ? null : SkillArt.mask32(toward);
        });
        if (mask != null) {
            SkillArt.shine(this.textureShine, this.sizeShine, mask, with.gold() ? GOLD_SHINE : null, now, this.pixelsShine);
            SkillArt.Picture frame = new SkillArt.Picture(32, 32, this.pixelsShine);
            SkillArt.Texture tr = this.shine2.get(h.branch.id());
            if (tr == null) {
                tr = this.art.newName(frame, 1, 0, false);
                this.shine2.put(h.branch.id(), tr);
            } else {
                this.art.flood(tr, frame, 1, 0, false);
            }

            quad(m, tr, x0, y0, x1, y1, 1.0F, 1.0F, 1.0F, 1.0F, true);
        }
    }

    private static double[] calmSword(Place m, SkillBranches.Tier with) {
        double x = m.x() + with.dx();
        double y = m.y() + with.dy();
        return new double[]{x - 16.0, y - 16.0, x + 16.0, y - 16.0, x - 16.0, y + 16.0};
    }

    final boolean swordClip(M base, Place m, SkillHover h, SkillBranches.Tier with, int tier, boolean above, long now) {
        SkillClip toward = this.hub.clip;
        SkillHover.SwordFrame mk = h.swordFrame(above, now, toward, m.x(), m.y(), calmSword(m, with));
        if (mk == null) {
            return false;
        }

        double[] tr = mk.tr();
        boolean darker = SkillSelection.darker(h);
        String key = h.branch.id() + tier + (darker ? "|тёмный" : "");
        SkillArt.Texture so = this.iconLarge(key, darker ? this.darkerIcon(with, tier) : this.pictureIcon(with, tier));
        if (so == null) {
            return false;
        }

        double tn = mk.tn();
        double sd = 2.0 + 2.0 * tn;
        float shadow = (float)((0.6 - 0.15 * tn) * mk.opacity());
        float p = (float)mk.opacity();
        quad(corner(base, tr, sd, sd), so, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, shadow, false);
        if (toward.under) {
            this.effectClip(base, m, h, now);
        }

        M mm = corner(base, tr, 0.0, 0.0);
        quad(mm, so, 0.0F, 0.0F, 1.0F, 1.0F, p, p, p, p, false);
        if (with.shine() && !darker) {
            this.shine(mm, h, with, tier, 0.0F, 0.0F, 1.0F, 1.0F, now);
        }

        return true;
    }

    final void effectClip(M base, Place m, SkillHover h, long now) {
        if (h.clipBegan != Long.MIN_VALUE && !h.clipBack && h.slash) {
            SkillClip toward = this.hub.clip;
            int i = h.frameClip(now, toward);
            if (i >= 0 && i < toward.frame && toward.effect[i]) {
                SkillArt.Texture tr = screen.slash(i);
                if (tr != null) {
                    quad(base, tr, m.x() + toward.ex, m.y() + toward.ey, m.x() + toward.ex + toward.ew, m.y() + toward.ey + toward.eh, 1.0F, 1.0F, 1.0F, 1.0F, false);
                }

                h.effectFrame = now;
            }
        }
    }

    private void locketFear(G g, String name, int x0, int y0, boolean darker, double pop, double white) {
        SkillArt.Picture toward = this.art.picture2(McFriend.id("textures/gui/sprites/skills/" + name + ".png"));
        if (toward != null) {
            SkillArt.Texture tr = darker
                ? this.art.texture2(name + "|тёмный", this.dimmer.computeIfAbsent(name, i2 -> SkillArt.dimmer(toward, 0.45, 0.35)), 1, 0, false)
                : this.art.texture2(name + "|т", toward, 1, 0, false);
            push(g);
            float cx = x0 + 24.0F;
            float cy = y0 + 24.0F;
            move(g, cx, cy);
            scale(g, (float)pop);
            move(g, -cx, -cy);
            quad(matrix(g), tr, x0, y0, x0 + 48, y0 + 48, 1.0F, 1.0F, 1.0F, 1.0F, false);
            if (white > 0.0) {
                SkillArt.Texture b = this.art.texture2(name + "|белый", SkillArt.white2(toward), 1, 0, false);
                float a = (float)white;
                quad(matrix(g), b, x0, y0, x0 + 48, y0 + 48, a, a, a, a, false);
            }

            pop(g);
        }
    }

    SkillArt.Picture darkerIcon(SkillBranches.Tier with, int tier) {
        SkillArt.Picture toward = this.pictureIcon(with, tier);
        return toward == null ? null : this.dimmer.computeIfAbsent("значок" + with.icon() + tier, i2 -> SkillArt.dimmer(toward, 0.45, 0.45));
    }

    private void lockOnPrepMug(G g, Place m, long now) {
        SkillHover h = this.hub.aim.get(m.branch().id());
        boolean lock = SkillSelection.darker(h);
        boolean breaks = this.hub.breaks(h, now);
        if ((lock || breaks) && !this.hub.hidden(m)) {
            double[] d3 = this.hub.shift.get(m.branch().id());
            push(g);
            move(g, screen.alongPoint(m.x() + d3[0]) - m.x(), screen.alongPoint(m.y() + d3[1]) - m.y());
            int cx = m.x();
            int cy = m.y();
            beginLock(g);
            if (lock) {
                int dx = 0;
                int dy = 0;
                if (h.twitch != Long.MIN_VALUE && now - h.twitch < 300L) {
                    double etc = now - h.twitch;
                    double a = 1.5 * (1.0 - etc / 300.0);
                    dx = (int)Math.round(a * Math.sin(etc * 0.11));
                    dy = (int)Math.round(a * 0.6 * Math.cos(etc * 0.17));
                }

                drawLock(g, cx, cy, dx, dy);
            }

            if (breaks) {
                double timeOffset = now - h.broke;
                double τ = timeOffset / 1000.0;
                opacity((float)(timeOffset < 600.0 ? 1.0 : Math.max(0.0, 1.0 - (timeOffset - 600.0) / 300.0)));

                for (double[] o : SHARD_LOCK) {
                    push(g);
                    move(g, screen.alongPoint(cx + o[2] + o[4] * τ), screen.alongPoint(cy + o[3] + o[5] * τ + 450.0 * τ * τ));
                    shard(g, o, timeOffset);
                    pop(g);
                }

                opacity(1.0F);
                SkillArt.Texture white2 = screen.white2();

                for (double[] i2 : SPARK_LOCK) {
                    if (!(timeOffset > i2[4])) {
                        double q = timeOffset / i2[4];
                        float a = (float)(q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3));
                        float x = screen.alongPoint(cx + i2[0] + i2[2] * τ);
                        float y = screen.alongPoint(cy + i2[1] + i2[3] * τ + 450.0 * τ * τ);
                        int c = (int)i2[6];
                        quad(
                            matrix(g),
                            white2,
                            x,
                            y,
                            x + (float)i2[5],
                            y + (float)i2[5],
                            (c >> 16 & 0xFF) / 255.0F * a,
                            (c >> 8 & 0xFF) / 255.0F * a,
                            (separateBlue ? c & 0xFF : c) / 255.0F * a,
                            a,
                            false
                        );
                    }
                }
            }

            pop(g);
        }
    }

    static {
        SkillAnimation.Case with = new SkillAnimation.Case(12345.0);

        for (int j = 0; j < 7; j++) {
            for (int i = 0; i < 5; i++) {
                if (LOCK_CELL[j].charAt(i) == '#') {
                    double xx = 2 * i;
                    double y = 2 * j;
                    double dx = xx + 1.0 - 5.0;
                    double dy = y + 1.0 - 7.0;
                    double len = Math.hypot(dx, dy);
                    double sk = 40.0 + 50.0 * with.next();
                    len = len == 0.0 ? 1.0 : len;
                    SHARD_LOCK.add(
                        new double[]{xx, y, xx - 5.0, y - 7.0, dx / len * sk + 25.0 + (with.next() - 0.5) * 30.0, dy / len * sk * 0.5 - 90.0 - 60.0 * with.next()}
                    );
                }
            }
        }

        int[] CV = new int[]{-1, -7859, -3168};

        for (int i = 0; i < 12; i++) {
            double by = (-200.0 + 220.0 * (i + with.next()) / 12.0) * Math.PI / 180.0;
            double sk = 55.0 + 50.0 * with.next();
            SPARK_LOCK.add(
                new double[]{
                    13.0 * Math.cos(by),
                    13.0 * Math.sin(by),
                    Math.cos(by) * sk,
                    Math.sin(by) * sk - 50.0 - 60.0 * with.next(),
                    520.0 + 240.0 * with.next(),
                    with.next() < 0.7 ? 2.0 : 1.0,
                    CV[i % 3]
                }
            );
        }
    }

    private static boolean waitRelease;
    boolean keyRelease;

    static boolean mayOpen(java.util.function.BooleanSupplier pressed) {
        if (waitRelease && !pressed.getAsBoolean()) waitRelease = false;
        return !waitRelease;
    }

    final boolean pressed(boolean matches, boolean canClose, Runnable close) {
        if (!matches) return false;
        if (keyRelease && canClose) {
            waitRelease = true;
            close.run();
        }
        return true;
    }

    final boolean occupied() {
        return hub.promotion != null && hub.promotion.occupied();
    }

    final void openMine(boolean current, java.util.function.LongSupplier clock) {
        if (!SkillsScreen.mineAtOnceNow || !current || hub.appeared == null
                || !hub.appeared.gettingUp(clock.getAsLong()) || occupied()) return;
        SkillsScreen.mineAtOnceNow = false;
        screen.openMine();
    }

    static double[] mouse(boolean background, double px, double py, int pixelsX, int pixelsY,
            int windowX, int windowY, int scale) {
        if (background) return new double[]{-10000, -10000};
        return new double[]{Math.floor(px * pixelsX / Math.max(1, windowX) / scale),
                Math.floor(py * pixelsY / Math.max(1, windowY) / scale)};
    }

    static int plaqueX(int width) { return (width - SkillPanel.PLAQUE_W) / 2; }
    static int doneY(int height) { return height - 8 - SkillPanel.PLAQUE_H; }
    static float align(double coordinate, int scale) { return (float)(Math.floor(coordinate * scale + .5) / scale); }
    static double fade(long now, long opened) {
        return opened == Long.MIN_VALUE ? 1 : SkillHover.smooth(Math.max(0, Math.min(1, (now - opened) / 300.0)));
    }

    static final class Preview {
        final float scale, left, right, top, bottom;
        Preview(Arrangement layout, double guiScale) {
            scale = (float)layout.K();
            left = (float)((layout.cx() - 13 * scale) * guiScale);
            right = (float)((layout.cx() + 13 * scale) * guiScale);
            top = (float)((layout.footY() - 37 * scale) * guiScale);
            bottom = (float)((layout.footY() + 3 * scale) * guiScale);
        }
    }

    static Preview preview(Arrangement layout, double growth, int pixels, double guiScale) {
        return layout.K() * growth * pixels < .05 ? null : new Preview(layout, guiScale);
    }

    static final class Basis {
        final double ux, uy, vx, vy;
        Basis(double[] tr) {
            ux = tr[2] - tr[0];
            uy = tr[3] - tr[1];
            vx = tr[4] - tr[0];
            vy = tr[5] - tr[1];
        }
        double width() { return Math.hypot(ux, uy); }
        double angle() { return Math.atan2(uy, ux); }
        double height() {
            double length = width();
            return length < 1E-9 ? 0 : (ux * vy - uy * vx) / length;
        }
    }

    static <T> T tierItem(SkillBranches.Tier tier, java.util.function.Function<String,T> lookup,
            java.util.function.Predicate<T> empty, java.util.function.Supplier<T> book,
            java.util.function.Consumer<T> glint) {
        T icon = tier.sprite() ? null : lookup.apply(tier.icon());
        if (icon == null || empty.test(icon)) icon = book.get();
        if (tier.shine()) glint.accept(icon);
        return icon;
    }
}
