package net.donila.friend.task;
import net.donila.friend.platform.PositionText;
import java.util.ArrayList;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.BoryaBed;

abstract class ProductionPlan extends ProductionSite {
    long waitTo;
    private long goNotEarly;
    int ironMust;
    WoodenThings.Thing thing2;
    WoodenThings.Tier tier;

    final Step plan(BoryaEntity who, HouseholdAccess.Area area) {
        WoodStock z2 = who.stockTree();
        HomeMemory.Home home = who.home().home();
        List<WoodenThings.Order> need2 = WoodenThings.need2(who);
        this.does.clear();
        this.chest = null;
        this.thing2 = null;
        this.tier = null;
        this.craftingTable = null;
        this.stoneMust = 0;
        this.armorPiece.clear();
        this.furnace = null;
        this.ironMust = 0;
        IronThings.Spread jr = null;
        if (IronThings.makes()) {
            who.stockIron().recount();
            jr = who.stockIron().spread(who, area.world);
            Step urgent = this.ironUrgent(who, area);
            if (urgent != null) {
                return urgent;
            }
        }

        street = z2.streetCraftingTable();
        if (street != null) {
            if (tableExists(area.world, street)) {
                if ((home == null || craftingTableHome(who, area.world, home, street)) && ErrandWorld.distanceSquared(street, ErrandWorld.block(who)) <= 1024.0) {
                    this.craftingTable = street;
                    return Step.STREET2;
                }
            } else {
                z2.streetCraftingTable(null);
            }
        }

        if (home == null && WoodenThings.youNearby(who) == null) {
            return null;
        }

        WoodenThings.Tree inSack = WoodenThings.inSack(who);
        if (need2.isEmpty()) {
            Step iron = jr == null ? null : this.iron(who, area, jr, home);
            if (iron != null) {
                return iron;
            } else if (jr != null && !madeFits(who, jr.armorPieceNow).isEmpty()) {
                this.armorPiece.addAll(madeFits(who, jr.armorPieceNow));
                return this.tree(who, area, z2, home, inSack);
            } else if (!WoodenThings.setFull(who) && setFits(who)) {
                return inSack.inPlank() >= WoodenThings.plankOnPrepSet(who) ? Step.SET : this.tree(who, area, z2, home, inSack);
            } else if (home != null && who.stockBlock().byOwnHome(who) && excessTree(who) > 0) {
                this.chest = WoodenThings.chestWhereTo(who, area.world, WoodenThings::tree);
                return this.chest != null ? Step.EXCESS : null;
            } else {
                return jr == null ? null : this.ironThen(who, area, jr, home);
            }
        } else {
            if (home != null) {
                for (WoodenThings.Order z1 : need2) {
                    WoodenThings.Thing in = z1.thing2();
                    chest = ready(who, area.world, z1);
                    if (chest != null) {
                        this.thing2 = in;
                        this.tier = z1.tier();
                        return Step.READY;
                    }
                }
            }

            Step iron = jr == null ? null : this.iron(who, area, jr, home);
            if (iron != null) {
                return iron;
            }

            int stoneByHim = WoodenThings.stoneByHim(who);
            int stone2OnPrepAll = WoodenThings.stoneOnPrep(WoodenThings.stone(need2));
            if (home != null && stone2OnPrepAll > stoneByHim) {
                withStone = WoodenThings.chestWith(who, area.world, WoodenThings::stone2);
                if (withStone != null && stoneFits(who)) {
                    this.chest = withStone;
                    this.stoneMust = stone2OnPrepAll - stoneByHim;
                    return Step.STONE;
                }
            }

            List<WoodenThings.Order> waitMore = WoodenThings.waitStone(need2, stoneByHim);
            if (!waitMore.isEmpty()
                && home != null
                && z2.ladder() != null
                && ErrandWorld.distanceSquared(ErrandWorld.block(who), z2.ladder()) < 256.0
                && Pickaxe.tierPickaxe() >= 1
                && who.existsPickaxe()
                && BlockStock.day(area.world)
                && !Sleep.youLayDown(area.world, who)
                && who.meters().value("энергия") >= 5.0) {
                this.stoneMust = WoodenThings.stoneOnPrep(waitMore);
                return Step.DIG_STONE;
            }

            this.does.addAll(madeFits(who, WoodenThings.madeFrom(who, area.world, need2, stoneByHim)));
            if (jr != null) {
                this.armorPiece.addAll(madeFits(who, jr.armorPieceNow));
            }

            if (!this.empty()) {
                return this.tree(who, area, z2, home, inSack);
            }

            List<WoodenThings.Order> wait = WoodenThings.waitStone(need2, stoneByHim);
            if (!wait.isEmpty()) {
                boolean self = WoodenThings.willGetSelf(who, area.world, WoodenThings.Tier.STONE);
                if (!self && !z2.stoneAsked() && WoodenThings.youNearby(who) != null) {
                    return Step.STONE_GIVE;
                } else if (home != null
                    && self
                    && who.existsPickaxe()
                    && BlockStock.day(area.world)
                    && !Wood.rain(area.world, who)
                    && !Sleep.youLayDown(area.world, who)
                    && who.meters().value("энергия") >= 5.0) {
                    this.stoneMust = WoodenThings.stoneOnPrep(wait);
                    return Step.DIG_STONE;
                } else if (!WoodenThings.setFull(who) && setFits(who)) {
                    return inSack.inPlank() >= WoodenThings.plankOnPrepSet(who) ? Step.SET : this.tree(who, area, z2, home, inSack);
                } else {
                    return jr == null ? null : this.ironThen(who, area, jr, home);
                }
            } else {
                return jr == null ? null : this.ironThen(who, area, jr, home);
            }
        }
    }

