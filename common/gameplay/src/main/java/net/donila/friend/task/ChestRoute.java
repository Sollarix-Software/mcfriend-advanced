package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;

abstract class ChestRoute extends ChestSite {
    static final int WILL_REACH_LONG = 1200;
    static final int BY_CHEST = 10;
    static final int CHEST = 4;
    private final double far;
    private boolean byChest;
    private boolean overflowOnly;
    private boolean movedOver;
    private long pauseTo;
    private long stepWith;
    private int trip = -1;
    private long goNotEarly;
    private int notLeftPlace;
    private double farSentOff = Double.MAX_VALUE;
    private int chest2;
    int placed;

    ChestRoute(double far) {
        this.far = far;
    }

    final void begin(BoryaEntity who, long now2) {
        this.overflowOnly = who.hasBagOverflow();
        anew(now2);
        this.byChest = false;
        this.movedOver = false;
        this.chest2 = 1;
        this.placed = 0;
    }

    final Result unload(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        if (overflowOnly && !who.hasBagOverflow()) return Result.READY;
        if (!present(area)) return Result.NOT_STEPPED_TO;
        if (!Excess.whole(who, area.world, this.chest)) {
            close(area);
            return this.next(who, area, now2) ? Result.GO : this.finished(who);
        }

        if (!this.byChest) {
            whereTo = chest;
            if (!approach(who, 1.8)) {
                if (!notLeftPlace(now2)) {
                    return Result.GO;
                }

                McFriend.LOGGER.info("Боря: инвентарь — до сундука {} не дошёл", PositionText.format(this.chest));
                return Result.NOT_STEPPED_TO;
            } else {
                this.stop(who);
                Box.open(area.world, this.chest);
                this.opens = this.chest;
                Gaze.eye3(who, ErrandWorld.center(this.chest));
                this.byChest = true;
                this.pauseTo = now2 + BY_CHEST;
                return Result.GO;
            }
        } else {
            Gaze.eye3(who, ErrandWorld.center(this.chest));
            if (now2 < this.pauseTo) {
                return Result.GO;
            } else if (!this.movedOver) {
                int n = deposit(who, area, far);
                this.placed += n;
                McFriend.LOGGER
                    .info(
                        "Боря: инвентарь — положил лишнее в сундук {}: {} шт., лишнего осталось мест {}",
                        new Object[]{PositionText.format(this.chest), n, Excess.place(who)}
                    );
                HouseholdAccess.swing(who);
                this.movedOver = true;
                this.pauseTo = now2 + BY_CHEST;
                return Result.GO;
            } else {
                close(area);
                return this.next(who, area, now2) ? Result.GO : this.finished(who);
            }
        }
    }

    private boolean next(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        if (this.chest2 < CHEST && Excess.place(who) != 0) {
            other = this.overflowOnly ? who.inventory().chest(who, area.world, this.far) : Excess.chest(who, area.world, this.far);
            if (other == null) {
                return false;
            }

            int was = this.chest2;
            int placed = this.placed;
            select(who, other);
            begin(who, now2);
            this.chest2 = was + 1;
            this.placed = placed;
            return true;
        } else {
            return false;
        }
    }

    // Ничего не положил, а лишнее осталось: выбранное место не приняло (или в нём не нашлось места).
    // Для зовущего это то же, что «не дошёл»: пауза на этот сундук, иначе разгрузка берётся заново
    // каждые пару секунд, а забитый Боря не выкидывает хлам и не берёт еду.
    private Result finished(BoryaEntity who) {
        if (this.placed == 0 && !Excess.excess(who).isEmpty()) {
            McFriend.LOGGER.info("Боря: инвентарь — в сундук {} ничего не положил, лишнее осталось", this.chest == null ? "-" : PositionText.format(this.chest));
            return Result.NOT_STEPPED_TO;
        }

        return Result.READY;
    }

    final boolean approach(BoryaEntity who, double nearest) {
        double dx = who.getX() - (whereTo.getX() + 0.5);
        double dz = who.getZ() - (whereTo.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= nearest && Math.abs(who.getY() - whereTo.getY()) < 2.5) {
            return true;
        }

        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        boolean went = this.sentOff == null || ErrandWorld.distanceSquared(this.sentOff, whereTo) > 9.0;
        long now2 = ErrandWorld.time(who);
        if ((!go2 || went) && now2 >= this.goNotEarly) {
            double far = Math.hypot(dx, dz);
            if (!go2 && !went && this.trip >= 0 && far > this.farSentOff - 1.0) {
                this.notLeftPlace++;
            }

            if (ErrandWorld.send(who, whereTo)) {
                this.trip = who.trip();
                sent();
            } else {
                this.notLeftPlace++;
            }

            this.farSentOff = far;
            this.goNotEarly = now2 + 20L;
        }

        return false;
    }

    void anew(long now2) {
        this.trip = -1;
        this.sentOff = null;
        this.goNotEarly = 0L;
        this.notLeftPlace = 0;
        this.farSentOff = Double.MAX_VALUE;
        this.stepWith = now2;
    }

    boolean notLeftPlace(long now2) {
        return now2 - this.stepWith > WILL_REACH_LONG || this.notLeftPlace >= 3;
    }

    void stop(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
    }

    final void close(HouseholdAccess.Area area) {
        if (this.opens != null) {
            Box.close(area.world, this.opens);
            this.opens = null;
        }
    }

    enum Result {
        GO,
        READY,
        NOT_STEPPED_TO;
    }
}
