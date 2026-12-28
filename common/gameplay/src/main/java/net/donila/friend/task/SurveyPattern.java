package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;

/** Scheduled observations, landmark priorities and turns away from obstacles. */
abstract class SurveyPattern<V> {
    abstract boolean night(BoryaEntity who);
    abstract boolean moved(BoryaEntity who);
    abstract List<Sights.Notable> scanArea(BoryaEntity who);
    abstract float wrap(float angle);
    abstract float headYaw(BoryaEntity who);
    abstract V offset(BoryaEntity who, double dx, double dy, double dz);
    abstract V view(BoryaEntity who, float tilt, float turns, double distance);
    abstract V landmarkPoint(Sights.Notable mark, double height);
    abstract double range(BoryaEntity who, Sights.Notable mark);
    abstract boolean clearAbove(BoryaEntity who, Sights.Notable mark);
    abstract boolean open(BoryaEntity who, float tilt, float turns);
    abstract double opens(BoryaEntity who, float turns);
    abstract double gazeError(BoryaEntity who);
    abstract void look(BoryaEntity who, V target, boolean direct);

    static final int RADIUS = 12;
    static final int HEIGHT = 6;
    static final int AGAIN_LOOK = 40;
    static final int NOT_OFTEN = 600;
    static final int PAUSE_OFF_FROM = 4;
    static final int PAUSE_TO = 10;
    static final int UNDER_FEET_OFF_FROM = 25;
    static final int UNDER_FEET_TO = 50;
    static final int LANDMARK_OFF_FROM = 25;
    static final int LANDMARK_TO = 70;
    static final int IN_FAR_OFF_FROM = 50;
    static final int IN_FAR_TO = 100;
    static final int SHOULDER_OFF_FROM = 20;
    static final int SHOULDER_TO = 35;
    static final float LONG = 0.08F;
    static final int SCAN_POINT_OFF_FROM = 3;
    static final int SCAN_POINT_TO = 5;
    static final int SCAN_OFF_FROM = 8;
    static final int SCAN_TO = 14;
    static final float SCAN_STEP_OFF_FROM = 6.0F;
    static final float SCAN_STEP_TO = 9.0F;
    static final float SCAN = 0.35F;
    static final float SQUINTS = 0.3F;
    static final double OPENS = 12.0;
    static final double FAR = 32.0;
    static final double UNDER_FEET_NEAREST = 2.0;
    static final double UNDER_FEET_FAR = 4.0;
    static final float EYE = 20.0F;
    static final float WIDTH = 55.0F;
    static final float NEARBY_SHARE = 0.8F;
    static final int HOLD_OFF_FROM = 40;
    static final int HOLD_TO = 100;
    static final float ASIDE_OFF_FROM = 20.0F;
    static final float ASIDE_TO = 60.0F;
    static final float ANOTHER = 15.0F;
    static final float TILT_OFF_FROM = 5.0F;
    static final float TILT_TO = 20.0F;
    static final float HIGHER = 0.3F;
    static final float LOWER = 0.3F;
    static final int TURNS_OFF_FROM = 20;
    static final int TURNS_TO = 35;
    static final double WALL = 2.0;
    static final int SIDES = 16;
    static final float CAUGHT_UP = 10.0F;
    static final int OFF_FROM_WALL_TO = 60;
    static final int LOOKED_AROUND_OFF_FROM = 400;
    static final int LOOKED_AROUND_TO = 800;
    static final int WEIGHT_LANDMARK = 5;
    static final int WEIGHT_IN_FAR = 3;
    static final int WEIGHT_UNDER_FEET = 2;
    static final int TRY_ON = 6;
    static final int LONG_AGO = 900;
    static final double NEW_THING = 2.0;
    static final double NEW_KIND = 1.5;
    V point;
    private int left;
    private String what = "";
    private boolean squints;
    private final List<V> scan = new ArrayList<>();
    private int pause;
    private int lookedAround2;
    private final Map<Long, Integer> saw = new HashMap<>();
    private final Map<Sights.Landmark, Integer> kindLast = new HashMap<>();
    private float holdAside;
    private float holdTilt;
    private int holdTo;
    private boolean lookedAround;
    private boolean began;
    private boolean turnsAway;
    private int turnsAwayWith;
    private List<Sights.Notable> landmark2 = java.util.Collections.emptyList();
    private int searchAgain;

