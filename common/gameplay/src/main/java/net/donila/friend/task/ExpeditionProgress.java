package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.task.OwnMine.Goal;
import net.donila.friend.task.OwnMine.Step;
import net.donila.friend.task.Underground.Ore;

/** Live trip data. The version adapters keep the original NBT names and ore ordinals. */
public abstract class ExpeditionProgress {
    public UUID whose;
    public long began;
    public int norm;
    public final int[] share2 = new int[3];
    public final int[] mines = new int[3];
    public final int[] kind2 = new int[3 * OwnMine.KIND];
    public Step step2 = Step.DOWN;
    public boolean behindMe;
    public String throwName = "";
    public long notEarly = -1L;
    public boolean guest;
    boolean reportedBlockedExit;
    public int droveAway2;

    abstract Goal goal();

    // Called only for new trips. Restored trips may already have redistributed quotas.
    final void start(UUID owner, long now, int requested, boolean follow, boolean hasShaft, boolean splitUpper) {
        whose = owner;
        began = now;
        norm = Math.max(1, requested);
        behindMe = follow;
        step2 = hasShaft ? Step.DOWN : Step.PLACE;
        if (goal() == Goal.TOP) {
            share2[0] = splitUpper ? norm / 2 : norm;
            share2[1] = norm - share2[0];
        } else if (goal() == Goal.DIAMOND) {
            share2[2] = norm;
        } else {
            for (int i = 0; i < 3; i++) share2[i] = norm / 3 + (i < norm % 3 ? 1 : 0);
        }
    }

    public int all2() { return mines[0] + mines[1] + mines[2]; }
    public boolean must(int belt) { return mines[belt] < share2[belt]; }
    public boolean gathered() { return all2() >= norm || !(must(0) || must(1) || must(2)); }
    public boolean go2() { return step2 != Step.AT_MET; }
    boolean outbound() { return step2 == Step.PLACE || step2 == Step.DOWN; }

    void returnFrom(boolean hasShaft, String reason) {
        throwName = reason;
        step2 = hasShaft && step2 == Step.DOWN ? Step.UP : Step.FROM_GIVE;
    }

    boolean accepts(Ore ore) {
        return ore != null && (goal() == Goal.ALL || (goal() == Goal.TOP
            ? ore == Ore.COAL || ore == Ore.IRON : ore == Ore.DIAMOND));
    }

    public boolean inTally(int belt, Ore ore) {
        if (!must(belt) || !accepts(ore)) return false;
        if (belt == 2 || goal() != Goal.ALL) return true;
        int kind = ore.ordinal();
        int total = 0;
        for (int i = 0; i < 3; i++) total += kind2[i * OwnMine.KIND + kind];
        return kind2[belt * OwnMine.KIND + kind] < (share2[belt] + 1) / 2 && total < (norm + 2) / 3;
    }

    public boolean diggingOut(int belt, Ore ore) {
        if (!inTally(belt, ore)) return false;
        mines[belt]++;
        kind2[belt * OwnMine.KIND + ore.ordinal()]++;
        return true;
    }

    public void againCarryDown(int belt) {
        for (int i = 0; i < belt; i++) {
            int left = share2[i] - mines[i];
            if (left > 0) {
                share2[i] -= left;
                share2[belt] += left;
            }
        }
    }
}