    private Step tree(BoryaEntity who, HouseholdAccess.Area area, WoodStock z2, HomeMemory.Home home, WoodenThings.Tree inSack) {
        nearby = craftingTableHome(who, area.world, home);
        boolean craftingTableExists = nearby != null || WoodenThings.craftingTableInSack(who);
        WoodenThings.Tree all2 = home == null ? inSack : inSack.plus(WoodenThings.inChest(who, area.world));
        int SET = this.empty() ? WoodenThings.plankOnPrepSet(who) : 0;
        int must = WoodenThings.plankOnPrep(this.does, !craftingTableExists && !this.empty(), all2.stick()) + SET + this.plankWithTop();
        if (all2.inPlank() >= must) {
            if (inSack.inPlank() < WoodenThings.plankOnPrep(this.does, !craftingTableExists && !this.empty(), inSack.stick()) + SET + this.plankWithTop()) {
                this.chest = WoodenThings.chestWith(who, area.world, s -> WoodenThings.tree(s) && bagTakes(who, s));
                return this.chest != null ? Step.TREE : null;
            } else if (this.empty()) {
                return Step.SET;
            } else if (nearby != null) {
                this.craftingTable = nearby;
                return Step.MAKES;
            } else {
                return craftingTableFits(who) ? Step.CRAFTING_TABLE : null;
            }
        } else if (!z2.treeNo(area.world)) {
            if (!BlockStock.day(area.world) || Wood.rain(area.world, who) || Sleep.youLayDown(area.world, who) || who.meters().value("энергия") < 5.0) {
                return null;
            } else {
                return home == null && WoodenThings.youNearby(who) == null ? null : Step.TRIP;
            }
        } else {
            return !z2.askedTree2() && WoodenThings.youNearby(who) != null ? Step.ASKED : null;
        }
    }

    final boolean empty() {
        return this.does.isEmpty() && this.armorPiece.isEmpty();
    }

    final int plankWithTop() {
        return this.armorPiece.stream().mapToInt(IronThings.ArmorPiece::plankWithTop).sum();
    }

    final List<WoodenThings.Product> queue() {
        List<WoodenThings.Product> all = new ArrayList<>();

        for (WoodenThings.Order z2 : this.does) {
            if (z2.thing2() != WoodenThings.Thing.SHOVEL && z2.thing2() != WoodenThings.Thing.HOE) {
                all.add(z2);
            }
        }

        all.addAll(this.armorPiece);

        for (WoodenThings.Order z2 : this.does) {
            if (z2.thing2() == WoodenThings.Thing.SHOVEL || z2.thing2() == WoodenThings.Thing.HOE) {
                all.add(z2);
            }
        }

        return all;
    }

    static int excessTree(BoryaEntity who) {
        WoodenThings.Tree d3 = WoodenThings.inSack(who);
        int hold2 = WoodenThings.setWithPlanks() ? Math.min(d3.plank2(), 3) : 0;
        return Math.max(0, d3.inPlank() - hold2);
    }

