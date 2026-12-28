package net.donila.friend.task;
import net.donila.friend.platform.PositionText;
import net.donila.friend.task.HomeRepair.Cell;
import net.donila.friend.platform.CompanionTag;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** Restores a confirmed blast site from a bounded pre-explosion snapshot. */
public abstract class RepairRoutine<W, P, U extends P, N, B, I, C, S> implements Task {
    abstract W world(BoryaEntity who);
    abstract U requester(W world);
    abstract U nearby(BoryaEntity who, double range);
    abstract void show(W world, U player, Cell cell);
    abstract void corners(W world, U player);
    abstract boolean canBuild(BoryaEntity who, P player);
    abstract UUID id(P player);
    abstract boolean sneaking(P player);
    abstract boolean propose(BoryaEntity who, U player);
    abstract void tell(P player, String key, boolean overlay, Object... args);
    abstract B unpack(long key);
    abstract boolean accessibleAt(W world, HomeMemory.Home home, P player, B pos);

    final Cell restore(W world, HomeMemory.Home home, P player, long key, N saved) {
        B pos = unpack(key);
        if (!accessibleAt(world, home, player, pos) || !empty(world, pos)) return null;
        Cell cell = repairCell(pos, saved);
        return replacement(world, cell) == null ? null : cell;
    }
    abstract boolean loadedKey(W world, long key);
    abstract boolean ground(Cell cell, HomeMemory.Home home);
    abstract boolean accessible(W world, HomeMemory.Home home, P player, Cell cell);
    final boolean accessibleChest(W world, HomeMemory.Home home, P player) {
        return accessibleAt(world, home, player, chestTarget);
    }
    abstract boolean nearChest(BoryaEntity who);
    abstract I material(Cell cell);
    abstract I carried(BoryaEntity who, int slot);
    abstract boolean haveMaterial(BoryaEntity who, I item);
    abstract B findMaterials(BoryaEntity who, W world);
    abstract boolean insideHome(HomeMemory.Home home, B pos);
    abstract boolean trapped(W world, B pos);
    abstract boolean storage(W world, B pos);
    abstract C container(W world, HomeMemory.Home home, B pos);
    final C openChest(W world, HomeMemory.Home home) {
        return insideHome(home, chestTarget) && !trapped(world, chestTarget) && storage(world, chestTarget)
            ? container(world, home, chestTarget) : null;
    }
    abstract int take(BoryaEntity who, C box, I item, int amount);
    abstract boolean inZone(HomeMemory.Home home, B pos);
    abstract boolean empty(W world, B pos);
    abstract long key(B pos);
    abstract boolean permitted(W world, B pos, S state);
    abstract N encode(S state);
    abstract Cell repairCell(B pos, N state);
    abstract Iterable<B> positions(int[] box);
    abstract S inspect(W world, B pos);
    abstract boolean sidestep(BoryaEntity who, W world, Cell cell, int dx, int dy, int dz, int height);
    abstract S replacement(W world, Cell cell);
    abstract int slot(BoryaEntity who, S state);
    abstract boolean install(W world, Cell cell, S state);
    abstract void use(BoryaEntity who, int slot);
    abstract String stateId(S state);

    final void resetForLoad() {
        chestTarget = null;
        nextSearch = nextMissingReport = nextOffer = nextPlacement = 0L;
        missing.clear();
        snapshot.clear();
        crater.clear();
        structure.clear();
        offered = accepted = paused = ci = false;
        requester = null;
        spent = 0;
        highlightIndex = 0;
    }

    public final boolean captureCi(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (!ErrandWorld.server(who) || home == null) return false;
        ci = true;
        W world = world(who);
        snapshot.clear();
        for (B pos : positions(homeBox(home))) {
            if (snapshot.size() >= SNAPSHOT_LIMIT) break;
            long key = key(pos);
            if (!loadedKey(world, key) || !inZone(home, pos)) continue;
            S state = inspect(world, pos);
            if (permitted(world, pos, state)) snapshot.put(key, encode(state));
        }
        return !snapshot.isEmpty();
    }

