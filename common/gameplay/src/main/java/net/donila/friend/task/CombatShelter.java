package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Choice of cover, construction, withdrawal and escort requests. */
public abstract class CombatShelter<M, P, V, U, W, R> extends Retreat<M, P, V, U, W> {
    final void run(BoryaEntity who, M m, R first) {
        this.mob = m;
        this.calmWith = -1L;
        W world3 = server(who);
        boolean homeMay = time(who) >= this.homeNotTrustsTo;
        boolean say2 = true;
        if (blockedMine(who, world3, m)) {
            this.ended(who);
        } else {
            if (first == null && memory(who).arrow2(who) != null) {
                first = arrowWarning();
            }

            if (first != null && warn(who, first, m)) {
                say2 = false;
            }

            Set<P> place2 = homeMay ? homeArea(who, world3) : Set.of();
            if (place2.contains(here(who))) {
                McFriend.LOGGER
                    .info(!occupied(who, place2) ? "Боря: злой нацелился — я дома, сижу дома" : "Боря: злой нацелился — я дома, и он в доме");
                this.home = place2;
                this.closesDoor = true;
                this.inHome(who);
            } else {
                if (avoidOwner(who)) {
                    McFriend.LOGGER.info("Боря: у тебя бьют, а я ранен — бегу без тебя");
                    this.towardYouDatCannotTo = time(who) + 600L;
                }

                U you = time(who) >= this.towardYouDatCannotTo && !who.inPathHome() ? owner(who, 32.0) : null;
                if (you != null) {
                    McFriend.LOGGER.info("Боря: злой нацелился — бегу к тебе");
                    this.onPrepStep(Step.TOWARD_YOU_DAT);
                    this.tick2 = 0;
                    this.whereTo = null;
                    if (say2 && (!specialWarning(who, m))) {
                        Remark.say2(who, Lines.FIGHT_TOWARD_YOU_DAT, this, about(m));
                    }

                    who.withoutShovel(true);
                    who.runsAway(true);
                    who.eyes().release2();
                    this.acrossPrep = null;
                    this.withoutGoAround = false;
                    this.towardYouDat(who, you, true);
                } else {
                    P place3 = middle(place2);
                    P inOwnMove2 = mineExit(who, world3, m);
                    if (inOwnMove2 != null && place3 != null && homeSafer(who, world3, m, inOwnMove2)) {
                        say2 = false;
                    } else if (inOwnMove2 != null) {
                        place3 = inOwnMove2;
                        place2 = Set.of();
                        say2 = false;
                    } else if (AngryInMine.own(who)) {
                        place3 = null;
                        place2 = Set.of();
                    }

                    if (place3 != null) {
                        McFriend.LOGGER.info("Боря: злой нацелился — бегу домой, {}", location(place3));
                        this.onPrepStep(Step.HOME2);
                        this.tick2 = 0;
                        this.roomChoice = false;
                        if (say2) {
                            Remark.say2(who, Lines.FIGHT_HOME, this, about(m));
                        }

                        who.withoutShovel(true);
                        who.runsAway(true);
                        who.eyes().release2();
                        this.home = place2;
                        if (this.sentOff2(who, place3)) {
                            return;
                        }

                        McFriend.LOGGER.info("Боря: домой не добежать — дальше");
                        this.homeNotTrustsTo = time(who) + 1200L;
                    }

                    if (homeArea(who, world3).contains(here(who)) || !this.inBox(who, world3, m, say2)) {
                        this.sayBurrowed = this.inBurrow2(who, world3, say2);
                    }
                }
            }
        }
    }

    final boolean inBurrow2(BoryaEntity who, W world3, boolean say2) {
        if (this.burrowed2(who, world3, say2)) {
            return true;
        }

        McFriend.LOGGER.info("Боря: злой нацелился — спрятаться негде, бегу прочь");
        this.away(who);
        return false;
    }

    final boolean burrowed2(BoryaEntity who, W world3, boolean say2) {
        if (net.donila.friend.skills.FriendshipMind.preferOwnerOverBurrow(who)
            || net.donila.friend.skills.FriendshipMind.shoulder(who)) {
            return false;
        }
        Burrow burrow = findBurrow(who, world3);
        if (burrow == null) {
            return false;
        }

        McFriend.LOGGER.info("Боря: злой нацелился — прячусь: {}", burrow);
        if (say2) {
            Set<String> mark2 = new HashSet<>(about(this.mob));
            mark2.addAll(Foe.sky(who));
            Remark.say2(who, Lines.FIGHT_BURROW, this, mark2);
        }

        this.burrow = burrow;
        this.burrowUnderGround = underground(who, world3);
        this.onPrepStep(Step.BURROW);
        this.tick2 = 0;
        this.fromBurrowForgets();
        who.withoutShovel(true);
        who.runsAway(true);
        who.eyes().release2();
        return true;
    }

