package net.donila.friend.task;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;

/** Делится едой и факелами из мешка, оставляя себе запас. */
abstract class SupplySharing<P> implements Task {
    abstract P player(BoryaEntity who);
    abstract Iterable<? extends P> players(BoryaEntity who);
    abstract UUID id(P player);
    abstract boolean active(BoryaEntity who, P player);
    abstract boolean present(BoryaEntity who, P player);
    abstract double distance(BoryaEntity who, P player);
    abstract boolean visible(BoryaEntity who, P player);
    abstract boolean advance(HelpApproach approach, BoryaEntity who, P player, double speed);
    abstract boolean hungry(P player);
    abstract boolean dark(BoryaEntity who, P player);
    abstract boolean holdingLight(P player);
    abstract boolean give(BoryaEntity who, P player, boolean food);
    abstract void answer(BoryaEntity who, P player, String id);

    private final HelpApproach approach = new HelpApproach();
    private P recipient;
    private boolean guest;
    private int nextCheck;
    private boolean food;

    @Override
    public String name() {
        return "Поделиться припасами";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        int age = ErrandWorld.age(who);
        if (age < nextCheck || !approach.ready(who) || who.inFaint() || who.isSleeping()
                || !ErrandWorld.server(who)) return false;
        nextCheck = age + 10;
        if (!FriendshipProgress.learned(FriendshipRules.SHARE_SUPPLIES)) return false;
        long now = ErrandWorld.time(who);
        P owner = player(who);
        boolean nearby = owner != null && eligible(who, owner, false);
        if (now >= who.friendshipState().lastShareFood + 1200 && giftSize(count(who, true)) > 0) {
            boolean ownerNeedsFood = nearby && hungry(owner) && visible(who, owner);
            boolean assigned = who.ownerId().isPresent() || who.home().home() != null && who.home().home().whose() != null;
            P target = ownerNeedsFood && assigned ? owner : hungryFriend(who);
            if (target == null && ownerNeedsFood) target = owner;
            if (target != null) {
                recipient = target;
                guest = target != owner;
                food = true;
                return true;
            }
        }
        if (nearby && now >= who.friendshipState().lastShareTorch + 900 && dark(who, owner)
                && !holdingLight(owner) && giftSize(count(who, false)) > 0) {
            recipient = owner;
            guest = false;
            food = false;
            return true;
        }
        return false;
    }

    private boolean eligible(BoryaEntity who, P player, boolean guest) {
        if (distance(who, player) > 8.0 || !active(who, player)) return false;
        return guest ? who.isFriend(id(player)) : !who.keepsDistance(id(player)) && present(who, player);
    }

    private P hungryFriend(BoryaEntity who) {
        P nearest = null;
        double best = Double.MAX_VALUE;
        for (P other : players(who)) {
            if (!eligible(who, other, true) || !hungry(other)) continue;
            double range = distance(who, other);
            if (range < best && visible(who, other)) {
                best = range;
                nearest = other;
            }
        }
        return nearest;
    }

    @Override
    public void begin(BoryaEntity who) {
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (recipient == null || HouseholdAccess.world(who) == null || who.inFaint() || who.isSleeping()
                || !FriendshipProgress.learned(FriendshipRules.SHARE_SUPPLIES)
                || !eligible(who, recipient, guest) || (food && !hungry(recipient))) {
            end(who);
            return;
        }
        if (distance(who, recipient) > 2.5 || !visible(who, recipient)) {
            if (!advance(approach, who, recipient, 1.1)) end(who);
            return;
        }
        if ((food || !holdingLight(recipient) && dark(who, recipient)) && give(who, recipient, food)) {
            if (food) who.friendshipState().lastShareFood = ErrandWorld.time(who);
            else who.friendshipState().lastShareTorch = ErrandWorld.time(who);
            answer(who, recipient, food ? "friendship_food" : "friendship_torch");
        }
        end(who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (recipient != null) who.getNavigation().stop();
        recipient = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return recipient == null;
    }

    static boolean needsFood(int food, float health) {
        return food <= 8 || health <= 8.0F && food < 20;
    }

    static boolean needsLight(int light, boolean underground, boolean night) {
        return light <= 2 && (underground || night);
    }

    static int giftSize(int available) {
        return Math.min(2, Math.max(0, available - 2));
    }

    static int count(BoryaEntity who, boolean food) {
        int n = 0;
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            if (ShareSupplies.matches(HouseholdAccess.stack(who, i), food)) n += HouseholdAccess.stack(who, i).getCount();
        }
        return n;
    }

    /** Never charge a second stack if a placement callback refused or replaced
     * the first one. Refund the exact item, including all its native components. */
    abstract static class Torch<D> {
        abstract Iterable<D> horizontal();
        abstract boolean emptyAt(D side);
        abstract void floor(int slot);
        abstract void wall(D facing);
        abstract boolean survives();
        abstract boolean place();
        abstract void debit();
        abstract boolean canRestore(int slot);
        abstract void restore();
        abstract void returnToBag(BoryaEntity who);

        final boolean give(BoryaEntity who, java.util.function.BiConsumer<Integer, Integer> fallback) {
            int take = giftSize(count(who, false));
            if (take <= 0) return false;
            for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
                if (!ShareSupplies.matches(HouseholdAccess.stack(who, i), false)) continue;
                for (D side : horizontal()) {
                    if (!emptyAt(side)) continue;
                    floor(i);
                    if (!survives()) {
                        for (D facing : horizontal()) {
                            wall(facing);
                            if (survives()) break;
                        }
                    }
                    if (!survives()) continue;
                    debit();
                    boolean placed = false;
                    try {
                        placed = place();
                        return placed;
                    } finally {
                        if (!placed) {
                            if (canRestore(i)) restore();
                            else returnToBag(who);
                        }
                        HouseholdAccess.changed(who);
                    }
                }
                break;
            }
            return share(who, false, take, fallback);
        }
    }

    static boolean share(BoryaEntity who, boolean food, int remaining, java.util.function.BiConsumer<Integer, Integer> give) {
        if (remaining <= 0) return false;
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots() && remaining > 0; i++) {
            if (!ShareSupplies.matches(HouseholdAccess.stack(who, i), food)) continue;
            int n = Math.min(remaining, HouseholdAccess.stack(who, i).getCount());
            give.accept(i, n);
            remaining -= n;
        }
        HouseholdAccess.changed(who);
        return true;
    }
}