    void tick(BoryaEntity who) {
        if (this.point != null && who.eyes().point() != this.point) {
            this.forgets(who);
        }

        if (!this.began) {
            this.began = true;
            this.holdTo = 0;
        }

        if (this.turnsAway) {
            if (!this.fromReturn(who)) {
                return;
            }

            this.turnsAway = false;
            this.holdTo = ErrandWorld.age(who) + this.between(who, 40, 100);
            this.watchedUntil(who);
            this.pause = this.between(who, 4, 10);
        }

        who.inspects2();
        if (ErrandWorld.age(who) >= this.holdTo && !this.lookedAround) {
            if (this.offFromWall(who)) {
                return;
            }

            if (!Tiredness.tired(who)) {
                this.newSides(who);
                return;
            }

            this.holdTo = ErrandWorld.age(who) + this.between(who, 40, 100);
        }

        if (this.pause > 0) {
            this.pause--;
        } else if (this.point != null && this.left > 0) {
            if (--this.left <= 0) {
                if (!this.scan.isEmpty()) {
                    this.thereTo(who, this.scan.remove(0), this.between(who, 8, 14), this.what, true);
                } else {
                    this.watchedUntil(who);
                    this.pause = this.between(who, 4, 10);
                }
            }
        } else {
            this.choice(who);
        }
    }

    void reset(BoryaEntity who) {
        if (this.point != null) {
            this.ended(who);
        }

        this.pause = 0;
        this.began = false;
        this.turnsAway = false;
        this.lookedAround = false;
    }

    String what() {
        return this.point != null && this.left > 0 ? this.what : "";
    }

    private void choice(BoryaEntity who) {
        if (Tiredness.tired(who)) {
            this.underFeet(who);
        } else {
            boolean nights = night(who);
            if (this.lookedAround2 == 0) {
                this.lookedAround2 = ErrandWorld.age(who) + this.whenLookedAround(who, nights);
            }

            if (ErrandWorld.age(who) >= this.lookedAround2) {
                this.lookedAround2 = ErrandWorld.age(who) + this.whenLookedAround(who, nights);
                this.acrossPrepShoulder(who);
            } else {
                Sights.Notable thing2 = this.landmark2(who, nights);
                double weightLandmark = thing2 == null ? 0.0 : 5.0 * this.noticed(who, thing2) * (this.longAgo(who, thing2.kind()) ? 1.5 : 1.0);
                double lot = IdleWorld.random(who).nextDouble() * (weightLandmark + 3.0 + 2.0);
                if (lot < weightLandmark) {
                    this.onPrepLandmark(who, thing2);
                } else if (!(lot < weightLandmark + 3.0) || who.enemy().alert() || !this.inFar(who)) {
                    this.underFeet(who);
                }
            }
        }
    }

    private void underFeet(BoryaEntity who) {
        float turns = this.support(who);

        for (int attempt = 0; attempt < 4; attempt++) {
            float may = this.support(who) + this.aside(who);
            if (this.opens(who, may) >= 2.0) {
                turns = may;
                break;
            }
        }

        double far = 2.0 + IdleWorld.random(who).nextDouble() * 2.0;
        double corner2 = Math.toRadians(turns);
        V whereTo = offset(who, -Math.sin(corner2) * far, 0.1, Math.cos(corner2) * far);
        this.thereTo(who, whereTo, this.length(who, 25, 50), "под ноги", true);
    }

