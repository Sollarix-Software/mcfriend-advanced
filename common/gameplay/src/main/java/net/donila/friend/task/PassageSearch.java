package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** Incremental search for a safe way to the surface, in local block coordinates. */
abstract class PassageSearch<P> {
    static final int BOX = 40;
    static final int NODE = 150000;
    static final int WEIGHT = 110;
    static final int STEP2 = 6;
    static final int SLIPPED_UNDER = 30;
    static final int UNDER_ONESELF = 20;
    static final double OFF_FROM_MOVE = 8.0;
    static final double OFF_FROM_ANGRY = 12.0;
    static final int WANTED_ON_PREP = 6;
    private static final int[][] SIDES = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    static final int CANNOT = -1;

    private int startX;
    private int startY;
    private int startZ;
    private final PriorityQueue<Node> queue = new PriorityQueue<>();
    private final Map<Long, Integer> best = new HashMap<>();
    private final Map<Long, Long> fromWhere = new HashMap<>();
    private final Map<Long, Integer> empty = new HashMap<>();
    private final Map<Long, Integer> floor22 = new HashMap<>();
    private final Map<Long, Integer> top2 = new HashMap<>();
    private int number;
    private int node;
    private boolean ready;
    private List<P> path;
    private boolean toGround;
    private long height = -1L;
    private int heightY;

    abstract P position(int x, int y, int z);
    abstract int surface(int x, int z);
    abstract boolean accessible(int x, int y, int z);
    abstract int counts(int x, int y, int z);
    abstract int floorCost(int x, int y, int z);
    abstract boolean spills(int x, int y, int z);
    abstract boolean heat2(int x, int y, int z);

    final void start(int x, int y, int z) {
        this.startX = x;
        this.startY = y;
        this.startZ = z;
        this.heightY = y;
        long key = key(x, y, z);
        this.best.put(key, 0);
        this.queue.add(new Node(rate(x, y, z), 0, key, this.number++));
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

    boolean toGround() {
        return this.toGround;
    }

    boolean step2(int budget) {
        for (int i = 0; i < budget && !this.ready; i++) {
            Node by = this.queue.poll();
            if (by == null || this.node++ > NODE) {
                if (this.height >= 0L && this.heightY >= startY + WANTED_ON_PREP) {
                    this.withTake(this.height);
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
                if (y >= this.top(x, z) && accessible(x, y, z)) {
                    this.toGround = true;
                    this.withTake(by.key);
                    return true;
                }

                if (y > this.heightY) {
                    this.heightY = y;
                    this.height = by.key;
                }

                if (x == startX && z == startZ && y <= startY) {
                    int block = this.empty(x, y - 1, z);
                    if (block != CANNOT && this.floor2(x, y - 1, z) == 0 && !this.heat2(x, y - 1, z)) {
                        this.opens2(by, x, y - 1, z, by.price + block + STEP2 + UNDER_ONESELF);
                    }
                }

                for (int[] with : SIDES) {
                    int nx = x + with[0];
                    int nz = z + with[1];
                    if (Math.abs(nx - startX) <= BOX && Math.abs(nz - startZ) <= BOX) {
                        int feet = this.empty(nx, y, nz);
                        int head = this.empty(nx, y + 1, nz);
                        if (feet != CANNOT && head != CANNOT) {
                            int floor2 = this.floor2(nx, y, nz);
                            if (floor2 != CANNOT && !this.heat2(nx, y, nz)) {
                                this.opens2(by, nx, y, nz, by.price + feet + head + floor2 + STEP2);
                            }
                        }

                        if (head != -1
                            && (
                                by.key != this.key(startX, startY, startZ)
                                    || !this.spills(x, y + 2, z) && !this.spills(x, y + 3, z)
                            )) {
                            int aboveSelf = this.empty(x, y + 2, z);
                            int higher = this.empty(nx, y + 2, nz);
                            if (aboveSelf != CANNOT && higher != CANNOT) {
                                int floor2 = this.floor2(nx, y + 1, nz);
                                if (floor2 != CANNOT && !this.heat2(nx, y + 1, nz)) {
                                    this.opens2(by, nx, y + 1, nz, by.price + aboveSelf + head + higher + floor2 + STEP2);
                                }
                            }
                        }

                        if (feet != CANNOT && head != CANNOT) {
                            int lower = this.empty(nx, y - 1, nz);
                            if (lower != CANNOT) {
                                int floor2 = this.floor2(nx, y - 1, nz);
                                if (floor2 != CANNOT && !this.heat2(nx, y - 1, nz)) {
                                    this.opens2(by, nx, y - 1, nz, by.price + feet + head + lower + floor2 + STEP2);
                                }
                            }
                        }
                    }
                }
            }
        }

        return this.ready;
    }

    private void opens2(Node offFrom, int x, int y, int z, int price) {
        long key = this.key(x, y, z);
        if (price < this.best.getOrDefault(key, Integer.MAX_VALUE)) {
            this.best.put(key, price);
            this.fromWhere.put(key, offFrom.key);
            this.queue.add(new Node(price + this.rate(x, y, z), price, key, this.number++));
        }
    }

    private int rate(int x, int y, int z) {
        return Math.max(0, this.top(x, z) - y) * WEIGHT;
    }

    private void withTake(long key) {
        List<P> path = new ArrayList<>();
        Long toward = key;

        while (toward != null && this.fromWhere.containsKey(toward)) {
            path.add(position(this.x(toward), this.y(toward), this.z(toward)));
            toward = this.fromWhere.get(toward);
        }

        Collections.reverse(path);
        this.ready = true;
        this.path = path;
    }

    private long key(int x, int y, int z) {
        return (long)(x - startX + 64) << 32 | (long)(z - startZ + 64) << 16 | ((y + 128) & 0xFFFFL);
    }

    private int x(long key) {
        return (int)(key >> 32 & 65535L) - 64 + startX;
    }

    private int z(long key) {
        return (int)(key >> 16 & 65535L) - 64 + startZ;
    }

    private int y(long key) {
        return (int)(key & 0xFFFFL) - 128;
    }

    private int top(int x, int z) {
        long key = (long)x << 32 ^ z & 4294967295L;
        Integer wasThere = this.top2.get(key);
        if (wasThere != null) {
            return wasThere;
        }

        int top = surface(x, z);
        this.top2.put(key, top);
        return top;
    }

    private int empty(int x, int y, int z) {
        long key = this.key(x, y, z);
        Integer was = this.empty.get(key);
        if (was != null) {
            return was;
        }

        int price = this.counts(x, y, z);
        this.empty.put(key, price);
        return price;
    }

    private int floor2(int x, int y, int z) {
        long key = this.key(x, y, z);
        Integer known = this.floor22.get(key);
        if (known != null) return known;
        int cost = floorCost(x, y, z);
        this.floor22.put(key, cost);
        return cost;
    }

    private static final class Node implements Comparable<Node> {
        final int rate;
        final int price;
        final long key;
        final int number;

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
