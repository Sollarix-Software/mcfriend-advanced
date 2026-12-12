package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Watched {
    public static final double ДАЛЬ = 16.0;
    static final double ГОЛОВА_ШИРЕ = 0.6;
    public static final int ПОТОЛОК = 140;
    public static final int ПОСЛЕ_РЕЧИ = 40;
    private int копилка;
    private int молчит = 40;
    private boolean смотрит;
    private boolean началось;
    private Player кто;
    private Vec3 previousView;
    private Vec3 previousTarget;
    private boolean intentional;

    private Player respondent;
    private double startX, startZ;
    private int answerTicks;
    private int samples;
    private final float[] yaw = new float[30];
    private final float[] pitch = new float[30];

    public void awaitAnswer(String question) {
        String text = question.toLowerCase(java.util.Locale.ROOT);
        if (!(text.startsWith("у меня что-то на лице?") || text.startsWith("у меня молоко на усах осталось?")
            || text.contains("что-то не так?") || text.startsWith("что, красивый?") || text.startsWith("нравлюсь, да?"))) return;
        respondent = this.кто;
        if (respondent == null) return;
        startX = respondent.getX();
        startZ = respondent.getZ();
        answerTicks = 100;
        samples = 0;
    }

    private void sampleAnswer(BoryaEntity who, Player player, Vec3 view, Vec3 target) {
        if (respondent == null) return;
        if (player != respondent || --answerTicks <= 0 || !player.isAlive()) {
            respondent = null;
            return;
        }
        double dx = player.getX() - startX;
        double dz = player.getZ() - startZ;
        if (dx * dx + dz * dz > 0.36 || view.dot(target.normalize()) < 0.80 || !Sights.видно(player, who)) {
            samples = 0;
            return;
        }
        if (samples == yaw.length) {
            System.arraycopy(yaw, 1, yaw, 0, samples - 1);
            System.arraycopy(pitch, 1, pitch, 0, samples - 1);
            samples--;
        }
        yaw[samples] = player.getYRot();
        pitch[samples] = player.getXRot();
        samples++;
        int shakes = swings(yaw, samples);
        int nods = swings(pitch, samples);
        if ((shakes >= 3 && nods == 0) || (nods >= 3 && shakes == 0)) {
            respondent = null;
            Remark.сказать(who, nods >= 3 ? Lines.STARE_YES : Lines.STARE_NO, this);
        }
    }

    // Three alternating excursions give two reversals; unwrap yaw across +/-180.
    private static int swings(float[] angles, int count) {
        double value = 0, peak = 0;
        int direction = 0, swings = 0;
        for (int i = 1; i < count; i++) {
            float delta = angles[i] - angles[i - 1];
            value += delta - 360 * Math.floor((delta + 180) / 360);
            if (direction >= 0 && value <= peak - 16) {
                direction = -1;
                peak = value;
                swings++;
            } else if (direction <= 0 && value >= peak + 16) {
                direction = 1;
                peak = value;
                swings++;
            } else if (direction != 0 && direction * value > direction * peak) {
                peak = value;
            }
        }
        return swings;
    }

    public void tick(BoryaEntity who) {
        Player игрок = who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
        if (this.кто != игрок) {
            this.previousView = null;
            this.previousTarget = null;
            this.intentional = false;
            this.копилка = 0;
        }
        int было = this.копилка;
        this.молчит = who.bubble().говорит() ? 0 : Math.min(40, this.молчит + 1);
        this.кто = игрок;
        Vec3 view = игрок == null ? null : игрок.getViewVector(1.0F);
        Vec3 target = игрок == null ? null : who.getEyePosition().subtract(игрок.getEyePosition());
        sampleAnswer(who, игрок, view, target);
        boolean looking = aimedAt(view, target) && Sights.видно(игрок, who);
        if (!looking) {
            this.intentional = false;
        } else if (this.previousView != null
            && !aimedAt(this.previousView, this.previousTarget)
            && !aimedAt(this.previousView, target)) {
            // With today's target held fixed, the camera turn entered its cone.
            this.intentional = true;
        }
        this.previousView = view;
        this.previousTarget = target;
        this.смотрит = looking && this.intentional;
        boolean копить = this.смотрит && this.молчит >= 40;
        this.копилка = копить ? Math.min(140, this.копилка + 1) : Math.max(0, this.копилка - 1);
        this.началось = было == 0 && this.копилка > 0;
    }

    public boolean смотрит() {
        return this.смотрит;
    }

    public int копилка() {
        return this.копилка;
    }

    public boolean началось() {
        return this.началось;
    }

    public Player кто() {
        return this.кто;
    }

    static boolean смотритНа(Player игрок, BoryaEntity who) {
        if (игрок == null || !игрок.isAlive() || игрок.isSpectator()) {
            return false;
        }
        return aimedAt(игрок.getViewVector(1.0F), who.getEyePosition().subtract(игрок.getEyePosition())) && Sights.видно(игрок, who);
    }

    private static boolean aimedAt(Vec3 view, Vec3 target) {
        if (view == null || target == null) {
            return false;
        }
        double distance = target.length();
        return distance >= 0.5 && distance <= 16.0
            && view.dot(target.scale(1.0 / distance)) >= Math.cos(Math.atan2(ГОЛОВА_ШИРЕ, distance));
    }
}
