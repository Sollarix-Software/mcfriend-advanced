package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;


import net.donila.friend.McFriend;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;

final class WalkerSafety {
    private WalkerSafety() {}

    static void update(WalkerEntity who) {
        who.sinceSearch++;
        if (!escape(who) && !breathe(who)) {
            instinct(who);
            threat(who);
            who.ponder();
            WalkCycle.walk(who);
        }
        who.report();
    }

    static boolean diveForAir(boolean deeper, int down, int up, boolean mayDown, boolean mayUp) {
        return deeper ? mayDown || !mayUp && down < 1000000 && down <= up : down < up && (mayDown || !mayUp);
    }

    static boolean breathe(WalkerEntity who) {
        if (who.bubble != null) {
            boolean whole = who.bubbleDoor();
            if (whole && who.airLeft() < who.airLimit()) {
                if (who.headWet()) {
                    if (++who.bubbleWet > 20) {
                        McFriend.LOGGER
                            .info(
                                who.label() + "Ходок: в пузыре {} голова в воде (воздуха {}) — пузырь не вышел, решаю заново",
                                PositionText.format(who.bubble),
                                who.airLeft()
                            );
                        who.bubble = null;
                        who.bubbleWet = 0;
                        return false;
                    }
                } else {
                    who.bubbleWet = 0;
                }

                who.hold();
                return true;
            } else {
                McFriend.LOGGER.info(who.label() + "Ходок: {} в {} — иду дальше", whole ? "отдышался" : "пузыря нет", PositionText.format(who.bubble));
                who.bubble = null;
                who.bubbleWet = 0;
                who.carryOn("отдышался");
                return false;
            }
        } else {
            if (!who.hasWaterDoor()) {
                return false;
            }

            if (who.toFull) {
                if (who.airLeft() >= who.airLimit() || who.grounded() && !who.inWater()) {
                    who.toFull = false;
                    McFriend.LOGGER.info(who.label() + "Ходок: отдышался наверху ({} из {}) — снова в путь", who.airLeft(), who.airLimit());
                    if (who.goal != null) {
                        who.carryOn("отдышался наверху");
                    }

                    return false;
                }

                if (!who.springyUp()) {
                    who.up();
                    return true;
                }
            }

            if (!who.headWet()) {
                who.dive = false;
                return false;
            }

            int air = who.airLeft();
            int bottom = who.toBottom(who.motionBlock());
            boolean FEW = air < who.airLimit() / 3;
            if (!who.dive) {
                int move = who.moveToBreather();
                int alongPath = move < 0 ? 1000000 : move * 10 + 30;
                if (bottom == 0) {
                    boolean ahead = who.step < who.route.size();
                    if (!FEW && (!ahead || alongPath <= air || air >= who.airLimit() - 20)) {
                        return false;
                    }

                    return who.bubbleThere(who.motionBlock(), air);
                }

                if (alongPath <= air) {
                    return false;
                }
            }

            int surface = who.motionTime() < who.upCloses ? -1 : who.toSurface(who.motionBlock());
            int down = bottom < 0 ? 1000000 : who.airOnPrep(bottom, 0.19);
            int up = surface < 0 ? 1000000 : who.airOnPrep(surface, 0.15);
            boolean mayDown = down < 1000000 && down <= air + (who.dive ? 30 : 0);
            boolean mayUp = up <= air;
            boolean towardBottom = diveForAir(who.routeDeeper(who.motionBlock()), down, up, mayDown, mayUp);
            int must = towardBottom ? down : up;
            boolean timeTo = who.dive || FEW || must < 1000000 && air <= must + 20;
            if (!timeTo) {
                return false;
            }

            if (bottom == 0) {
                return who.bubbleThere(who.motionBlock(), air);
            }

            if (towardBottom) {
                if (!who.dive) {
                    McFriend.LOGGER
                        .info(
                            who.label() + "Ходок: воздуха {} из {}, до дна {} бл — {}, иду ко дну за пузырём",
                            new Object[]{air, who.airLimit(), bottom, mayDown ? "успею" : "не успеть никуда, ко дну ближе"}
                        );
                    who.dive = true;
                }

                who.towardMiddle();
                who.cancelRise();
                who.sinkStep();
                return true;
            } else {
                McFriend.LOGGER
                    .info(
                        who.label() + "Ходок: воздуха {} из {}, до дна {}, до поверхности {} — {}, наверх и дышать до полного",
                        new Object[]{
                            air,
                            who.airLimit(),
                            bottom < 0 ? "не найти" : bottom + " бл",
                            surface < 0 ? "не выплыть" : surface + " бл",
                            mayUp ? "ко дну не успею" : "не успеть никуда, наверх ближе"
                        }
                    );
                who.dive = false;
                who.toFull = true;
                who.surfacedY = who.getY();
                who.surfacedTick = 0;
                who.up();
                return true;
            }
        }
    }