    public final boolean prepareCi(BoryaEntity who, U player) {
        HomeMemory.Home home = who.home().home();
        if (!ErrandWorld.server(who) || home == null) return false;
        ci = true;
        if (remaining() == 0 && !detect(world(who), home, player)) return false;
        beginOffer(player == null ? ErrandWorld.id(who) : id(player), ErrandWorld.time(who));
        return true;
    }

    private boolean stepAside(BoryaEntity who, W world, Cell next, long now) {
        int height = (int)Math.ceil(ErrandWorld.height(who));
        int y = ErrandWorld.block(who).getY() - next.pos.getY();
        // Rotate the first candidate if a route turns out to be unreachable.
        for (int i = 0; i < 4; i++) {
            int direction = (int)((now / 20 + i) & 3);
            int dx = direction == 0 ? 2 : direction == 1 ? -2 : 0;
            int dz = direction == 2 ? 2 : direction == 3 ? -2 : 0;
            for (int j = 0; j < 3; j++) {
                if (sidestep(who, world, next, dx, y + (j == 0 ? 0 : j == 1 ? 1 : -1), dz, height)) return true;
            }
        }
        return false;
    }

    final void blast(BoryaEntity who, W world, Map<B, S> before) {
        HomeMemory.Home home = who.home().home();
        if (home == null) return;
        // A paused cell will be confirmed again on resume. New positions need a separate offer.
        java.util.Set<Long> pausedPositions = new java.util.HashSet<>();
        if (paused) {
            for (Cell cell : structure) if (!cell.done) pausedPositions.add(cell.pos.asLong());
            for (Cell cell : crater) if (!cell.done) pausedPositions.add(cell.pos.asLong());
        }
        java.util.Set<Long> changed = new java.util.HashSet<>();
        List<Cell> replacements = new ArrayList<>();
        for (Map.Entry<B, S> entry : before.entrySet()) {
            B pos = entry.getKey();
            if (!inZone(home, pos) || !empty(world, pos)) continue;
            // Even an excluded block (e.g. a chest) invalidates the older wall here.
            long key = key(pos);
            changed.add(key);
            snapshot.remove(key);
            S state = entry.getValue();
            if (!permitted(world, pos, state)) continue;
            if (pausedPositions.contains(key)) {
                replacements.add(repairCell(pos, encode(state)));
            } else if (snapshot.size() < SNAPSHOT_LIMIT) {
                snapshot.put(key, encode(state));
            }
        }
        if (changed.isEmpty()) return;
        structure.removeIf(cell -> changed.contains(cell.pos.asLong()));
        crater.removeIf(cell -> changed.contains(cell.pos.asLong()));
        for (Cell cell : replacements) {
            if (ground(cell, home)) crater.add(cell);
            else structure.add(cell);
        }
        if (!replacements.isEmpty()) crater.sort(java.util.Comparator.comparingInt(c -> c.pos.getY()));
        chestTarget = null;
        if (remaining() == 0) {
            structure.clear();
            crater.clear();
            accepted = offered = paused = false;
            requester = null;
        }
    }

    private void place(BoryaEntity who, W world, P player, Cell cell, boolean craterPass) {
        HomeMemory.Home home = who.home().home();
        if (home == null || !accessible(world, home, player, cell) || !within(cell) || !air(world, cell)) {
            cell.done = true;
            return;
        }
        S state = replacement(world, cell);
        if (state == null) {
            cell.done = true;
            return;
        }
        int slot = slot(who, state);
        if (slot < 0) {
            if (!needsChest(who, world)) cell.skip = true;
            return;
        }
        if (!install(world, cell, state)) {
            cell.skip = true;
            return;
        }
        use(who, slot);
        cell.done = true;
        spent++;
        long now = ErrandWorld.time(who);
        nextPlacement = now + 12;
        walk.anew(now);
        McFriend.LOGGER.info("Боря: ремонт — поставил {} в {} ({})", stateId(state), PositionText.format(cell.pos), craterPass ? "воронка" : "стена");
        if (remaining() == 0) finish(who, player);
    }

