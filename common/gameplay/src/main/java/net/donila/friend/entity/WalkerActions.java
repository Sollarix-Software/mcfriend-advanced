package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;
import net.donila.friend.platform.PositionText;

/** Pose, turning, steering and braking along a planned path. */
final class WalkerActions {
    private WalkerActions() {}

    static void beforeTick(WalkerEntity who) {
        if (who.upThen && !who.clientWorld()) {
            who.upThen = false;
            who.replan();
        }
    }

    static void serverStep(WalkerEntity who) {
        if (who.withoutConsciousness()) {
            who.stopNavigation();
            who.steerAir(0.0, 0.0);
            return;
        }
        WalkerSafety.update(who);
    }

    static float tuck(float current, float target) {
        return current < target ? Math.min(target, current + 0.2F) : Math.max(target, current - 0.2F);
    }

    static void swimLook(WalkerEntity who) {
        if (who.clientWorld() || who.isSleeping() || who.withoutConsciousness()) return;
        boolean afloat = !who.ridingForRoute() && deepWater(who) && who.rows();
        if (afloat != who.isSwimming()) who.setSwimming(afloat);
        who.applyWalkerPose(afloat, !afloat && who.crouch());
        if (!afloat) {
            if (who.wasAfloat) {
                who.motionPitch(0.0F);
                who.wasAfloat = false;
            }
            return;
        }
        if (!who.wasAfloat) who.swimPitch = 0.0F;
        who.wasAfloat = true;
        float want = !who.route.isEmpty() && who.step < who.route.size()
            ? who.swimWant(who.route.moves().get(who.step)) : 0.0F;
        who.swimPitch += (want - who.swimPitch) * 0.25F;
        who.motionPitch(who.swimPitch);
    }

    static boolean deepWater(WalkerEntity who) {
        if (!who.inWater()) return false;
        int skip = who.wetBelow(0) ? 0 : 1;
        return who.wetBelow(skip) && who.wetBelow(skip + 1);
    }

    static double travelForward(WalkerEntity who, double forward) {
        if (forward <= 0.0 || !(who.inWater() || who.isInLava())) return forward;
        return who.inWater() && who.isSprinting() && !deepWater(who) ? 0.57 : 1.0;
    }

    static void approachEdge(WalkerEntity who, double aimX, double baseY, double aimZ, double ux, double uz) {
        who.motionTarget(aimX, baseY, aimZ, 1.0);
        double y = baseY + who.motionEyeHeight();
        double dx = aimX - who.getX(), dy = y - who.getEyeY(), dz = aimZ - who.getZ();
        if (Math.sqrt(dx * dx + dy * dy + dz * dz) < 3.0) {
            aimX = who.getX() + ux * 3.0;
            aimZ = who.getZ() + uz * 3.0;
        }
        if (!who.motionGaze(aimX, y, aimZ, false)) who.motionLook(aimX, y, aimZ);
    }

    static double horizontal(double dx, double distance, double speed) {
        return distance < 1.0E-4 ? 0.0 : dx / distance * speed;
    }

    static void launch(WalkerEntity who, double dx, double dz, double flat, double speed, boolean sliding) {
        float yaw = (float)who.motionAngle(dz, dx) - 90.0F;
        who.motionYaw(yaw);
        if (!who.lookForward(yaw, 4.0)) who.motionHead(yaw);
        who.impulse(horizontal(dx, flat, speed), sliding ? who.verticalSpeed() : 0.42, horizontal(dz, flat, speed));
    }

    static boolean routeAllows(WalkerEntity who, Move move) {
        if (!(who instanceof BoryaEntity)) return true;
        BoryaEntity companion = (BoryaEntity)who;
        if (!who.ridingForRoute() && who.blockedRoute(companion, move)) {
            who.stop();
            who.warnBlocked(companion);
            return false;
        }
        if (who.breathableRoute(move)) return true;
        who.stop();
        who.warnOxygen(companion);
        return false;
    }

    static void open(WalkerEntity who, Move move) {
        int dx = move.to().getX() - move.from().getX();
        int dz = move.to().getZ() - move.from().getZ();
        if (RouteDoors.axial(dx, dz)) who.openBoth(move, dx, dz);
    }

