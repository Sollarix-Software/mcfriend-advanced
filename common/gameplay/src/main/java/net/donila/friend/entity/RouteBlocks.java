package net.donila.friend.entity;

import net.donila.friend.entity.WalkerEntity.Site;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;

/** Placement and excavation share the route's progress, even during an emergency exit. */
final class RouteBlocks {
    private RouteBlocks() {}

    static boolean outOfReach(double distanceSquared) {
        return distanceSquared > MineAction.REACH * MineAction.REACH;
    }

    static boolean tower(double height, double verticalSpeed, double offset) {
        return height < 1.0 || verticalSpeed > 0.0 || offset > 0.3;
    }

    static boolean lay(WalkerEntity who, Move move) {
        who.laying = false;
        Site site = new Site(Moves.placed(move));
        if (site.cell == null) return false;
        boolean pillar = move.kind() == Move.Kind.PILLAR;
        if (pillar) who.lookUnderFeet(site.cell);
        site.stack = who.brick();
        if (site.stack.isEmpty()) {
            who.carryOn("блоки кончились");
            return true;
        }
        if (!who.canReplace(site)) return false;
        if (who.layRest > 0) {
            who.layRest--;
            who.getNavigation().stop();
            who.slowApproach(0.5);
            who.laying = true;
            return true;
        }

        double x = move.from().getX() + 0.5;
        double z = move.from().getZ() + 0.5;
        double off = Math.hypot(who.getX() - x, who.getZ() - z);
        if (pillar && tower(who.getY() - move.from().getY(), who.verticalSpeed(), off)) {
            who.laying = true;
            if (++who.stuck > 40) {
                who.jammed(move);
                return abandon(who, move, "не встать к столбу");
            }
            who.getNavigation().stop();
            who.approachPlacement(who.getX(), who.getZ(), 1.0);
            if (who.grounded()) {
                if (off > 0.15 || who.flatSpeed() > 0.02) {
                    double scale = Math.min(0.5, 0.2 / Math.max(1.0E-6, off));
                    who.steerAir((x - who.getX()) * scale, (z - who.getZ()) * scale);
                } else {
                    who.setSprinting(false);
                    who.steerAir(0.0, 0.0);
                    who.jumpStep();
                }
            }
            return true;
        }
        if (move.kind() == Move.Kind.STEP_OUT) {
            site.against = Moves.leanOn(who.walkWorld(), site.cell, move.from());
            if (site.against == null) return false;
            site.side = WalkerEntity.towards(site.against, site.cell);
            if (site.side != null && who.occupies(site)) {
                who.laying = true;
                who.approachPlacement(x, z, 0.5);
                if (++who.stuck > 40) return abandon(who, move, "не отплыть от места под блок");
                return true;
            }
        } else {
            site.support(move, pillar);
        }
        if (site.side == null || outOfReach(who.siteDistance(site))) return false;
        who.getNavigation().stop();
        if (pillar) who.lookUnderFeet(site.cell);
        else who.lookAtSite(site);
        who.takeBrick(site.stack);
        if (!who.placeAt(site)) {
            who.carryOn("блок не лёг");
            return true;
        }
        who.swingTool();
        who.placed(site.cell);
        who.applySpeed(false);
        who.layRest = Settings.get().layPause();
        return true;
    }

    private static boolean abandon(WalkerEntity who, Move move, String why) {
        who.laying = false;
        who.blame(move, why);
        who.carryOn(why);
        return true;
    }

    static boolean mine(WalkerEntity who, Move move) {
        if (who.fleeing) {
            who.stopDigging();
            return false;
        }
        who.breaking.clear();
        who.findObstacles(move);
        if (who.breaking.isEmpty()) {
            who.stopDigging();
            return false;
        }
        if (move.kind() == Move.Kind.LADDER && who.climbing()) who.jumpStep();
        int highest = 0;
        for (int i = 1; i < who.breaking.size(); i++) {
            if (who.breaking.get(i).getY() > who.breaking.get(highest).getY()) highest = i;
        }
        Site site = new Site(who.breaking.get(highest));
        if (outOfReach(who.siteDistance(site))) {
            who.stopDigging();
            return false;
        }
        site.state = who.walkWorld().getBlockState(site.cell);
        dig(who, site, false);
        return true;
    }

    static int stage(double progress) { return Math.min(9, (int)(progress * 10.0)); }

    static void dig(WalkerEntity who, Site site, boolean trapped) {
        if (!site.cell.equals(who.digging)) {
            who.stopDigging();
            who.digging = site.cell;
            who.takeBestFor(site.state);
        }
        who.getNavigation().stop();
        who.slowApproach(0.6);
        who.lookAtSite(site);
        double ticks = Breaking.ticks(who.walkWorld(), site.cell, site.state, who);
        if (!trapped && ticks >= 1000000.0) {
            who.stopDigging();
            who.carryOn("блок не ломается");
            return;
        }
        if (++who.sinceSwing >= 6) {
            who.sinceSwing = 0;
            who.swingTool();
            who.playStrike(site);
        }
        who.digProgress += 1.0 / Math.max(ticks, 1.0);
        who.cracksAt(site, stage(who.digProgress));
        if (who.digProgress < 1.0) return;
        boolean armed = who.holdingTool();
        if (who.hardnessAt(site) > 0.0F) who.wearTool();
        who.breakAt(site);
        who.pickUp(site.cell);
        who.stopDigging();
        if (trapped) {
            who.gently = 0;
            who.exit = null;
        } else if (armed && !who.holdingTool() && !who.replan()) {
            who.stop();
        }
    }
}