    private int highlightIndex;
    final void mark(W world, U player) { mark(world, player, 32); }

    final void mark(W world, U player, int limit) {
        if (player == null) return;
        int total = structure.size() + crater.size();
        for (int n = 0; n < Math.min(limit, total); n++) {
            highlightIndex %= total;
            Cell cell = highlightIndex < structure.size() ? structure.get(highlightIndex) : crater.get(highlightIndex - structure.size());
            if (!cell.done) show(world, player, cell);
            highlightIndex++;
        }
        corners(world, player);
    }
    final java.util.Set<I> missing = new java.util.HashSet<>();
    long nextSearch;

    final boolean detect(W world, HomeMemory.Home home, P player) {
        crater.clear();
        structure.clear();
        minX = minY = minZ = Integer.MAX_VALUE;
        maxX = maxY = maxZ = Integer.MIN_VALUE;
        for (Map.Entry<Long, N> entry : snapshot.entrySet()) {
            Cell cell = restore(world, home, player, entry.getKey(), entry.getValue());
            if (cell == null) continue;
            if (ground(cell, home)) crater.add(cell);
            else structure.add(cell);
            minX = Math.min(minX, cell.pos.getX());
            minY = Math.min(minY, cell.pos.getY());
            minZ = Math.min(minZ, cell.pos.getZ());
            maxX = Math.max(maxX, cell.pos.getX());
            maxY = Math.max(maxY, cell.pos.getY());
            maxZ = Math.max(maxZ, cell.pos.getZ());
        }
        snapshot.keySet().removeIf(key -> loadedKey(world, key));
        crater.sort(java.util.Comparator.comparingInt(cell -> cell.pos.getY()));
        return remaining() > 0;
    }

    final boolean needsChest(BoryaEntity who, W world) {
        long now = ErrandWorld.time(who);
        if (now < nextSearch) return false;
        nextSearch = now + 40L;
        missing.clear();
        for (Cell cell : structure) if (!cell.done) missing.add(material(cell));
        for (Cell cell : crater) if (!cell.done) missing.add(material(cell));
        missing.removeIf(item -> item == null || haveMaterial(who, item));
        if (missing.isEmpty()) return false;
        chestTarget = findMaterials(who, world);
        return chestTarget != null;
    }

    static <T> int collect(Map<T, Integer> demand, java.util.function.ToIntBiFunction<T, Integer> withdraw) {
        int budget = 16;
        for (Map.Entry<T, Integer> entry : demand.entrySet()) {
            int need = entry.getValue();
            if (need <= 0) continue;
            budget -= withdraw.applyAsInt(entry.getKey(), Math.min(need, budget));
            if (budget <= 0) break;
        }
        return 16 - budget;
    }

    final void fetch(BoryaEntity who, W world, P player, long now) {
        HomeMemory.Home home = who.home().home();
        if (home == null || !accessibleChest(world, home, player)) {
            chestTarget = null;
            walk.stop(who);
            return;
        }
        if (!nearChest(who)) {
            if (walk.notLeftPlace(now)) chestTarget = null;
            return;
        }
        walk.stop(who);
        C box = ci || HouseholdChests.mayWork(who) ? openChest(world, home) : null;
        if (box != null) {
            // Access, damage and carried supplies may have changed on the way.
            Map<I, Integer> demand = new LinkedHashMap<>();
            for (List<Cell> cells : java.util.Arrays.asList(structure, crater)) {
                for (Cell cell : cells) {
                    if (cell.done || !accessible(world, home, player, cell)) continue;
                    I item = material(cell);
                    if (missing.contains(item)) demand.merge(item, 1, Integer::sum);
                }
            }
            for (int i = 0; i < HouseholdAccess.size(who); i++) {
                int count = HouseholdAccess.stack(who, i).getCount();
                demand.computeIfPresent(carried(who, i), (item, need) -> need - count);
            }
            collect(demand, (item, amount) -> take(who, box, item, amount));
        }
        chestTarget = null;
        walk.anew(now);
    }

