package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.face.Eyes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

@ClientOnly
final class SkillHub {
    final Map<String, double[]> shift = new HashMap<>();
    final Map<String, SkillHover> aim = new LinkedHashMap<>();
    final Map<String, Boolean> above = new HashMap<>();
    final Map<String, long[]> shake = new HashMap<>();
    final Map<String, Boolean> aboveLocked = new HashMap<>();
    SkillOpening appeared;
    SkillUpgrades promotion;
    SkillArt.Texture aliveTr;
    SkillArt.Texture aliveToward;
    String aliveKey;
    SkillClip clip;

    record Place(SkillBranches.Branch branch, int x, int y) {
    }

    record Arrangement(double K, int cx, int footY, List<Place> place2) {
    }

    void init(SkillsScreen screen, SkillClip clip, ObjIntConsumer<String> notifyServer) {
        this.clip = clip;
        for (SkillBranches.Branch in : SkillBranches.ALL) {
            aim.put(in.id(), new SkillHover(in));
        }
        promotion = new SkillUpgrades(aim.values(), notifyServer);
        appeared = new SkillOpening(SkillBranches.ALL);
        stockUp(screen);
    }

    static int scale(int width, int height) {
        int s = 1;
        while (width / (s + 1) >= 420 && height / (s + 1) >= 300) s++;
        return s;
    }

    static Arrangement arrangement(int width, int height) {
        double yT = 46.0;
        double yB = height - 63;
        double cx = Math.floor(width / 2.0);
        double cy = (yT + yB) / 2.0;
        double ry = Math.min((yB - yT) / 2.0, cx - 58.0);
        double rx = ry;
        double withTop = cy - ry + 15.0 + 16.0;
        double fromBelow = cy + ry - 15.0 - 8.0;
        double K = Math.max(1.5, Math.min((fromBelow - withTop) / 33.0, (rx * Math.sin(Math.PI / 3) - 15.0 - 12.0) / 7.0));
        int footY = (int)Math.round((withTop + fromBelow) / 2.0 + 16.0 * K);
        List<Place> place2 = new ArrayList<>();

        for (SkillBranches.Branch in : SkillBranches.ALL) {
            double a = Math.toRadians(in.corner2());
            place2.add(new Place(in, (int)Math.round(cx + rx * Math.sin(a)), (int)Math.round(cy - ry * Math.cos(a))));
        }

        return new Arrangement(K, (int)cx, footY, place2);
    }

    double frame(SkillsScreen screen, Arrangement L, long now, double[] mouse, SkillGaze gaze,
                 Eyes.Doll doll, boolean behind, ToIntFunction<String> width, Runnable lockedSound) {
        this.appeared.frame(now);
        double growthBorya = this.appeared.borya(now);

        for (Place m : L.place2()) {
            this.shift.put(m.branch().id(), this.appeared.mug(m.branch().id(), now, m.x(), m.y(), L.cx(), L.footY(), L.K() * growthBorya, gaze.body()));
        }

        if (!behind) {
            this.promotion.frame(now, screen::oldIcon);
        }

        this.lockFear(now);

        for (Place m : L.place2()) {
            SkillHover h = this.aim.get(m.branch().id());
            boolean above = hit(m, mouse, width);
            if (SkillOverview.locked(m.branch().id())) {
                if (above && !Boolean.TRUE.equals(this.aboveLocked.get(m.branch().id()))) {
                    h.twitch = now;
                    lockedSound.run();
                }

                this.aboveLocked.put(m.branch().id(), above);
                above = false;
            }

            this.above.put(m.branch().id(), above);
            h.frame(above, now, this.clip);
        }

        gaze.frame(now, mouse[0], mouse[1], L.cx(), L.footY(), L.K(), this.aim.values(), doll);
        return growthBorya;
    }