    private boolean inFar(BoryaEntity who) {
        for (int attempt = 0; attempt < 4; attempt++) {
            float turns = this.support(who) + this.aside(who);
            float tilt = this.holdTilt - IdleWorld.random(who).nextFloat() * 4.0F;
            if (open(who, tilt, turns)) {
                int all2;
                if (IdleWorld.random(who).nextFloat() < 0.35F) {
                    int points = this.between(who, 3, 5);
                    float step2 = 6.0F + IdleWorld.random(who).nextFloat() * 3.0F;
                    if (IdleWorld.random(who).nextBoolean()) {
                        step2 = -step2;
                    }

                    float began = turns - step2 * (points - 1) / 2.0F;
                    this.scan.clear();

                    for (int i = 1; i < points; i++) {
                        this.scan.add(this.inFar(who, tilt, began + step2 * i));
                    }

                    int first = this.between(who, 8, 14);
                    this.thereTo(who, this.inFar(who, tilt, began), first, "вдаль", true);
                    all2 = first + (points - 1) * 14;
                } else {
                    all2 = this.length(who, 50, 100);
                    this.thereTo(who, view(who, tilt, turns, FAR), all2, "вдаль", true);
                }

                if (IdleWorld.random(who).nextFloat() < 0.3F) {
                    this.pinch(who, all2);
                }

                return true;
            }
        }

        return false;
    }

    private V inFar(BoryaEntity who, float tilt, float turns) {
        return view(who, tilt, turns, FAR);
    }

    private void acrossPrepShoulder(BoryaEntity who) {
        Sights.Notable behindUs = this.behindUs(who);
        if (behindUs != null) {
            int howMany = this.between(who, 20, 35) + 10;
            this.saw.put(behindUs.where().asLong(), ErrandWorld.age(who) + 600);
            this.kindLast.put(behindUs.kind(), ErrandWorld.age(who));
            this.thereTo(who, landmarkPoint(behindUs, 0.5), howMany, "через плечо " + behindUs.kind().word, false);
            this.lookedAround = true;
            if (behindUs.kind() == Sights.Landmark.WATER) {
                this.pinch(who, howMany);
            }
        } else {
            for (int attempt = 0; attempt < 4; attempt++) {
                float turns = IdleWorld.yaw(who) + 180.0F + (IdleWorld.random(who).nextFloat() * 2.0F - 1.0F) * 40.0F;
                if (!(this.opens(who, turns) < 2.0)) {
                    V whereTo = view(who, 0.0F, turns, 8.0);
                    this.thereTo(who, whereTo, this.between(who, 20, 35), "через плечо", false);
                    this.lookedAround = true;
                    return;
                }
            }

            this.underFeet(who);
        }
    }

    private Sights.Notable behindUs(BoryaEntity who) {
        this.search(who);
        List<Sights.Notable> may = new ArrayList<>();

        for (Sights.Notable thing2 : this.landmark2) {
            Integer to = this.saw.get(thing2.where().asLong());
            if ((to == null || to <= ErrandWorld.age(who)) && !(this.onPrepKind(who, thing2) > 0.15) && thing2.kind() != Sights.Landmark.LEAF) {
                may.add(thing2);
            }
        }

        for (int attempt = 0; attempt < 6 && !may.isEmpty(); attempt++) {
            Sights.Notable thing2 = may.remove(IdleWorld.random(who).nextInt(may.size()));
            if (Sights.sawCell(who, thing2.where())) {
                return thing2;
            }
        }

        return null;
    }

    private void onPrepLandmark(BoryaEntity who, Sights.Notable thing2) {
        V whereTo;
        int howMany;
        switch (thing2.kind()) {
            case WATER:
                whereTo = landmarkPoint(thing2, 0.9);
                howMany = this.length(who, 25, 50);
                break;
            case LEAF:
                whereTo = landmarkPoint(thing2, 0.0);
                howMany = this.length(who, 25, 50);
                break;
            default:
                whereTo = landmarkPoint(thing2, 0.5);
                howMany = this.length(who, 25, 70);
        }

        this.saw.put(thing2.where().asLong(), ErrandWorld.age(who) + 600);
        this.kindLast.put(thing2.kind(), ErrandWorld.age(who));
        this.thereTo(who, whereTo, howMany, thing2.kind().word, true);
        if (thing2.kind() == Sights.Landmark.WATER) {
            this.pinch(who, howMany);
        }
    }