    void hid(BoryaEntity who, W world3) {
        M aim = memory(who).aim(who);
        if (aim != null && distance(who, aim) < 2.0 && !this.burrow.layDown && !this.driven) {
            this.burrow = null;
            this.mob = aim;
            if (!this.onPrepPillar(who, world3, aim)) {
                McFriend.LOGGER.info("Боря: прятался — настиг, бегу");
                this.away(who);
            }
        } else {
            if (aim != null && this.driven && !this.burrow.layDown && distance(who, aim) < 2.0 && this.pushed < 2 && time(who) >= this.pushedIn) {
                this.pushed++;
                this.pushedIn = time(who) + 12L;
                push(who, aim);
            }

            if (!dig(who, world3)) {
                McFriend.LOGGER.info("Боря: спрятаться не вышло — {}", this.burrow);
                this.burrow = null;
                this.burrowAgainIn = time(who) + 100L;
                this.away(who);
            } else {
                if (this.burrow.layDown) {
                    this.lieDown(who);
                    if (this.burrow.step2 == Burrow.Step.LYING) {
                        if (this.burrow.niche()) {
                            this.burrow.faceSkinTowardExit(who);
                        }

                        this.atYouDat = owner(who, 16.0) != null;
                        this.onPrepStep(Step.IN_BURROW);
                        this.tick2 = 0;
                        this.driven = false;
                        this.burrowed(who, world3);
                    }
                }
            }
        }
    }

    final boolean inBox(BoryaEntity who, W world3, M offFrom, boolean say2) {
        Bunker box = bunker(who, world3, offFrom);
        if (box == null) {
            return false;
        }

        if (offFrom != null && distance(who, offFrom) < 1.5) {
            if (this.onPrepPillar(who, world3, offFrom)) {
                return true;
            }

            if (!this.driven) {
                return false;
            }

            if (this.pushed < 2 && time(who) >= this.pushedIn) {
                this.pushed++;
                this.pushedIn = time(who) + 12L;
                push(who, offFrom);
            }
        }

        McFriend.LOGGER
            .info(
                "Боря: {} в {} бл — окапываюсь в {}",
                new Object[]{
                    offFrom != null ? kind(offFrom) : "злых нет",
                    offFrom != null ? String.format(Locale.ROOT, "%.1f", distance(who, offFrom)) : "-",
                    PositionText.format(box.lower)
                }
            );
        if (say2) {
            Remark.say2(who, Lines.FIGHT_BOX, this, offFrom != null ? about(offFrom) : Set.of());
        }

        box.pushed = this.pushed;
        this.box = box;
        this.burrowUnderGround = underground(who, world3);
        this.burrow = null;
        this.mob = offFrom;
        this.sayBurrowed = true;
        this.onPrepStep(Step.BOX);
        this.tick2 = 0;
        if (this.go2(who)) {
            who.stop();
        }

        who.runsAway(false);
        who.withoutShovel(false);
        who.eyes().release2();
        box.hold(who);
        return true;
    }

    void buildingBox(BoryaEntity who, W world3) {
        if (this.box.ready()) {
            McFriend.LOGGER.info("Боря: окопался — {} блоков, {}", this.box.setDown.size(), PositionText.format(this.box.lower));
            rememberBox(who, world3);
            who.burrowStands(true);
            this.box = null;
            this.driven = false;
            this.onPrepStep(Step.IN_BOX);
            this.tick2 = 0;
            this.fromBurrowForgets();
            this.burrowed(who, world3);
        } else if (this.box.onPrepPlace(who) && buildBox(who, world3)) {
            if (this.box.wait2()) {
                M aim = memory(who).aim(who);
                if (aim != null && visible(who, aim)) {
                    watch(who, aim);
                }
            }
        } else {
            McFriend.LOGGER.info("Боря: коробка не вышла — поставил {}", this.box.setDown.size());
            this.pushed = this.box.pushed;
            this.box = null;
            M aim = memory(who).aim(who);
            if (aim == null || !this.onPrepPillar(who, world3, aim)) {
                this.away(who);
            }
        }
    }