    final Step ironUrgent(BoryaEntity who, HouseholdAccess.Area area) {
        Smelting probe = new Smelting();
        IronStock emph = who.stockIron();
        if (emph.debt() > 0) {
            probe.player = emph.debt2(area.world);
            if (probe.player != null && probe.player.isAlive() && probe.player.distanceTo(who) <= 16.0 && ErrandWorld.visible(who, probe.player)) {
                return Step.RETURN;
            }
        }

        probe.candidate = emph.broke();
        return probe.candidate != null && loaded(area, probe.candidate) && ErrandWorld.distanceSquared(probe.candidate, ErrandWorld.block(who)) <= 2304.0 ? Step.UNDER_BACK : null;
    }

    static int smelter3(IronThings.Spread r2) {
        return SmeltingRoutine.toSmelt(r2.onPrepGoals, r2.ingot, r2.inFurnace, r2.raw);
    }

    final Step iron(BoryaEntity who, HouseholdAccess.Area area, IronThings.Spread r2, HomeMemory.Home home) {
        Smelting probe = new Smelting();
        if (home == null) {
            return null;
        }

        int atHim = r2.ingot + r2.raw + r2.inFurnace;
        if (r2.inChest > 0 && atHim < r2.onPrepGoals) {
            probe.with = WoodenThings.chestWith(who, area.world, s -> IronThings.iron(s) && bagTakes(who, s));
            if (probe.with != null) {
                this.chest = probe.with;
                this.ironMust = r2.onPrepGoals - atHim;
                return Step.IRON;
            }
        }

        int smelter3 = smelter3(r2);
        if (smelter3 <= 0) {
            return null;
        }

        // An active deposit reserves its station until the ledger observes a break or withdrawal.
        // Never start a second furnace merely because the first is locked or its chunk is unloaded.
        IronStock ledger = who.stockIron();
        probe.candidate = ledger.smelter2();
        if (probe.candidate == null) {
            probe.candidate = Furnace.choice(who, area.world, centerOf(home));
            if (probe.candidate == null) return this.furnacePlaces(who, area);
        }
        if (!loaded(area, probe.candidate) || underRain(who, area.world, home, probe.candidate)) return null;
        probe.block = Furnace.there(area.world, probe.candidate);
        if (!usableFurnace(area, ledger, probe)) return null;
        if (Furnace.fire(area.world, probe.block) < (Furnace.ore(probe.block) + smelter3) * 200 && !Furnace.existsThanHeatIt(who)) {
            probe.with = WoodenThings.chestWith(who, area.world, s -> fuel(s) && bagTakes(who, s));
            if (probe.with == null) {
                return null;
            }

            this.chest = probe.with;
            this.ironMust = smelter3;
            return Step.FUEL;
        } else {
            this.furnace = probe.candidate;
            return Step.SMELTER;
        }
    }

    static boolean usableFurnace(HouseholdAccess.Area area, IronStock ledger, Smelting probe) {
        return probe.block != null && !ledger.locked(area.world, probe.block);
    }

    private Step furnacePlaces(BoryaEntity who, HouseholdAccess.Area area) {
        Smelting probe = new Smelting();
        // Печку делать, только если мешок её примет: с полным мешком она падала на землю, «печку поставить не
        // вышло», и через минуту он делал новую из следующих 8 булыжников.
        if (!Furnace.inSack(who) && !furnaceFits(who)) {
            return null;
        }

        if (!Furnace.inSack(who) && WoodenThings.stoneByHim(who) < 8) {
            probe.with = WoodenThings.chestWith(who, area.world, s -> WoodenThings.stone2(s) && bagTakes(who, s));
            if (probe.with != null) {
                this.chest = probe.with;
                this.stoneMust = 8 - WoodenThings.stoneByHim(who);
                return Step.STONE;
            } else {
                probe.player = WoodenThings.youNearby(who);
                return !who.stockIron().askedStone2() && probe.player != null && ErrandWorld.visible(who, probe.player) ? Step.FURNACE_STONE : null;
            }
        } else {
            return Step.FURNACE;
        }
    }

