package net.donila.friend.task;
import net.donila.friend.task.HomeBuilding.Plan;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BuildingProgress;

abstract class BuildingRoutine<W, P, U extends P, B, D, M> implements Task {
    abstract W world(BoryaEntity who);
    abstract U requester(W world);
    abstract U nearby(BoryaEntity who, double range);
    abstract void mark(W world, U player);
    abstract boolean canBuild(BoryaEntity who, P player);
    abstract UUID id(P player);
    abstract boolean sneaking(P player);
    abstract boolean propose(BoryaEntity who, U player);
    abstract void tell(P player, String key, boolean overlay, Object... args);
    abstract Iterable<B> anchors(U player, int horizontal, int vertical);
    abstract Iterable<D> directions();
    abstract B offset(B from, D direction, int steps);
    abstract boolean inHome(W world, HomeMemory.Home home, B pos);
    abstract boolean inBorder(W world, B pos);
    abstract M blockAt(W world, B pos);
    abstract boolean same(W world, B pos, M block);
    abstract boolean fence(M block);
    abstract boolean masonry(M block);
    abstract boolean supportedGap(W world, B pos);
    abstract Plan proposal(B start, B end, M block, List<B> gap);
    abstract boolean endpoints(W world, HomeMemory.Home home);
    abstract boolean available(W world, HomeMemory.Home home, P player, int index);
    abstract boolean install(W world, int index);
    abstract void spend(BoryaEntity who, int slot);

    final boolean inside(W world, HomeMemory.Home home, B pos) {
        return inHome(world, home, pos) && inBorder(world, pos);
    }

    private Plan survey(W world, U player, HomeMemory.Home home, boolean walls, int limit) {
        Plan continuation = null;
        for (B anchor : anchors(player, 4, 2)) {
            if (!inHome(world, home, anchor)) continue;
            M block = blockAt(world, anchor);
            if (!fence(block) && !(walls && masonry(block))) continue;
            for (D direction : directions()) {
                List<B> gap = new ArrayList<>();
                for (int step = 1; step <= limit + 1; step++) {
                    B next = offset(anchor, direction, step);
                    if (!inHome(world, home, next)) break;
                    if (!gap.isEmpty() && same(world, next, block)) return proposal(anchor, next, block, gap);
                    if (step > limit || !supportedGap(world, next)) break;
                    gap.add(next);
                }
                if (continuation == null && walls && masonry(block) && gap.size() >= 3) {
                    B previous = offset(anchor, direction, -1);
                    if (inside(world, home, previous) && same(world, previous, block)) {
                        continuation = proposal(previous, anchor, block, new ArrayList<>(gap.subList(0, 3)));
                    }
                }
            }
        }
        return continuation;
    }
    private boolean valid(W world, HomeMemory.Home home, P player, int from) {
        if (home == null || !endpoints(world, home)) return false;
        for (int i = from; i < plan.blocks.size(); i++) {
            if (!available(world, home, player, i)) return false;
        }
        return true;
    }
    abstract boolean occupied(W world, int index);
    static int materialSlot(BoryaEntity who, Object item) {
        if (item == null) return -1;
        for (int slot = 0; slot < HouseholdAccess.size(who); slot++) {
            if (HouseholdAccess.stack(who, slot).getItem() == item) return slot;
        }
        return -1;
    }

    private boolean place(BoryaEntity who, W world, int index) {
        int slot = materialSlot(who, plan.block.asItem());
        if (slot < 0 || !install(world, index)) return false;
        spend(who, slot);
        return true;
    }

    static boolean builder(boolean available, java.util.function.DoubleSupplier distance,
            java.util.function.BooleanSupplier enabled) {
        return available && distance.getAsDouble() <= 144 && enabled.getAsBoolean();
    }
    abstract Object material();

    final boolean eligible(BoryaEntity who, P player) {
        return player != null && canBuild(who, player) && HouseholdChests.mayWork(who)
            && !who.enemy().alert() && !who.hasBagOverflow();
    }

    static int gapLimit(boolean walls, boolean fences) {
        return walls ? 8 : fences ? 4 : 2;
    }

