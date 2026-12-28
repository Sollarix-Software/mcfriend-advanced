package net.donila.friend.task;

import java.util.Collections;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Make one emergency pick per break event, preferring stone. */
abstract class ReplacementPick<P> implements Task {
    abstract P placeTable(BoryaEntity who);
    abstract Workshop workshop(P table);
    abstract boolean tableExists(BoryaEntity who);
    abstract double tableDistance(BoryaEntity who);
    abstract void collect(BoryaEntity who);
    abstract void mark(BoryaEntity who);
    long tryBehind = Long.MIN_VALUE;
    WoodenThings.Order which;
    P craftingTable;
    Workshop workshop;
    boolean ended;

    @Override
    public String name() {
        return "делает кирку";
    }

    @Override
    public String doing() {
        return (this.which == null ? "" : this.which.displayName()) + (this.craftingTable == null ? "" : ", верстак " + this.craftingTable);
    }

    @Override
    public int rank() {
        return 12;
    }

    static WoodenThings.Order which(BoryaEntity who) {
        WoodenThings.Tree d3 = WoodenThings.inSack(who);

        for (WoodenThings.Tier with : new WoodenThings.Tier[]{WoodenThings.Tier.STONE, WoodenThings.Tier.TREE}) {
            WoodenThings.Order z2 = new WoodenThings.Order(WoodenThings.Thing.PICKAXE, with);
            if (WoodenThings.can(z2.thing2(), with) && WoodenThings.grip2(d3, Collections.singletonList(z2), false) && WoodenThings.stoneByHim(who) >= z2.stone2()) {
                return z2;
            }
        }

        return null;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (ErrandWorld.server(who)
            && WoodenThings.setNeed()
            && !who.existsPickaxe()
            && !who.isSleeping()
            && !ErrandWorld.wet(who)
            && !who.inFaint()
            && !who.ordered()) {
            long whenName = who.pickaxe().brokeIn;
            if (whenName < 0L || whenName == this.tryBehind || who.tasks().current() instanceof Fear || who.enemy().nearby(who, 10.0)) {
                return false;
            }

            if (WoodenThings.craftingTableInSack(who) && (this.which = which(who)) != null) {
                return true;
            }

            this.tryBehind = whenName;
            McFriend.LOGGER
                .info(
                    "Боря: кирка сломалась — новую на месте сделать не из чего (верстак {}, палок {}, досок {}, камня {})",
                    new Object[]{
                        WoodenThings.craftingTableInSack(who),
                        WoodenThings.inSack(who).stick(),
                        WoodenThings.inSack(who).inPlank(),
                        WoodenThings.stoneByHim(who)
                    }
                );
            return false;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.workshop = null;
        this.craftingTable = null;
        this.tryBehind = who.pickaxe().brokeIn;
        if (ErrandWorld.server(who) && this.which != null) {
            who.stop();
            P where = placeTable(who);
            if (where != null) {
                this.craftingTable = where;
                this.workshop = workshop(where);
                this.workshop.withoutPhrase = true;
                if (WoodenThings.youNearby(who) != null) {
                    Remark.say2(who, Lines.STONE_PICKAXE_THERE, this);
                }

                McFriend.LOGGER.info("Боря: кирка сломалась — ставлю верстак {} и делаю {} на месте", where, this.which.displayName());
            } else {
                McFriend.LOGGER.info("Боря: кирка сломалась — верстак поставить негде, новую на месте не делаю");
                this.ended = true;
            }
        } else {
            this.ended = true;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(ErrandWorld.server(who) && !this.ended && this.workshop != null)) {
            this.ended = true;
        } else if (this.workshop.tick(who, MinePort.server(who), this)) {
            McFriend.LOGGER
                .info("Боря: кирка — на месте сделал {}{}", this.workshop.made, this.workshop.whySo.isEmpty() ? "" : ", " + this.workshop.whySo);
            this.workshop = null;
            this.tookAway(who);
            this.ended = true;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.workshop != null) {
            this.workshop.throwName2(who);
            this.workshop = null;
        }

        if (ErrandWorld.server(who)) {
            this.tookAway(who);
        }

        this.which = null;
    }

    private void tookAway(BoryaEntity who) {
        if (craftingTable != null && tableExists(who)) {
            if (tableDistance(who) <= 36.0) collect(who);
            else mark(who);
        }
        craftingTable = null;
    }
}