    final Step ironThen(BoryaEntity who, HouseholdAccess.Area area, IronThings.Spread r2, HomeMemory.Home home) {
        Smelting probe = new Smelting();
        IronStock emph = who.stockIron();
        if (emph.smelter2() != null && home != null && loaded(area, emph.smelter2())) {
            probe.block = Furnace.there(area.world, emph.smelter2());
            if (!usableFurnace(area, emph, probe)) return null;
            if (!underRain(who, area.world, home, emph.smelter2()) && !ingotNowhere(who, probe.block, emph)) {
                boolean READY = Math.min(Furnace.ingot(probe.block), emph.myInFurnace()) > 0;
                if (READY || Furnace.fire(area.world, probe.block) > 0 || Furnace.existsThanHeatIt(who) || emph.fuelTookAway() > 0) {
                    this.furnace = emph.smelter2();
                    return Step.SMELTER;
                }

                probe.with = WoodenThings.chestWith(who, area.world, s -> fuel(s) && bagTakes(who, s));
                if (probe.with != null) {
                    this.chest = probe.with;
                    this.ironMust = Math.max(1, Furnace.ore(probe.block));
                    return Step.FUEL;
                }
            }
        }

        if (emph.street() && emph.smelter2() == null && home != null) {
            probe.candidate = emph.furnace();
            if (loaded(area, probe.candidate) && Furnace.there(area.world, probe.candidate) != null && ErrandWorld.distanceSquared(probe.candidate, ErrandWorld.block(who)) <= 1024.0) {
                probe.other = Furnace.freeNearby(area.world, centerOf(home), probe.candidate);
                if (probe.other != null && BoryaBed.inHome(home, probe.other)) {
                    this.furnace = probe.candidate;
                    return Step.STREET;
                }
            }
        }

        if (r2.notGrip() > 0 && !emph.asked2()) {
            probe.player = WoodenThings.youNearby(who);
            if (probe.player != null && ErrandWorld.visible(who, probe.player)) {
                return Step.IRON_GIVE;
            }
        }

        return null;
    }

    static boolean unreachable(long now, long since, int failures) {
        return now - since > 1200L || failures >= 3;
    }

    final void chestTick(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        if (this.chest == null || Box.at(area.world, who.home().home(), this.chest) == null) {
            this.ended = true;
        } else if (this.byChest) {
            Gaze.eye3(who, ErrandWorld.center(this.chest));
            if (now2 >= this.pauseTo) {
                if (!this.movedOver) {
                    Visit visit = new Visit(Box.at(area.world, who.home().home(), this.chest));
                    if (visit.box != null) {
                        switch (this.step2) {
                            case READY:
                                this.takeReady(who, visit.box);
                                break;
                            case TREE:
                                this.takeTree(who, visit.box);
                                break;
                            case EXCESS:
                                this.placedTree(who, visit.box);
                                break;
                            case STONE:
                                this.takeStone(who, visit.box);
                                break;
                            case IRON:
                                this.takeIron(who, visit.box);
                                break;
                            case FUEL:
                                this.takeFuel(who, visit.box);
                        }

                        visit.changed();
                    }

                    HouseholdAccess.swing(who);
                    this.movedOver = true;
                    this.pauseTo = now2 + 10L;
                } else {
                    Box.close(area.world, this.chest);
                    this.opens = null;
                    this.ended = true;
                }
            }
        } else if (this.alongWillReach(who, area.world, this.chest, 1.8)) {
            who.stop();
            this.trip = -1;
            Box.open(area.world, this.chest);
            this.opens = this.chest;
            Gaze.eye3(who, ErrandWorld.center(this.chest));
            this.byChest = true;
            this.pauseTo = now2 + 10L;
        } else {
            if (unreachable(now2, this.stepWith, this.notLeftPlace)) {
                McFriend.LOGGER.info("Боря: добыча — до сундука {} не дошёл", PositionText.format(this.chest));
                this.ended = true;
            }
        }
    }