    static void instinct(WalkerEntity who) {
        if (++who.heatAge >= 4) {
            who.heatAge = 0;
            who.heat = Heat.of(who.walkWorld());
        }

        if (who.fleeing) {
            if (!who.route.isEmpty()) {
                return;
            }

            if (who.thinking != null) {
                who.thinking.drop();
                who.thinking = null;
            }

            who.calm();
        }

        int here = who.heat.body(who.motionBlock());
        boolean going = !who.route.isEmpty() || who.thinking != null;
        if (who.isInLava() || here == 0) {
            who.flee(who.isInLava() ? "в лаве" : "огонь в самой клетке");
        } else if (who.onPrepDanger()) {
            who.retreatOffFromBlock("у опасного блока");
        } else if (!going && here < 3) {
            who.flee("огонь ближе трёх клеток");
        } else if (going || !who.avoidWater()) {
            if (!going || !who.flooded()) {
                if (who.goal != null && !who.route.isEmpty() && who.motionTime() - who.heatReplanAt >= 20L) {
                    WalkerEntity.Obstacle road = new WalkerEntity.Obstacle();
                    road.hot = who.aheadHot();
                    if (road.hot != null
                        && who.heatReplanCell != null
                        && road.heatDistance(who.heatReplanCell) <= 4.0
                        && who.motionTime() - who.heatReplanAt < 200L) {
                        if (!who.heatSameSaid) {
                            who.heatSameSaid = true;
                            McFriend.LOGGER.info(who.label() + "Ходок: у огня {} обхода нет — иду той же дорогой", PositionText.format(road.hot));
                        }
                    } else if (road.hot != null) {
                        who.heatReplanAt = who.motionTime();
                        who.heatReplanCell = road.remember();
                        who.heatSameSaid = false;
                        WalkerEntity.goAroundFire++;
                        McFriend.LOGGER.info(who.label() + "Ходок: на пути огонь у {} — ищу дорогу в обход", PositionText.format(road.hot));
                        who.replan();
                    }
                }
            }
        }
    }

    static void threat(WalkerEntity who) {
        if (WalkerEntity.WAY_ANGRY >= 3 && !who.fleeing && who.goal != null && who.getsOut2 <= 0 && who.walkAge() % 5 == 0) {
            boolean withGround = !who.leaping && (who.grounded() || who.inWater());
            Danger angry2 = who.detourAngry() ? who.angryNearby() : Danger.NONE;
            if (!angry2.exists()) {
                who.shiftNOnPrepMove = false;
            } else {
                long now2 = who.motionTime();
                    double toMe = angry2.far(who.motionBlock());
                boolean go2 = !who.route.isEmpty() && who.step < who.route.size();
                who.angryTo = toMe;
                who.angryToTick = who.walkAge();
                if (!go2) {
                    if (who.rejoinAt < 0 && withGround && toMe < (WalkerEntity.WAY_ANGRY >= 6 ? 10.0 : 16.0) && now2 - who.fromRunsIn >= 20L) {
                        who.fromRuns(angry2, toMe);
                    }
                } else if (who.rejoinAt < 0) {
                    int entrance = -1;
                    double ALARM_N = WalkerEntity.WAY_ANGRY >= 6 ? 10.0 : 16.0;

                    for (int i = who.step; i < who.route.size(); i++) {
                        double d3 = angry2.far(who.route.target(i));
                        if (d3 < ALARM_N && d3 < toMe - 1.0) {
                            entrance = i;
                            break;
                        }
                    }

                    if (entrance >= 0 && !who.detourGo) {
                        if (WalkerEntity.WAY_ANGRY != 3 && (entrance != who.step || !(angry2.far(who.route.target(who.step)) < (WalkerEntity.WAY_ANGRY >= 6 ? 6.0 : 8.0)))) {
                            int exit = -1;

                            for (int i = entrance + 1; i < who.route.size(); i++) {
                                if (angry2.far(who.route.target(i)) >= 20.0) {
                                    exit = i;
                                    break;
                                }
                            }

                            if (now2 - who.detourIn >= (exit < 0 ? 60 : 10)) {
                                who.detour(entrance, exit, now2);
                            }
                        } else {
                            if (withGround && now2 - who.fromRunsIn >= 20L) {
                                who.fromRuns(angry2, toMe);
                            }
                        }
                    }
                }
            }
        }
    }

