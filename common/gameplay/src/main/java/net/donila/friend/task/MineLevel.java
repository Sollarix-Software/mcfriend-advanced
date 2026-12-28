package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.donila.friend.platform.CompanionTag;

/** A landing, two opposing corridors and pairs of side branches every four blocks. */
public abstract class MineLevel<P> {
    private static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P freeze(P p);
    abstract long pack(P p);
    abstract P unpack(long key);
    abstract P offset(P p, int dx, int dy, int dz);
    abstract OwnMine.WorkingFace face(P from, P to, int corridor, int branch);
    abstract byte[] flags(CompanionTag data, String key);
    abstract void writeFlags(CompanionTag data, String key, byte[] values);

    private P platform;
    private int along;
    private final int[] length = new int[2];
    private final boolean[] closes2 = new boolean[2];
    private final int[] branchTo = new int[2];
    private final int[] branch = new int[4];
    private final boolean[] branchCloses = new boolean[4];

    public boolean began() {
        return this.platform != null;
    }

    public P platform() {
        return this.platform;
    }

    void began2(P platform, int along) {
        this.platform = freeze(platform);
        this.along = Math.floorMod(along, 4);
        Arrays.fill(this.length, 0);
        Arrays.fill(this.closes2, false);
        Arrays.fill(this.branchTo, 0);
        Arrays.fill(this.branch, 0);
        Arrays.fill(this.branchCloses, false);
    }

    public int diggingOut() {
        return this.cell2().size();
    }

    private int aside(int corridor) {
        return (this.along + (corridor == 0 ? 1 : 3)) % 4;
    }

    private P inCorridor(int corridor, int i) {
        int d = this.aside(corridor);
        return offset(this.platform, SIDES[d][0] * i, 0, SIDES[d][1] * i);
    }

    private P inBranch(int corridor, int by, int side, int j) {
        int d = side == 0 ? this.along : (this.along + 2) % 4;
        return offset(this.inCorridor(corridor, by), SIDES[d][0] * j, 0, SIDES[d][1] * j);
    }

    public OwnMine.WorkingFace next() {
        if (this.platform == null) {
            return null;
        }

        for (int toward = 0; toward < 2; toward++) {
            if (!this.closes2[toward]) {
                int by = this.length[toward];
                if (by > 0 && by % 4 == 0 && this.branchTo[toward] < by) {
                    for (int side = 0; side < 2; side++) {
                        int m = toward * 2 + side;
                        if (!this.branchCloses[m] && this.branch[m] < 16) {
                            return face(this.inBranch(toward, by, side, this.branch[m]), this.inBranch(toward, by, side, this.branch[m] + 1), toward, side);
                        }
                    }

                    this.branchTo[toward] = by;

                    for (int side = 0; side < 2; side++) {
                        this.branch[toward * 2 + side] = 0;
                        this.branchCloses[toward * 2 + side] = false;
                    }
                }

                if (by < 64) {
                    return face(this.inCorridor(toward, by), this.inCorridor(toward, by + 1), toward, -1);
                }

                this.closes2[toward] = true;
            }
        }

        return null;
    }

    void pastTense(OwnMine.WorkingFace z2) {
        if (z2.branch() < 0) {
            this.length[z2.corridor()]++;
        } else {
            this.branch[z2.corridor() * 2 + z2.branch()]++;
        }
    }

    void springy2(OwnMine.WorkingFace z2) {
        if (z2.branch() < 0) {
            this.closes2[z2.corridor()] = true;
        } else {
            this.branchCloses[z2.corridor() * 2 + z2.branch()] = true;
        }
    }

    void closes2(int corridor) {
        this.closes2[corridor] = true;
        this.branchCloses[corridor * 2] = true;
        this.branchCloses[corridor * 2 + 1] = true;
    }

    int corridorWhere(P feet) {
        if (this.platform == null) {
            return -1;
        }

        for (int toward = 0; toward < 2; toward++) {
            int d = this.aside(toward);
            if ((x(feet) - x(this.platform)) * SIDES[d][0] + (z(feet) - z(this.platform)) * SIDES[d][1] > 0) {
                return toward;
            }
        }

        return -1;
    }

    // Клетка (ноги или голова) коридора или ветки этого этажа по разметке: Боря её выкопает или уже выкопал
    boolean planned(P where) {
        return platform != null && MineLighting.planned(x(where) - x(platform),
            y(where) - y(platform), z(where) - z(platform), along);
    }

    List<P> cell2() {
        List<P> cell2 = new ArrayList<>();
        if (this.platform == null) {
            return cell2;
        }

        for (int toward = 0; toward < 2; toward++) {
            for (int i = 1; i <= this.length[toward]; i++) {
                cell2.add(this.inCorridor(toward, i));
                if (i % 4 == 0) {
                    for (int side = 0; side < 2; side++) {
                        int to = i <= this.branchTo[toward] ? 16 : (i == this.length[toward] ? this.branch[toward * 2 + side] : 0);

                        for (int j = 1; j <= to; j++) {
                            cell2.add(this.inBranch(toward, i, side, j));
                        }
                    }
                }
            }
        }

        return cell2;
    }

    CompanionTag save() {
        CompanionTag tr = new CompanionTag();
        if (this.platform != null) {
            tr.putLong("landing", pack(this.platform));
            tr.putInt("along", this.along);
            tr.putIntArray("length", this.length);
            tr.putIntArray("branchesUpTo", this.branchTo);
            tr.putIntArray("branch", this.branch);
            writeFlags(tr, "closed", new byte[]{(byte)(this.closes2[0] ? 1 : 0), (byte)(this.closes2[1] ? 1 : 0)});
            byte[] BRANCH = new byte[4];

            for (int i = 0; i < 4; i++) {
                BRANCH[i] = (byte)(this.branchCloses[i] ? 1 : 0);
            }

            writeFlags(tr, "branchClosed", BRANCH);
        }

        return tr;
    }

    void reset() {
        this.platform = null;
        Arrays.fill(this.length, 0);
        Arrays.fill(this.closes2, false);
        Arrays.fill(this.branchTo, 0);
        Arrays.fill(this.branch, 0);
        Arrays.fill(this.branchCloses, false);
    }

    void load(CompanionTag tr) {
        reset();
        if (tr.contains("landing")) {
            this.platform = unpack(tr.getLong("landing"));
            this.along = Math.floorMod(tr.getInt("along"), 4);
            int[] length = tr.getIntArray("length");
            int[] branchTo = tr.getIntArray("branchesUpTo");
            int[] branch = tr.getIntArray("branch");
            byte[] closes2 = flags(tr, "closed");
            byte[] BRANCH = flags(tr, "branchClosed");

            for (int i = 0; i < 2; i++) {
                this.length[i] = i < length.length ? Math.max(0, Math.min(64, length[i])) : 0;
                this.branchTo[i] = i < branchTo.length ? branchTo[i] : 0;
                this.closes2[i] = i < closes2.length && closes2[i] != 0;
            }

            for (int i = 0; i < 4; i++) {
                this.branch[i] = i < branch.length ? Math.max(0, Math.min(16, branch[i])) : 0;
                this.branchCloses[i] = i < BRANCH.length && BRANCH[i] != 0;
            }
        }
    }
}