    private void stockUp(SkillsScreen screen) {
        for (SkillBranches.Branch in : SkillBranches.ALL) {
            for (int tier = SkillTiers.show2(in.id()); tier <= SkillTiers.tier(in.id()); tier++) {
                SkillBranches.Tier with = in.step().get(tier - 1);
                String key = in.id() + tier;
                SkillArt.Picture toward = screen.pictureIcon(with, tier);
                screen.iconAlongPoint(key, toward);
                screen.iconLarge(key, toward);

                for (SkillBranches.Share d3 : with.loot()) {
                    if (!d3.what().equals("шерсть")) {
                        screen.object(d3.what());
                    }
                }

                if (in.id().equals("borya") && tier >= 2) {
                    screen.collar(tier);
                }
            }
        }

        if (SkillTiers.tier("borya") > SkillTiers.show2("borya")) {
            screen.iconLarge("borya1", screen.muzzle(1, false));
        }

        for (int i = 0; i < 10; i++) {
            screen.stage(i);
        }

        screen.white2();
        screen.flared();
        screen.object("poisonous_potato");

        for (String WOOL : new String[]{"white_wool", "light_gray_wool", "gray_wool", "black_wool", "brown_wool", "pink_wool"}) {
            screen.cube(WOOL);
        }

        if (clip != null) {
            for (int i = 0; i < clip.frame; i++) {
                if (clip.effect[i]) {
                    screen.slash(i);
                }
            }
        }

        screen.particleGame("heart");
        screen.particleGame("critical_hit");
    }

    boolean aliveMuzzle(SkillArt art, int tier, double[][] zr, double eyelid) {
        String key = BoryaFace.key(tier, zr, eyelid);
        if (!key.equals(this.aliveKey)) {
            SkillArt.Picture hide = art.picture2(McFriend.id("textures/entity/borya2.png"));
            if (hide == null) {
                return false;
            }

            SkillArt.Picture toward = new SkillArt.Picture(64, 64, BoryaFace.sketch(hide.p(), hide.w(), tier, zr, eyelid, false));
            if (this.aliveTr == null) {
                this.aliveTr = art.newName(toward, 1, 0, false);
                this.aliveToward = art.newName(toward, 2, 8, true);
            } else {
                art.flood(this.aliveTr, toward, 1, 0, false);
                art.flood(this.aliveToward, toward, 2, 8, true);
            }

            this.aliveKey = key;
        }

        return true;
    }

    boolean hit(Place m, double[] mouse, ToIntFunction<String> width) {
        return !hidden(m) && SkillSelection.aboveBranch(aim.get(m.branch().id()), m.x(), m.y(),
            width.applyAsInt(m.branch().name()), mouse[0], mouse[1]);
    }

    boolean hidden(Place m) {
        double[] d3 = this.shift.get(m.branch().id());
        return d3 == null || d3[2] != 0.0;
    }

    private void lockFear(long now) {
        SkillHover h = this.aim.get("fight");
        if (h != null) {
            if (!OpenSkills.fight()) {
                FightProgress.lockBroke(false);
                h.lock = SkillHover.Lock.LOCKED;
                h.broke = Long.MIN_VALUE;
            } else {
                if (h.broke != Long.MIN_VALUE && !FightProgress.lockBroke()) {
                    FightProgress.lockBroke(true);
                }

                if (FightProgress.lockBroke()) {
                    h.lock = SkillHover.Lock.NO;
                } else {
                    h.lock = SkillHover.Lock.BREAKS;
                    if (!h.self
                        && h.clipBegan == Long.MIN_VALUE
                        && !h.clipBack
                        && h.pov == null
                        && this.clip != null
                        && !this.promotion.occupied()
                        && this.appeared.gettingUp(now)) {
                        h.clipSelf(now);
                    }
                }
            }
        }
    }

    boolean breaks(SkillHover h, long now) {
        return h.fight && h.broke != Long.MIN_VALUE && now - h.broke < 900L;
    }

    static double pop(SkillHover h, long now) {
        if (h != null && h.fight && h.broke != Long.MIN_VALUE) {
            double τ = now - h.broke;
            double p = τ < 70.0
                ? 1.0 + 0.16 * (1.0 - Math.pow(1.0 - τ / 70.0, 2.0))
                : 1.0 + SkillAnimation.swingIdle((τ - 70.0) / 1000.0, 0.16, 9.0, 24.1660973353061);
            return Math.abs(p - 1.0) < 0.004 ? 1.0 : p;
        } else {
            return 1.0;
        }
    }

    static double white(SkillHover h, long now) {
        if (h != null && h.fight && h.broke != Long.MIN_VALUE) {
            double τ = now - h.broke;
            return τ < 260.0 ? 0.9 * Math.pow(1.0 - τ / 260.0, 2.0) : 0.0;
        } else {
            return 0.0;
        }
    }
}