    static boolean escape(WalkerEntity who) {
        WalkerEntity.Obstacle obstacle = who.obstacle();
        if (obstacle.hinder.isEmpty() && !obstacle.sticks && obstacle.forbidden == null) {
            if (who.getsOut2 > 0) {
                McFriend.LOGGER.info(who.label() + "Ходок: выбрался за {} тиков, стою в {}", who.getsOut2, PositionText.format(who.motionBlock()));
                who.getsOut2 = 0;
                who.gently = 0;
                who.exit = null;
                who.stopDigging();
                who.waitsOut = who.goal != null && !who.fleeing ? 0 : -1;
            }

            if (who.waitsOut >= 0) {
                if (who.goal == null || who.fleeing || !who.route.isEmpty() || who.thinking != null) {
                    who.waitsOut = -1;
                } else if (who.waitsOut < 40 && who.notSettled()) {
                    who.waitsOut++;
                } else {
                    McFriend.LOGGER.info(who.label() + "Ходок: вокруг улеглось за {} тиков — считаю путь", who.waitsOut);
                    who.waitsOut = -1;
                    who.replan();
                }
            }

            return false;
        } else {
            if (who.getsOut2++ == 0) {
                McFriend.LOGGER.info(who.label() + "Ходок: ЗАСТРЯЛ в {} — {}", PositionText.format(who.motionBlock()), obstacle.describe(who));
                if (who.thinking != null) {
                    who.thinking.drop();
                    who.thinking = null;
                }

                who.route = Route.NONE;
                who.next = Route.NONE;
                who.step = 0;
                who.stuck = 0;
                who.leaping = false;
            }

            boolean onlySticks = obstacle.hinder.isEmpty() && obstacle.forbidden == null;
            int gentlyTo = onlySticks && !who.fastBreaks(who.sticky()) ? 100 : 30;
            if (who.gently < gentlyTo) {
                who.gently++;
                if (who.exit == null) {
                    who.exit = who.whereToExit();
                }

                if (who.exit != null) {
                    who.walkToExit();
                    if (who.exit.getY() > Math.floor(who.getY() + 0.01) && who.grounded()) who.jumpStep();
                    return true;
                }
            }

            obstacle.hinder.addAll(who.sticky());
            if (obstacle.forbidden != null) obstacle.hinder.add(obstacle.forbidden);
            obstacle.hinder.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
            for (int i = 0; i < obstacle.hinder.size(); i++) {
                if (who.breakFree(obstacle.hinder.get(i))) return true;
            }

            if (who.motionTime() - who.nowhereWhen >= 100L) {
                who.nowhereWhen = who.motionTime();
                McFriend.LOGGER.info(who.label() + "Ходок: ЗАСТРЯЛ в {} — и выбраться некуда: кругом неломаемое", PositionText.format(who.motionBlock()));
            }

            who.stopNavigation();
            return true;
        }
    }

    static void drive(WalkerEntity who, Move move) {
        who.feetOrderedTick = who.walkAge();
        boolean ducking = who.inWater() && who.duck(move);
        if (!ducking && who.inWater() && (who.getY() < move.to().getY() - 0.3 || who.ledgeAhead(move))) {
            who.jumpStep();
        }

        if (who.inWater() && !ducking && move.to().getY() < move.from().getY() && who.getY() > move.to().getY() + 0.05) {
            who.sinkStep();
        }

        if (who.isInLava() && who.getY() < move.to().getY() - 0.3) {
            who.jumpStep();
        }

        if (move.kind() == Move.Kind.SWIM && move.to().getY() != move.from().getY()) {
            if (move.to().getY() > move.from().getY() && who.inWater()) {
                who.jumpStep();
            }

            if (!who.rungDone(move)) {
                who.rungDrive(move);
                return;
            }
        }

        if (move.kind() == Move.Kind.LADDER) {
            if (move.to().getY() > move.from().getY() && who.climbing()) {
                who.jumpStep();
            }

            if (!who.rungDone(move)) {
                who.rungDrive(move);
                return;
            }
        }

        if (!WalkerEntity.descentOnFoot(move) || !who.descentSits(move)) {
            double dx = who.getX() - (who.route.target(who.step).getX() + 0.5);
            double dz = who.getZ() - (who.route.target(who.step).getZ() + 0.5);
            who.trace(move.kind().toString(), Math.sqrt(dx * dx + dz * dz));
            who.steerToward(move, dx, dz);
            double lift = Terrain.footHeight(who.walkWorld(), who.route.target(who.step)) - who.getY();
            if (move.kind() == Move.Kind.ASCEND && who.grounded() && lift > 0.3 && dx * dx + dz * dz < 1.9599999999999997) {
                who.jumpStep();
            }

            if (++who.stuck > 40) {
                who.jammed(move);
                who.blame(move, "застрял перед прыжком");
                who.carryOn("застрял перед прыжком");
            }
        }
    }
}
