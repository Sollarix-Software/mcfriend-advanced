package net.donila.friend.entity;

import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Scans loaded chunks only. Positions and record storage belong to the game. */
abstract class MusicResponse<B, P> {
    private static final int RADIUS = 12;
    private P lastSource;
    private String lastDisc;
    private long nextRemark;

    abstract Iterable<B> loaded(BoryaEntity who, int x, int z);
    abstract P playingAt(B source);
    abstract String disc(B source);
    abstract int x(P at);
    abstract int y(P at);
    abstract int z(P at);
    abstract P feet(BoryaEntity who);
    abstract void approach(BoryaEntity who, double x, double y, double z, double speed);
    abstract void watch(BoryaEntity who, double x, double y, double z);

    static boolean shouldComment(boolean changed, long now, long next, boolean speaking) {
        return changed && now >= next && !speaking;
    }

    static double sway(long now) {
        return Math.sin(now * Math.PI / 20) * 0.45;
    }

    final void listen(BoryaEntity who) {
        P here = feet(who);
        B nearest = null;
        P pos = null;
        double distance = RADIUS * RADIUS;
        for (int cx = (x(here) - RADIUS) >> 4; cx <= (x(here) + RADIUS) >> 4; cx++) {
            for (int cz = (z(here) - RADIUS) >> 4; cz <= (z(here) + RADIUS) >> 4; cz++) {
                for (B source : loaded(who, cx, cz)) {
                    P at = playingAt(source);
                    if (at == null) continue;
                    double dx = who.getX() - (x(at) + 0.5);
                    double dy = who.getY() - (y(at) + 0.5);
                    double dz = who.getZ() - (z(at) + 0.5);
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d <= distance) {
                        nearest = source;
                        pos = at;
                        distance = d;
                    }
                }
            }
        }
        if (nearest == null) {
            lastSource = null;
            return;
        }

        String disc = disc(nearest);
        long now = who.behaviorTime();
        boolean changed = !pos.equals(lastSource) || !disc.equals(lastDisc);
        if (shouldComment(changed, now, nextRemark, who.bubble().say())) {
            boolean creepy = disc.equals("music_disc_5") || disc.equals("music_disc_11") || disc.equals("music_disc_13");
            boolean special = disc.equals("music_disc_pigstep") || disc.equals("music_disc_otherside");
            Remark.say2(who, creepy ? Lines.MUSIC_CREEPY : special ? Lines.MUSIC_SPECIAL : Lines.MUSIC, this);
            lastSource = pos;
            lastDisc = disc;
            nextRemark = now + 200;
        }
        if (distance > 16) approach(who, x(pos) + 0.5, y(pos) + 1, z(pos) + 0.5, 0.8);
        watch(who, x(pos) + 0.5 + sway(now), y(pos) + 0.8, z(pos) + 0.5);
    }
}