    final boolean eligible(BoryaEntity who, P player) {
        return player != null && canBuild(who, player) && HouseholdChests.mayWork(who)
            && !who.enemy().alert() && !who.hasBagOverflow();
    }

    static final int SNAPSHOT_LIMIT = 4096;
    static final int CRATER_DEPTH = 4;
    static final long OFFER_DURATION = 20 * 20L;
    static final long RETRY_DELAY = 20 * 30L;
    final TowardTheChest walk = new TowardTheChest(16.0);
    final Map<Long, N> snapshot = new LinkedHashMap<>();
    final List<Cell> crater = new ArrayList<>();
    final List<Cell> structure = new ArrayList<>();
    UUID requester;
    boolean offered;
    boolean accepted;
    boolean paused;
    boolean ci;
    long reviewUntil;
    long nextOffer;
    long nextPlacement;
    int minX, minY, minZ, maxX, maxY, maxZ;
    int spent;
    B chestTarget;
    long nextMissingReport;

    public void offer(BoryaEntity who) {
        W world = world(who);
        if (world == null) return;
        long now = ErrandWorld.time(who);
        HomeMemory.Home home = who.home().home();
        if (ci || (accepted && !paused)) return;
        if (offered || paused) {
            U player = requester(world);
            if (offered && reviewUntil <= 0L) reviewUntil = now + OFFER_DURATION;
            if (!ci && (!eligible(who, player) || (!paused && now >= reviewUntil))) {
                if (!paused && now >= reviewUntil) discard(now);
                else if (!paused) offered = false;
                return;
            }
            if (!paused && now % 10 == 0) mark(world, player);
            return;
        }
        if (home == null || now < nextOffer || now % 10 != 0) return;
        if (remaining() == 0 && (snapshot.isEmpty() || !detect(world, home, null))) return;
        U player = nearby(who, 12);
        if (!eligible(who, player)) return;
        if (!propose(who, player)) return;
        beginOffer(id(player), now);
        tell(player, "mcfriend.repair.offer", false, remaining());
    }

    public boolean interact(BoryaEntity who, P player) {
        if (!offered && !paused && !accepted) return false;
        if (!id(player).equals(requester) || !eligible(who, player)) return false;
        W world = world(who);
        long now = ErrandWorld.time(who);
        if (sneaking(player)) {
            if (accepted) {
                paused = true;
                accepted = false;
                tell(player, "mcfriend.repair.paused", true, remaining());
            } else {
                discard(now);
                tell(player, "mcfriend.repair.declined", true);
            }
            return true;
        }
        if (paused) {
            if (!eligible(who, player)) return true;
            paused = false;
            accepted = true;
            reviewUntil = now + 20 * 180L;
            tell(player, "mcfriend.repair.resumed", true, remaining());
            return true;
        }
        if (accepted) return true;
        if (now >= reviewUntil || !eligible(who, player) || remaining() == 0) {
            discard(now);
            tell(player, "mcfriend.repair.changed", true);
        } else {
            accepted = true;
            offered = false;
            reviewUntil = now + 20 * 180L;
            spent = 0;
        }
        return true;
    }

    final void writeProgress(CompanionTag repair) {
        repair.putBoolean("Offered", offered);
        repair.putBoolean("Accepted", accepted);
        repair.putBoolean("Paused", paused);
        repair.putBoolean("Ci", ci);
        repair.putLong("ReviewUntil", reviewUntil);
        repair.putInt("Spent", spent);
        repair.putIntArray("Bounds", new int[]{minX, minY, minZ, maxX, maxY, maxZ});
        if (requester != null) repair.putUuid("Who", requester);
    }

    final void readProgress(CompanionTag repair) {
        offered = repair.getBoolean("Offered");
        accepted = repair.getBoolean("Accepted");
        paused = repair.getBoolean("Paused");
        ci = Boolean.getBoolean("mcfriend.repairAcceptance") && repair.getBoolean("Ci");
        reviewUntil = repair.getLong("ReviewUntil");
        spent = repair.getInt("Spent");
        int[] bounds = repair.getIntArray("Bounds");
        if (bounds.length == 6) {
            minX = bounds[0]; minY = bounds[1]; minZ = bounds[2];
            maxX = bounds[3]; maxY = bounds[4]; maxZ = bounds[5];
        }
        requester = repair.uuid("Who");
    }