    private Sights.Notable landmark2(BoryaEntity who, boolean nights) {
        this.search(who);
        List<Sights.Notable> may = new ArrayList<>();
        List<Double> weight = new ArrayList<>();
        double eyeHeight = who.getEyeY();

        for (Sights.Notable thing2 : this.landmark2) {
            Integer to = this.saw.get(thing2.where().asLong());
            if ((to == null || to <= ErrandWorld.age(who))
                && (thing2.kind() != Sights.Landmark.LEAF || !(thing2.where().getY() < eyeHeight + 1.0))
                && (thing2.kind() != Sights.Landmark.WATER || clearAbove(who, thing2))) {
                double far = range(who, thing2);
                may.add(thing2);
                weight.add(weight(thing2.kind(), nights) / (1.0 + far / 6.0) * this.onPrepKind(who, thing2) * (this.longAgo(who, thing2.kind()) ? 2.0 : 1.0));
            }
        }

        for (int attempt = 0; attempt < 6 && !may.isEmpty(); attempt++) {
            int i = this.atRandom(who, weight);
            Sights.Notable thing2 = may.remove(i);
            weight.remove(i);
            if (Sights.sawCell(who, thing2.where())) {
                return thing2;
            }
        }

        return null;
    }

    private double onPrepKind(BoryaEntity who, Sights.Notable where) {
        double dx = where.where().getX() + 0.5 - who.getX();
        double dz = where.where().getZ() + 0.5 - who.getZ();
        float thereTo = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float corner2 = Math.abs(wrap(thereTo - this.support(who)));
        if (corner2 <= 25.0F) {
            return 3.0;
        } else {
            return corner2 <= 70.0F ? 0.6 : 0.1;
        }
    }

    private boolean longAgo(BoryaEntity who, Sights.Landmark kind) {
        Integer whenName = this.kindLast.get(kind);
        return whenName == null || ErrandWorld.age(who) - whenName > 900;
    }

    private double noticed(BoryaEntity who, Sights.Notable where) {
        double onPrepKind = this.onPrepKind(who, where);
        return onPrepKind >= 3.0 ? 1.0 : (onPrepKind >= 0.6 ? 0.4 : 0.1);
    }

    static double weight(Sights.Landmark kind, boolean nights) {
        switch (kind) {
            case ORE: return 3.0;
            case LIGHT_N: return nights ? 4.0 : 2.0;
            case FLOWER: return 2.0;
            default: return 1.0;
        }
    }

    private void search(BoryaEntity who) {
        if (ErrandWorld.age(who) >= this.searchAgain || moved(who)) {
            this.landmark2 = scanArea(who);
            this.searchAgain = ErrandWorld.age(who) + 40;
            this.saw.values().removeIf(to -> to <= ErrandWorld.age(who));
        }
    }

    private void thereTo(BoryaEntity who, V target, int ticks, String label, boolean direct) {
        point = target;
        left = Math.max(1, ticks);
        what = label;
        look(who, target, direct);
    }

    private void pinch(BoryaEntity who, int tick2) {
        who.eyes().past(3, tick2 / 20.0F);
        this.squints = true;
    }

    private void watchedUntil(BoryaEntity who) {
        if (this.squints) {
            who.eyes().extinguish(3);
        }

        this.squints = false;
        this.lookedAround = false;
        this.scan.clear();
        this.left = 0;
        this.what = "";
    }

    private void ended(BoryaEntity who) {
        if (who.eyes().point() == this.point) {
            who.eyes().release2();
        }

        this.forgets(who);
    }

    private void forgets(BoryaEntity who) {
        if (this.squints) {
            who.eyes().extinguish(3);
        }

        this.squints = false;
        this.lookedAround = false;
        this.turnsAway = false;
        this.point = null;
        this.scan.clear();
        this.what = "";
    }

    private float support(BoryaEntity who) {
        return IdleWorld.yaw(who) + this.holdAside;
    }

