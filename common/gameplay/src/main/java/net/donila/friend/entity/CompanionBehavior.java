package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.drop.Drops;
import net.donila.friend.mind.Settings;
import net.donila.friend.task.Underground;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.SeasonalWork;
import net.donila.friend.task.Task;
import net.donila.friend.task.AtEntrance;

/** Server decisions shared by the legacy, shared-world and personal companions. */
final class CompanionBehavior {
    private CompanionBehavior() {}

    static void hurt(BoryaEntity who, BoryaEntity.Impact hit) {
        who.eyes().hit(hit.source);
        who.painIn = who.behaviorTime();
        who.crouch = false;
        if (hit.directed) {
            who.bubble().fallSilent();
            if (!Foe.hitNotKnocksOff(who) && !who.hitNotKnocksOffRoadHome(hit.source)) {
                who.tasks().interrupted(who, "ударили");
            }
        }
        if (hit.creeper != null && Fight.waitBlast(hit.creeper, who.behaviorTime())) {
            Fight.dashedGrazes(who);
        }
        if (net.donila.friend.settings.HitReactions.enabled() && hit.player != null) {
            reactToPlayerHit(who, hit);
        } else {
            who.sayAboutDamage(hit.source);
        }
    }

    static String hitRemark(int hits, int threshold, long now, long next, boolean sleeping) {
        if (sleeping || hits > threshold && now < next) return null;
        if (hits >= threshold) return "player_hit_refuse";
        return hits >= 2 ? "player_hit_warning" : "player_hit_first";
    }

    private static void reactToPlayerHit(BoryaEntity who, BoryaEntity.Impact hit) {
        if (hit.player.isSpectator() || !who.isAlive() || who.inFaint()) return;
        long now = who.behaviorTime();
        if (FriendshipMind.forgiveCombatHit(who, hit.player)) return;
        java.util.UUID player = CompanionWorld.id(hit.player);
        int threshold = who.playerHits.threshold(player, now,
            who.relations().hitThreshold(player, FriendshipMind.hitThreshold(who, hit.player)));
        int hits = who.playerHits.hit(player, now, threshold);
        who.relations().hit(player, now);
        LivingSocial.record(who, player, hits >= threshold ? "attack" : "hit", "");
        if (hits >= threshold) {
            who.pouts(hit.player, now + 1200L);
            if (hits == threshold && who.ordered) {
                who.ordered = false;
                who.getNavigation().stop();
            }
        }
        String line = hitRemark(hits, threshold, now, who.nextHitRemark, who.isSleeping());
        if (line != null && who.answer2(McFriend.id(line), hit.player)) who.nextHitRemark = now + 100L;
    }

    static boolean lostTarget(double distance, long elapsed) {
        return distance > 16.0 || elapsed > 200L;
    }

    static void changeDue(BoryaEntity who) {
        if (who.changeDueWhomDat == null) return;
        long now = who.behaviorTime();
        long elapsed = now - who.changeDueIn;
        if (elapsed < 6L || elapsed < 160L && who.bubble().my(who.grumbling)) return;
        Object speaker = who.bubble().whose();
        if (speaker != null && speaker != who.grumbling || who.inFaint() || who.isSleeping()
                || !who.changeDueWhomDat.isAlive() || !who.sameWorldAs(who.changeDueWhomDat)
                || who.keepsDistance(CompanionWorld.id(who.changeDueWhomDat))) {
            who.changeDueWhomDat = null;
            who.changeDueCaughtUpWith = -1L;
            return;
        }
        double distance = who.changeDueWhomDat.distanceTo(who);
        if (distance > 3.5) {
            if (who.changeDueCaughtUpWith < 0L) who.changeDueCaughtUpWith = now;
            if (lostTarget(distance, now - who.changeDueCaughtUpWith)) {
                who.willSayWhenYouWillCome(Lines.NOT_CAUGHT_UP, who.changeDueWhomDat, 2400L);
                who.changeDueWhomDat = null;
                who.changeDueCaughtUpWith = -1L;
            }
            return;
        }
        who.changeDueCaughtUpWith = -1L;
        who.returnHit(who.changeDueWhomDat, who.changeDueWhomDat.getHealth() > 2.0F);
    }