    final void checkProgress() {
        if (remaining() == 0) {
            crater.clear();
            structure.clear();
            offered = accepted = paused = false;
            reviewUntil = 0L;
        } else if (accepted && reviewUntil <= 0L) {
            accepted = false;
            paused = remaining() > 0;
        } else if (accepted) {
            paused = false;
        }
    }

    public boolean acceptCi(BoryaEntity who) {
        if (remaining() == 0) return false;
        ci = true;
        accepted = true;
        offered = false;
        paused = false;
        reviewUntil = ErrandWorld.time(who) + 20 * 180L;
        spent = 0;
        return true;
    }

    public void pauseCi() {
        if (accepted || offered) {
            paused = true;
            accepted = false;
        }
    }

    public boolean resumeCi(BoryaEntity who) {
        if (!paused || remaining() == 0) return false;
        paused = false;
        accepted = true;
        reviewUntil = ErrandWorld.time(who) + 20 * 180L;
        return true;
    }

    public String status() {
        return "remaining=" + remaining()
            + " crater=" + open(crater)
            + " structure=" + open(structure)
            + " spent=" + spent
            + " accepted=" + accepted
            + " paused=" + paused
            + " bounds=" + minX + "," + minY + "," + minZ + ":" + maxX + "," + maxY + "," + maxZ;
    }

    // Let repairs draw exactly the requested amount before idle stock collection resumes.
    boolean defersRestock(long now) {
        return offered || accepted || (spent > 0 && now < nextOffer);
    }

    public int remaining() {
        return open(crater) + open(structure);
    }

    public int spent() {
        return spent;
    }

    public int[] bounds() {
        return new int[]{minX, minY, minZ, maxX, maxY, maxZ};
    }

    @Override public String name() { return "чинит дом"; }
    @Override public int rank() { return 14; }
    @Override public boolean claims(BoryaEntity who) { return accepted && !paused && remaining() > 0; }

    @Override
    public void begin(BoryaEntity who) {
        long now = ErrandWorld.time(who);
        walk.anew(now);
        nextPlacement = now + 20;
        chestTarget = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        W world = world(who);
        long now = ErrandWorld.time(who);
        HomeMemory.Home home = who.home().home();
        P player = ci ? null : requester(world);
        if (accepted && reviewUntil <= 0L) reviewUntil = now + 20 * 180L;
        if (home == null || (!ci && !eligible(who, player)) || now >= reviewUntil) {
            if (!ci) {
                accepted = false;
                paused = remaining() > 0;
            }
            return;
        }
        prune(world);
        if (remaining() == 0) {
            finish(who, player);
            return;
        }
        if (chestTarget != null) {
            fetch(who, world, player, now);
            return;
        }
        Cell next = pick(world, structure);
        boolean craterPass = false;
        if (next == null) {
            next = pick(world, crater);
            craterPass = next != null;
        }
        if (next == null) {
            if (needsChest(who, world)) return;
            reportMissing(player, now);
            return;
        }
        double dx = who.getX() - next.pos.getX() - 0.5;
        double dy = who.getY() + 1.0 - next.pos.getY() - 0.5;
        double dz = who.getZ() - next.pos.getZ() - 0.5;
        if (dx * dx + dy * dy + dz * dz > 30.25 && !walk.alongWillReach(who, next.pos, 1.8)) {
            if (walk.notLeftPlace(now)) {
                next.skip = true;
            }
            return;
        }
        if (HomeRepair.intersects(who, next)) {
            // Skipping our own occupied cell forever leaves the last wall or crater unfinished.
            if (now >= nextPlacement) {
                if (!stepAside(who, world, next, now)) next.skip = true;
                nextPlacement = now + 20;
            }
            return;
        }
        walk.stop(who);
        if (now < nextPlacement) return;
        if (HomeRepair.occupied(who, next)) {
            next.skip = true;
            return;
        }
        place(who, world, player, next, craterPass);
    }

