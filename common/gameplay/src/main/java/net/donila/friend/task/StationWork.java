package net.donila.friend.task;
import java.util.Collections;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.platform.PositionText;
import net.donila.friend.talk.Lines;

/** Choosing, working at and retrieving a temporary production station. */
abstract class StationWork extends ProductionPlan {
    static final int RANK = 1;
    static final int LOOK_EVERY = 40;
    static final int BY_CHEST = 10;
    static final int WILL_REACH = 1200;
    static final int WAIT_ANSWER = 1200;
    static final double TOWARD_YOU_DAT = 3.5;
    static final double YOU_SHIFT = 3.0;

    @Override final void closeStations(BoryaEntity who) {
        if (opens != null && ErrandWorld.server(who)) {
            Box.close(world(who), opens);
            opens = null;
        }
        if (places == Places.WAIT_SHOW) show(you, false);
        if (!temporary || craftingTable == null || !ErrandWorld.server(who) || !tableAt(world(who), craftingTable)) return;
        if (MakesThings.tableDistance(who, craftingTable) <= 25.0) {
            WoodenThings.tookAwayCraftingTable(who, world(who), craftingTable);
        } else {
            who.stockTree().streetCraftingTable(craftingTable);
        }
    }

    final boolean atTable() { return step2 == Step.MAKES && workshop != null; }

    static boolean makesNearbyWithYou(BoryaEntity who) {
        Task current = who.tasks().current();
        return current instanceof MakesThings && ((MakesThings)current).youStands != null;
    }

    static boolean youLeave(BoryaEntity who) {
        if (!makesNearbyWithYou(who)) return false;
        MakesThings work = (MakesThings)who.tasks().current();
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = WoodenThings.youNearby(who);
        return owner.player == null || ErrandWorld.position(owner.player).distanceTo(work.youStands) > YOU_SHIFT;
    }

    final void collectTool(BoryaEntity who, MakesThings.Ready tool) {
        if (tool.stack.isEmpty()) return;
        tool.taken = tool.stack.split(1);
        tool.rest = who.stow(tool.taken);
        if (!tool.rest.isEmpty()) {
            Excess.ACCESS.add(tool.stack, tool.rest.getCount());
            return;
        }
        HomeStorage.remember(who, chest, tool.taken);
        McFriend.LOGGER.info("Боря: добыча — взял из сундука {}", tool.taken.getItem());
    }

    static Target inside(BoryaEntity who, HouseholdAccess.Area area, HomeMemory.Home home) {
        if (who.bed().where() != null) {
            Target nearBed = new Target(WoodenThings.whereSetDown(area.world, who, who.bed().where()));
            if (nearBed.pos != null && (home == null || BoryaBed.inHome(home, nearBed.pos))) return nearBed;
        }
        return new Target(WoodenThings.whereSetDown(area.world, who, ErrandWorld.block(who)));
    }

    static boolean inOutdoorBand(double distance) {
        return !(distance < 2.0 || distance > 6.0);
    }