    final void placeStation(BoryaEntity who, HouseholdAccess.Area area, long now2) {
        WoodStock z2 = who.stockTree();
        HomeMemory.Home home = who.home().home();
        switch (this.places) {
            case WITH_DOES:
                if (this.placesFurnace
                    ? !Furnace.inSack(who) && !Furnace.withDoes(who, area.world)
                    : !WoodenThings.craftingTableInSack(who) && !WoodenThings.withDoesCraftingTable(who, area.world)) {
                    McFriend.LOGGER.info("Боря: добыча — {}", this.placesFurnace ? "на печку не хватило булыжника" : "на верстак не хватило досок");
                    this.ended = true;
                    return;
                }

                this.places = Places.DECISION;
                break;
            case DECISION:
                if (home == null) {
                    this.whereTo = WoodenThings.whereSetDown(area.world, who, ErrandWorld.block(who));
                    this.temporary = true;
                    this.places = Places.SET_DOWN;
                } else if ((this.you = WoodenThings.youNearby(who)) != null) {
                    this.places = Places.TOWARD_YOU_DAT;
                    this.stepWith = now2;
                } else {
                    this.whereTo = this.onPrepStreet(who, area.world, home);
                    this.places = Places.GO;
                    this.stepWith = now2;
                }

                if (this.places != Places.TOWARD_YOU_DAT && this.whereTo == null) {
                    McFriend.LOGGER.info("Боря: добыча — некуда поставить верстак");
                    this.ended = true;
                }
                break;
            case TOWARD_YOU_DAT:
                if (this.you != null && this.you.isAlive() && !(this.you.distanceTo(who) > 32.0)) {
                    if (!this.alongWillReach(who, area.world, ErrandWorld.block(this.you), 3.5)) {
                        if (now2 - this.stepWith > 1200L) {
                            this.ended = true;
                        }

                        return;
                    }

                    who.stop();
                    this.trip = -1;
                    z2.question = "верстак";
                    z2.answer = "";
                    this.waitTo = now2 + 1200L;
                    Remark.say2(who, this.placesFurnace ? Lines.FURNACE_WHERE : Lines.CRAFTING_TABLE_WHERE, this);
                    McFriend.LOGGER.info("Боря: добыча — спрашиваю, где поставить {}", this.placesFurnace ? "печку" : "верстак");
                    this.places = Places.WAIT_ANSWER;
                    break;
                }

                this.places = Places.DECISION;
                this.you = null;
                this.whereTo = this.onPrepStreet(who, area.world, home);
                this.places = this.whereTo != null ? Places.GO : Places.DECISION;
                if (this.whereTo == null) {
                    this.ended = true;
                }

                return;
            case WAIT_ANSWER:
                if (this.you != null) {
                    Gaze.eye3(who, ErrandWorld.eyes(this.you));
                }

                if ("покажу".equals(z2.answer) && this.you != null) {
                    z2.question = "";
                    z2.answer = "";
                    z2.waitShow(ErrandWorld.id(this.you));
                    this.show(this.you, true);
                    this.waitTo = now2 + 1200L;
                    who.answer2(this.placesFurnace ? Lines.FURNACE_SHOW : Lines.CRAFTING_TABLE_SHOW, this.you);
                    hintPlacement();
                    this.places = Places.WAIT_SHOW;
                    McFriend.LOGGER.info("Боря: добыча — «Сейчас покажу»: жду твой щелчок по блоку");
                    return;
                }

                boolean where = "где хочешь".equals(z2.answer);
                if (where || now2 > this.waitTo) {
                    z2.question = "";
                    z2.answer = "";
                    if (where && this.you != null) {
                        who.answer2(this.placesFurnace ? Lines.FURNACE_WHERE_WANTED : Lines.CRAFTING_TABLE_WHERE_WANTED, this.you);
                    }

                    this.whereTo = this.byOneself(who, area.world, home);
                    this.byYouDat = this.you != null;
                    this.places = this.whereTo != null ? Places.GO : Places.DECISION;
                    this.stepWith = now2;
                    McFriend.LOGGER.info("Боря: добыча — {}: ставлю у себя {}", where ? "«Ставь где хочешь»" : "ответа нет", this.whereTo);
                    if (this.whereTo == null) {
                        this.ended = true;
                    }
                }
                break;
            case WAIT_SHOW:
                indicated = z2.show2();
                if (this.you != null) {
                    Gaze.eye3(who, ErrandWorld.eyes(this.you));
                }

                if (indicated != null) {
                    z2.showEnded();
                    this.show(this.you, false);
                    this.whereTo = indicated;
                    this.byYouDat = true;
                    this.places = Places.GO;
                    this.stepWith = now2;
                    McFriend.LOGGER.info("Боря: добыча — ты показал место верстаку {}", PositionText.format(indicated));
                } else if (now2 > this.waitTo) {
                    z2.showEnded();
                    this.show(this.you, false);
                    this.whereTo = this.byOneself(who, area.world, home);
                    this.byYouDat = this.you != null;
                    this.places = this.whereTo != null ? Places.GO : Places.DECISION;
                    this.stepWith = now2;
                    if (this.whereTo == null) {
                        this.ended = true;
                    }
                }
                break;
            case GO:
                if (this.alongWillReach(who, area.world, this.whereTo, 2.5)) {
                    who.stop();
                    this.trip = -1;
                    this.places = Places.SET_DOWN;
                } else if (unreachable(now2, this.stepWith, this.notLeftPlace)) {
                    McFriend.LOGGER.info("Боря: добыча — до места верстака {} не дошёл", PositionText.format(this.whereTo));
                    this.ended = true;
                }
                break;
            case SET_DOWN:
                if (this.whereTo == null || !WoodenThings.maySetDown(area.world, who, this.whereTo)) {
                    this.whereTo = WoodenThings.whereSetDown(area.world, who, this.whereTo != null ? this.whereTo : ErrandWorld.block(who));
                }

                Gaze.eye3(who, this.whereTo == null ? ErrandWorld.eyes(who) : ErrandWorld.center(this.whereTo));
                if (this.placesFurnace) {
                    if (this.whereTo != null && Furnace.setDown2(who, area.world, this.whereTo)) {
                        who.stockIron().furnace(this.whereTo, home != null && !BoryaBed.inHome(home, this.whereTo));
                        McFriend.LOGGER.info("Боря: добыча — поставил печку {}{}", PositionText.format(this.whereTo), who.stockIron().street() ? " на улице" : "");
                        if (this.byYouDat && this.you != null && this.you.distanceTo(who) <= 16.0) {
                            who.answer2(Lines.FURNACE_SET_DOWN, this.you);
                        }

                        this.ended = true;
                        return;
                    }

                    McFriend.LOGGER.info("Боря: добыча — печку поставить не вышло");
                    this.ended = true;
                    return;
                }

                if (this.whereTo == null || !WoodenThings.setDownCraftingTable(who, area.world, this.whereTo)) {
                    McFriend.LOGGER.info("Боря: добыча — верстак поставить не вышло");
                    this.ended = true;
                    return;
                }

                this.craftingTable = this.whereTo;
                McFriend.LOGGER.info("Боря: добыча — поставил верстак {}{}", PositionText.format(this.whereTo), this.temporary ? " на время" : "");
                if (home != null && !BoryaBed.inHome(home, this.whereTo)) {
                    z2.streetCraftingTable(this.whereTo);
                }

                if (!this.temporary && this.byYouDat && this.you != null && this.you.distanceTo(who) <= 16.0) {
                    who.answer2(Lines.CRAFTING_TABLE_SET_DOWN, this.you);
                }

                this.step2 = Step.MAKES;
                this.workshop = new Workshop(this.craftingTable, this.queue());
        }
    }