    final boolean onPrepPillar(BoryaEntity who, W world3, M offFrom) {
        Pillar pillar2 = pillar(who, world3, offFrom);
        if (pillar2 == null) {
            return false;
        }

        McFriend.LOGGER
            .info(
                "Боря: {} в {} бл — ставлю столб в {} блока",
                new Object[]{kind(offFrom), String.format(Locale.ROOT, "%.1f", distance(who, offFrom)), pillar2.height}
            );
        this.pillar2 = pillar2;
        this.onPrepStep(Step.PILLAR);
        this.tick2 = 0;
        if (this.go2(who)) {
            who.stop();
        }

        who.runsAway(false);
        pillar2.hold(who);
        return true;
    }

    void buildingPillar(BoryaEntity who, W world3) {
        if (this.pillar2.ready()) {
            McFriend.LOGGER.info("Боря: на столбе — сижу, пока не уйдёт");
            if (!this.pillar2.willSay) {
                this.pillar2.willSay = true;
                Remark.say2(who, Lines.FIGHT_ON_PREP_PILLAR, this, about(this.mob));
            }

            this.onPrepStep(Step.ON_PREP_PILLAR);
            this.tick2 = 0;
        } else if (this.pillar2.onPrepPillar2(who) && buildPillar(who, world3)) {
            M down = memory(who).aim(who);
            if (down != null) {
                this.mob = down;
                watch(who, down);
            }
        } else {
            McFriend.LOGGER.info("Боря: столб не вышел — бегу");
            this.pillar2 = null;
            this.away(who);
        }
    }

    void onPrepPillar2(BoryaEntity who, W world3) {
        M tookOut2 = reaching(who);
        if (this.pillar2.onPrepPillar2(who) && tookOut2 == null) {
            this.pillar2.hold(who);
            M down = memory(who).aim(who);
            if (down != null) {
                this.mob = down;
                watch(who, down);
            } else {
                if (Foe.quietNearby(who) && !Foe.angryPillar(who)) {
                    McFriend.LOGGER.info("Боря: ушёл — слезаю, разбирая столб");
                    this.onPrepStep(Step.CLIMBED_DOWN);
                    this.tick2 = 0;
                }
            }
        } else {
            McFriend.LOGGER.info("Боря: со столба — {}", tookOut2 != null ? "достаёт " + kind(tookOut2) : "сбили");
            this.pillar2 = null;
            M offFrom = tookOut2 != null ? tookOut2 : memory(who).aim(who);
            if (offFrom != null) {
                this.run(who, offFrom, null);
            } else {
                this.escaped(who);
            }
        }
    }

    void climbedDown(BoryaEntity who, W world3) {
        if (memory(who).aim(who) != null) {
            McFriend.LOGGER.info("Боря: слезал — снова нацелился, наверх");
            this.onPrepStep(Step.PILLAR);
        } else {
            if (dismantle(who, world3)) {
                McFriend.LOGGER.info("Боря: слез, столб разобрал");
                this.pillar2 = null;
                this.escaped(who);
            }
        }
    }

    void inBurrow(BoryaEntity who, W world3) {
        this.lieDown(who);
        this.afraid(who);
        boolean inBox = who.burrowStands();
        if (!inBox || !this.pierced(who, world3)) {
            if (inBox || !this.fromDig(who, world3)) {
                boolean quiet = this.tick2 >= 10 && Foe.quietByBurrow(who) && (!inBox || !Foe.angryByBox(who) && this.tick2 >= 100);
                boolean unreached = !quiet && this.tick2 >= UNREACHED_IN_BURROW && !memory(who).reaches(who, 16.0);
                if (unreached) {
                    quiet = true;
                }

                this.shoutedFromBurrow(who, quiet);
                boolean inNiche = !inBox && (this.burrow != null ? this.burrow.niche() : Burrow.inGrowth(who));
                if ((inBox || inNiche) && escapeMine(who, world3, quiet)) {
                    who.burrowOpens(List.of());
                    this.box = null;
                    this.burrow = null;
                    this.lying2 = false;
                    stand(who);
                    this.ended(who);
                } else if (!this.nightsForBurrow(world3) || who.inPathHome() && !who.wounded()) {
                    if (inBox ? quiet : quiet && (unreached || memory(who).quiet() >= 200L || owner(who, 4.0) != null)) {
                        if (unreached) {
                            McFriend.LOGGER.info("Боря: в норе {} с — злые рядом, но до меня не достают, вылезаю", this.tick2 / 20);
                        }

                        this.onPrepStep(Step.EXIT);
                        this.tick2 = 0;
                    }
                } else if ("провожу".equals(who.answerConduct())) {
                    who.answerConduct("");
                    this.atOnceNowGo = true;
                    this.onPrepStep(Step.DIGGING_OUT);
                    this.tick2 = 0;
                } else {
                    if (owner(who, 4.0) != null && !who.refusalConduct() && quiet) {
                        this.onPrepStep(Step.DIGGING_OUT);
                        this.tick2 = 0;
                    }
                }
            }
        }
    }