    static boolean waitAtHome(boolean parted, boolean arrived, double distance) {
        return !parted || distance > (arrived ? 60.0 : 20.0);
    }

    static void grumblingLook(BoryaEntity who) {
        if (who.grumblingOnPrep != null && who.bubble.whose() == who.grumbling && !who.isSleeping() && !who.inFaint() && who.eyes().who2() != who.grumblingOnPrep) {
            who.eyes().lookedAround2(who.eyePoint(who.grumblingOnPrep), 2);
        }
    }

    static void lookForNowSay2(BoryaEntity who) {
        if (who.lookOnPrep != null) {
            if (who.bubble.whose() == who.lookWhose) {
                who.lookBegan = true;
                if (!who.isSleeping() && !who.inFaint()) {
                    who.eyes().lookedAround2(who.lookOnPrep, 2);
                }
            } else {
                if (who.lookBegan || !who.bubble.my(who.lookWhose) || who.behaviorTime() > who.lookWaitTo) {
                    who.lookOnPrep = null;
                    who.lookWhose = null;
                }
            }
        }
    }

    static void youDatLook(BoryaEntity who) {
        if (who.youDatPhrase != null) {
            long now2 = who.behaviorTime();
            if (who.bubble.phraseNow() == who.youDatPhrase
                && who.youDatWho != null
                && who.youDatWho.isAlive()
                && who.sameWorldAs(who.youDatWho)
                && !who.isSleeping()
                && !who.inFaint()
                && (who.lookWhose == null || who.bubble.whose() != who.lookWhose)) {
                if (!who.fightHim && !Foe.lookOnPrepAngry(who)) {
                    double aside = Gaze.asideTo(who, who.eyePoint(who.youDatWho));
                    if (who.youDatArrived < 0L && aside <= who.eyes().movePupil()) {
                        who.youDatArrived = now2;
                    }

                    boolean grip2 = !who.withoutDoes() && (who.youDatArrived >= 0L ? now2 - who.youDatArrived >= 20L : now2 - who.youDatWith >= 40L);
                    if (grip2) {
                        who.youDatPhrase = null;
                        who.youDatWho = null;
                    } else if (dangerous(who)) {
                        if (aside <= who.eyes().movePupil()) {
                            who.eyes().lookedAround2(who.eyePoint(who.youDatWho), 2);
                        }
                    } else {
                        who.eyes().lookHead(who.eyePoint(who.youDatWho), 2);
                    }
                }
            } else {
                who.youDatPhrase = null;
                who.youDatWho = null;
            }
        }
    }

    static void afterBrawlLook(BoryaEntity who) {
        if (who.blewPastSay && !Boom.lookOnPrepBlast(who)) {
            who.blewPastSay = false;
            if (!who.isSleeping() && !who.inFaint() && !Remark.say2(who, Lines.FIGHT_ESCAPED, null)) {
                who.eyes().antic(9, 1.0F);
            }
        }

        if (who.afterBrawlWho != null) {
            long now2 = who.behaviorTime();
            if (Boom.lookOnPrepBlast(who)) {
                who.afterBrawlWith = now2;
                who.afterBrawlArrived = -1L;
            } else if (who.afterBrawlWho.isAlive() && who.sameWorldAs(who.afterBrawlWho) && !who.isSleeping() && !who.inFaint() && !(who.afterBrawlWho.distanceTo(who) > 24.0)) {
                double aside = Gaze.asideTo(who, who.eyePoint(who.afterBrawlWho));
                if (who.afterBrawlArrived < 0L && aside <= who.eyes().movePupil()) {
                    who.afterBrawlArrived = now2;
                    if (who.afterBrawlSay) {
                        who.afterBrawlSay = false;
                        Remark.say2(who, Lines.FIGHT_ESCAPED, null);
                    }
                }

                boolean grip2 = who.afterBrawlArrived >= 0L ? now2 - who.afterBrawlArrived >= 30L : now2 - who.afterBrawlWith >= 60L;
                if (grip2) {
                    who.afterBrawlWho = null;
                } else {
                    who.eyes().lookedAround2(who.eyePoint(who.afterBrawlWho), 2);
                }
            } else {
                McFriend.LOGGER
                    .info(
                        "Боря: после драки глядеть не вышло — {}",
                        !who.afterBrawlWho.isAlive() ? "тебя нет" : (who.isSleeping() ? "спит" : (who.inFaint() ? "в обмороке" : "ты далеко"))
                    );
                who.afterBrawlWho = null;
            }
        }
    }