    final boolean approach(BoryaEntity who, Target target, double nearest) {
        double dx = who.getX() - (target.pos.getX() + 0.5);
        double dz = who.getZ() - (target.pos.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= nearest && Math.abs(who.getY() - target.pos.getY()) < 2.5) {
            return true;
        }

        long now2 = ErrandWorld.time(who);
        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        boolean went = this.sentOff == null || ErrandWorld.distanceSquared(this.sentOff, target.pos) > 9.0;
        if ((!go2 || went) && now2 >= this.goNotEarly) {
            who.swimming(true);
            if (ErrandWorld.send(who, target.pos)) {
                this.trip = who.trip();
                this.sentOff = target.pos;
            } else {
                this.notLeftPlace++;
            }

            this.goNotEarly = now2 + 20L;
        }

        return false;
    }

    @Override void startStations(BoryaEntity who) {
        this.smelter = this.step2 == Step.SMELTER && this.furnace != null ? new Smeltery(this.furnace) : null;
        this.youStands = null;
        if (who.home().home() == null) {
            ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
            owner.player = WoodenThings.youNearby(who);
            if (owner.player != null) this.youStands = ErrandWorld.position(owner.player);
        }
        McFriend.LOGGER
            .info(
                "Боря: добыча — {} {}{}{}",
                new Object[]{
                    this.step2,
                    this.does,
                    this.armorPiece.isEmpty() ? "" : " " + this.armorPiece,
                    this.step2 == MakesThings.Step.STONE ? " (камня взять " + this.stoneMust + ")" : ""
                }
            );
        if (this.step2 == MakesThings.Step.MAKES && this.craftingTable != null) {
            this.workshop = new Workshop(this.craftingTable, this.queue());
        }
    }

