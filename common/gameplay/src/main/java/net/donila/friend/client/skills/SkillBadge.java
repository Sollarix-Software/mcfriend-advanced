package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.client.skills.SkillHub.Place;
import java.util.List;

/** Branch badge movement, level transitions, gaze, particles and draw order. */
@ClientOnly
abstract class SkillBadge {
    private static final double WIGGLE_TURNS = Math.toRadians(6);
    private final SkillHub hub;
    private final SkillArt art;
    private final SkillsScreen screen;
    private final double iconDx, iconDy;

    SkillBadge(SkillsScreen screen, SkillHub hub, SkillArt art, double iconDx, double iconDy) {
        this.screen = screen;
        this.hub = hub;
        this.art = art;
        this.iconDx = iconDx;
        this.iconDy = iconDy;
    }

    abstract void push();
    abstract void pop();
    abstract void move(float x, float y);
    abstract void rotate(float angle);
    abstract void scale(float factor);
    abstract void quad(SkillArt.Texture texture, float x, float y, float x1, float y1, float r, float g,
                       float b, float alpha, boolean stack);
    abstract void shine(SkillHover h, SkillBranches.Tier tier, int index, float x, float y, float x1, float y1, long now);
    abstract boolean swordClip(Place m, SkillHover h, SkillBranches.Tier tier, int index, boolean above, long now);
    abstract void effectClip(Place m, SkillHover h, long now);
    abstract void turns(SkillArt.Texture tr, double x, double y, double z, double angle, double ox, double oy,
                        float r, float g, float b, float alpha);

