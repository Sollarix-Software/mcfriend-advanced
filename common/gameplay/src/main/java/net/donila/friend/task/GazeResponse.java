package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Detect an intentional look and interpret an answer from the same player. */
abstract class GazeResponse {
    final Watched.Frame frame = new Watched.Frame();
    public static final double FAR = 16.0;
    static final double HEAD_WIDTH = 0.6;
    public static final int CEILING = 140;
    public static final int AFTER_SPEECH = 40;
    private int piggyBank;
    private int silent = 40;
    private boolean look3;
    private boolean began;
    private boolean intentional;

    private double startX, startZ;
    private int answerTicks;
    private int samples;
    private final float[] yaw = new float[30];
    private final float[] pitch = new float[30];

    public void awaitAnswer(String question) {
        String text = question.toLowerCase(java.util.Locale.ROOT);
        if (!(text.startsWith("у меня что-то на лице?") || text.startsWith("у меня молоко на усах осталось?")
            || text.contains("что-то не так?") || text.startsWith("что, красивый?") || text.startsWith("нравлюсь, да?"))) return;
        frame.respondent = frame.who2;
        if (frame.respondent == null) return;
        startX = frame.respondent.getX();
        startZ = frame.respondent.getZ();
        answerTicks = 100;
        samples = 0;
    }

    private void sampleAnswer(BoryaEntity who) {
        if (frame.respondent == null) return;
        if (frame.player != frame.respondent || --answerTicks <= 0 || !frame.player.isAlive()) {
            frame.respondent = null;
            return;
        }
        double dx = frame.player.getX() - startX;
        double dz = frame.player.getZ() - startZ;
        if (dx * dx + dz * dz > 0.36 || frame.alignment() < 0.80 || !Sights.saw22(frame.player, who)) {
            samples = 0;
            return;
        }
        if (samples == yaw.length) {
            System.arraycopy(yaw, 1, yaw, 0, samples - 1);
            System.arraycopy(pitch, 1, pitch, 0, samples - 1);
            samples--;
        }
        yaw[samples] = frame.yaw();
        pitch[samples] = frame.pitch();
        samples++;
        int shakes = swings(yaw, samples);
        int nods = swings(pitch, samples);
        if ((shakes >= 3 && nods == 0) || (nods >= 3 && shakes == 0)) {
            frame.respondent = null;
            Remark.say2(who, nods >= 3 ? Lines.STARE_YES : Lines.STARE_NO, this);
        }
    }

    static boolean insideView(double distance, double dot) {
        return distance >= 0.5 && distance <= FAR
            && dot / distance >= Math.cos(Math.atan2(HEAD_WIDTH, distance));
    }

    // Three alternating excursions give two reversals. Unwrap yaw across +/-180.
    static int swings(float[] angles, int count) {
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
        frame.findPlayer(who);
        if (frame.who2 != frame.player) {
            frame.previousView = null;
            frame.previousTarget = null;
            this.intentional = false;
            this.piggyBank = 0;
        }
        int was = this.piggyBank;
        this.silent = who.bubble().say() ? 0 : Math.min(AFTER_SPEECH, this.silent + 1);
        frame.who2 = frame.player;
        frame.sample(who);
        sampleAnswer(who);
        boolean looking = Watched.aimedAt(frame.view, frame.target) && Sights.saw22(frame.player, who);
        if (!looking) {
            this.intentional = false;
        } else if (frame.previousView != null
            && !Watched.aimedAt(frame.previousView, frame.previousTarget)
            && !Watched.aimedAt(frame.previousView, frame.target)) {
            // With today's target held fixed, the camera turn entered its cone.
            this.intentional = true;
        }
        frame.previousView = frame.view;
        frame.previousTarget = frame.target;
        this.look3 = looking && this.intentional;
        boolean saveUp = this.look3 && this.silent >= AFTER_SPEECH;
        this.piggyBank = saveUp ? Math.min(CEILING, this.piggyBank + 1) : Math.max(0, this.piggyBank - 1);
        this.began = was == 0 && this.piggyBank > 0;
    }

    public boolean look3() {
        return this.look3;
    }

    public int piggyBank() {
        return this.piggyBank;
    }

    public boolean began() {
        return this.began;
    }
}