    @Override public boolean done(BoryaEntity who) { return !accepted || paused; }

    @Override
    public void end(BoryaEntity who) {
        walk.stop(who);
        chestTarget = null;
    }

    abstract boolean loaded(W world, Cell cell);
    abstract boolean air(W world, Cell cell);

    private boolean within(Cell cell) {
        return cell.pos.getX() >= minX && cell.pos.getX() <= maxX && cell.pos.getY() >= minY && cell.pos.getY() <= maxY
            && cell.pos.getZ() >= minZ && cell.pos.getZ() <= maxZ;
    }

    void prune(W world) {
        pruneList(world, crater);
        pruneList(world, structure);
    }

    void pruneList(W world, List<Cell> cells) {
        for (Cell cell : cells) {
            if (cell.done) continue;
            if (!loaded(world, cell)) continue;
            if (!within(cell)) {
                cell.done = true;
                continue;
            }
            if (!air(world, cell)) cell.done = true;
        }
    }

    Cell pick(W world, List<Cell> cells) {
        for (Cell cell : cells) {
            if (cell.done || cell.skip || !loaded(world, cell)) continue;
            if (!air(world, cell)) {
                cell.done = true;
                continue;
            }
            return cell;
        }
        for (Cell cell : cells) cell.skip = false;
        return null;
    }

    void reportMissing(P player, long now) {
        if (player != null && now >= nextMissingReport) {
            nextMissingReport = now + 80;
            tell(player, "mcfriend.repair.remaining", true, remaining());
        }
    }

    void finish(BoryaEntity who, P player) {
        accepted = false;
        offered = false;
        paused = false;
        structure.clear();
        crater.clear();
        chestTarget = null;
        nextOffer = ErrandWorld.time(who) + RETRY_DELAY;
        if (player != null) tell(player, "mcfriend.repair.done", true, spent);
        McFriend.LOGGER.info("Боря: ремонт — закончил, блоков {}", spent);
    }

    void beginOffer(UUID who, long now) {
        requester = who;
        offered = true;
        accepted = false;
        paused = false;
        reviewUntil = now + OFFER_DURATION;
    }

    void discard(long now) {
        offered = false;
        accepted = false;
        paused = false;
        crater.clear();
        structure.clear();
        requester = null;
        nextOffer = now + RETRY_DELAY;
    }

