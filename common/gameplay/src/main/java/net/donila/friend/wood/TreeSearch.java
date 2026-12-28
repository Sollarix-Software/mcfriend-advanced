package net.donila.friend.wood;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Visit loaded chunks nearest first, within the logging task's per-tick budget. */
public abstract class TreeSearch<W, P, C, Section, S> {
    static final int BEHIND_TICK = 12;
    private static final class Chunk {
        final int x, z;
        Chunk(int x, int z) { this.x = x; this.z = z; }
    }

    private final int centerX, centerZ, radius;
    private final List<Chunk> chunks = new ArrayList<>();
    private final LongOpenHashSet trunks = new LongOpenHashSet();
    private final List<Trees.Tree> found = new ArrayList<>();
    private final Map<String, Integer> unfit = new TreeMap<>();
    private int next;

    TreeSearch(int centerX, int centerZ, int radius) {
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.radius = radius;
        int range = (radius >> 4) + 1;
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                chunks.add(new Chunk((centerX >> 4) + dx, (centerZ >> 4) + dz));
            }
        }
        chunks.sort(Comparator.comparingDouble(c ->
                Math.hypot(c.x * 16 + 8 - centerX, c.z * 16 + 8 - centerZ)));
    }

    public boolean step2(W world) {
        for (int n = 0; n < BEHIND_TICK && !ready(); n++) {
            Chunk pos = chunks.get(next++);
            C chunk = chunk(world, pos.x, pos.z);
            if (chunk == null) continue;
            Section[] sections = sections(chunk);
            for (int i = 0; i < sections.length; i++) {
                Section section = sections[i];
                if (section != null && candidates(section)) {
                    scan(world, section, pos.x << 4, bottom(chunk, i), pos.z << 4);
                }
            }
        }
        return ready();
    }

    public boolean ready() { return next >= chunks.size(); }
    public List<Trees.Tree> found() { return found; }
    public String unfit() { return unfit.toString(); }

    private void scan(W world, Section section, int x0, int y0, int z0) {
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    S s = state(section, x, y, z);
                    if (!harvest(s) || Math.hypot(x0 + x - centerX, z0 + z - centerZ) > radius) continue;
                    P p = position(x0 + x, y0 + y, z0 + z);
                    if (base(world, p, s) && !trunks.contains(pack(p))) inspectBase(world, p);
                }
            }
        }
    }

    private void inspectBase(W world, P p) {
        StringBuilder reason = new StringBuilder();
        Trees.Tree tree = inspect(world, p, reason);
        if (tree == null) {
            trunks.add(pack(p));
            unfit.merge(reason.toString().replaceAll(":.*$", ""), 1, Integer::sum);
            return;
        }
        for (P log : logs(tree)) {
            if (trunkBase(world, log, tree)) trunks.add(pack(log));
        }
        found.add(tree);
    }

    abstract C chunk(W world, int x, int z);
    abstract Section[] sections(C chunk);
    abstract boolean candidates(Section section);
    abstract int bottom(C chunk, int index);
    abstract S state(Section section, int x, int y, int z);
    abstract boolean harvest(S s);
    abstract P position(int x, int y, int z);
    abstract boolean base(W world, P p, S s);
    abstract long pack(P p);
    abstract Trees.Tree inspect(W world, P p, StringBuilder reason);
    abstract List<P> logs(Trees.Tree tree);
    abstract boolean trunkBase(W world, P p, Trees.Tree tree);
}