    void exit(BoryaEntity who, W world3) {
        if (who.burrowStands() && memory(who).aim(who) != null && this.inBox(who, world3, memory(who).aim(who), false)) {
            McFriend.LOGGER.info("Боря: выходил из коробки — снова нацелился, закрываюсь");
        } else if (!openExit(who, world3)) {
            this.lieDown(who);
        } else {
            this.lying2 = false;
            stand(who);
            U you = owner(who, 7.0);
            if (you != null && !fighting(you)) {
                List<M> angry2 = nearExit(who, you);
                if (!angry2.isEmpty()) {
                    this.run(who, angry2.get(0), null);
                } else {
                    this.climbedOutTowardYou(who, world3, you);
                }
            } else {
                this.escaped(who);
            }
        }
    }

    void inSheltered(BoryaEntity who) {
        long now2 = time(who);
        M arrow2 = memory(who).arrow2(who);
        M aim = memory(who).aim(who);
        if (aim != null && distance(who, aim) < 3.0) {
            this.mob = aim;
            this.away(who);
        } else if (arrow2 == null && aim == null) {
            if (this.calmWith < 0L) {
                this.calmWith = now2;
            }

            if (now2 - this.calmWith >= Foe.calm(who)) {
                this.escaped(who);
            }
        } else {
            this.calmWith = -1L;
            if (arrow2 != null && !this.go2(who) && this.tick2 % 20 == 0) {
                P other = cover(who, arrow2);
                if (other != null && !other.equals(this.whereTo)) {
                    who.runsAway(true);
                    this.sentOff2(who, other);
                }
            }

            if (!this.go2(who)) {
                who.runsAway(false);
                this.lookOnPrep(who, arrow2 != null ? arrow2 : aim);
            }
        }
    }

    void diggingOut(BoryaEntity who, W world3) {
        if (!openExit(who, world3)) {
            this.lieDown(who);
        } else {
            this.lying2 = false;
            stand(who);
            if (this.atOnceNowGo) {
                this.atOnceNowGo = false;
                who.conduct(BoryaEntity.SeeOff.CONDUCT);
                McFriend.LOGGER.info("Боря: позвал колесом у норы — выкопался, идём");
                Remark.say2(who, Lines.FIGHT_I_WILL_GO, this);
                this.conductBegan(who);
                this.conduct2(who);
            } else {
                U nearby = owner(who, 7.0);
                if (who.switched("ходить за мной") && nearby != null) {
                    this.climbedOutTowardYou(who, world3, nearby);
                } else if (Foe.toHome(who) <= homeSelf && this.homeSelf2(who, world3)) {
                    McFriend.LOGGER.info("Боря: ночью в норе — ты пришёл, дом близко, бегу домой сам");
                    Remark.say2(who, Lines.FIGHT_FROM_BURROW_HOME, this);
                } else {
                    who.conduct(BoryaEntity.SeeOff.ASKED);
                    this.onPrepStep(Step.ASKED);
                    this.tick2 = 0;
                    McFriend.LOGGER.info("Боря: ночью в норе — ты пришёл, выкопался, прошу {}", who.home().home() != null ? "проводить" : "с тобой");
                    if (!who.throwName() || !Remark.say2(who, Lines.FIGHT_THROW2, this)) {
                        Remark.say2(who, who.home().home() != null ? Lines.FIGHT_CONDUCT : Lines.FIGHT_WITH_BY_YOU, this);
                    }
                }
            }
        }
    }

    void asked3(BoryaEntity who, W world3) {
        if (this.runIf(who)) {
            this.askedAgain = true;
        } else if (!night(world3) || !emptyWorld(world3)) {
            U you = owner(who, 24.0);
            if (night(world3) && you != null) {
                watchOwner(who, you);
                String answer = who.answerConduct();
                if ("провожу".equals(answer)) {
                    who.conduct(BoryaEntity.SeeOff.CONDUCT);
                    McFriend.LOGGER.info("Боря: «Провожу» — идём домой");
                    Remark.say2(who, Lines.FIGHT_I_WILL_GO, this);
                    this.conductBegan(who);
                    this.conduct2(who);
                } else if ("не_провожу".equals(answer)) {
                    who.conduct(BoryaEntity.SeeOff.NO);
                    who.refusalConduct(true);
                    McFriend.LOGGER.info("Боря: «Нет» — зарываюсь обратно до утра");
                    Remark.say2(who, Lines.FIGHT_NOT_CONDUCT, this);
                    this.inBurrow2(who, world3, false);
                }
            } else {
                who.conduct(BoryaEntity.SeeOff.NO);
                if (night(world3)) {
                    McFriend.LOGGER.info("Боря: ты ушёл, не ответив — зарываюсь обратно");
                    this.inBurrow2(who, world3, false);
                } else {
                    this.ended(who);
                }
            }
        }
    }