    static boolean repairable(HomeMemory.Home home, int bx, int by, int bz) {
        if (by < home.lower() - CRATER_DEPTH || by > home.top()) return false;
        float[] x = home.cornerX();
        float[] z = home.cornerZ();
        int n = x.length;
        double px = bx + 0.5;
        double pz = bz + 0.5;
        if (n < 3) return Math.abs(px - home.x()) <= 8 && Math.abs(pz - home.z()) <= 8;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) return false;
        }
        return true;
    }

    static int[] homeBox(HomeMemory.Home home) {
        float[] xs = home.cornerX();
        float[] zs = home.cornerZ();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < xs.length; i++) {
            minX = Math.min(minX, (int) Math.floor(xs[i]));
            maxX = Math.max(maxX, (int) Math.ceil(xs[i]));
            minZ = Math.min(minZ, (int) Math.floor(zs[i]));
            maxZ = Math.max(maxZ, (int) Math.ceil(zs[i]));
        }
        if (xs.length < 3) {
            minX = (int) Math.floor(home.x()) - 8;
            maxX = (int) Math.ceil(home.x()) + 8;
            minZ = (int) Math.floor(home.z()) - 8;
            maxZ = (int) Math.ceil(home.z()) + 8;
        }
        return new int[]{minX, home.lower() - CRATER_DEPTH, minZ, maxX, home.top(), maxZ};
    }

    static int open(List<Cell> cells) {
        int n = 0;
        for (Cell cell : cells) if (!cell.done) n++;
        return n;
    }

    static boolean singleItem(String name, java.util.function.Supplier<String> value) {
        switch (name) {
            case "part": case "hinge": case "candles": case "eggs":
            case "pickles": case "layers": case "flower_amount":
                return false;
            case "type": return !"double".equals(value.get());
            case "half": return !"upper".equals(value.get()) && !"lower".equals(value.get());
            default: return true;
        }
    }

    static <T> boolean rebuildable(boolean air, java.util.function.BooleanSupplier fluid,
            java.util.function.BooleanSupplier material, Iterable<T> properties,
            java.util.function.Function<T, String> key, java.util.function.Function<T, String> value,
            java.util.function.BooleanSupplier protectedBlock, java.util.function.BooleanSupplier solid) {
        if (air || fluid.getAsBoolean() || !material.getAsBoolean()) return false;
        for (T property : properties) {
            if (!singleItem(key.apply(property), () -> value.apply(property))) return false;
        }
        return !protectedBlock.getAsBoolean() && solid.getAsBoolean();
    }

    static boolean craterMaterial(boolean terrain, double y, HomeMemory.Home home) {
        return terrain && y < home.lower();
    }

    abstract CompanionTag wrap(N tag);
    abstract N unwrap(CompanionTag tag);

    final void writeRepair(CompanionTag tag) {
        if (snapshot.isEmpty() && remaining() == 0) return;
        CompanionTag repair = new CompanionTag();
        writeProgress(repair);
        List<CompanionTag> snap = new ArrayList<>();
        snapshot.forEach((pos, state) -> snap.add(storedCell(pos, wrap(state))));
        repair.putChildren("PendingBlast", snap);
        repair.putChildren("Crater", writeCells(crater));
        repair.putChildren("Structure", writeCells(structure));
        tag.put("HomeRepair", repair);
    }

    private static CompanionTag storedCell(long position, CompanionTag state) {
        CompanionTag tag = new CompanionTag();
        tag.putLong("P", position);
        tag.put("S", state);
        return tag;
    }

    private static List<CompanionTag> writeCells(List<Cell> cells) {
        List<CompanionTag> result = new ArrayList<>();
        for (Cell cell : cells) {
            CompanionTag tag = storedCell(cell.pos.asLong(), new CompanionTag(cell.state));
            tag.putBoolean("D", cell.done);
            result.add(tag);
        }
        return result;
    }

    final void readRepair(CompanionTag tag) {
        resetForLoad();
        if (!tag.contains("HomeRepair")) return;
        CompanionTag repair = tag.child("HomeRepair");
        readProgress(repair);
        java.util.Set<Long> positions = new java.util.HashSet<>();
        readCells(new HomeRepair.Entries(repair, "PendingBlast"), null, positions);
        readCells(new HomeRepair.Entries(repair, "Crater"), crater, positions);
        readCells(new HomeRepair.Entries(repair, "Structure"), structure, positions);
        checkProgress();
    }

    // Read through a bounded native list view. Do not copy untrusted lists before enforcing the cap.
    private void readCells(HomeRepair.Entries list, List<Cell> cells, java.util.Set<Long> positions) {
        for (int i = 0; i < list.size() && i < SNAPSHOT_LIMIT && positions.size() < SNAPSHOT_LIMIT; i++) {
            CompanionTag tag = list.at(i);
            if (tag == null) continue;
            CompanionTag state = savedState(tag);
            if (state.getString("Name").isEmpty()) continue;
            long pos = tag.getLong("P");
            if (cells == null) {
                snapshot.putIfAbsent(pos, unwrap(state));
            } else if (positions.add(pos)) {
                Cell cell = repairCell(unpack(pos), unwrap(state));
                cell.done = tag.getBoolean("D");
                cells.add(cell);
            }
        }
    }

    static CompanionTag savedState(CompanionTag cell) {
        CompanionTag state = cell.child("S");
        if (!state.getString("Name").isEmpty()) return state;
        // Early saves only recorded the block identifier under B.
        state = new CompanionTag();
        state.putString("Name", cell.getString("B"));
        return state;
    }
}