    final void iconOnPrepPlace(Place m, long now, double[] mouse) {
        SkillBranches.Branch in = m.branch();
        SkillHover h = this.hub.aim.get(in.id());
        boolean above = this.hub.above.get(in.id());
        int tier = h.saw();
        SkillBranches.Tier with = in.step().get(tier - 1);
        double f = h.f(above);
        SkillHover.LevelUp pov = h.pov;
        long tP = pov == null ? 2305843009213693951L : now - pov.t0;
        if (h.fight && this.hub.clip != null && pov == null && this.swordClip(m, h, with, tier, above, now)) {
            this.shardAndFlash(m, h, now);
        } else {
            boolean CRACKLE = pov != null && tP < 690L;
            double appear = pov != null && !CRACKLE ? Math.min(1.0, (tP - 690L) / 420.0) : 1.0;
            boolean muzzlePov = h.muzzle && pov != null && (CRACKLE || appear < 1.0);
            double scale = muzzlePov
                ? (CRACKLE ? 1.0 : 1.0 - 0.25 * Math.pow(1.0 - appear, 3.0) + 0.3 * Math.sin(Math.PI * appear) * (1.0 - appear))
                : (appear < 1.0 ? Math.max(0.0, SkillHover.withFlight(appear)) : 1.0);
            double SHIVER = CRACKLE ? 1.6 * tP / 690.0 : 0.0;
            double eyelidPov = !muzzlePov ? 0.0 : (CRACKLE ? 0.6 * SkillHover.smooth(tP / 690.0) : (appear < 0.3 ? 1.0 : 0.0));
            double sx0 = with.dx();
            double sy0 = with.dy();
            if (muzzlePov && !CRACKLE) {
                SkillBranches.Tier was = in.step().get(pov.old - 1);
                double q = SkillHover.smooth(appear);
                sx0 = was.dx() + (sx0 - was.dx()) * q;
                sy0 = was.dy() + (sy0 - was.dy()) * q;
            }

            double sx = SHIVER > 0.0 ? sx0 + SkillSounds.rand(-SHIVER, SHIVER) : sx0;
            double sy = SHIVER > 0.0 ? sy0 + SkillSounds.rand(-SHIVER, SHIVER) : sy0;
            double pr = h.drag(above, now);
            double bt = h.beat(above, now);
            double kk = (1.0 + h.n2.drag() * pr) * (1.0 + 0.16 * bt);
            double cx = m.x() + sx;
            double cy = m.y() + sy - 1.5 * f + 1.5 * pr;
            double z = 32.0 * (1.0 + 0.3F * f) * scale * kk;
            double zTr = 32.0 * (1.0 + 0.1 * f) * scale;
            double shift = 2.0 + 2.0 * f;
            double sec = now / 1000.0 * h.n2.speedWiggle();
            double STRENGTH = h.n2.strengthWiggle() * f;
            double wx = 1.2F * STRENGTH * SkillHover.noise(sec, 1.37);
            double wy = 1.2F * STRENGTH * SkillHover.noise(sec, 2.71);
            double dt = h.iconWas == Long.MIN_VALUE ? 0.0 : Math.min(100L, now - h.iconWas);
            h.iconWas = now;
            h.cornerPickaxe = above ? h.cornerHit(now) : h.cornerPickaxe * Math.pow(0.8, dt * 60.0 / 1000.0);
            double wr = WIGGLE_TURNS * STRENGTH * SkillHover.noise(sec, 5.19) + h.cornerPickaxe;
            double r2 = 1.0 + 0.3F * f;
            double ox = !h.hit && !h.fight ? 0.0 : -10.0 * r2;
            double oy = !h.hit && !h.fight ? 0.0 : 13.0 * r2;
            boolean smooth = f > 0.001 || Math.abs(h.cornerPickaxe) > 0.001 || bt > 0.001 || pov != null;
            SkillArt.Texture tr;
            SkillArt.Texture so;
            SkillArt.Texture shadow;
            if (CRACKLE && !muzzlePov) {
                SkillBranches.Tier was = in.step().get(pov.old - 1);
                SkillArt.Picture OLD = screen.pictureIcon(was, pov.old);
                tr = so = screen.cracksIcon(in.id(), in.id() + pov.old, OLD, SkillsScreen.stageCracks(tP));
                shadow = screen.iconLarge(in.id() + pov.old, OLD);
            } else if (h.muzzle) {
                int faceSkin = muzzlePov ? 1 : tier;
                double eyelid = Math.max(h.aliveMuzzle(above, mouse[0], mouse[1], m.x() + this.iconDx + sx, m.y() + this.iconDy + sy, f, now), eyelidPov);
                boolean alive = eyelid != 0.0 || h.mzr[0][0] != 0.0 || h.mzr[0][1] != 0.0 || h.mzr[1][0] != 0.0 || h.mzr[1][1] != 0.0;
                if (alive && hub.aliveMuzzle(this.art, faceSkin, h.mzr, eyelid)) {
                    tr = this.hub.aliveTr;
                    so = this.hub.aliveToward;
                } else {
                    tr = screen.iconAlongPoint("borya" + faceSkin, screen.muzzle(faceSkin, false));
                    so = screen.iconLarge("borya" + faceSkin, screen.muzzle(faceSkin, false));
                }

                shadow = screen.iconLarge("borya" + faceSkin, screen.muzzle(faceSkin, false));
            } else {
                boolean darker = SkillSelection.darker(h);
                String key = in.id() + tier + (darker ? "|тёмный" : "");
                SkillArt.Picture toward = darker ? screen.darkerIcon(with, tier) : screen.pictureIcon(with, tier);
                tr = screen.iconAlongPoint(key, toward);
                so = shadow = screen.iconLarge(key, toward);
            }

            if (tr != null && so != null && shadow != null) {
                if (!smooth) {
                    float X = screen.alongPoint(cx);
                    float Y = screen.alongPoint(cy);
                    float XTr = screen.alongPoint(m.x() + sx + 2.0);
                    float YTr = screen.alongPoint(m.y() + sy + 2.0);
                    quad(tr, XTr - 16.0F, YTr - 16.0F, XTr + 16.0F, YTr + 16.0F, 0.0F, 0.0F, 0.0F, 0.6F, false);
                    quad(tr, X - 16.0F, Y - 16.0F, X + 16.0F, Y + 16.0F, 1.0F, 1.0F, 1.0F, 1.0F, false);
                    if (with.shine() && !SkillSelection.darker(h)) {
                        this.shine(h, with, tier, X - 16.0F, Y - 16.0F, X + 16.0F, Y + 16.0F, now);
                    }

                    this.shardAndFlash(m, h, now);
                } else {
                    float tn = (float)(0.6 - 0.15 * f);
                    this.turns(shadow,
                        m.x() + sx + wx + shift,
                        m.y() + sy + wy + shift,
                        zTr,
                        wr,
                        ox * zTr / Math.max(z, 1.0E-6),
                        oy * zTr / Math.max(z, 1.0E-6),
                        0.0F,
                        0.0F,
                        0.0F,
                        tn
                    );
                    double X = cx + wx;
                    double Y = cy + wy;
                    if (z > 0.0) {
                        this.turns(so, X, Y, z, wr, ox, oy, 1.0F, 1.0F, 1.0F, 1.0F);
                        if (muzzlePov) {
                            this.collarPromotion(h, tP, X, Y, z, wr);
                        } else if (with.shine() && !CRACKLE && !SkillSelection.darker(h)) {
                            push();
                            move((float)(X + ox), (float)(Y + oy));
                            rotate((float)wr);
                            this.shine(h,
                                with,
                                tier,
                                (float)(-z / 2.0 - ox),
                                (float)(-z / 2.0 - oy),
                                (float)(z / 2.0 - ox),
                                (float)(z / 2.0 - oy),
                                now
                            );
                            pop();
                        }
                    }

                    this.shardAndFlash(m, h, now);
                }
            }
        }
    }