    final void conductBegan(BoryaEntity who) {
        this.toHomeAtFirst = Foe.toHome(who);
        this.notThereToWillSay = false;
        this.conductWith = time(who);
    }

    void leftPlaceTowardYou(BoryaEntity who) {
        if (!this.runIf(who)) {
            if (!this.go2(who) || this.tick2 > 100) {
                this.ended(who);
            }
        }
    }

    final void escaped(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: опасность кончилась ({})", this.step2.label);
        U you = owner(who, 16.0);
        if (you != null && fighting(you)) {
            afterFight(who, you);
            memory(who).forgetsBrawl();
        } else if (!Remark.say2(who, Lines.FIGHT_ESCAPED, this)) {
            who.eyes().antic(9, 1.0F);
        }

        this.ended(who);
    }

    final Set<String> youArrivedHe() {
        return this.atYouDat ? Set.of() : Set.of("ты пришёл");
    }

    abstract boolean blockedMine(BoryaEntity who, W w, M m);
    abstract R arrowWarning();
    abstract boolean warn(BoryaEntity who, R line, M m);
    abstract Set<P> homeArea(BoryaEntity who, W w);
    abstract boolean occupied(BoryaEntity who, Set<P> area);
    abstract P here(BoryaEntity who);
    abstract boolean lastAttackByMob(BoryaEntity who);
    abstract int lastAttack(BoryaEntity who);

    final boolean avoidOwner(BoryaEntity who) {
        return who.wounded() && lastAttackByMob(who) && ErrandWorld.age(who) - lastAttack(who) <= 40
                && nearAfterAttack(who);
    }

    abstract boolean nearAfterAttack(BoryaEntity who);
    abstract boolean specialWarning(BoryaEntity who, M m);
    abstract P middle(Set<P> area);
    abstract P mineExit(BoryaEntity who, W w, M m);
    abstract boolean homeSafer(BoryaEntity who, W w, M m, P p);
    abstract String location(P p);
    abstract Burrow findBurrow(BoryaEntity who, W w);
    abstract boolean underground(BoryaEntity who, W w);
    abstract double distance(BoryaEntity who, M m);
    abstract void push(BoryaEntity who, M m);
    abstract boolean dig(BoryaEntity who, W w);
    abstract U owner(BoryaEntity who, double range);
    abstract Set<String> about(M m);
    abstract String kind(M m);
    abstract Bunker bunker(BoryaEntity who, W w, M m);
    abstract void rememberBox(BoryaEntity who, W w);
    abstract boolean buildBox(BoryaEntity who, W w);
    abstract boolean visible(BoryaEntity who, M m);
    abstract void watch(BoryaEntity who, M m);
    abstract void watchOwner(BoryaEntity who, U you);
    abstract Pillar pillar(BoryaEntity who, W w, M m);
    abstract boolean buildPillar(BoryaEntity who, W w);
    abstract boolean dismantle(BoryaEntity who, W w);
    abstract M reaching(BoryaEntity who);
    abstract boolean escapeMine(BoryaEntity who, W w, boolean quiet);
    abstract boolean openExit(BoryaEntity who, W w);
    abstract boolean fighting(U you);
    abstract List<M> nearExit(BoryaEntity who, U you);
    abstract P cover(BoryaEntity who, M m);
    abstract boolean night(W w);
    abstract boolean emptyWorld(W w);
    abstract void afterFight(BoryaEntity who, U you);
    abstract void away(BoryaEntity who);
    abstract boolean pierced(BoryaEntity who, W world3);
    abstract boolean fromDig(BoryaEntity who, W world3);
    abstract void shoutedFromBurrow(BoryaEntity who, boolean quiet);
    abstract boolean peaceful(W world);

    final boolean nightsForBurrow(W world) {
        return night(world) && !peaceful(world) && !burrowUnderGround;
    }
    abstract void afraid(BoryaEntity who);
    abstract void burrowed(BoryaEntity who, W world3);
    abstract void climbedOutTowardYou(BoryaEntity who, W world3, U you);
    abstract boolean homeSelf2(BoryaEntity who, W world3);
    abstract void lookOnPrep(BoryaEntity who, M m);
    abstract void inHome(BoryaEntity who);
    abstract void towardYouDat(BoryaEntity who, U you, boolean atOnceNow);
}
