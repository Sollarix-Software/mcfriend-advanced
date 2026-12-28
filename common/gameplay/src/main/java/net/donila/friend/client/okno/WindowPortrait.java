package net.donila.friend.client.okno;

import java.util.ArrayDeque;
import java.util.function.Supplier;
import net.donila.friend.McFriend;
import net.donila.friend.okno.BoryaDoll;
import net.donila.friend.okno.BoryaWindowFigure;
import net.donila.friend.okno.BoryaWindowState;
import net.donila.friend.platform.ClientOnly;

/** Keep snapshots from one companion only, and use them while the live entity is not ticking. */
@ClientOnly
final class WindowPortrait {
    private static final ArrayDeque<BoryaWindowFigure> frames = new ArrayDeque<>();
    private static int whose = -1;
    static BoryaDoll doll;
    private int previousLiveTick = -1;
    private int liveFrozen;
    private int liveSteady;
    boolean onDoll;
    private static final int LIVE_STEADY_TICKS = 20;
    private int turnsWhose = -1;
    private int turnsTick;
    private float lastHead;
    private float lastBody;
    float oldHead;
    float oldBody;
    private static boolean shortenedLogged;

    static int owner(BoryaWindowState state) {
        return state != null ? state.borya() : whose;
    }

    static void offer(BoryaWindowFigure figure, boolean sameLevel, Supplier<BoryaDoll> create) {
        if (!sameLevel || doll == null || whose != figure.borya()) {
            frames.clear();
            doll = create.get();
            whose = figure.borya();
        }
        frames.add(figure);
        while (frames.size() > 3) frames.poll();
    }

    static void clear() {
        frames.clear();
        doll = null;
        whose = -1;
    }

    static void applyFrame() {
        BoryaWindowFigure frame = frames.poll();
        if (frame == null) doll.freeze();
        else doll.accepted2(frame);
    }

    void liveTick(int tick) {
        if (tick >= 0) {
            if (tick == this.previousLiveTick) {
                this.liveFrozen = Math.min(10, this.liveFrozen + 1);
                this.liveSteady = 0;
            } else {
                this.previousLiveTick = tick;
                this.liveFrozen = 0;
                this.liveSteady = Math.min(LIVE_STEADY_TICKS, this.liveSteady + 1);
            }

            if (this.liveFrozen >= 2) {
                this.onDoll = true;
            } else if (this.liveSteady >= LIVE_STEADY_TICKS) {
                this.onDoll = false;
            }
        } else {
            this.previousLiveTick = -1;
            this.liveFrozen = 0;
            this.liveSteady = 0;
            this.onDoll = false;
        }

    }

    // Entity Culling may advance the tick but skip the previous-angle update.
    boolean restoreAngles(int id, int tick, float head, float body, float previousHead, float previousBody) {
        boolean same = id == turnsWhose;
        if (same && tick == turnsTick) return false;
        boolean staleHead = previousHead == oldHead && previousHead != lastHead;
        boolean staleBody = previousBody == oldBody && previousBody != lastBody;
        boolean restore = same && tick == turnsTick + 1 && (staleHead || staleBody);
        if (restore && !shortenedLogged) {
            shortenedLogged = true;
            McFriend.LOGGER.info("Restoring head and body angles after shortened companion update at tick {}", tick);
        }
        oldHead = restore ? lastHead : previousHead;
        oldBody = restore ? lastBody : previousBody;
        turnsWhose = id;
        turnsTick = tick;
        lastHead = head;
        lastBody = body;
        return restore;
    }
}
