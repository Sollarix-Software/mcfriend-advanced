package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** Incremental mine staircase search. Only the lowest two bits encode the run of flat steps. */
abstract class StairRoute<P> {
    static final int BOX = 40;
    static final int TURNS = 300;
    static final int SLIPPED_UNDER = 30;
    static final int PLATFORM = 30;
    static final int CAVE = 30;
    static final int WEIGHT = 110;
    static final int NODE = 120000;
    static final int[][] SIDES = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private static final int CANNOT = -1;

    private final int startX;
    private final int startY;
    private final int startZ;
    private final int goalsY;
    private final PriorityQueue<Node> queue = new PriorityQueue<>();
    private final Map<Long, Integer> best = new HashMap<>();
    private final Map<Long, Long> fromWhere = new HashMap<>();
    private final Map<Long, Integer> column2 = new HashMap<>();
    private int number;
    private int node;
    private boolean ready;
    private List<P> path;
    private long deeper = -1L;
    private int deeperY;
    private boolean toGoals;

    abstract P pos(int x, int y, int z);
    abstract int counts(int x, int y, int z, int height);
    abstract int danger(int x, int y, int z);

    StairRoute(int startX, int startY, int startZ, int dir, int goalsY) {
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.goalsY = goalsY;
        this.deeperY = startY;

        for (int d = 0; d < 4; d++) {
            if (dir < 0 || d != (dir + 2) % 4) {
                long key = this.key(startX, startY, startZ, d, 0);
                int price = dir >= 0 && d != dir ? TURNS : 0;
                this.best.put(key, price);
                this.queue.add(new Node(price + (startY - goalsY) * WEIGHT, price, key, this.number++));
            }
        }

        if (startY <= goalsY) {
            this.ready = true;
            this.path = new ArrayList<>();
        }
    }

    boolean ready() {
        return this.ready;
    }

    List<P> path() {
        return this.path;
    }

    int node() {
        return this.node;
    }

    boolean toGoals() {
        return this.toGoals;
    }

    boolean step2(int budget) {
        for (int i = 0; i < budget && !this.ready; i++) {
            Node by = this.queue.poll();
            if (by == null || this.node++ > NODE) {
                if (this.deeper >= 0L && this.deeperY <= this.startY - 4) {
                    this.withTake(this.deeper);
                } else {
                    this.ready = true;
                    this.path = null;
                }

                return true;
            }

            if (this.best.getOrDefault(by.key, Integer.MAX_VALUE) >= by.price) {
                int x = this.x(by.key);
                int y = this.y(by.key);
                int z = this.z(by.key);
                int d = (int)(by.key >> 2 & 3L);
                int evenly = (int)(by.key & 3L);
                if (y <= this.goalsY) {
                    this.toGoals = true;
                    this.withTake(by.key);
                    return true;
                }

                if (y < this.deeperY) {
                    this.deeperY = y;
                    this.deeper = by.key;
                }

                for (int turns = 0; turns < 3; turns++) {
                    int nd = turns == 0 ? d : (turns == 1 ? (d + 1) % 4 : (d + 3) % 4);
                    int nx = x + SIDES[nd][0];
                    int nz = z + SIDES[nd][1];
                    if (Math.abs(nx - this.startX) <= BOX && Math.abs(nz - this.startZ) <= BOX) {
                        int over = turns == 0 ? 0 : TURNS;
                        int dangerousLower = danger(nx, y - 1, nz);
                        int down = dangerousLower < 0 ? -1 : this.column(nx, y - 1, nz, 3);
                        if (down != -1) {
                            this.opens2(by, this.key(nx, y - 1, nz, nd, 0), by.price + down + 6 + over + dangerousLower, y - 1);
                        }

                        if (evenly < 3) {
                            int dangerousThere = danger(nx, y, nz);
                            int straight = dangerousThere < 0 ? -1 : this.column(nx, y, nz, 2);
                            if (straight != -1) {
                                this.opens2(by, this.key(nx, y, nz, nd, evenly + 1), by.price + straight + PLATFORM + over + dangerousThere, y);
                            }
                        }
                    }
                }
            }
        }

        return this.ready;
    }

    private void opens2(Node offFrom, long key, int price, int y) {
        if (price < this.best.getOrDefault(key, Integer.MAX_VALUE)) {
            this.best.put(key, price);
            this.fromWhere.put(key, offFrom.key);
            this.queue.add(new Node(price + Math.max(0, y - this.goalsY) * WEIGHT, price, key, this.number++));
        }
    }

    private void withTake(long key) {
        List<P> path = new ArrayList<>();
        Long toward = key;

        Map<Long, List<Integer>> pillar = new HashMap<>();
        while (toward != null && this.fromWhere.containsKey(toward)) {
            int x = x(toward);
            int y = y(toward);
            int z = z(toward);
            path.add(pos(x, y, z));
            pillar.computeIfAbsent((long)x << 32 ^ (z & 0xffffffffL), ignored -> new ArrayList<>()).add(y);
            toward = this.fromWhere.get(toward);
        }
        ready = true;
        for (List<Integer> height : pillar.values()) {
            Collections.sort(height);
            for (int i = 1; i < height.size(); i++) {
                if (height.get(i) - height.get(i - 1) < 5) return;
            }
        }
        Collections.reverse(path);
        this.path = path;
    }

    private long key(int x, int y, int z, int d, int evenly) {
        long dx = x - this.startX + 64;
        long dz = z - this.startZ + 64;
        long dy = y + 128;
        return dx << 24 | dz << 16 | dy << 4 | (long)d << 2 | evenly;
    }

    private int x(long key) {
        return (int)(key >> 24 & 255L) - 64 + this.startX;
    }

    private int z(long key) {
        return (int)(key >> 16 & 255L) - 64 + this.startZ;
    }

    private int y(long key) {
        return (int)(key >> 4 & 4095L) - 128;
    }

    private int column(int x, int y, int z, int height) {
        long key = (long)(x - this.startX + 64) << 24 | (long)(z - this.startZ + 64) << 16 | (long)(y + 128) << 4 | height;
        Integer was = this.column2.get(key);
        if (was != null) {
            return was;
        }

        int price = this.counts(x, y, z, height);
        this.column2.put(key, price);
        return price;
    }

    private static final class Node implements Comparable<Node> {
        final int rate, price, number;
        final long key;
        Node(int rate, int price, long key, int number) {
            this.rate = rate;
            this.price = price;
            this.key = key;
            this.number = number;
        }

        public int compareTo(Node other) {
            return rate != other.rate ? Integer.compare(rate, other.rate) : Integer.compare(number, other.number);
        }
    }
}