    static void answerLook(BoryaEntity who) {
        if (who.answer4 != null) {
            long now2 = who.behaviorTime();
            boolean sounded = who.bubble.whose() == who.answer;
            if (sounded && who.answerWith < 0L) {
                who.answerWith = now2;
            }

            if (sounded && who.answerArrived < 0L && Gaze.asideTo(who, who.eyePoint(who.answer4)) <= who.eyes().movePupil()) {
                who.answerArrived = now2;
            }

            boolean wait2 = who.answerWith < 0L && who.bubble.my(who.answer) && now2 - who.answerIn <= 200L;
            boolean grip2 = !who.withoutDoes() && (who.answerArrived >= 0L ? now2 - who.answerArrived >= 20L : now2 - who.answerWith >= 40L);
            if ((wait2 || sounded && !grip2) && who.answer4.isAlive() && who.sameWorldAs(who.answer4) && !who.isSleeping() && !who.inFaint()) {
                if (sounded && !who.fightHim && !Foe.lookOnPrepAngry(who)) {
                    who.eyes().lookHead(who.eyePoint(who.answer4), 2);
                }
            } else {
                who.answer4 = null;
            }
        }
    }

    static boolean standsLook(BoryaEntity who) {
        if (who.tasks.leadInTunnel(who)) {
            return false;
        }

        boolean look = who.youDatPhrase != null || who.answer4 != null && who.answerWith >= 0L || who.afterBrawlWho != null;
        return look && !who.fightHim && !dangerous(who) && who.grounded() && !who.inWater() && !who.climbing();
    }

    static boolean dangerous(BoryaEntity who) {
        Task task2 = who.tasks.current();
        return task2 instanceof Fear
            || task2 instanceof Ashore
            || task2 instanceof Boom
            || task2 instanceof Faint
            || who.runsAway
            || who.isOnFire()
            || who.isInLava();
    }

    static void byHomeCheck(BoryaEntity who) {
        Task now2 = who.tasks.current();
        boolean occupied = now2 != null
            && !(now2 instanceof NothingToDo)
            && !"ходить за мной".equals(now2.name())
            && !(now2 instanceof HomeIdle)
            && !(now2 instanceof AtEntrance);
        double playerDistance = who.distanceToCompanionPlayer();
        boolean absent = playerDistance == Double.MAX_VALUE;
        boolean inMine = who.mine.cannotBehindByYou();
        boolean nearby = playerDistance <= 60.0 && !inMine;
        boolean homeExists = who.home.home() != null;
        boolean watch = absent && who.spectatorPresent();
        boolean died = absent && who.deadPlayerPresent();
        if (who.homeAlongButton) {
            double to = playerDistance;
            if (to > 60.0) {
                who.homeParted = true;
            }

            if (homeExists && !who.switched("ходить за мной") && !who.guidingHome()
                && waitAtHome(who.homeParted, who.homeSteppedTo, to)) {
                who.byHome = true;
                who.wasOccupied = occupied;
                return;
            }

            who.homeAlongButton = false;
            who.homeParted = false;
            McFriend.LOGGER.info("Боря: «Иди домой» — всё, {}", !homeExists ? "дома нет"
                : (who.switched("ходить за мной") ? "«Иди за мной»" : (who.guidingHome() ? "«Выведи нас домой»" : "ты пришёл")));
        }

        // Ведёт игрока домой — значит, он с игроком, а не идёт домой один: «буду у дома» тут не к месту,
        // даже если игрок под землёй (там nearby ложно)
        if ((who.wasOccupied || watch || who.mine.timeToHome(who) || SeasonalWork.earlyHome(who))
            && !occupied
            && !nearby
            && homeExists
            && !who.switched("ходить за мной")
            && !who.guidingHome()
            && !who.byHome
            && !died
            && !who.onFootAfterDeaths
            && !who.ownMine.inTrip()) {
            who.byHome = true;
            McFriend.LOGGER.info("Боря: освободился без тебя — буду у дома");
        }

        if (who.byHome && (nearby || who.switched("ходить за мной") || who.guidingHome() || !homeExists)) {
            who.byHome = false;
            McFriend.LOGGER.info("Боря: у дома — всё, {}", nearby ? "ты пришёл"
                : (who.switched("ходить за мной") ? "«Иди за мной»" : (who.guidingHome() ? "«Выведи нас домой»" : "дома нет")));
        }

        who.wasOccupied = occupied;
    }

