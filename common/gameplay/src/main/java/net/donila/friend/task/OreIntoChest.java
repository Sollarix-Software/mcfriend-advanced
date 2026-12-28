package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;


public final class OreIntoChest extends OreAccess implements Task {
    static final int RANK = 1;
    static final int LOOK_EVERY = 40;
    static final int NO_CHEST = 200;
    static final double FAR = 64.0;
    static final int WILL_REACH = 1200;
    static final int BY_CHEST = 10;
    static final int CHEST = 4;
    private long lookIn = -4611686018427387904L;
    private boolean ended;
    private int step2;
    private long pauseTo;
    private long with;
    private int trip = -1;
    private int sentOffIn = -1073741824;
    private int chest2;
    private int placed;

    @Override
    public String name() {
        return "кладёт руду в сундук";
    }

    @Override
    public String doing() {
        return this.chest == null ? "" : "сундук " + PositionText.format(this.chest);
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        }

        if (Pickaxe.can() && !who.ordered() && !who.isSleeping() && !ErrandWorld.wet(who) && !who.inFaint() && HouseholdAccess.world(who) != null) {
            Task now2 = who.tasks().current();
            if (now2 != null && !(now2 instanceof NothingToDo) && !(now2 instanceof HomeIdle)) {
                return false;
            }

            long t = ErrandWorld.time(who);
            if (t - this.lookIn < 40L) {
                return this.decision != null;
            }

            this.lookIn = t;
            this.decision = null;
            if (who.home().home() != null && who.stockBlock().byOwnHome(who) && !carry(who).isEmpty()) {
                findChest(who);
                if (this.decision == null) {
                    this.lookIn = t + 200L;
                }

                return this.decision != null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static Cargo carry(BoryaEntity who) {
        Cargo ore = new Cargo();
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (Underground.ore2(HouseholdAccess.stack(who, i))) {
                ore.merge(HouseholdAccess.stack(who, i).getItem(), HouseholdAccess.stack(who, i).getCount(), Integer::sum);
            }
        }
        ore.replaceAll((item, n) -> n - who.underGround().your(item));
        ore.values().removeIf(n -> n <= 0);
        IronThings.leftBehindOneself(who, ore);
        return ore;
    }

    static boolean better(int type, double distance, int current, double nearest) {
        return distance <= FAR * FAR && (type < current || type == current && distance < nearest);
    }

    private void findChest(BoryaEntity who) {
        this.decision = null;
        HomeMemory.Home home = who.home().home();
        if (home == null || Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) > 88) return;
        Cargo ore = carry(who);
        if (ore.isEmpty()) return;
        ore.around(home, 24).forEach(p -> {
            if (!loaded(HouseholdAccess.world(who), p) || !storage(HouseholdAccess.world(who), p)
                    || Box.trapped(HouseholdAccess.world(who), p) || !BoryaBed.inHome(home, p)) return;
            double d = distance(who, p);
            if (d > FAR * FAR) return;
            ore.open(who, p);
            if (ore.box == null) return;
            boolean space = false;
            int type = 2;
            for (int i = 0; i < ore.sizeOfBox(); i++) {
                if (ore.item(i).isEmpty()) {
                    space = true;
                } else if (ore.containsKey(ore.item(i).getItem())) {
                    type = 0;
                    if (ore.item(i).getCount() < ore.limit(i)) space = true;
                } else if (Underground.ore2(ore.item(i))) {
                    type = Math.min(type, 1);
                }
            }
            if (space && better(type, d, ore.type, ore.nearest)) {
                ore.best = immutable(p);
                ore.type = type;
                ore.nearest = d;
            }
        });
        this.decision = ore.best;
    }