    final void returnWood(BoryaEntity who, Visit visit) {
        int stickLeftBehind = WoodenThings.setNeed() ? 2 : 0;
        int plankLeftBehind = WoodenThings.setWithPlanks() ? 3 : 0;
        int howMany = Box.move(who.bag(), visit.box, WoodenThings::log, Integer.MAX_VALUE);
        howMany += Box.move(who.bag(), visit.box, WoodenThings::plank, Math.max(0, Box.count(who.bag(), WoodenThings::plank) - plankLeftBehind));
        howMany += Box.move(who.bag(), visit.box, WoodenThings::stick, Math.max(0, Box.count(who.bag(), WoodenThings::stick) - stickLeftBehind));
        McFriend.LOGGER.info("Боря: добыча — положил в сундук дерева {} шт.", howMany);
    }

    final void workAtTable(BoryaEntity who, HouseholdAccess.Area area) {
        if (this.workshop == null) {
            this.ended = true;
            return;
        }
        if (!this.workshop.tick(who, area.world, this)) {
            return;
        }
        McFriend.LOGGER.info("Боря: добыча — за верстаком {}: сделал {}{}", new Object[]{this.workshop.step2(), this.workshop.made, this.workshop.whySo.isEmpty() ? "" : ", " + this.workshop.whySo});
        if (this.temporary && this.craftingTable != null) {
            WoodenThings.tookAwayCraftingTable(who, area.world, this.craftingTable);
            this.temporary = false;
        }
        this.workshop = null;
        this.ended = true;
    }

    final void requestTimber(BoryaEntity who, HouseholdAccess.Area area) {
        HomeMemory.Home home = who.home().home();
        List<WoodenThings.Order> need2 = WoodenThings.onPrepTree(who, area.world);
        WoodenThings.Tree exists = WoodenThings.own(who, area.world, 0);
        int log = Math.max(1, WoodenThings.logOneself(who, area.world, need2, 0));
        net.donila.friend.wood.Request r2 = new net.donila.friend.wood.Request(ErrandWorld.id(who),
            home == null ? ErrandWorld.block(who) : ProductionSite.centerOf(home));
        r2.oneself = true;
        r2.howMany = log;
        r2.changesWas = who.stockTree().changes();
        who.firewood(r2);
        r2.goFromWhere = ErrandWorld.position(who);
        McFriend.LOGGER.info("Боря: добыча — иду за деревом себе: {} брёвен (нужно {}, есть досок {})", new Object[]{log, need2, exists.inPlank()});
        this.ended = true;
    }

    private enum Stock { STONE, IRON, COAL }

    private int withdraw(BoryaEntity who, Visit visit, Stock stock, int must) {
        int take = 0;
        int passes = stock == Stock.IRON ? 2 : 1;
        for (int pass = 0; pass < passes; pass++) {
            for (int i = 0; i < visit.size() && take < must; i++) {
                boolean wanted = stock == Stock.STONE ? WoodenThings.stone2(visit.stack(i))
                    : stock == Stock.COAL ? IronThings.coal(visit.stack(i))
                    : pass == 0 ? IronThings.ingot(visit.stack(i)) : IronThings.raw(visit.stack(i));
                if (!wanted) continue;
                int offered = Math.min(visit.stack(i).getCount(), must - take);
                int moved = visit.move(who, i, offered);
                take += moved;
                if (moved != offered) return take;
            }
        }
        return take;
    }

    final void stones(BoryaEntity who, Visit visit) {
        int taken = withdraw(who, visit, Stock.STONE, stoneMust);
        McFriend.LOGGER.info("Боря: добыча — взял из сундука камня {} (нужно было {}), у меня {}",
            new Object[]{taken, stoneMust, WoodenThings.stoneByHim(who)});
    }