    static boolean tryHarder(BoryaEntity who, String why) {
        if (who.onFoot) {
            return false;
        } else if (who.buildingIfNo && !who.building3 && !who.underOneself) {
            who.building3 = true;
            McFriend.LOGGER.info("Боря: {} — пешком к тебе не пройти, строю дорогу", why);
            return true;
        } else if (!who.underGroundDig
            && !who.underOneself
            && who.undergroundForPath()
            && who.underGroundDigExists()) {
            who.underGroundDig = true;
            who.digging = true;
            McFriend.LOGGER
                .info(
                    "Боря: {} — под землёй дороги нет: копаю {}, строю тем, что есть, твоё не трогаю",
                    why,
                    who.existsPickaxe() ? "всё, кроме твоего" : "рукой (земля, песок, гравий)"
                );
            return true;
        } else if (who.withoutShovel || who.underOneself) {
            return false;
        } else if (who.ordered || who.digging) {
            who.underOneself = true;
            McFriend.LOGGER.info("Боря: {} — последняя попытка: копать под себя, без стройки", why);
            return true;
        } else if (who.digBehindBlock) {
            who.digging = true;
            McFriend.LOGGER.info("Боря: {} — иду за блоками: прокапываю природное, твоё не трогаю", why);
            return true;
        } else if (!who.stuck()) {
            McFriend.LOGGER.info("Боря: {} — но я не застрял, копать не стану", why);
            return false;
        } else {
            who.digging = true;
            McFriend.LOGGER.info("Боря: {} — застрял, пробую ещё раз, с лопатой (только природное)", why);
            return true;
        }
    }

    static void whenYouWillCome(BoryaEntity who) {
        if (who.youWillComeKind == null) return;
        if (who.behaviorTime() > who.youWillComeTo || who.youWillComeWhomDat == null
                || !who.youWillComeWhomDat.isAlive() || !who.sameWorldAs(who.youWillComeWhomDat)) {
            who.youWillComeKind = null;
            who.youWillComeWhomDat = null;
        } else if (who.youWillComeWhomDat.distanceTo(who) <= 5.0 && !who.isSleeping()
                && !who.inFaint() && !who.bubble().say()) {
            who.speakOnArrival();
        }
    }

    static void answered(BoryaEntity who, Object sign) {
        who.answer = sign;
        who.answerWith = -1L;
        who.answerArrived = -1L;
        who.answerIn = who.behaviorTime();
    }

    static boolean lookAtSpeaker(BoryaEntity who, Lines.Phrase phrase, Object whose) {
        return !who.clientWorld() && phrase != null && !who.isSleeping() && !who.inFaint()
            && !who.ownGaze(whose) && !phrase.onPrepThing() && !phrase.hid() && !phrase.actsBrave()
            && !phrase.underBed() && !phrase.backsAway();
    }

    static boolean checkSight(BoryaEntity who, Object whose) {
        return !who.clientWorld() && !who.isSleeping() && !who.inFaint() && !who.fightHim
            && !dangerous(who) && !(who.tasks().current() instanceof Foe)
            && !(whose instanceof Foe) && !(whose instanceof Fight)
            && !(who.tasks().current() instanceof net.donila.friend.task.WalledIn);
    }