    private int deposit(BoryaEntity who) {
        Cargo ore = carry(who);
        ore.open(who, chest);
        if (ore.box == null) return 0;
        int moved = 0;
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (HouseholdAccess.stack(who, i).isEmpty()) continue;
            Integer left = ore.get(HouseholdAccess.stack(who, i).getItem());
            if (left == null || left <= 0) continue;
            int amount = Math.min(left, HouseholdAccess.stack(who, i).getCount());
            int accepted = ore.insert(who, i, amount);
            if (accepted <= 0) continue;
            ore.put(HouseholdAccess.stack(who, i).getItem(), left - accepted);
            who.pickaxe().fromGave(HouseholdAccess.stack(who, i).getItem(), accepted);
            ore.debit(who, i, accepted);
            moved += accepted;
        }
        ore.changed(who);
        return moved;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = this.decision == null;
        this.chest = this.decision;
        this.decision = null;
        this.step2 = 0;
        this.with = ErrandWorld.time(who);
        this.trip = -1;
        this.sentOffIn = -1073741824;
        this.chest2 = 1;
        this.placed = 0;
        if (!this.ended) {
            McFriend.LOGGER.info("Боря: дома — несу руду в сундук {}: {}", PositionText.format(this.chest), carry(who));
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && HouseholdAccess.world(who) != null) {
            long var9 = ErrandWorld.time(who);
            if (this.chest == null || !storage(HouseholdAccess.world(who), this.chest)) {
                this.far2(who);
            } else if (this.step2 == 0) {
                double dx = who.getX() - (this.chest.getX() + 0.5);
                double dz = who.getZ() - (this.chest.getZ() + 0.5);
                if (Math.hypot(dx, dz) <= 1.8 && Math.abs(who.getY() - this.chest.getY()) < 2.5) {
                    this.stop(who);
                    Box.open(HouseholdAccess.world(who), this.chest);
                    this.opens = this.chest;
                    HouseholdAccess.look(who, chest);
                    this.step2 = 1;
                    this.pauseTo = var9 + 10L;
                } else if (var9 - this.with > 1200L) {
                    McFriend.LOGGER.info("Боря: дома — до сундука {} с рудой не дошёл", PositionText.format(this.chest));
                    this.ended = true;
                } else {
                    if (ErrandWorld.age(who) - this.sentOffIn >= 20) {
                        this.sentOffIn = ErrandWorld.age(who);
                        if (who.sendTo(this.chest)) {
                            this.trip = who.trip();
                        }
                    }
                }
            } else {
                HouseholdAccess.look(who, chest);
                if (var9 >= this.pauseTo) {
                    if (this.step2 == 1) {
                        int n = deposit(who);
                        this.placed += n;
                        McFriend.LOGGER.info("Боря: дома — положил руду в сундук {}: {} шт.", PositionText.format(this.chest), n);
                        HouseholdAccess.swing(who);
                        this.step2 = 2;
                        this.pauseTo = var9 + 10L;
                    } else {
                        this.closes2(who);
                        this.far2(who);
                    }
                }
            }
        }
    }

    private void far2(BoryaEntity who) {
        this.closes2(who);
        if (this.chest2 < CHEST && !carry(who).isEmpty()) {
            findChest(who);
            if (decision != null && !decision.equals(this.chest)) {
                this.chest = decision;
                this.decision = null;
                this.chest2++;
                this.step2 = 0;
                this.with = ErrandWorld.time(who);
                this.sentOffIn = -1073741824;
            } else {
                this.ended = true;
            }
        } else {
            this.ended = true;
        }
    }

    private void stop(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
    }

    private void closes2(BoryaEntity who) {
        if (this.opens != null) {
            Box.close(HouseholdAccess.world(who), this.opens);
            this.opens = null;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        this.stop(who);
        if (HouseholdAccess.world(who) != null) {
            this.closes2(who);
        }

        this.chest = null;
        // Ничего не положил (место не приняло, не дошёл, прервали) - смотреть снова не через 40 тиков, а как
        // при «сундука нет», иначе дело берётся заново каждые две секунды, а руда так и лежит в мешке.
        this.lookIn = ErrandWorld.time(who) + (this.placed == 0 ? 200L : 0L);
    }
}
