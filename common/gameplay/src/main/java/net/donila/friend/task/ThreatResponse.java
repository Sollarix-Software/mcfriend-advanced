package net.donila.friend.task;

import java.util.Locale;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public abstract class ThreatResponse<M, P, V, U, W, R> extends CombatShelter<M, P, V, U, W, R> {
    void noticed(BoryaEntity who, M m) {
        memory(who).noticed(m);
        this.onPrepStep(Step.LOOK);
        this.mob = m;
        this.tick2 = 0;
        this.arrived = -1;
        lookAt(who, m);
        memory(who).guards2(m);
        react(who, m);
        this.willSay = false;
        this.sayNoticed = true;
        McFriend.LOGGER.info("Боря: заметил злого — {} в {} бл", kind(m), String.format(Locale.ROOT, "%.1f", distance(who, m)));
    }

    private void sayHowArrived(BoryaEntity who) {
        if (this.sayNoticed && this.mob != null && memory(who).alive(this.mob) && (facing(who, this.mob) || this.tick2 >= 15)) {
            this.sayNoticed = false;
            this.willSay = announceBuilding(who, this.mob)
                || (
                    dark(who, this.mob)
                        ? announceDark(who, this.mob)
                        : Remark.say2(who, Lines.FIGHT_NOTICED, this, marks(who, this.mob))
                );
            if (this.willSay) {
                rememberSpeech(who, this.mob);
            }
        }
    }

    void look(BoryaEntity who) {
        this.jerk(who);
        this.sayHowArrived(who);
        if (!this.watchedUntil(who) || !this.runIf(who)) {
            if (this.mob != null && memory(who).alive(this.mob)) {
                watch(who, this.mob);
                if (this.tick2 == 12 && !this.willSay) {
                    if (who.eyes().anticNow() == 15) {
                        who.eyes().extend(15, 1.0F);
                    } else {
                        who.eyes().antic(15, 1.0F);
                    }
                }

                if (this.tick2 >= 30) {
                    M offFrom = backAwayFrom(who);
                    if (offFrom != null) {
                        this.backsAway2(who, offFrom);
                    } else {
                        this.ended(who);
                    }
                }
            } else {
                this.ended(who);
            }
        }
    }

    void lookedAround2(BoryaEntity who, M m) {
        memory(who).lookedAround2(m);
        this.onPrepStep(Step.LOOKED_AROUND);
        this.mob = m;
        this.tick2 = 0;
        this.arrived = -1;
        boolean nearest = distance(who, m) <= 8.0;
        heardAt(who, m);
        if (nearest) {
            react(who, m);
            this.jerk(who);
        }

        McFriend.LOGGER.info("Боря: услышал злого — {}, оборачиваюсь{}", kind(m), nearest ? " рывком" : "");
    }

    private void jerk(BoryaEntity who) {
        M m = this.mob;
        if (m != null && memory(who).alive(m) && distance(who, m) <= 8.0 && !facing(who, m)) {
            startle(who, m);
        }
    }

    void lookedAround(BoryaEntity who) {
        this.jerk(who);
        if (!this.watchedUntil(who) || !this.runIf(who)) {
            EnemyMemory<M, V> enemy = memory(who);
            M newName = enemy.newName(who);
            if (newName != null) {
                this.noticed(who, newName);
            } else {
                if (this.tick2 >= 30 || this.mob == null || !memory(who).alive(this.mob)) {
                    M offFrom = backAwayFrom(who);
                    if (offFrom != null) {
                        this.backsAway2(who, offFrom);
                    } else {
                        this.ended(who);
                    }
                }
            }
        }
    }

    void backsAway2(BoryaEntity who, M m) {
        this.onPrepStep(Step.BACKS_AWAY);
        this.mob = m;
        this.tick2 = 0;
        if (this.go2(who)) {
            who.stop();
        }

        who.sneaks(true);
        lookAt(who, m);
    }

    void backsAway(BoryaEntity who) {
        if (!this.runIf(who)) {
            EnemyMemory<M, V> enemy = memory(who);
            M m = this.mob;
            boolean you = Foe.nearbyWithYou(who);
            boolean grip2 = m == null || !memory(who).alive(m) || distance(who, m) > 10.0 && (you || !enemy.approach2(m) || !(distance(who, m) <= 22.0));
            if (grip2 || this.tick2 > 200 || !stepBack(who, m)) {
                who.sneaks(false);
                if (!grip2) {
                    if (memory(who).target(m) == who) {
                        McFriend.LOGGER.info("Боря: пятиться {} — бегу", this.tick2 > 200 ? "долго" : "некуда");
                        enemy.noticed(m);
                        this.run(who, m, null);
                        return;
                    }

                    enemy.sides2(m);
                } else if (you && m != null && memory(who).alive(m)) {
                    enemy.sides2(m);
                }

                this.ended(who);
            }
        }
    }

    final boolean watchedUntil(BoryaEntity who) {
        return this.watchedUntil(who, 0);
    }

    final boolean watchedUntil(BoryaEntity who, int ahead) {
        int tick2 = this.tick2 + ahead;
        EnemyMemory<M, V> enemy = memory(who);
        M aim = enemy.aim(who);
        M close = enemy.nearest2(who, 8.0);
        boolean turnedTowardNear = this.mob != null
            && memory(who).alive(this.mob)
            && distance(who, this.mob) <= 8.0
            && facing(who, this.mob)
            && !memory(who).visible(who, this.mob);
        if (tick2 < 30
            && enemy.hisses(who, 8.0) == null
            && (close == null || !facing(who, close))
            && !turnedTowardNear
            && (aim == null || !immediate(who, aim))) {
            if (this.arrived < 0 && this.mob != null && enemy.saw2(this.mob) && facing(who, this.mob)) {
                this.arrived = tick2;
            }

            return this.arrived >= 0 && tick2 - this.arrived >= 6;
        } else {
            return true;
        }
    }

    void lookedAroundOnPrepRun(BoryaEntity who) {
        boolean run2 = this.run2(who);
        M behind = memory(who).aim(who);
        long now2 = time(who);
        if (run2 && behind != null) {
            if (this.lookedAroundIn >= 0L) {
                if (now2 - this.lookedAroundIn >= 10L) {
                    this.lookedAroundIn = -1L;
                    this.lookedAroundIn2 = now2 + 50L;
                    who.eyes().release2();
                }
            } else {
                if (now2 >= this.lookedAroundIn2) {
                    this.lookedAroundIn = now2;
                    glanceAt(who, behind);
                }
            }
        } else {
            if (this.lookedAroundIn >= 0L) {
                who.eyes().release2();
            }

            this.lookedAroundIn = -1L;
            this.lookedAroundIn2 = now2 + 50L;
        }
    }

    void lookOnPrep(BoryaEntity who, M m) {
        if (m != null && memory(who).saw2(m)) {
            watch(who, m);
            this.look = m;
        } else if (this.look != null) {
            releaseLook(who, this.look);
            this.look = null;
        }
    }

    void away(BoryaEntity who) {
        M arrow2 = memory(who).arrow2(who);
        P sheltered2 = arrow2 != null ? cover(who, arrow2) : null;
        if (sheltered2 != null) {
            McFriend.LOGGER.info("Боря: стреляют — в укрытие {}", location(sheltered2));
            Remark.say2(who, Lines.FIGHT_ARROW, this);
            this.mob = arrow2;
            this.onPrepStep(Step.SHELTERED);
            this.tick2 = 0;
            this.calmWith = -1L;
            who.withoutShovel(true);
            who.runsAway(true);
            this.sentOff2(who, sheltered2);
        } else {
            M offFrom = this.mob != null && memory(who).alive(this.mob) ? this.mob : memory(who).aim(who);
            if (offFrom == null) {
                this.ended(who);
            } else {
                this.mob = offFrom;
                this.onPrepStep(Step.AWAY);
                this.tick2 = 0;
                P goals2 = escapePoint(who, offFrom, 14.0, this.awayShift);
                who.withoutShovel(true);
                who.runsAway(true);
                this.awayIn = time(who);
                if (goals2 != null) {
                    this.driven = false;
                    this.lookOnPrep(who, null);
                    this.sentOff2(who, goals2);
                } else {
                    this.nowhere(who);
                }
            }
        }
    }

    private void nowhere(BoryaEntity who) {
        W world3 = server(who);
        boolean wasThere = this.driven;
        this.driven = true;
        this.whereTo = null;
        if (!this.inBox(who, world3, this.mob != null && memory(who).alive(this.mob) ? this.mob : memory(who).aim(who), false)) {
            if (time(who) >= this.burrowAgainIn && this.burrowed2(who, world3, false)) {
                this.sayBurrowed = true;
            } else {
                who.runsAway(false);
                if (!wasThere) {
                    McFriend.LOGGER.info("Боря: бежать прочь некуда, зарыться негде — стою, гляжу на него");
                }
            }
        }
    }

    void byRun(BoryaEntity who) {
        long now2 = time(who);
        M aim = memory(who).aim(who);
        if (aim != null || who.wounded() && memory(who).nearest2(who, 16.0) != null) {
            this.calmWith = -1L;
            if (aim == null
                || !grounded(who)
                || !(distance(who, aim) >= 8.0)
                || !this.inBox(who, server(who), aim, true) && !this.onPrepPillar(who, server(who), aim)) {
                boolean go2 = this.go2(who);
                boolean thinks = go2 && who.getRoute().isEmpty();
                if (go2 && !thinks) {
                    this.awayShift = 0;
                }

                M angry = aim != null ? aim : memory(who).nearest2(who, 16.0);
                boolean close = angry != null && distance(who, angry) < 4.0;
                if (!go2 && !this.driven && close && this.whereTo != null && distanceToCell(who, this.whereTo) > 1.6) {
                    this.nowhere(who);
                    if (this.step2 != Step.AWAY) {
                        return;
                    }
                }

                if (this.driven && close) {
                    if (now2 - this.awayIn >= 20L) {
                        this.awayIn = now2;
                        this.nowhere(who);
                        if (this.step2 != Step.AWAY) {
                            return;
                        }
                    }

                    if (visible(who, angry)) {
                        watch(who, angry);
                        this.look = angry;
                    }
                } else {
                    if (!go2 && now2 - this.awayIn >= 20L || thinks && now2 - this.awayIn >= retryDelay(this.awayShift)) {
                        if (thinks) {
                            this.awayShift = (this.awayShift + 1) % AWAY_FAN.length;
                        }

                        this.mob = aim != null ? aim : this.mob;
                        this.away(who);
                    }
                }
            }
        } else {
            if (this.calmWith < 0L) {
                this.calmWith = now2;
            }

            if (now2 - this.calmWith >= Foe.calm(who)) {
                this.escaped(who);
            }
        }
    }

    boolean thunder(BoryaEntity who, W world3) {
        long now2 = time(who);
        Ears.Sound BLAST = explosion(who, now2);
        if (BLAST == null) {
            return false;
        }

        boolean familiar = familiar(who, BLAST);
        if (familiar && !Boom.dangerousNearby(who) && !this.claims(who)) {
            McFriend.LOGGER.info("Боря: рванул крипер, больше никого — гляну, где рванул ({})", this.step2.label);
            U you = owner(who, 16.0);
            if (you != null) {
                afterFight(who, you);
            } else {
                who.blewPast();
            }

            memory(who).forgetsBrawl();
            this.ended(who);
            return true;
        } else {
            who.ears().take2(now2, z2 -> z2 == BLAST);
            McFriend.LOGGER.info("Боря: грохнуло в бою — вздрогнул ({})", this.step2.label);
            startledBy(who, BLAST);
            return false;
        }
    }

    boolean shieldOffFromCreeper(BoryaEntity who) {
        M creeper = memory(who).hisses(who, 6.0);
        if (creeper != null && !(beatsFuse(who, creeper)) && Gear.canShield(who) && who.gear().tookOutShield(who)) {
            if (this.go2(who)) {
                who.stop();
            }

            face(who, creeper);
            lookAt(who, creeper);
            who.liftsShield();
            return true;
        } else {
            who.lowerItShield();
            return false;
        }
    }

    void offFromCreeper(BoryaEntity who, M creeper) {
        McFriend.LOGGER.info("Боря: крипер шипит в {} бл — прочь", String.format(Locale.ROOT, "%.1f", distance(who, creeper)));
        this.onPrepStep(Step.OFF_FROM_CREEPER);
        this.mob = creeper;
        this.tick2 = 0;
        Remark.say2(who, Lines.FIGHT_CREEPER, this);
        who.withoutShovel(true);
        who.runsAway(true);
        who.eyes().release2();
        this.offFromCreeperFeet(who, creeper);
    }

    private void offFromCreeperFeet(BoryaEntity who, M creeper) {
        P goals2 = escapePoint(who, creeper, 11.0, 0);
        if (goals2 != null) {
            this.sentOff2(who, goals2);
        }
    }

    void offFromCreeper(BoryaEntity who) {
        M creeper = this.mob;
        boolean far = creeper == null || !memory(who).alive(creeper) || distance(who, creeper) >= 8.0;
        if (!far && memory(who).fusing(creeper) && this.tick2 <= 120) {
            if (!this.go2(who) && this.maySend(who)) {
                this.offFromCreeperFeet(who, creeper);
            }
        } else {
            M aim = memory(who).aim(who);
            if (aim != null && aim != creeper) {
                this.run(who, aim, null);
            } else if (creeper != null && memory(who).alive(creeper) && memory(who).target(creeper) == who && !far) {
                this.run(who, creeper, null);
            } else {
                this.escaped(who);
            }
        }
    }

    void offFromSummoner(BoryaEntity who, M m) {
        if (this.step2 != Step.OFF_FROM_SUMMONER) {
            this.offFromSummonerFar = 26.0;
            this.offFromSummonerHit = attackedAt(who);
            McFriend.LOGGER.info("Боря: вызыватель в {} бл — отхожу от клыков", String.format(Locale.ROOT, "%.1f", distance(who, m)));
        }

        this.onPrepStep(Step.OFF_FROM_SUMMONER);
        this.mob = m;
        this.tick2 = 0;
        who.runsAway(true);
        who.eyes().release2();
        this.offFromSummonerFeet(who, m);
    }

    private void offFromSummonerFeet(BoryaEntity who, M m) {
        double more = Math.max(4.0, this.offFromSummonerFar - distance(who, m) + 2.0);
        P goals2 = escapePoint(who, m, more, 0);
        if (goals2 != null) {
            this.sentOff2(who, goals2);
        }
    }

    void leavingOffFromSummoner(BoryaEntity who) {
        EnemyMemory<M, V> enemy = memory(who);
        M creeper = enemy.hisses(who, 8.0);
        if (creeper != null) {
            this.offFromCreeper(who, creeper);
        } else {
            M other = summonerThreat(who);
            if (other != null) {
                this.mob = other;
            }

            M summoner = this.mob;
            if (!(
                evoker(summoner)
                    && memory(who).alive(summoner)
                    && memory(who).sameWorld(who, summoner)
                    && !(distance(who, summoner) > 48.0)
                    && (hasTarget(summoner) || !(distance(who, summoner) > 22.0))
            )) {
                McFriend.LOGGER.info("Боря: вызывателя не стало — дальше как было");
                who.runsAway(false);
                this.ended(who);
            } else if (attackedAt(who) != this.offFromSummonerHit && hurtByEvoker(who)) {
                this.offFromSummonerHit = attackedAt(who);
                this.offFromSummonerFar = Math.min(42.0, this.offFromSummonerFar + 8.0);
                McFriend.LOGGER.info("Боря: клыки задели и тут — отхожу дальше, на {} бл", (int)this.offFromSummonerFar);
                who.runsAway(true);
                this.offFromSummonerFeet(who, summoner);
            } else if (distance(who, summoner) >= this.offFromSummonerFar - 2.0) {
                if (this.go2(who)) {
                    who.stop();
                }

                who.runsAway(false);
                lookAt(who, summoner);
            } else {
                if (!this.go2(who) && this.maySend(who)) {
                    who.runsAway(true);
                    this.offFromSummonerFeet(who, summoner);
                }
            }
        }
    }

    final void react(BoryaEntity who, M m) {
        who.eyes().antic(distance(who, m) < 8.0 ? 5 : 15, 1.0F);
    }

    abstract void lookAt(BoryaEntity who, M m);
    abstract void heardAt(BoryaEntity who, M m);
    abstract void glanceAt(BoryaEntity who, M m);
    abstract void startle(BoryaEntity who, M m);
    abstract void releaseLook(BoryaEntity who, M m);
    abstract boolean facing(BoryaEntity who, M m);
    abstract boolean announceBuilding(BoryaEntity who, M m);
    abstract boolean dark(BoryaEntity who, M m);
    abstract boolean announceDark(BoryaEntity who, M m);
    abstract void rememberSpeech(BoryaEntity who, M m);
    abstract Set<String> marks(BoryaEntity who, M m);
    abstract boolean stepBack(BoryaEntity who, M m);
    abstract boolean grounded(BoryaEntity who);
    abstract P escapePoint(BoryaEntity who, M m, double range, int shift);
    abstract double distanceToCell(BoryaEntity who, P p);
    abstract Ears.Sound explosion(BoryaEntity who, long now);
    abstract boolean familiar(BoryaEntity who, Ears.Sound s);
    abstract void startledBy(BoryaEntity who, Ears.Sound s);
    abstract boolean beatsFuse(BoryaEntity who, M m);
    abstract void face(BoryaEntity who, M m);
    abstract int attackedAt(BoryaEntity who);
    abstract boolean hurtByEvoker(BoryaEntity who);
    abstract boolean evoker(M m);
    abstract boolean hasTarget(M m);

    abstract M integrationThreat(BoryaEntity who);
    abstract boolean blocked(BoryaEntity who, M m);
    abstract boolean wouldFight(BoryaEntity who, M m);
    abstract boolean confident(BoryaEntity who, M m);
    abstract List<? extends M> summoners(BoryaEntity who);

    @Override final M attacker(BoryaEntity who) {
        EnemyMemory<M, V> enemy = memory(who);
        M arrow = enemy.arrow2(who);
        if (arrow != null && !blocked(who, arrow)) return arrow;
        M special = integrationThreat(who);
        if (special != null) return special;
        M aim = enemy.aim(who);
        return aim != null && (distance(who, aim) <= RUN || who.hurtTime > 0 || Foe.nearbyWithYou(who))
            && !wouldFight(who, aim) && !blocked(who, aim) ? aim : null;
    }

    @Override final M backAwayFrom(BoryaEntity who) {
        EnemyMemory<M, V> enemy = memory(who);
        M m = Foe.nearbyWithYou(who) ? null : enemy.approach2(who, BACKS_AWAY);
        if (m == null) {
            m = enemy.nearest2(who, RUN);
            if (m != null && enemy.target(m) == who) return null;
        }
        return m != null && !enemy.sides(m) && !confident(who, m) && !blocked(who, m) ? m : null;
    }

    @Override final M summonerThreat(BoryaEntity who) {
        M nearest = null;
        double best = Double.MAX_VALUE;
        for (M m : summoners(who)) {
            double range = distance(who, m);
            if (range <= 22.0 && range < best && !wouldFight(who, m)) {
                nearest = m;
                best = range;
            }
        }
        return nearest;
    }

    static <M, V> V runningNotice(BoryaEntity who, EnemyMemory<M, V> enemy, Function<M, String> type, Predicate<M> speak) {
        M seen = enemy.newName(who);
        if (seen == null) {
            M heard = enemy.heard(who);
            if (heard == null) return null;
            enemy.lookedAround2(heard);
            double distance = enemy.distance(heard, who);
            if (distance <= 8.0) who.eyes().antic(distance < 8.0 ? 5 : 15, 1.0F);
            McFriend.LOGGER.info("Боря: услышал злого на бегу — {}", type.apply(heard));
            return enemy.eye(heard);
        }
        enemy.noticed(seen);
        double distance = enemy.distance(seen, who);
        who.eyes().antic(distance < 8.0 ? 5 : 15, 1.0F);
        boolean said = speak.test(seen);
        McFriend.LOGGER.info("Боря: заметил злого на бегу — {} в {} бл{}", type.apply(seen),
            String.format(Locale.ROOT, "%.1f", distance), said ? ", сказал" : "");
        return enemy.eye(seen);
    }

    static int retryDelay(int shift) {
        return Math.min(80, 10 << shift);
    }
}