    static void reconsider(BoryaEntity who) {
        if (who.walkAge() % 20 != 0 || !who.inServerLevel()) return;
        if (!who.foodRefusal.isEmpty() && (BoryaEntity.REFUSAL_TIRED.equals(who.foodRefusal)
                ? !net.donila.friend.meter.Tiredness.tired(who) : !who.woodRain())) {
            who.foodRefusal = "";
        }
        if (!who.firewoodRefusal.isEmpty() && (BoryaEntity.REFUSAL_RAIN.equals(who.firewoodRefusal)
                ? !who.woodRain() : !net.donila.friend.meter.Tiredness.tired(who))) {
            who.firewoodRefusal = "";
        }
    }

    static boolean withinEscapeWindow(long now, long since) {
        return since < 0L || now - since <= 600L;
    }

    static boolean climbWithoutPick(BoryaEntity who, int x, int z) {
        if (who.guidingHome() || who.existsPickaxe() || !who.inServerLevel()) return false;
        long now = who.behaviorTime();
        if (!withinEscapeWindow(now, who.upWaitWith)) return false;
        if (who.toSurface(x, z)) {
            who.upWaitWith = -1L;
            McFriend.LOGGER.info("Боря: выбираюсь наверх без кирки, дальше пешком");
        } else if (who.upWaitWith < 0L) {
            who.upWaitWith = now;
            McFriend.LOGGER.info("Боря: наверх перенестись не вышло (ты видишь или места нет), жду");
        }
        return true;
    }

    static float damage(float amount, boolean directMagic, boolean thrownMagic) {
        return (directMagic && amount > 1.0F || thrownMagic) ? amount / 2.5F : amount;
    }

    static float beforeHit(BoryaEntity who, BoryaEntity.Impact hit, float amount) {
        if (!who.clientWorld() && hit.arrow != null) {
            who.arrowInHim.addLast(hit.arrow);
            while (who.arrowInHim.size() > 8) who.arrowInHim.removeFirst();
        }
        return damage(amount, hit.directMagic, hit.thrownMagic);
    }

    static void afterHit(BoryaEntity who, BoryaEntity.Impact hit, boolean painful, boolean blocked,
                         float amount, float health, boolean shield, int useTicks, boolean holding, double push) {
        if (who.clientWorld()) return;
        if (hit.player != null && !hit.player.isSpectator()) who.pushed2(hit.player);
        if (blocked && amount > 0.0F) who.playBlockSound();
        if (painful && hit.explosion) who.blastIn = who.behaviorTime();
        if (blocked && hit.arrow != null && who.getRandom().nextInt(3) == 0) {
            Remark.say2(who, Lines.FIGHT_IN_SHIELD, who.tasks().current());
        }
        if ((painful || blocked) && hit.directed) {
            ActionLog.alongHim(who, hit.source, health, shield, useTicks, holding, blocked, push);
        }
        if (painful) hurt(who, hit);
    }

    static void gather(BoryaEntity who) {
        if (who.hasBagOverflow()) {
            long now = who.behaviorTime();
            if (now >= who.nextOverflowRemark && !who.isSleeping() && !who.inFaint()) {
                who.nextOverflowRemark = now + 600L;
                who.notifyOverflow();
            }
            return;
        }
        if (who.sleepingPose() || ++who.sinceGathered < 10) return;
        who.sinceGathered = 0;
        BoryaEntity.NearbyDrops nearby = new BoryaEntity.NearbyDrops(who, Settings.get().pickupReach());
        nearby.filter = Drops.AGED.and(item -> !who.reservedDrop(item))
            .and(item -> who.askedTask(item) || Drops.notFrom(who).test(item)
                && (BoryaEntity.throwByYou(item) && !who.flowerTrash(item) && !who.throwName2.waitJudgment(item)
                    && !Underground.excessStone(who, item) || who.wantsLifts(item)));
        for (Drops.Taken taken : Drops.gather(who, nearby.box, who::stow, nearby.filter)) {
            CompanionVisits.found(who, taken);
            who.take(taken);
        }
        who.inventory.picksUp(who, nearby.box, nearby.filter);
    }
}
