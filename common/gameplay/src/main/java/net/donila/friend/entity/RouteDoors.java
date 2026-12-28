package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity.Door;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;

/** Passage through gates, double doors and vertical sections of a route. */
final class RouteDoors {
    private static final int TURN_TICKS = 6;
    private RouteDoors() {}

    static boolean axial(int dx, int dz) {
        return (dx == 0) != (dz == 0);
    }

    static void open(WalkerEntity who, Door door) {
        if (door.distanceSquared() > 9.0) return;
        boolean gate = Terrain.shutGate(who.walkWorld(), door.at);
        if (gate || Terrain.shut(door.state)) {
            door.control = Terrain.mechPos(who.walkWorld(), door.at, who.walkCell());
            if (door.control != null && !Terrain.plate(who.walkWorld().getBlockState(door.control))) {
                who.toPress = door.control;
                who.turning = TURN_TICKS;
                return;
            }
        }
        if (gate) {
            door.gate(true);
        } else if (Terrain.openableDoor(door.state)) {
            if (Terrain.shut(door.state)) {
                if (!door.bars(true) && !door.bars(false)) return;
                door.toggle(true);
            } else if (!who.closesBehindSelf || who.opened != null) {
                return;
            }
        } else {
            return;
        }
        who.opened = door.immutable();
    }

    static void forget(WalkerEntity who) {
        who.opened = null;
        who.closesFrom = null;
        who.leavingTick = 0;
        who.leavingWhereTo = null;
        who.doorDoes = false;
        if (who.toPress == null) who.turning = 0;
    }

    static boolean leaving(WalkerEntity who) {
        if (who.leavingTick <= 0) return false;
        if (who.opened != null && who.doorDistance() < 1.3 && --who.leavingTick > 0) {
            who.leaveDoor();
            return true;
        }
        who.leavingTick = 0;
        who.leavingWhereTo = null;
        if (who.opened != null) {
            who.turning = TURN_TICKS;
        } else if (!who.route.isEmpty() && who.step >= who.route.size()) {
            who.arrived();
            return true;
        }
        return false;
    }

    static boolean close(WalkerEntity who) {
        if (who.opened == null || who.turning <= 0) return false;
        if (who.turnTo(who.opened)) return true;
        Door door = who.new Door(who.opened, null);
        if (Terrain.openableDoor(door.state) && !Terrain.shut(door.state)) {
            door.toggle(false);
            McFriend.LOGGER.info("{}Ходок: закрыл за собой дверь {}", who.label(), PositionText.format(who.opened));
            if (who.closesBehindSelf || who.doorDoes) {
                door.findOther();
                if (door.other != null) {
                    who.opened = door.other;
                    who.turning = TURN_TICKS;
                    return true;
                }
            }
        } else if (Terrain.openableGate(door.state) && !Terrain.shutGate(who.walkWorld(), who.opened)) {
            door.gate(false);
            McFriend.LOGGER.info("{}Ходок: закрыл за собой калитку {}", who.label(), PositionText.format(who.opened));
        }
        who.opened = null;
        who.doorDoes = false;
        if (!who.route.isEmpty() && who.step >= who.route.size()) who.arrived();
        return true;
    }

    static boolean rungDone(WalkerEntity who, Move move) {
        if (move.kind() != Move.Kind.LADDER && move.kind() != Move.Kind.SWIM) return true;
        int dy = move.to().getY() - move.from().getY();
        if (dy > 0) return who.getY() >= move.to().getY() - 0.05;
        return dy == 0 || who.getY() <= Moves.rungFloor(who.walkWorld(), move.to()) + 0.05;
    }

    static double correction(double offset) {
        return Math.max(-0.1, Math.min(0.1, offset));
    }

    static void rungDrive(WalkerEntity who, Move move) {
        boolean up = move.to().getY() > move.from().getY();
        int columnX = up ? move.from().getX() : move.to().getX();
        int columnZ = up ? move.from().getZ() : move.to().getZ();
        double x = columnX + 0.5;
        double z = columnZ + 0.5;
        double dx = move.to().getX() - columnX;
        double dz = move.to().getZ() - columnZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length > 1.0E-4) {
            x += dx / length * 0.45;
            z += dz / length * 0.45;
        }
        if (up) who.jumpStep();
        who.faceColumn(x, z);
        who.steerAir(correction(x - who.getX()), correction(z - who.getZ()));
        if (++who.stuck > 120) {
            who.jammed(move);
            who.blame(move, "застрял на ходу");
            who.carryOn("застрял на ходу");
        }
    }
}
