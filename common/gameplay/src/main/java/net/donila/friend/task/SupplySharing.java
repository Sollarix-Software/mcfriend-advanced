package net.donila.friend.task;
import net.donila.friend.entity.BoryaEntity;

/** Делится едой и факелами из мешка, оставляя себе запас. */
abstract class SupplySharing<P> implements Task {
    abstract P player(BoryaEntity who);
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
    private P owner;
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
        if (!approach.ready(who)) return false;
        P player = player(who);
        if (player == null || !active(who, player)
            || distance(who, player) > 8.0 || who.inFaint() || who.isSleeping()) {
            return false;
        }
        long now = ErrandWorld.time(who);
        if (hungry(player) && now >= who.friendshipState().lastShareFood + 1200 && giftSize(count(who, true)) > 0) {
            this.owner = player;
            this.food = true;
            return true;
        }
        if (dark(who, player) && now >= who.friendshipState().lastShareTorch + 900 && giftSize(count(who, false)) > 0
            && !holdingLight(player)) {
            this.owner = player;
            this.food = false;
            return true;
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.owner == null || !present(who, owner) || HouseholdAccess.world(who) == null) {
            end(who);
            return;
        }
        if (distance(who, owner) > 2.5 || !visible(who, owner)) {
            if (!advance(approach, who, owner, 1.1)) end(who);
            return;
        }
        if (this.food) {
            if (!hungry(owner) || !give(who, owner, true)) {
                end(who);
                return;
            }
            who.friendshipState().lastShareFood = ErrandWorld.time(who);
            answer(who, owner, "friendship_food");
        } else {
            if (holdingLight(owner) || !dark(who, owner)
                    || !give(who, owner, false)) {
                end(who);
                return;
            }
            who.friendshipState().lastShareTorch = ErrandWorld.time(who);
            answer(who, owner, "friendship_torch");
        }
        this.owner = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.owner = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.owner == null;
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