    static boolean pressUp(WalkerEntity who) {
        if (who.toPress == null || who.turning <= 0) return false;
        if (who.turnTo(who.toPress)) return true;
        String action = who.operateControl();
        if (action != null) McFriend.LOGGER.info(who.label() + "Ходок: " + action + " {}", PositionText.format(who.toPress));
        who.toPress = null;
        return true;
    }

    static boolean turn(WalkerEntity who, double x, double y, double z) {
        who.steerAir(0.0, 0.0);
        who.motionTarget(who.getX(), who.getY(), who.getZ(), 1.0);
        who.stuck = 0;
        double dx = x - who.getX(), dz = z - who.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        float target = (float)who.motionAngle(dz, dx) - 90.0F;
        float yaw = who.motionYaw() + who.wrapped(target - who.motionYaw()) / who.turning;
        who.motionYaw(yaw);
        if (!who.motionGaze(x, y, z, true)) who.motionHead(yaw);
        who.motionPitch((float)-who.motionAngle(y + 0.5 - who.getEyeY(), flat));
        return --who.turning > 0;
    }

    static void forgetsFarDoor(WalkerEntity who) {
        if (who.opened != null && who.doorGapSquared() > 64.0) who.notCloses(who.opened);
    }

    static void stepAwayOffFromDoor(WalkerEntity who) {
        who.projectExit();
        who.leavingTick = 20;
        who.closesFrom = null;
    }

    static void prepareClose(WalkerEntity who) {
        who.doorDoes = true;
        stepAwayOffFromDoor(who);
    }

    static boolean reached(WalkerEntity who, double x, double y, double z) {
        double dx = who.getX() - x;
        double dz = who.getZ() - z;
        return dx * dx + dz * dz < 0.2025 && Math.abs(who.getY() - y) < 1.0;
    }

    static void trace(WalkerEntity who, String what, double gap) {
        if (!WalkerEntity.tracing || who.traced >= 600) return;
        double vx = who.motionDx(), vz = who.motionDz();
        McFriend.LOGGER.info("след {} | ход {}/{} {} | скорость {} | до цели {} | земля={} | упёрся={} | смотрит {} | идёт {}",
            new Object[]{String.format("%3d", ++who.traced), who.step, who.route.size(), what,
                String.format("%.4f", Math.sqrt(vx * vx + vz * vz)), String.format("%.3f", gap),
                who.grounded(), who.horizontalCollision, String.format("%+.0f", who.motionYaw()),
                String.format("%+.0f", Math.toDegrees(Math.atan2(vz, vx)) - 90.0)});
    }

    static void stopDigging(WalkerEntity who) {
        if (who.digging != null) {
            who.clearMotionCracks();
            who.digging = null;
        }
        who.digProgress = 0.0;
        who.sinceSwing = 0;
    }

    static double pastMove(WalkerEntity who, Move move) {
        double ax = move.from().getX() + 0.5, az = move.from().getZ() + 0.5;
        double dx = move.to().getX() + 0.5 - ax, dz = move.to().getZ() + 0.5 - az;
        double length = dx * dx + dz * dz;
        double offset = (who.getX() - ax) * dx + (who.getZ() - az) * dz;
        double t = length < 1.0E-9 ? 0.0 : Math.max(0, Math.min(1, offset / length));
        return Math.hypot(who.getX() - (ax + dx * t), who.getZ() - (az + dz * t));
    }

    private static void hold(WalkerEntity who) {
        who.stopNavigation();
        who.motionTarget(who.getX(), who.getY(), who.getZ(), 1.0);
    }

    static void stands2(WalkerEntity who, Move move) {
        who.standsNow = true;
        hold(who);
        double vx = (move.from().getX() + 0.5 - who.getX()) * 0.5;
        double vz = (move.from().getZ() + 0.5 - who.getZ()) * 0.5;
        double pace = Math.sqrt(vx * vx + vz * vz);
        if (pace > 0.2) {
            vx *= 0.2 / pace;
            vz *= 0.2 / pace;
        }
        who.steerAir(vx, vz);
    }

    // The legacy simulation applies gravity before advancing position.
    static int fallTicks(double height, double speed, boolean gravityFirst) {
        int ticks = 0;
        while (height > 0.0 && ticks < 60) {
            if (gravityFirst) speed = (speed - 0.08) * 0.98;
            height += speed;
            if (!gravityFirst) speed = (speed - 0.08) * 0.98;
            ticks++;
        }
        return ticks;
    }

