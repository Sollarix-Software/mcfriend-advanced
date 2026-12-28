package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;

/** Coordinates a route step, including the transition from approach to takeoff and landing. */
final class WalkCycle {
    private WalkCycle() {}

    static boolean needsRunUp(double side, double distance, double air, double ceiling, double along, double edge) {
        return (Math.abs(side) > 0.15 || distance > air * ceiling * 0.9) && along < edge;
    }

    static double launchSpeed(double distance, double air, double have, double room, double limit) {
        if (distance < 1.0E-4) return 0;
        double target = Math.min(Math.max(distance / air, have), (distance + room) / air);
        return target < 0.15 ? 0.15 : Math.min(target, limit);
    }

    static boolean landed(boolean ground, boolean water, int ticks, boolean leftGround) {
        return (ground || water) && ticks > 2 && leftGround;
    }

    static void walk(WalkerEntity who) {
        who.standsNow = false;
        who.forgetsFarDoor();
        if (who.rejoinAt >= 0) {
            who.onPrepSmelter();
            return;
        }
        if (who.pressUp() || who.leaving() || who.closeUp() || who.thresholdCloses()) return;
        if (who.route.isEmpty() || who.step >= who.route.size()) {
            who.hold(false);
            who.onPrepSmelter();
            if (who.waitStockWith >= 0 && (!who.stillSlides() || who.walkAge() - who.waitStockWith >= 10)) {
                who.waitStockWith = -1;
                who.stockOrSearching(false);
            }
            return;
        }
        Move move = who.route.move(who.step);
        if (!who.routeAllows(move)) return;
        if (!who.leaping && who.grounded() && !who.inWater()
                && who.getY() < Terrain.footHeight(who.walkWorld(), move.from()) - 0.5
                && who.getY() < Terrain.footHeight(who.walkWorld(), move.to()) - 0.5) {
            who.startNOffFromFeet = true;
            who.carryOn("план не там, где тело");
            return;
        }
        if (Moves.WATER_REPAIRS && !who.leaping && who.inWater()
                && (move.kind() == Move.Kind.WALK || move.kind() == Move.Kind.DIAGONAL
                    || move.kind() == Move.Kind.ASCEND || move.kind() == Move.Kind.DESCEND)
                && who.pastMove(move) > 1.3) {
            who.carryOn("снесло с хода в воде");
            return;
        }
        who.hold(move);
        who.shutterWithRoad(move);
        if (!who.leaping && !who.fleeing && !who.angryNearest() && who.standAWhile(move)) {
            who.standsTick++;
            who.stands2(move);
            return;
        }
        who.standsTick = 0;
        if (move.kind() == Move.Kind.DRY_SHAFT && who.dryShaft(move)) return;
        if (!who.leaping && (who.lay(move) || who.mine(move))) return;
        if (who.leaping || move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP) {
            leap(who, move);
            return;
        }
        if (who.reached(who.route.target(who.step)) && who.rungDone(move)
                && (!WalkerEntity.descentOnFoot(move) || who.grounded() || who.inWater()
                    || who.climbing() || !descentBraking(who))) {
            who.step++;
            who.stuck = 0;
            if (who.opened != null && move.from().equals(who.opened)) who.rememberDoor(move);
            if (who.thresholdCloses()) return;
            if (who.step >= who.route.size()) {
                if (who.opened != null && who.closesFrom != null) who.stepAwayOffFromDoor();
                else who.arrived();
                return;
            }
            who.lookAhead();
            if (who.route.isEmpty() || who.step >= who.route.size()) return;
            move = who.route.move(who.step);
            if (!who.routeAllows(move)) return;
            who.hold(move);
            if (who.lay(move) || who.mine(move)) return;
            if (move.kind() == Move.Kind.JUMP) {
                leap(who, move);
                return;
            }
        }
        who.open(move);
        WalkerSafety.drive(who, move);
    }