    private void newSides(BoryaEntity who) {
        float aside = Float.NaN;
        float nearby = Float.NaN;
        float farAside = this.holdAside;
        double far2 = -1.0;

        for (int attempt = 0; attempt < 8; attempt++) {
            float corner2 = 20.0F + IdleWorld.random(who).nextFloat() * 40.0F;
            float may = IdleWorld.random(who).nextBoolean() ? corner2 : -corner2;
            double far = this.opens(who, IdleWorld.yaw(who) + may);
            if (far >= 2.0) {
                if (Math.abs(may - this.holdAside) >= 15.0F) {
                    aside = may;
                    break;
                }

                if (Float.isNaN(nearby)) {
                    nearby = may;
                }
            }

            if (far > far2) {
                far2 = far;
                farAside = may;
            }
        }

        if (Float.isNaN(aside)) {
            aside = Float.isNaN(nearby) ? farAside : nearby;
        }

        float r = IdleWorld.random(who).nextFloat();
        float tilt = 5.0F + IdleWorld.random(who).nextFloat() * 15.0F;
        this.holdAside = aside;
        this.holdTilt = r < 0.3F ? -tilt : (r < 0.6F ? tilt : 0.0F);
        this.holdTo = ErrandWorld.age(who) + this.between(who, 40, 100);
        this.watchedUntil(who);
        this.pause = 0;
        V whereTo = view(who, this.holdTilt, this.support(who), 8.0);
        this.thereTo(who, whereTo, this.between(who, 20, 35), "по сторонам", false);
    }

    private boolean offFromWall(BoryaEntity who) {
        if (this.opens(who, IdleWorld.yaw(who)) >= 2.0) {
            return false;
        }

        double[] far = new double[16];
        double far2 = 0.0;

        for (int i = 1; i < 16; i++) {
            far[i] = this.opens(who, IdleWorld.yaw(who) + i * 360.0F / 16.0F);
            far2 = Math.max(far2, far[i]);
        }

        if (far2 < 2.0) {
            return false;
        }

        int better = -1;

        for (int i = 1; i < 16; i++) {
            if (far[i] >= far2 - 0.5 && (better < 0 || Math.min(i, 16 - i) < Math.min(better, 16 - better))) {
                better = i;
            }
        }

        float turns = IdleWorld.yaw(who) + better * 360.0F / 16.0F;
        V whereTo = view(who, 0.0F, turns, 8.0);
        this.holdAside = 0.0F;
        this.holdTilt = 0.0F;
        this.turnsAway = true;
        this.turnsAwayWith = ErrandWorld.age(who);
        this.thereTo(who, whereTo, 60, "отворачивается от стены", false);
        McFriend.LOGGER
            .info(
                "Боря: встал лицом к стене ({} бл) — поворачиваюсь на {}°, там открыто на {} бл",
                new Object[]{
                    String.format(Locale.ROOT, "%.1f", this.opens(who, IdleWorld.yaw(who))),
                    Math.round(wrap(better * 360.0F / 16.0F)),
                    String.format(Locale.ROOT, "%.0f", far[better])
                }
            );
        return true;
    }

    private boolean fromReturn(BoryaEntity who) {
        return this.point != null && ErrandWorld.age(who) - this.turnsAwayWith < 60
            ? gazeError(who) <= 10.0 && Math.abs(wrap(headYaw(who) - IdleWorld.yaw(who))) <= 10.0F
            : true;
    }

    private float aside(BoryaEntity who) {
        float span = IdleWorld.random(who).nextFloat() < 0.8F ? 20.0F : 55.0F;
        return (IdleWorld.random(who).nextFloat() * 2.0F - 1.0F) * span;
    }

    private int length(BoryaEntity who, int offFrom, int to) {
        double r = IdleWorld.random(who).nextDouble();
        int howMany = offFrom + (int)Math.round((to - offFrom) * r * r);
        return IdleWorld.random(who).nextFloat() < 0.08F ? howMany * 2 : howMany;
    }

    private int whenLookedAround(BoryaEntity who, boolean nights) {
        int howMany = this.between(who, 400, 800);
        return nights ? howMany / 2 : howMany;
    }

    private int atRandom(BoryaEntity who, List<Double> weight) {
        double all2 = 0.0;

        for (double in : weight) {
            all2 += in;
        }

        double r = IdleWorld.random(who).nextDouble() * all2;

        for (int i = 0; i < weight.size(); i++) {
            r -= weight.get(i);
            if (r < 0.0) {
                return i;
            }
        }

        return weight.size() - 1;
    }

    private int between(BoryaEntity who, int least, int most) {
        return least + IdleWorld.random(who).nextInt(most - least + 1);
    }
}