    static Target outside(BoryaEntity who, HouseholdAccess.Area area, HomeMemory.Home home) {
        if (home == null) return new Target(WoodenThings.whereSetDown(area.world, who, ErrandWorld.block(who)));
        Target best = new Target(null);
        double better = Double.MAX_VALUE;
        int cx = (int)Math.floor(home.x());
        int cz = (int)Math.floor(home.z());
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                if (!inOutdoorBand(BlockStock.offFromEdgeHome(home, cx + dx + 0.5, cz + dz + 0.5))) continue;
                for (int y = home.lower() - 2; y <= home.lower() + 2; y++) {
                    Target p = new Target(MakesThings.position(cx + dx, y, cz + dz));
                    double distance = MakesThings.outdoorDistance(who, p.pos);
                    if (distance < better && !BoryaBed.inHome(home, p.pos)
                            && WoodenThings.maySetDown(area.world, who, p.pos) && MakesThings.openSky(area.world, p.pos)) {
                        better = distance;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    static String placementKey(boolean furnace, String action) {
        return (furnace ? "mcfriend.furnace." : "mcfriend.table.") + action;
    }

    static boolean indicate(MakesThings.Indication context) {
        for (BoryaEntity who : context.around(64.0)) {
            if (!who.allowsControl(context.player) || !who.stockTree().waitShow2(ErrandWorld.id(context.player))) continue;
            Target cell = new Target(context.cell());
            boolean allowed = WoodenThings.maySetDown(context.world, who, cell.pos);
            if (allowed) who.stockTree().show(cell.pos);
            context.message(placementKey(who.stockIron().placesFurnace, allowed ? "shown" : "cant"));
            return true;
        }
        return false;
    }

    final void requestSmelting(BoryaEntity who, HouseholdAccess.Area area, long now, boolean iron) {
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = WoodenThings.youNearby(who);
        if (owner.player == null || !visibleOwner(who, owner.player)) {
            ended = true;
            return;
        }
        if (!alongWillReach(who, area.world, ErrandWorld.block(owner.player), TOWARD_YOU_DAT)) {
            if (now - stepWith > WILL_REACH) ended = true;
            return;
        }
        who.stop();
        trip = -1;
        IronThings.Spread stock = iron ? IronThings.countUp(who, area.world) : null;
        who.answer2(iron ? Lines.IRON_GIVE : Lines.FURNACE_STONE_GIVE, owner.player,
            stock != null && stock.all2() <= 0 ? Collections.singleton("железа нет") : Collections.emptySet());
        if (iron) who.stockIron().asked();
        else who.stockIron().askedStone();
        McFriend.LOGGER.info("Боря: железо — попросил у тебя {}{}", iron ? "железо" : "булыжник на печку",
            stock == null ? "" : ", своего железа " + stock.all2() + ", нужно " + stock.need);
        ended = true;
    }

    final void runSmelter(BoryaEntity who, HouseholdAccess.Area area) {
        if (this.smelter == null || this.smelter.tick(who, area.world, this)) {
            this.smelter = null;
            who.stockIron().check(who, area.world);
            Step urgent = this.ironUrgent(who, area);
            if (urgent != null) {
                this.step2 = urgent;
                this.askedReturn = false;
                this.willSayBroke = false;
                this.stepWith = ErrandWorld.time(who);
                this.trip = -1;
                this.sentOff = null;
                this.notLeftPlace = 0;
                McFriend.LOGGER.info("Боря: добыча — {} сразу, от печки", urgent);
                return;
            }

            this.ended = true;
        }
    }

    final void askRepayment(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        IronStock emph = who.stockIron();
        if (emph.debt() <= 0) {
            if (this.askedReturn && this.you != null) {
                who.answer2(Lines.FURNACE_RETURN, this.you);
                McFriend.LOGGER.info("Боря: железо — ты вернул, спасибо");
            }

            this.ended = true;
        } else {
            ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
            owner.player = emph.debt2(area.world);
            if (owner.player == null || !owner.player.isAlive()) {
                this.ended = true;
            } else if (this.askedReturn) {
                Gaze.eye3(who, ErrandWorld.eyes(owner.player));
                if (now2 > this.waitTo) {
                    emph.punish(who, area.world, MakesThings.serverPlayer(owner.player));
                    this.ended = true;
                }
            } else {
                boolean nearby = owner.player.distanceTo(who) <= 6.0 && visibleOwner(who, owner.player);
                if (!nearby && !this.alongWillReach(who, area.world, ErrandWorld.block(owner.player), 3.5)) {
                    if (now2 - this.stepWith > 1200L || owner.player.distanceTo(who) > 32.0) {
                        this.ended = true;
                    }
                } else {
                    who.stop();
                    this.trip = -1;
                    this.you = owner.player;
                    this.askedReturn = true;
                    this.waitTo = now2 + 200L;
                    who.answer2(emph.phraseReturn(), owner.player);
                    McFriend.LOGGER.info("Боря: железо — прошу вернуть: {} {}, жду {} с", new Object[]{emph.debt(), emph.debtWhat(), 10});
                }
            }
        }
    }

    final void brokenFurnace(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        IronStock emph = who.stockIron();
        Target location = new Target(emph.broke());
        if (location.pos == null) {
            this.ended = true;
        } else if (this.alongWillReach(who, area.world, WoodenThings.whereGettingUp(area.world, who, location.pos), 1.6)) {
            who.stop();
            this.trip = -1;
            if (!this.willSayBroke) {
                this.willSayBroke = true;
                ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
                owner.player = emph.brokeWho(area.world);
                if (owner.player != null && owner.player.isAlive() && owner.player.distanceTo(who) <= 16.0 && visibleOwner(who, owner.player)) {
                    who.answer2(Lines.FURNACE_BROKE, owner.player);
                    return;
                }
            }

            Gaze.eye3(who, ErrandWorld.center(location.pos));
            HouseholdAccess.swing(who);
            emph.underBackWithGround(who, area.world);
            this.ended = true;
        } else {
            if (unreachable(now2, this.stepWith, this.notLeftPlace)) {
                McFriend.LOGGER.info("Боря: железо — до сломанной печки {} не дошёл", PositionText.format(location.pos));
                emph.brokeForgets();
                this.ended = true;
            }
        }
    }

    final void fetchFurnace(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        IronStock emph = who.stockIron();
        if (this.furnace == null || Furnace.there(area.world, this.furnace) == null) {
            emph.furnace(null, false);
            this.ended = true;
        } else if (this.alongWillReach(who, area.world, this.furnace, 2.5)) {
            who.stop();
            this.trip = -1;
            Gaze.eye3(who, ErrandWorld.center(this.furnace));
            if (Furnace.tookAway(who, area.world, this.furnace)) {
                McFriend.LOGGER.info("Боря: железо — забрал свою печку с улицы {}", PositionText.format(this.furnace));
            }

            emph.furnace(null, false);
            this.ended = true;
        } else {
            if (unreachable(now2, this.stepWith, this.notLeftPlace)) {
                this.ended = true;
            }
        }
    }
}