    static void leap(WalkerEntity who, Move move) {
        who.feetOrderedTick = who.walkAge();
        double landingX = move.to().getX() + 0.5;
        double landingZ = move.to().getZ() + 0.5;
        double dx = landingX - who.getX();
        double dz = landingZ - who.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (!who.leaping) {
            if (!who.grounded()) {
                if (who.inWater() || who.isInLava()) {
                    who.afloat(move);
                }
            } else if (move.kind() == Move.Kind.DROP && who.reached(who.route.target(who.step))) {
                who.step++;
                who.stuck = 0;
                if (who.step >= who.route.size()) {
                    who.arrived();
                }
            } else {
                double fromX = move.from().getX() + 0.5;
                double fromZ = move.from().getZ() + 0.5;
                if (who.getY() < Terrain.footHeight(who.walkWorld(), move.from()) - 0.5) {
                    McFriend.LOGGER.info(who.label() + "Ходок: сорвался с {} перед прыжком, пересчитываю", PositionText.format(move.from()));
                    who.blame(move, "сорвался с кромки перед прыжком");
                    who.carryOn("сорвался с кромки перед прыжком");
                } else {
                    double lineX = landingX - fromX;
                    double lineZ = landingZ - fromZ;
                    double lineLen = Math.sqrt(lineX * lineX + lineZ * lineZ);
                    double ux = lineLen < 1.0E-4 ? 0.0 : lineX / lineLen;
                    double uz = lineLen < 1.0E-4 ? 0.0 : lineZ / lineLen;
                    double offX = who.getX() - fromX;
                    double offZ = who.getZ() - fromZ;
                    double along = offX * ux + offZ * uz;
                    double side = -offX * uz + offZ * ux;
                    double edge = Terrain.footingReach(who.walkWorld(), move.from(), ux, uz) + who.stepWidth() / 2.0 - 0.1 - who.maxLeap();
                    edge = Math.max(0.0, edge);
                    double rise = Terrain.footHeight(who.walkWorld(), move.to()) - who.getY();
                    boolean sliding = move.kind() == Move.Kind.DROP;
                    double air = Math.ceil(sliding ? Moves.fallTicks(-rise) : Moves.jumpTicks(rise));
                    double ceiling = sliding ? 1.0 / who.body().walkCost() : who.maxLeap();
                    if (needsRunUp(side, flat, air, ceiling, along, edge)) {
                        who.approachEdge(fromX + ux * edge, move.from().getY(), fromZ + uz * edge, ux, uz);
                        who.trace("К КРОМКЕ до неё " + String.format("%.2f", edge - along), flat);
                    } else {
                        double landRoom = Math.max(0.0, Terrain.footingReach(who.walkWorld(), move.to(), ux, uz) + who.stepWidth() / 2.0 - 0.1);
                        double speed = launchSpeed(flat, air, who.flatSpeed(), landRoom, ceiling);
                        who.launch(dx, dz, flat, speed, sliding);
                        who.leaping = true;
                        who.airTicks = 0;
                        who.leftGround = false;
                        who.crashed = false;
                        who.launchSpeed = speed;
                        if (sliding) {
                            who.tally.descents++;
                        } else {
                            who.tally.jump++;
                        }

                        who.braking = who.mustBrake(ux, uz);
                        who.leapX = flat < 1.0E-4 ? 0.0 : dx / flat;
                        who.leapZ = flat < 1.0E-4 ? 0.0 : dz / flat;
                        who.trace("ОТРЫВ", flat);
                        McFriend.LOGGER
                            .info(
                                "Ходок: ОТРЫВ {} -> {} | мимо середины {} | вбок {} | лететь {} | скорость {} | полёт {} тиков (было бы 11,0) | тормоз={}",
                                new Object[]{
                                    PositionText.format(move.from()),
                                    PositionText.format(move.to()),
                                    String.format("%+.3f", along),
                                    String.format("%+.3f", side),
                                    String.format("%.2f", flat),
                                    String.format("%.3f", speed),
                                    String.format("%.1f", air),
                                    who.braking
                                }
                            );
                    }
                }
            }
        } else {
            who.airTicks++;
            who.trace("полёт", flat);
            if (!who.grounded()) {
                who.leftGround = true;
            }

            if (landed(who.grounded(), who.inWater(), who.airTicks, who.leftGround)) {
                who.leaping = false;
                who.crashed = false;
                if (flat < 0.75) {
                    who.step++;
                    who.stuck = 0;
                    if (who.step >= who.route.size()) {
                        who.arrived();
                    }
                } else {
                    who.tally.miss++;
                    McFriend.LOGGER.info(who.label() + "Ходок: промахнулся мимо {}, не долетел {} бл", PositionText.format(move.to()), String.format("%.1f", flat));
                    who.missed = move;
                    who.blame(move, "промахнулся мимо посадки");
                    if (!who.rejoin()) {
                        who.carryOn("промахнулся мимо посадки");
                    }
                }
            } else if (who.airTicks > 40) {
                who.tally.stuck++;
                who.leaping = false;
                McFriend.LOGGER.info(who.label() + "Ходок: завис в воздухе, пересчитываю");
                who.carryOn("завис в воздухе");
            } else if (who.horizontalCollision && !who.crashed) {
                who.crashed = true;
                who.crash(move);
            } else if (!who.crashed) {
                double ahead = dx * who.leapX + dz * who.leapZ;
                if (ahead > 1.0E-4) {
                    double speed = who.braking ? Math.min(who.launchSpeed, ahead / 2.0) : who.launchSpeed;
                    who.steerAir(who.leapX * speed, who.leapZ * speed);
                }
            }
        }
    }

    static void stop(WalkerEntity who) {
        who.goal = null;
        who.exitUp = null;
        who.upTrip = false;
        who.upTowardGoal = false;
        who.leaping = false;
        who.stopDigging();
        who.cancelRouteSearch();

        who.rejoinAt = -1;
        who.shiftNRoadReset();
        who.next = Route.NONE;
        who.waitStockWith = -1;
        who.route = Route.NONE;
        who.step = 0;
        who.getNavigation().stop();
        who.running = false;
        who.applyDefaultSpeed();
    }

    static boolean replan(WalkerEntity who) {
        if (who.goal == null) return false;
        boolean run = who.runsNow();
        who.begin(run, run ? "далеко" : "близко", !run);
        return true;
    }

    static boolean descentBraking(WalkerEntity who) {
        if (who.step + 1 >= who.route.size()) {
            return true;
        }

        Move current = who.route.move(who.step);
        Move next = who.route.move(who.step + 1);
        if (next.kind() != Move.Kind.WALK && next.kind() != Move.Kind.DESCEND) {
            return true;
        }

        int ax = Integer.signum(current.to().getX() - current.from().getX());
        int az = Integer.signum(current.to().getZ() - current.from().getZ());
        int bx = next.to().getX() - next.from().getX();
        int bz = next.to().getZ() - next.from().getZ();
        return ax != bx || az != bz;
    }

    static boolean needlessJump(boolean climbing, double rise, double stepHeight) {
        return climbing && rise <= stepHeight;
    }
}