    private void shardAndFlash(Place m, SkillHover h, long now) {
        if (h.pov != null && h.pov.smashed) {
            double t = now - h.pov.t0 - 690L;
            SkillArt.Texture in = screen.flared();
            if (t >= 0.0 && t < 260.0 && in != null) {
                float a = (float)(0.8 * (1.0 - t / 260.0));
                float r = 18.5F;
                quad(in, m.x() - r, m.y() - r, m.x() + r, m.y() + r, a, a, a, a, false);
            }
        }

        List<double[]> shard = h.shardFrame(now);
        SkillArt.Texture white2 = shard.isEmpty() ? null : screen.white2();

        for (double[] o : shard) {
            float a = (float)o[2];
            int c = (int)((long)o[3]);
            float x = screen.alongPoint(m.x() + o[0]);
            float y = screen.alongPoint(m.y() + o[1]);
            quad(white2, x, y, x + 2.0F, y + 2.0F, (c >> 16 & 0xFF) / 255.0F * a, (c >> 8 & 0xFF) / 255.0F * a, (c & 255) / 255.0F * a, a, false);
        }
    }

    private void collarPromotion(SkillHover h, long tP, double X, double Y, double z, double wr) {
        SkillHover.LevelUp p = h.pov;
        double scale = 1.0;
        SkillArt.Texture tr;
        if (tP < 690L) {
            if (p.old < 2) {
                return;
            }

            tr = screen.cracksIcon("borya", "ошейник" + p.old, screen.muzzle(p.old, true), SkillsScreen.stageCracks(tP));
        } else {
            tr = screen.collar(p.in);
            scale = Math.max(0.0, SkillHover.withFlight(Math.min(1.0, (tP - 690L) / 420.0)));
        }

        if (tr != null) {
            double ox = 0.0 * z;
            double oy = 0.359375 * z;
            push();
            move((float)X, (float)Y);
            rotate((float)wr);
            move((float)ox, (float)oy);
            scale((float)scale);
            quad(tr,
                (float)(-z / 2.0 - ox),
                (float)(-z / 2.0 - oy),
                (float)(z / 2.0 - ox),
                (float)(z / 2.0 - oy),
                1.0F,
                1.0F,
                1.0F,
                1.0F,
                false
            );
            pop();
        }
    }

    final void particle(Place m, long now) {
        SkillHover h = this.hub.aim.get(m.branch().id());

        for (SkillHover.Visible in : h.particleFrame(now)) {
            SkillHover.Particle ch = in.ch();
            float a = (float)in.a();
            SkillArt.Texture tr = ch.cube ? screen.cube(ch.name) : screen.object(ch.name);
            float x = screen.alongPoint(m.x() + in.x() - 8.0);
            float y = screen.alongPoint(m.y() + in.y() - 8.0);
            if (tr != null) {
                quad(tr, x, y, x + 16.0F, y + 16.0F, a, a, a, a, false);
            }
        }
    }

    final void heartAndStars(Place m, long now) {
        SkillHover h = this.hub.aim.get(m.branch().id());
        List<double[]> heart = h.heartFrame(now);
        if (!heart.isEmpty()) {
            SkillArt.Texture tr = screen.particleGame("heart");

            for (double[] with : heart) {
                float a = (float)with[2];
                float x = screen.alongPoint(m.x() + with[0] - 4.0);
                float y = screen.alongPoint(m.y() + with[1] - 4.0);
                if (tr != null) {
                    quad(tr, x, y, x + 8.0F, y + 8.0F, a, a, a, a, false);
                }
            }
        }

        if (h.fight && this.hub.clip != null && h.clipBegan != Long.MIN_VALUE && h.effectFrame != now) {
            this.effectClip(m, h, now);
        }

        List<double[]> star = h.starFrame(now);
        if (!star.isEmpty()) {
            SkillArt.Texture tr = screen.particleGame("critical_hit");

            for (double[] z2 : star) {
                float a = (float)z2[2];
                float x = screen.alongPoint(m.x() + z2[0] - 4.0);
                float y = screen.alongPoint(m.y() + z2[1] - 4.0);
                if (tr != null) {
                    quad(tr, x, y, x + 8.0F, y + 8.0F, a, a, a, a, false);
                }
            }
        }
    }
}