    final void ironFromChest(BoryaEntity who, Visit visit) {
        int taken = withdraw(who, visit, Stock.IRON, ironMust);
        int coal = withdraw(who, visit, Stock.COAL, IronThings.cornerOnPrep(IronThings.rawByHim(who)) - IronThings.cornerByHim(who));
        who.stockIron().recount();
        McFriend.LOGGER.info("Боря: железо — взял из сундука железа {} (нужно было {}), угля {}; у меня слитков {}, сырья {}",
            new Object[]{taken, ironMust, coal, IronThings.ingotByHim(who), IronThings.rawByHim(who)});
    }

    final void fuelFromChest(BoryaEntity who, Visit visit) {
        int coal = withdraw(who, visit, Stock.COAL, IronThings.cornerOnPrep(ironMust) - IronThings.cornerByHim(who));
        int wood = 0;
        if (IronThings.cornerByHim(who) <= 0) {
            int planks = IronThings.plankOnPrepSmelter(ironMust);
            outer: for (int i = 0; i < visit.size() && WoodenThings.inSack(who).inPlank() < planks; i++) {
                while (!visit.stack(i).isEmpty() && (WoodenThings.log(visit.stack(i)) || WoodenThings.plank(visit.stack(i)))
                        && WoodenThings.inSack(who).inPlank() < planks) {
                    if (visit.move(who, i, 1) != 1) break outer;
                    wood++;
                }
            }
        }
        McFriend.LOGGER.info("Боря: железо — взял из сундука топливо: угля {}, дерева {} (на {} руды)",
            new Object[]{coal, wood, ironMust});
    }

    final void woodFromChest(BoryaEntity who, Visit visit) {
        boolean table = craftingTableHome(who, MinePort.server(who), who.home().home()) != null || WoodenThings.craftingTableInSack(who);
        int taken = 0;
        while (WoodenThings.inSack(who).inPlank() < WoodenThings.plankOnPrep(does, !table && !empty(), WoodenThings.inSack(who).stick())
                + (empty() ? WoodenThings.plankOnPrepSet(who) : 0) + plankWithTop()) {
            int before = taken;
            for (int i = 0; i < visit.size(); ++i) {
                if (!WoodenThings.tree(visit.stack(i)) || visit.move(who, i, 1) == 0) continue;
                taken++;
                break;
            }
            if (taken == before) break;
        }
        McFriend.LOGGER.info("Боря: добыча — взял из сундука дерева {} шт., в мешке {}", taken, WoodenThings.inSack(who));
    }

    final void requestResource(BoryaEntity who, HouseholdAccess.Area area, long now, boolean stone) {
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = WoodenThings.youNearby(who);
        if (owner.player == null || stone && !visibleOwner(who, owner.player)) {
            ended = true;
        } else if (!alongWillReach(who, area.world, ErrandWorld.block(owner.player), 3.5)) {
            if (now - stepWith > 1200L) ended = true;
        } else {
            who.stop();
            trip = -1;
            if (stone) {
                who.answer2(Lines.STONE_GIVE, owner.player);
                who.stockTree().askedStone();
                McFriend.LOGGER.info("Боря: добыча — {}: попросил у тебя булыжник", Pickaxe.tierPickaxe() < 1 ? "навыка кирки нет" : "камня рядом нет");
            } else {
                who.answer2(Lines.TOOL_SHORT_TREE_NO, owner.player);
                who.stockTree().askedTree();
                McFriend.LOGGER.info("Боря: добыча — деревьев нет, попросил у тебя дерево");
            }
            ended = true;
        }
    }

    final void fetchTable(BoryaEntity who, HouseholdAccess.Area area, long now) {
        if (craftingTable == null || !tableAt(area.world, craftingTable)) {
            who.stockTree().streetCraftingTable(null);
            ended = true;
        } else if (alongWillReach(who, area.world, craftingTable, 2.5)) {
            who.stop();
            trip = -1;
            HouseholdAccess.look(who, craftingTable);
            WoodenThings.tookAwayCraftingTable(who, area.world, craftingTable);
            who.stockTree().streetCraftingTable(null);
            McFriend.LOGGER.info("Боря: добыча — забрал свой верстак с улицы {}", PositionText.format(craftingTable));
            ended = true;
        } else if (unreachable(now, stepWith, notLeftPlace)) {
            ended = true;
        }
    }
}