    static boolean descentSits(WalkerEntity who, Move move, boolean gravityFirst) {
        if (who.grounded() || who.inWater() || who.isInLava() || who.climbing() || !WalkCycle.descentBraking(who)) return false;
        double height = who.getY() - Terrain.footHeight(who.walkWorld(), move.to());
        if (height <= 0.02 || who.getY() > Terrain.footHeight(who.walkWorld(), move.from()) + 0.01) return false;
        int ticks = fallTicks(height, who.verticalSpeed(), gravityFirst);
        double dx = move.to().getX() + 0.5 - who.getX(), dz = move.to().getZ() + 0.5 - who.getZ();
        double far = Math.sqrt(dx * dx + dz * dz);
        double need = Math.min(Math.max(who.flatSpeed(), 0.05), far / Math.max(1, ticks));
        hold(who);
        who.steerAir(horizontal(dx, far, need), horizontal(dz, far, need));
        who.trace("СПУСК держу", far);
        return true;
    }

    static void walkToExit(WalkerEntity who) {
        double x = who.exit.getX() + 0.5, y = who.exit.getY(), z = who.exit.getZ() + 0.5;
        who.stopNavigation();
        who.motionTarget(x, y, z, 1.0);
        y += who.motionEyeHeight();
        if (!who.motionGaze(x, y, z, false)) who.motionLook(x, y, z);
    }

    static void steer(WalkerEntity who, Move move, double speed) {
        double x = who.route.target(who.step).getX() + 0.5;
        double y = who.route.target(who.step).getY();
        double z = who.route.target(who.step).getZ() + 0.5;
        who.motionTarget(x, y, z, speed);
        if (move.kind() == Move.Kind.PILLAR) {
            who.lookUnderFeet(Moves.placed(move));
            return;
        }
        int ahead = Math.min(who.step + 2, who.route.size() - 1);
        double aimX = who.route.target(ahead).getX() + 0.5;
        double aimY = who.route.target(ahead).getY() + who.motionEyeHeight();
        double aimZ = who.route.target(ahead).getZ() + 0.5;
        double dx = aimX - who.getX(), dy = aimY - who.getEyeY(), dz = aimZ - who.getZ();
        if (Math.sqrt(dx * dx + dy * dy + dz * dz) < 3.0) {
            double length = Math.sqrt(dx * dx + dz * dz);
            if (length < 0.3) {
                dx = who.motionForwardX();
                dz = who.motionForwardZ();
                length = Math.max(1.0E-6, Math.sqrt(dx * dx + dz * dz));
            }
            aimX = who.getX() + dx / length * 3.0;
            aimZ = who.getZ() + dz / length * 3.0;
        }
        if (!who.motionGaze(aimX, aimY, aimZ, false)) who.motionLook(x, y + who.motionEyeHeight(), z);
    }

    static WalkerEntity.Obstacle obstacle(WalkerEntity who) {
        WalkerEntity.Obstacle result = new WalkerEntity.Obstacle();
        result.hinder = who.inBlock();
        result.sticks = who.stickyMotion() > 1.0E-7;
        if (result.hinder.isEmpty() && !result.sticks) result.forbidden = who.standsOnPrepCannot();
        return result;
    }

    static String describe(WalkerEntity who, WalkerEntity.Obstacle obstacle) {
        if (obstacle.forbidden != null) {
            return "стою на " + who.obstacleName(obstacle.forbidden) + ", поиску тут стоять нельзя — схожу";
        }
        if (obstacle.hinder.isEmpty()) return "вязну";
        return "в блоке " + who.obstacleName(obstacle.hinder.get(0))
            + (obstacle.hinder.size() > 1 ? " и ещё " + (obstacle.hinder.size() - 1) : "");
    }

    static void lookBelow(WalkerEntity who, double x, double y, double z, double bodyYaw) {
        double heading = Math.toRadians(bodyYaw);
        x -= Math.sin(heading) * 0.3;
        z += Math.cos(heading) * 0.3;
        if (!who.motionGaze(x, y, z, true)) who.motionLookDown(x, y, z);
    }
}