    private static final long OFFER_DURATION = 20 * 20L;
    private static final long RETRY_DELAY = 20 * 60L;
    private final TowardTheChest walk = new TowardTheChest(16.0);
    Plan plan;
    UUID requester;
    private long reviewUntil;
    private long nextOffer;
    private long nextPlacement;
    private boolean accepted;
    private int index;

    public void offer(BoryaEntity who) {
        W world = world(who);
        long now = ErrandWorld.time(who);
        if (plan != null) {
            if (accepted) {
                if (now >= reviewUntil) clear(now);
                return;
            }
            U player = requester(world);
            if (!eligible(who, player) || now >= reviewUntil) {
                clear(now);
            } else if (now % 10 == 0) {
                mark(world, player);
            }
            return;
        }
        if (!BoryaSkills.learned(BoryaSkills.BUILD_UNLOCK) || now < nextOffer || now % 40 != 0
                || !who.tasks().withoutDoes() || who.hasBagOverflow()) return;

        U player = nearby(who, 6);
        if (!eligible(who, player)) return;
        HomeMemory.Home home = who.home().home();
        if (home == null || !BoryaBed.inHome(home, ErrandWorld.block(who))) return;
        boolean walls = BuildingProgress.learned(BoryaSkills.BUILD_II);
        Plan candidate = survey(world, player, home, walls, gapLimit(walls, BuildingProgress.learned(BoryaSkills.BUILD_I)));
        if (candidate == null || !propose(who, player)) return;
        this.plan = candidate;
        this.requester = id(player);
        this.reviewUntil = now + OFFER_DURATION;
        this.index = 0;
        tell(player, "mcfriend.build.offer", false, candidate.blocks.size());
    }

    public boolean interact(BoryaEntity who, P player) {
        if (plan == null || !id(player).equals(requester)) return false;
        W world = world(who);
        long now = ErrandWorld.time(who);
        if (sneaking(player)) {
            clear(now);
            tell(player, "mcfriend.build.stopped", true);
            return true;
        }
        if (accepted) return true;
        if (now >= reviewUntil || !eligible(who, player) || !valid(world, who.home().home(), player, 0)) {
            clear(now);
            tell(player, "mcfriend.build.changed", true);
        } else if (HouseholdChests.howManyInSack(who, stack -> stack.getItem() == plan.block.asItem()) < plan.blocks.size()) {
            tell(player, "mcfriend.build.materials", true,
                plan.blocks.size(), material());
        } else {
            accepted = true;
            reviewUntil = now + 20 * 60L;
        }
        return true;
    }

    @Override public String name() { return "достраивает"; }
    @Override public int rank() { return 13; }
    @Override public boolean claims(BoryaEntity who) { return accepted && plan != null; }

    @Override
    public void begin(BoryaEntity who) {
        long now = ErrandWorld.time(who);
        walk.anew(now);
        nextPlacement = now;
    }

    @Override
    public void tick(BoryaEntity who) {
        W world = world(who);
        long now = ErrandWorld.time(who);
        P player = requester(world);
        if (!eligible(who, player) || now >= reviewUntil || !valid(world, who.home().home(), player, index)) {
            clear(now);
            return;
        }
        if (!walk.alongWillReach(who, plan.blocks.get(index), 1.8)) {
            if (walk.notLeftPlace(now)) clear(now);
            return;
        }
        walk.stop(who);
        if (now < nextPlacement || occupied(world, index)) return;
        if (!place(who, world, index)) {
            clear(now);
            return;
        }
        nextPlacement = now + 12;
        if (++index == plan.blocks.size()) {
            clear(now);
            if (BuildingProgress.completedProject()) {
                tell(player, "mcfriend.build.point", true);
            }
        } else {
            walk.anew(now);
        }
    }

    @Override public boolean done(BoryaEntity who) { return plan == null; }

    @Override
    public void end(BoryaEntity who) {
        walk.stop(who);
        clear(ErrandWorld.time(who));
    }

    private void clear(long now) {
        plan = null;
        requester = null;
        accepted = false;
        nextOffer = now + RETRY_DELAY;
    }

}
