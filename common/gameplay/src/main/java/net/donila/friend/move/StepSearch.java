package net.donila.friend.move;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stateless movement candidates and costs. The native adapter reads the world (W),
 * positions (P), directions (D), block states (S) and current vectors (V). */
abstract class StepSearch<W, P, D, S, V, C extends P> extends MovementPhysics {
    final boolean canLayWith(S state) {
        return state != null && !terrain().falling(state) && fullBlock(state);
    }

    abstract boolean fullBlock(S state);

    final void from(W level, P at, Moves.Body body, List<Move> out) {
        int was = out.size();

        for (D side : horizontal()) {
            straight(level, at, side, body, out);
        }

        diagonals(level, at, body, out);
        parkour(level, at, body, out);

        for (D side : horizontal()) {
            climb(level, at, side, body, out);
        }

        ladder(level, at, body, out);
        swim(level, at, body, out);
        laying(level, at, body, out);
        stepOut(level, at, body, out);
        underfoot(level, at, body, out);
        dryShaft(level, at, body, out);
        swept(level, at, out, was);
        underTrickleWithoutWork(level, at, body, out, was);
        if (body.fearsWater()) {
            dry(level, at, out, was);
        }
    }

    final void underTrickleWithoutWork(W level, P at, Moves.Body body, List<Move> out, int was) {
        if (WATER_REPAIRS && out.size() != was && terrain().wet(level, at) && terrain().wet(level, above(at)) && trickle(level, at)) {
            List<P> breaks = new ArrayList<>();

            for (int i = out.size() - 1; i >= was; i--) {
                Move move = out.get(i);
                Move.Kind kind = move.kind();
                boolean work = kind == Move.Kind.DIG || kind == Move.Kind.DRY_SHAFT || placed(move) != null || !breaks(move).isEmpty();
                if (!work && kind != Move.Kind.JUMP && kind != Move.Kind.DROP) {
                    breaks.clear();
                    broken(level, origin(move), to(move), body.height(), body.width(), kind, breaks);
                    work = !breaks.isEmpty();
                }

                if (work) {
                    out.remove(i);
                }
            }
        }
    }

    final void dry(W level, P at, List<Move> out, int was) {
        if (!wet(level, at)) {
            for (int i = out.size() - 1; i >= was; i--) {
                Move move = out.get(i);
                if (move.kind() == Move.Kind.SWIM || wet(level, to(move))) {
                    if (terrain().pocket(level, at)) {
                        return;
                    }

                    out.remove(i);
                }
            }
        }
    }

    final double intoWater(W level, P from, P to, Moves.Body body) {
        double wet = wetExtra(level, from, to, body);
        return wet >= NO_WAY ? NO_WAY : wet + entryToll(level, from, to, body);
    }

    final void swept(W level, P at, List<Move> out, int was) {
        if (!FLOW_ALONG_MOVE) {
            V flow = sweep(level, at);
            if (!(lengthSquared(flow) < 1.0E-6)) {
                double length = length(flow);

                for (int i = out.size() - 1; i >= was; i--) {
                    Move move = out.get(i);
                    if (move.kind() != Move.Kind.SWIM) {
                        double dx = x(to(move)) - x(origin(move));
                        double dz = z(to(move)) - z(origin(move));
                        double way = Math.sqrt(dx * dx + dz * dz);
                        if (!(way < 1.0E-6)) {
                            double across = Math.abs(dx * flowZ(flow) - dz * flowX(flow)) / (way * length);
                            double ticks = swimCost(level, at, to(move)) * way;
                            double aside = SWEEP_SPEED * Math.min(1.0, SHARE_FLOW) * ticks * across;
                            if (aside > HALF_CELL) {
                                out.remove(i);
                            }
                        }
                    }
                }
            }
        }
    }

    final void parkour(W level, P at, Moves.Body body, List<Move> out) {
        if (body.canJump()) {
            boolean opens = openAllAround(level, at, body);
            if (!opens || body.hops()) {
                if (!terrain().climbable(level, at)) {
                    if (!terrain().wet(level, at)) {
                        if (!terrain().slippery(level, at)) {
                            double takeoff = terrain().footHeight(level, at);
                            List<P> blocked = new ArrayList<>(4);

                            for (int dx = -MAX_JUMP; dx <= MAX_JUMP; dx++) {
                                for (int dz = -MAX_JUMP; dz <= MAX_JUMP; dz++) {
                                    if (Math.max(Math.abs(dx), Math.abs(dz)) >= 2 && !(Math.sqrt(dx * dx + dz * dz) > LONGEST_JUMP)) {
                                        P column = offset(at, dx, dz);
                                        int was = out.size();
                                        land(level, at, column, takeoff, body, blocked, out);
                                        if (opens) {
                                            for (int i = out.size() - 1; i >= was; i--) {
                                                Move jump = out.get(i);
                                                if (jump.kind() != Move.Kind.JUMP || Math.abs(terrain().footHeight(level, to(jump)) - takeoff) > 0.001) {
                                                    out.remove(i);
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    final boolean openAllAround(W level, P at, Moves.Body body) {
        for (D side : horizontal()) {
            if (!terrain().standable(level, adjacent(at, side), body.height())) {
                return false;
            }
        }

        return true;
    }

    final boolean reachable(P at, P cell, Moves.Body body) {
        double dx = x(cell) - x(at);
        double dz = z(cell) - z(at);
        double dy = y(cell) + 0.5 - (y(at) + body.height() * 0.9);
        return dx * dx + dy * dy + dz * dz <= REACH * REACH;
    }

    final Move flight(
        W level, P at, P cell, double takeoff, double rise, Moves.Body body, boolean rising, List<P> blocked
    ) {
        if (rising && terrain().slippery(level, cell)) {
            return null;
        }

        double aside = x(cell) - x(at);
        double ahead = z(cell) - z(at);
        double travel = Math.sqrt(aside * aside + ahead * ahead);
        double air = rising ? jumpTicks(rise) : fallTicks(-rise);
        double speed = rising ? airSpeed(body) : 1.0 / body.walkCost();
        double reach = rising ? (body.honest() ? honestReach(level, at, cell, rise, travel, body) : maxReach(rise, body)) : speed * air + 0.7 + 0.7;
        if (travel > reach) {
            return null;
        }

        if (terrain().wet(level, cell) && travel > 1.5) {
            return null;
        }

        if (!terrain().wet(level, cell) && -rise + (rising ? 1.25 : 0.0) > 3.0) {
            return null;
        }

        double overhead = clearing(level, at, cell, body, rising, blocked);
        if (overhead >= NO_WAY) {
            return null;
        }

        double ground = Math.max(0.0, travel - speed * air);
        double entry = entryToll(level, at, cell, body);
        return breaking(move(
                at,
                cell,
                air + ground * body.walkCost() + overhead + risky(level, at, cell, travel, takeoff) + shaky(level, cell) + entry,
                rising ? Move.Kind.JUMP : Move.Kind.DROP
            ), blocked);
    }

    final double shaky(W level, P landing) {
        P under = terrain().support(level, landing);
        if (!terrain().uneven(level, under) && !terrain().uneven(level, landing)) {
            return !terrain().narrow(level, under) && !terrain().narrow(level, landing) ? 0.0 : 20.0;
        } else {
            return 20.0;
        }
    }

    final double perch(W level, P to) {
        P under = terrain().support(level, to);
        return !terrain().narrow(level, under) && !terrain().narrow(level, to) ? 0.0 : NARROW_STEP;
    }

    final double risky(W level, P at, P landing, double travel, double takeoff) {
        if (travel < RISK_LENGTH) {
            return 0.0;
        }

        double fromX = x(at) + 0.5;
        double fromZ = z(at) + 0.5;
        double dx = x(landing) + 0.5 - fromX;
        double dz = z(landing) + 0.5 - fromZ;
        double worst = 0.0;
        int steps = Math.max(2, (int)Math.ceil(travel * 2.0));
        int wasX = Integer.MIN_VALUE;
        int wasZ = Integer.MIN_VALUE;

        for (int i = 1; i < steps; i++) {
            double part = (double)i / steps;
            P column = pos((int)Math.floor(fromX + dx * part), y(at), (int)Math.floor(fromZ + dz * part));
            if (x(column) != wasX || z(column) != wasZ) {
                wasX = x(column);
                wasZ = z(column);
                if ((x(column) != x(at) || z(column) != z(at)) && (x(column) != x(landing) || z(column) != z(landing))) {
                    worst = Math.max(worst, depth(level, column, takeoff));
                }
            }
        }

        if (worst >= DEADLY_DEPTH) {
            return DEADLY_COST;
        } else {
            return worst >= RISK_DEPTH ? RISK_COST : 0.0;
        }
    }

    final double depth(W level, P column, double from) {
        for (int drop = 0; drop <= 16; drop++) {
            P cell = pos(x(column), (int)Math.floor(from) - drop, z(column));
            if (!terrain().passable(level, cell)) {
                return Math.max(0.0, from - (y(cell) + 1.0));
            }
        }

        return DEADLY_DEPTH;
    }

    final double honestReach(W level, P at, P cell, double rise, double travel, Moves.Body body) {
        if (rise > JUMP_HEIGHT) {
            return 0.0;
        }

        double half = body.width() / 2.0;
        double ux = (x(cell) - x(at)) / travel;
        double uz = (z(cell) - z(at)) / travel;
        double takeoff = terrain().footingReach(level, at, ux, uz);
        double landing = terrain().footingReach(level, cell, -ux, -uz);
        return airSpeed(body) * airSteps(jumpTicks(rise), rise) + Math.max(0.0, takeoff + half - 0.1) + Math.max(0.0, landing + half - 0.1) - 0.25;
    }

    final void straight(W level, P at, D side, Moves.Body body, List<Move> out) {
        P ahead = adjacent(at, side);
        if (terrain().climbSafe(level, at) || terrain().climbSafe(level, ahead)) {
            rungStep(level, at, ahead, side, body, out);
        } else if (!terrain().door(level, ahead) && !terrain().door(level, at) && !terrain().shutGate(level, ahead) && !terrain().shutGate(level, at)) {
            if (terrain().standable(level, ahead, body.height()) && headroom(level, at, ahead, body)) {
                offer(out, classify(level, at, ahead, side, body, body.walkCost(), Move.Kind.WALK));
                stair(level, at, ahead, side, body, out);
            } else {
                P up = above(ahead);
                if (terrain().standable(level, up, body.height()) && terrain().fits(level, above(at), body.height())) {
                    if (terrain().door(level, up) || terrain().shutGate(level, up)) {
                        door(level, at, up, side, body, out);
                        return;
                    }

                    Move step = headroom(level, at, up, body) ? classify(level, at, up, side, body, body.walkCost(), Move.Kind.WALK) : null;
                    if (step != null) {
                        out.add(step);
                    }
                }

                if (terrain().fits(level, ahead, body.height())) {
                    descend(level, at, ahead, side, body, out);
                } else {
                    dig(level, at, ahead, side, body, out);
                    stair(level, at, ahead, side, body, out);
                }
            }
        } else {
            if (!door(level, at, ahead, side, body, out)) {
                descend(level, at, ahead, side, body, out);
                dig(level, at, ahead, side, body, out);
                stair(level, at, ahead, side, body, out);
            }
        }
    }

    final boolean door(W level, P at, P ahead, D side, Moves.Body body, List<Move> out) {
        boolean mechAhead = terrain().mechNear(level, ahead);
        boolean mechAt = terrain().mechNear(level, at);
        double toll = doorToll(level, at, adjacent(at, opposite(side)), side, false, body.width()) + doorToll(level, ahead, at, side, true, body.width());
        if (toll >= NO_WAY) {
            return false;
        }

        W room = level;
        if (mechAhead || mechAt) {
            Set<P> off = new HashSet<>(4);
            if (mechAhead) {
                off.add(ahead);
                off.add(above(ahead));
            }

            if (mechAt) {
                off.add(at);
                off.add(above(at));
            }

            room = carved(level, off);
        }

        if (terrain().standable(room, ahead, body.height()) && headroom(room, at, ahead, body)) {
            double bank = bankToll(level, at, ahead);
            if (bank >= NO_WAY) {
                return false;
            }

            if (bank == 0.0 && Math.abs(rise(level, at, ahead)) > body.stepHeight()) {
                return false;
            }

            out.add(move(at, ahead, body.walkCost() + toll + bank, Move.Kind.DOOR));
            return true;
        } else {
            return false;
        }
    }

    final double doorToll(W level, P cell, P from, D side, boolean entering, double width) {
        if (terrain().shutGate(level, cell)) {
            return entering ? 6.0 : 0.0;
        }

        if (!terrain().door(level, cell)) {
            return 0.0;
        }

        if (!terrain().doorBars(level, cell, side, entering, width)) {
            return 0.0;
        }

        P mech = terrain().mechPos(level, cell, from);
        if (mech != null) {
            return terrain().plate(state(level, mech)) ? 0.0 : 6.0;
        }

        S state = state(level, cell);
        return terrain().openableDoor(state) && terrain().shut(state) ? 6.0 : NO_WAY;
    }

    final double entryToll(W level, P from, P to, Moves.Body body) {
        return fearOnEntry && !terrain().wet(level, from) && terrain().wet(level, to) ? detour * body.walkCost() : 0.0;
    }

    final double swimCost(W level, P from, P to) {
        if (FLOW_ALONG_MOVE) {
            boolean deeper = terrain().wet(level, below(to, 1));
            double own2 = deeper ? SWIM_COST : WADE_COST;
            V current = add(sweep(level, from), sweep(level, to));
            double ddx = x(to) - x(from);
            double ddz = z(to) - z(from);
            double path = Math.sqrt(ddx * ddx + ddz * ddz);
            if (!(lengthSquared(current) < 1.0E-6) && !(path < 1.0E-6)) {
                double along = (ddx * flowX(current) + ddz * flowZ(current)) / (path * length(current));
                double k = SHARE_FLOW * 0.014 / (deeper ? 0.02 : 0.0114);
                return own2 / Math.max(0.2, 1.0 + k * along);
            } else {
                return own2;
            }
        } else {
            V flow = sweep(level, to);
            if (lengthSquared(flow) < 1.0E-6) {
                return terrain().wet(level, below(to, 1)) ? SWIM_COST : WADE_COST;
            }

            double dx = x(to) - x(from);
            double dz = z(to) - z(from);
            double way = Math.sqrt(dx * dx + dz * dz);
            if (way < 1.0E-6) {
                return SWIM_COST * weaker(CURRENT);
            }

            double cos = (dx * flowX(flow) + dz * flowZ(flow)) / (way * length(flow));
            return SWIM_COST * weaker(Math.abs(cos) >= ALONG_ENOUGH ? CURRENT : ACROSS);
        }
    }

    final double wetExtra(W level, P from, P to, Moves.Body body) {
        boolean here = terrain().wet(level, from);
        boolean there = terrain().wet(level, to);
        if (!here && !there) {
            return 0.0;
        } else if (fearOnEntry) {
            double honest = swimCost(level, from, to) - body.walkCost();
            return honest >= NO_WAY ? NO_WAY : (here && there ? honest : honest / 2.0) + underTrickle(level, to);
        } else {
            double dearer = swimCost(level, from, to) + fear - body.walkCost();
            if (dearer >= NO_WAY) {
                return NO_WAY;
            } else {
                return here && there ? dearer + underTrickle(level, to) : dearer / 2.0 + underTrickle(level, to);
            }
        }
    }

    final double underTrickle(W level, P to) {
        return WATER_REPAIRS && terrain().wet(level, to) && terrain().wet(level, above(to)) && !terrain().wet(level, below(to, 1)) ? UNDER_TRICKLE : 0.0;
    }

    final double bankToll(W level, P from, P to) {
        if (terrain().wet(level, from) && !terrain().wet(level, to)) {
            double rise = terrain().footHeight(level, to) - terrain().footHeight(level, from);
            if (rise <= BANK_LIP) {
                return BANK_COST;
            } else {
                return rise <= BANK_TOP ? BANK_COST : NO_WAY;
            }
        } else {
            return 0.0;
        }
    }

    final boolean trapped(W level, P from, P to) {
        return bankToll(level, from, to) >= NO_WAY;
    }

    final void rungStep(W level, P at, P ahead, D side, Moves.Body body, List<Move> out) {
        if (!terrain().climbSafe(level, at) || terrain().climbTop(level, at) || terrain().climbFoot(level, at)) {
            if (terrain().standable(level, ahead, body.height()) && headroom(level, at, ahead, body)) {
                if (!(Math.abs(rise(level, at, ahead)) > body.stepHeight())) {
                    out.add(move(at, ahead, body.walkCost() + 6.0 + perch(level, ahead), Move.Kind.LADDER));
                }
            }
        }
    }

    final void descend(W level, P at, P ahead, D side, Moves.Body body, List<Move> out) {
        for (int depth = 1; depth <= WATER_FALL; depth++) {
            P below = below(ahead, depth);
            S state = state(level, below);
            if (terrain().standable(level, below, body.height(), state)) {
                if (depth > MAX_FALL && !terrain().wet(state)) {
                    return;
                }

                if (headroom(level, at, below, body)) {
                    offer(out, classify(level, at, below, side, body, body.walkCost(), Move.Kind.WALK));
                }

                return;
            }

            if (!terrain().passable(level, below, state)) {
                return;
            }
        }
    }

    final void climb(W level, P at, D side, Moves.Body body, List<Move> out) {
        Moves.Digging digs = body.digging();
        if (digs.allowed()) {
            if (!terrain().climbable(level, at)) {
                P ahead = adjacent(at, side);
                P up = above(ahead);
                if (terrain().supported(level, up)) {
                    double floor = terrain().footHeight(level, up);
                    double head = floor + body.height();
                    double price = clearing(level, at, floor, head, digs);
                    if (!(price >= NO_WAY)) {
                        double there = clearing(level, up, floor, head, digs);
                        if (!(there >= NO_WAY)) {
                            price += there;
                            if (!(price <= 0.0)) {
                                double rise = floor - terrain().footHeight(level, at);
                                if (!(rise > JUMP_HEIGHT)) {
                                    double cost = body.walkCost() + price + (rise > body.stepHeight() ? body.jumpCost() : 0.0);
                                    out.add(move(at, up, cost, Move.Kind.ASCEND));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    final void dig(W level, P at, P ahead, D side, Moves.Body body, List<Move> out) {
        Moves.Digging digs = body.digging();
        if (digs.allowed()) {
            if (terrain().supported(level, ahead)) {
                double floor = terrain().footHeight(level, ahead);
                double price = clearing(level, ahead, floor, floor + body.height(), digs);
                if (!(price >= NO_WAY) && !(price <= 0.0)) {
                    double rise = floor - terrain().footHeight(level, at);
                    if (!(rise > JUMP_HEIGHT)) {
                        double wet = intoWater(level, at, ahead, body);
                        if (!(wet >= NO_WAY)) {
                            double cost = body.walkCost() + price + wet + (rise > body.stepHeight() ? body.jumpCost() : 0.0);
                            out.add(move(at, ahead, cost, Move.Kind.DIG));
                        }
                    }
                }
            } else {
                for (int depth = 1; depth <= 3; depth++) {
                    P below = below(ahead, depth);
                    if (!terrain().passable(level, below)) {
                        return;
                    }

                    if (terrain().supported(level, below)) {
                        double price = clearing(level, below, terrain().footHeight(level, below), terrain().footHeight(level, at) + body.height(), digs);
                        if (!(price >= NO_WAY) && !(price <= 0.0)) {
                            offer(out, digging(classify(level, at, below, side, body, body.walkCost() + price, Move.Kind.WALK)));
                            return;
                        }

                        return;
                    }
                }
            }
        }
    }

    final void stair(W level, P at, P ahead, D side, Moves.Body body, List<Move> out) {
        Moves.Digging digs = body.digging();
        if (digs.allowed()) {
            P step = below(ahead, 1);
            if (!terrain().passable(level, step)) {
                if (terrain().supported(level, step)) {
                    List<P> lift = new ArrayList<>(3);
                    column(level, step, y(step), terrain().footHeight(level, at) + body.height(), lift);
                    if (!lift.isEmpty()) {
                        double price = 0.0;

                        for (P cell : lift) {
                            if (!reachable(at, cell, body)) {
                                return;
                            }

                            double ticks = price(level, cell, digs);
                            if (ticks >= NO_WAY) {
                                return;
                            }

                            price += ticks;
                        }

                        price += fallen(level, lift, digs);
                        if (!(price >= NO_WAY)) {
                            W after = carved(level, Set.copyOf(lift));
                            if (terrain().standable(after, step, body.height())) {
                                Move made = classify(after, at, step, side, body, body.walkCost() + price, Move.Kind.WALK);
                                if (made != null) {
                                    out.add(breaking(digging(made), lift));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    final void underfoot(W level, P at, Moves.Body body, List<Move> out) {
        Moves.Digging digs = body.digging();
        if (digs.underfoot()) {
            P floor = below(at, 1);
            if (!terrain().passable(level, floor)) {
                double ticks = price(level, floor, digs);
                if (!(ticks >= NO_WAY)) {
                    if (digs.allowed() || !(ticks > 30.0) || digs.own().contains(floor)) {
                        if (digs.allowed() || digs.own().contains(floor) || space(level, floor)) {
                            if (terrain().standable(carved(level, Set.of(floor)), floor, body.height())) {
                                out.add(breaking(move(at, floor, body.walkCost() + ticks + 30.0 * body.walkCost(), Move.Kind.DIG), List.of(floor)));
                            }
                        }
                    }
                }
            }
        }
    }

    final boolean space(W level, P cell) {
        for (D side : horizontal()) {
            P nearby = adjacent(cell, side);
            if (terrain().passable(level, nearby) || leaves(level, nearby)) {
                return true;
            }
        }

        return false;
    }

    final Move digging(Move move) {
        return move == null ? null : move(origin(move), to(move), move.cost(), Move.Kind.DIG);
    }

    final void diagonals(W level, P at, Moves.Body body, List<Move> out) {
        for (D first : horizontal()) {
            D second = clockwise(first);
            P corner = adjacent(adjacent(at, first), second);
            if (!terrain().door(level, corner)
                && !terrain().door(level, at)
                && !terrain().door(level, adjacent(at, first))
                && !terrain().door(level, adjacent(at, second))
                && !terrain().shutGate(level, corner)
                && !terrain().shutGate(level, adjacent(at, first))
                && !terrain().shutGate(level, adjacent(at, second))
                && !terrain().climbable(level, corner)
                && !terrain().climbable(level, at)
                && !trapped(level, at, corner)
                && terrain().standable(level, corner, body.height())
                && terrain().fits(level, adjacent(at, first), body.height())
                && terrain().fits(level, adjacent(at, second), body.height())
                && !(Math.abs(rise(level, at, corner)) > body.stepHeight())
                && headroom(level, at, corner, body)) {
                out.add(
                    move(
                        at, corner, body.diagonalCost() + wetExtra(level, at, corner, body) * 1.4142 + entryToll(level, at, corner, body), Move.Kind.DIAGONAL
                    )
                );
            }
        }
    }

    final void offer(List<Move> out, Move move) {
        if (move != null) {
            out.add(move);
        }
    }

    final double rise(W level, P from, P to) {
        return terrain().footHeight(level, to) - terrain().footHeight(level, from);
    }

    final boolean headroom(W level, P from, P to, Moves.Body body) {
        double fromFloor = terrain().footHeight(level, from);
        double toFloor = terrain().footHeight(level, to);
        return terrain().enters(level, to, fromFloor + body.height())
            && terrain().enters(level, from, toFloor + body.height())
            && clearStep(level, from, to, Math.max(fromFloor, toFloor), body.height(), body.width());
    }

    final Move classify(W level, P from, P to, D side, Moves.Body body, double base, Move.Kind flat) {
        if (trapped(level, from, to)) {
            return null;
        }

        double narrow = perch(level, to) + wetExtra(level, from, to, body) + entryToll(level, from, to, body);
        double rise = rise(level, from, to);
        double bank = bankToll(level, from, to);
        if (bank > 0.0) {
            return move(from, to, base + narrow + bank, flat);
        }

        if (rise > body.stepHeight()) {
            P support = terrain().support(level, to);
            double lip = y(support) + terrain().edgeHeight(level, support, opposite(side));
            double climb = lip - terrain().footHeight(level, from);
            if (climb <= body.stepHeight()) {
                return move(from, to, base + narrow, flat);
            } else {
                return climb > JUMP_HEIGHT ? null : move(from, to, base + body.jumpCost() + narrow, Move.Kind.ASCEND);
            }
        } else if (rise < -body.stepHeight()) {
            return -rise > MAX_FALL && !terrain().wet(level, to) ? null : move(from, to, Math.max(base, fallTicks(-rise)) + narrow, Move.Kind.DESCEND);
        } else {
            return move(from, to, base + narrow, flat);
        }
    }

    final void dryShaft(W level, P at, Moves.Body body, List<Move> out) {
        Moves.Digging digs = body.digging();
        if (digs.allowed() && digs.shaft() && wet(level, at)) {
            P below = below(at, 1);
            if (solidFloor(level, below)) {
                Set<P> walls = Set.copyOf(shaftWalls(level, at));
                S dirt = dirt();
                Set<P> drained = Set.of(fixed(at), fixed(above(at)));
                List<P> tilled = new ArrayList<>(4);
                double cost = walls.size() * PLACE_COST + SHAFT_DOOR;

                for (int depth = 1; depth <= SHAFT_DEPTH; depth++) {
                    P cell = fixed(below(at, depth));
                    double dig = price(carved(level, Set.copyOf(tilled), walls, dirt, drained), cell, digs);
                    if (dig >= NO_WAY) {
                        return;
                    }

                    tilled.add(cell);
                    W dug = carved(level, Set.copyOf(tilled), walls, dirt, drained);
                    if (!terrain().standable(dug, cell, body.height()) || wet(dug, cell) || lavaBelow(level, cell)) {
                        return;
                    }

                    cost += dig + (depth > 1 ? body.walkCost() : 0.0);
                    if (onward(dug, cell, body)) {
                        out.add(breaking(move(at, cell, cost, Move.Kind.DRY_SHAFT), tilled));
                        return;
                    }
                }
            }
        }
    }

    final boolean lavaBelow(W level, P cell) {
        for (int down = 1; down <= 2; down++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (lava(level, x(cell) + dx, y(cell) - down, z(cell) + dz)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    final boolean onward(W level, P at, Moves.Body body) {
        List<Move> next = new ArrayList<>();
        from(level, at, body, next);

        for (Move move : next) {
            if (y(to(move)) <= y(at)) {
                List<P> cells;
                if (move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP && move.kind() != Move.Kind.DRY_SHAFT) {
                    cells = new ArrayList<>(3);
                    broken(level, origin(move), to(move), body.height(), body.width(), move.kind(), cells);
                } else {
                    cells = breaks(move);
                }

                if (cells.isEmpty() || terrain().standable(carved(level, Set.copyOf(cells)), to(move), body.height())) {
                    return true;
                }
            }
        }

        return false;
    }

    final void laying(W level, P at, Moves.Body body, List<Move> out) {
        Moves.Laying laying = body.laying();
        if (laying.allowed() && laying.state() != null) {
            if (!canReplace(level, below(at, 1))) {
                for (D side : horizontal()) {
                    P ahead = adjacent(at, side);
                    P under = below(ahead, 1);
                    if (canReplace(level, under) && canReplace(level, ahead)) {
                        W after = placedWorld(level, under, laying);
                        if (terrain().standable(after, ahead, body.height()) && headroom(after, at, ahead, body)) {
                            double wet = intoWater(level, at, ahead, body);
                            if (!(wet >= NO_WAY)) {
                                offer(out, move(at, ahead, body.walkCost() + PLACE_COST + wet, Move.Kind.BRIDGE));
                            }
                        }
                    }
                }

                if (body.canJump() && !terrain().wet(level, at)) {
                    P up = above(at);
                    P over = above(up);
                    if (canReplace(level, at) && canReplace(level, up) && canReplace(level, over)) {
                        W after = placedWorld(level, at, laying);
                        double wet = intoWater(level, at, up, body);
                        if (terrain().standable(after, up, body.height()) && wet < NO_WAY) {
                            offer(out, move(at, up, body.jumpCost() + PLACE_COST + wet, Move.Kind.PILLAR));
                        }
                    }
                }
            }
        }
    }

    final void stepOut(W level, P at, Moves.Body body, List<Move> out) {
        Moves.Laying laying = body.laying();
        if (laying.allowed() && laying.state() != null) {
            if (terrain().wet(level, at) && !terrain().wet(level, above(at))) {
                for (D side : horizontal()) {
                    P cell = adjacent(at, side);
                    P up = above(cell);
                    if (terrain().wet(level, cell) && canReplace(level, cell) && !terrain().wet(level, up) && leanOn(level, cell, at) != null) {
                        W after = placedWorld(level, cell, laying);
                        if (terrain().standable(after, up, body.height()) && terrain().fits(after, above(at), body.height()) && headroom(after, at, up, body)) {
                            Move exit = classify(after, at, up, side, body, body.walkCost(), Move.Kind.WALK);
                            if (exit != null) {
                                out.add(move(at, up, exit.cost() + STEP_OUT_COST, Move.Kind.STEP_OUT));
                            }
                        }
                    }
                }
            }
        }
    }

    final void swim(W level, P at, Moves.Body body, List<Move> out) {
        if (!terrain().wet(level, at)) {
            for (D side : horizontal()) {
                P ahead = adjacent(at, side);
                if (terrain().wet(level, ahead)
                    && !terrain().surface(level, ahead)
                    && terrain().fits(level, ahead, body.height())
                    && headroom(level, at, ahead, body)) {
                    out.add(move(at, ahead, swimCost(level, at, ahead) + (fearOnEntry ? entryToll(level, at, ahead, body) : fear), Move.Kind.SWIM));
                }
            }
        } else {
            P up = above(at);
            double scared = fearOnEntry ? 0.0 : fear;
            if (terrain().wet(level, up) && terrain().fits(level, up, body.height()) && !height(level, at, 1, PILLAR_UP)) {
                out.add(move(at, up, SWIM_UP + scared, Move.Kind.SWIM));
            }

            P down = below(at, 1);
            if (terrain().wet(level, down) && terrain().fits(level, down, body.height()) && !height(level, at, -1, PILLAR_DOWN)) {
                out.add(move(at, down, SWIM_DOWN + scared, Move.Kind.SWIM));
            }
        }
    }

    final void ladder(W level, P at, Moves.Body body, List<Move> out) {
        if (!terrain().climbSafe(level, at)) {
            P below = below(at, 1);
            if (terrain().climbSafe(level, below) && terrain().fits(level, below, body.height())) {
                out.add(move(at, below, CLIMB_DOWN, Move.Kind.LADDER));
            }

            for (D side : horizontal()) {
                P rung = below(adjacent(at, side), 1);
                if (terrain().climbTop(level, rung) && terrain().fits(level, rung, body.height()) && terrain().fits(level, adjacent(at, side), body.height())) {
                    out.add(move(at, rung, CLIMB_STEP + CLIMB_DOWN, Move.Kind.LADDER));
                }
            }
        } else {
            P up = above(at);
            if (terrain().climbSafe(level, up) && terrain().fits(level, up, body.height())) {
                out.add(move(at, up, CLIMB_UP, Move.Kind.LADDER));
            } else if (terrain().climbSafe(level, up) && body.digging().allowed()) {
                double price = rungClearing(level, at, up, body);
                if (price < NO_WAY) {
                    out.add(move(at, up, CLIMB_UP + price, Move.Kind.LADDER));
                }
            }

            if (terrain().climbTop(level, at) && body.digging().allowed()) {
                clearedExits(level, at, body, out);
            }

            P down = below(at, 1);
            if ((terrain().climbSafe(level, down) || terrain().standable(level, down, body.height())) && terrain().fits(level, down, body.height())) {
                out.add(move(at, down, CLIMB_DOWN, Move.Kind.LADDER));
            } else if (!terrain().climbable(level, down)) {
                P floor = letGo(level, at, body);
                if (floor != null) {
                    double wet = terrain().wet(level, floor) ? intoWater(level, at, floor, body) : 0.0;
                    if (wet < NO_WAY) {
                        out.add(move(at, floor, CLIMB_DOWN * (y(at) - y(floor)) + wet, Move.Kind.LADDER));
                    }
                }
            }

            if (terrain().climbTop(level, at)) {
                for (D side : horizontal()) {
                    P onto = adjacent(up, side);
                    if (terrain().standable(level, onto, body.height())
                        && !terrain().climbable(level, onto)
                        && !(terrain().footHeight(level, onto) > y(up) + 0.01)
                        && terrain().fits(level, up, body.height())) {
                        out.add(move(at, onto, CLIMB_STEP + CLIMB_UP, Move.Kind.LADDER));
                    }
                }
            }
        }
    }

    final void clearedExits(W level, P at, Moves.Body body, List<Move> out) {
        P up = above(at);

        for (D side : horizontal()) {
            P onto = adjacent(up, side);
            if (!terrain().climbable(level, onto)) {
                List<P> blocked = new ArrayList<>(4);
                rungBlocked(level, at, up, onto, body.height(), blocked);
                if (!blocked.isEmpty()) {
                    double price = 0.0;

                    for (P cell : blocked) {
                        price += price(level, cell, body.digging());
                        if (price >= NO_WAY) {
                            break;
                        }
                    }

                    price += fallen(level, blocked, body.digging());
                    if (!(price >= NO_WAY)) {
                        W after = carved(level, Set.copyOf(blocked));
                        if (terrain().standable(after, onto, body.height())
                            && !(terrain().footHeight(after, onto) > y(up) + 0.01)
                            && terrain().fits(after, up, body.height())) {
                            out.add(move(at, onto, CLIMB_STEP + CLIMB_UP + price, Move.Kind.LADDER));
                        }
                    }
                }
            }
        }
    }

    final double rungClearing(W level, P at, P to, Moves.Body body) {
        List<P> blocked = new ArrayList<>(3);
        rungBlocked(level, at, to, to, body.height(), blocked);
        double price = 0.0;

        for (P cell : blocked) {
            price += price(level, cell, body.digging());
            if (price >= NO_WAY) {
                return NO_WAY;
            }
        }

        return price + fallen(level, blocked, body.digging());
    }

    final P letGo(W level, P at, Moves.Body body) {
        for (int depth = 1; depth <= 3; depth++) {
            P feet = below(at, depth);
            if (!terrain().fits(level, feet, body.height())) {
                return null;
            }

            if (terrain().standable(level, feet, body.height()) || terrain().wet(level, feet)) {
                return feet;
            }
        }

        return null;
    }

    final void land(W level, P at, P column, double takeoff, Moves.Body body, List<P> blocked, List<Move> out) {
        Move leap = null;
        boolean needLeap = true;
        boolean needSlip = true;
        int known = 0;

        for (int dy = 1; dy >= -LOOK_DOWN && (needLeap || needSlip); dy--) {
            P cell = pos(x(column), y(column) + dy, z(column));
            if (terrain().standable(level, cell, body.height())) {
                known |= 1 << 1 - dy;
                if (!terrain().door(level, cell) && !terrain().shutGate(level, cell) && !terrain().climbable(level, cell)) {
                    double rise = terrain().footHeight(level, cell) - takeoff;
                    if (needLeap) {
                        leap = flight(level, at, cell, takeoff, rise, body, true, blocked);
                        if (leap != null) {
                            out.add(leap);
                            needLeap = false;
                        }
                    }

                    if (needSlip && -rise > body.stepHeight()) {
                        Move slip = flight(level, at, cell, takeoff, rise, body, false, blocked);
                        if (slip != null) {
                            if (leap == null || !to(slip).equals(to(leap)) || slip.cost() < leap.cost()) {
                                out.add(slip);
                            }

                            needSlip = false;
                        }
                    }
                }
            }
        }

        if ((needLeap || needSlip) && body.digging().allowed()) {
            carved(level, at, column, takeoff, body, needLeap, needSlip, known, out);
        }
    }

    final void carved(
        W level, P at, P column, double takeoff, Moves.Body body, boolean needLeap, boolean needSlip, int known, List<Move> out
    ) {
        for (int dy = 1; dy >= -LOOK_DOWN; dy--) {
            P cell = pos(x(column), y(column) + dy, z(column));
            if ((known & 1 << 1 - dy) != 0) {
                return;
            }

            if (terrain().supported(level, cell)) {
                if (!terrain().door(level, cell) && !terrain().shutGate(level, cell) && !terrain().climbable(level, cell)) {
                    List<P> lift = new ArrayList<>(3);
                    column(level, cell, y(cell), y(cell) + body.height(), lift);
                    if (lift.isEmpty()) {
                        return;
                    }

                    double toll = 0.0;

                    for (P each : lift) {
                        if (!reachable(at, each, body)) {
                            return;
                        }

                        double ticks = price(level, each, body.digging());
                        if (ticks >= NO_WAY) {
                            return;
                        }

                        toll += ticks;
                    }

                    toll += fallen(level, lift, body.digging());
                    if (toll >= NO_WAY) {
                        return;
                    }

                    W after = carved(level, Set.copyOf(lift));
                    if (!terrain().standable(after, cell, body.height())) {
                        return;
                    }

                    double rise = terrain().footHeight(after, cell) - takeoff;
                    if (needLeap) {
                        dug(out, flight(after, at, cell, takeoff, rise, body, true, new ArrayList<>(4)), toll, lift);
                    }

                    if (needSlip && -rise > body.stepHeight()) {
                        dug(out, flight(after, at, cell, takeoff, rise, body, false, new ArrayList<>(4)), toll, lift);
                    }

                    return;
                }

                return;
            }
        }
    }

    final void dug(List<Move> out, Move move, double toll, List<P> lift) {
        if (move != null) {
            List<P> all = new ArrayList<>(breaks(move));
            all.addAll(lift);
            out.add(breaking(move(origin(move), to(move), move.cost() + toll, move.kind()), all));
        }
    }
    abstract Iterable<D> horizontal();
    abstract D clockwise(D side);
    abstract D opposite(D side);
    abstract P adjacent(P p, D side);
    abstract P above(P p);
    abstract P below(P p, int depth);
    abstract P pos(int x, int y, int z);
    abstract P offset(P p, int dx, int dz);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P to(Move move);
    abstract P origin(Move move);
    abstract Move move(P from, P to, double cost, Move.Kind kind);
    abstract Move breaking(Move move, List<P> blocks);
    abstract W carved(W level, Set<P> blocks);
    abstract S state(W level, P cell);
    abstract boolean leaves(W level, P cell);
    abstract boolean trickle(W level, P cell);
    abstract V sweep(W level, P p);
    abstract V add(V a, V b);
    abstract double flowX(V v);
    abstract double flowZ(V v);
    abstract double length(V v);
    abstract double lengthSquared(V v);
    abstract boolean clearStep(W level, P from, P to, double floor, double height, double width);
    abstract boolean solidFloor(W level, P p);
    abstract S dirt();
    abstract P fixed(P p);
    abstract boolean lava(W level, int x, int y, int z);
    abstract List<P> breaks(Move move);
    abstract W placedWorld(W level, P p, Moves.Laying laying);
    abstract W carved(W level, Set<P> gone, Set<P> walls, S dirt, Set<P> drained);
    abstract boolean replaceable(S state);

    private boolean canReplace(W level, P p) {
        return replaceable(state(level, p));
    }

    abstract TerrainRules<W, P, S, D, ?, ?> terrain();
    abstract boolean waterFluid(W level, P p);
    abstract boolean still(W level, P p);
    abstract boolean solid(W level, P p);
    abstract C cursor();
    abstract void set(C cursor, int x, int y, int z);
    abstract boolean cheap(S state);
    abstract boolean soft(S state);
    abstract double ticks(W level, P at, S state, Moves.Digging digs);

    final boolean mayDig(Moves.Only filter, S state) {
        switch (filter) {
            case ANY: return true;
            case NATURE: return terrain().natural(state);
            case SOFT: return soft(state);
            default: throw new AssertionError(filter);
        }
    }

    final boolean permits(Moves.Digging digs, P cell, S state) {
        return !digs.foreign().contains(cell) && (mayDig(digs.only(), state) || digs.own().contains(cell));
    }

    final List<P> shaftWalls(W level, P at) {
        ArrayList<P> walls = new ArrayList<P>(13);
        for (int up = -1; up <= 1; ++up) {
            for (D side : horizontal()) {
                P cell = adjacent(terrain().vertical(at, up), side);
                if (terrain().dry(level, cell)) continue;
                walls.add(fixed(cell));
            }
        }
        P roof = terrain().vertical(at, 2);
        if (!terrain().dry(level, roof)) {
            walls.add(fixed(roof));
        }
        return walls;
    }

    final boolean wet(W level, P feet) {
        return waterFluid(level, feet) || waterFluid(level, above(feet));
    }

    final P leanOn(W level, P cell, P from) {
        P below = below(cell, 1);
        if (leanable(level, below)) {
            return below;
        }
        for (D side : horizontal()) {
            P wall = adjacent(cell, side);
            if (wall.equals(from) || !leanable(level, wall)) continue;
            return wall;
        }
        return null;
    }

    private boolean leanable(W level, P cell) {
        S block = state(level, cell);
        return !replaceable(block) && !terrain().unknown(block);
    }

    final P placed(Move move) {
        switch (move.kind()) {
            case BRIDGE:
            case STEP_OUT: return below(to(move), 1);
            case PILLAR: return origin(move);
            default: return null;
        }
    }

    final boolean height(W level, P at, int step2, int bound) {
        if (!WATER_REPAIRS || still(level, at)) return false;
        C cell = cursor();
        for (int i = 1; i <= bound + 1; i++) {
            set(cell, x(at), y(at) + i * step2, z(at));
            if (!terrain().wet(level, cell)) return false;
        }
        return true;
    }

    final void rungBlocked(W level, P from, P through, P to, double height, List<P> out) {
        if (y(to) < y(from)) {
            return;
        }
        ArrayList<P> found = new ArrayList<P>(4);
        double top = (double)y(to) + height;
        column(level, to, y(to), top, found);
        if (y(to) > y(from)) {
            column(level, from, y(from), top, found);
            if (!through.equals(to) && !through.equals(from)) {
                column(level, through, y(through), top, found);
            }
        }
        for (P cell : found) {
            if (terrain().climbable(level, cell) || out.contains(cell)) continue;
            out.add(cell);
        }
    }

    final double rungFloor(W level, P to) {
        if (terrain().climbable(level, to) || terrain().wet(level, to)) {
            return y(to);
        }
        return Math.max((double)y(to), terrain().footHeight(level, to));
    }

    final void corridor(W level, P at, P landing, double height, double width, List<P> out) {
        sweep(level, at, landing, height, width, true, out);
    }

    final void slide(W level, P at, P landing, double height, double width, List<P> out) {
        sweep(level, at, landing, height, width, false, out);
    }

    private void sweep(W level, P at, P landing, double height, double width, boolean rising, List<P> out) {
        double low = terrain().footHeight(level, at);
        double halfWidth = width / 2.0;
        double fromX = (double)x(at) + 0.5;
        double fromZ = (double)z(at) + 0.5;
        double dx = (double)x(landing) + 0.5 - fromX;
        double dz = (double)z(landing) + 0.5 - fromZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        int steps = Math.max(1, (int)Math.ceil(length / 0.25));
        double landFloor = terrain().footHeight(level, landing);
        double totalDrop = Math.max(0.0, low - landFloor);
        double totalTicks = rising ? 0.0 : fallTicks(totalDrop);
        long[] seen = new long[64];
        double[] lows = new double[64];
        double[] firsts = new double[64];
        double[] highs = new double[64];
        int seenCount = 0;
        double[] arcs = new double[64];
        boolean hazards = rising && landFloor < low - 0.01;
        double jumpTotal = hazards ? Math.ceil(jumpTicks(landFloor - low)) : 0.0;
        double jumpUp = hazards ? riseTicks(JUMP_APEX) : 0.0;
        C probe = cursor();
        for (int i = 0; i <= steps; ++i) {
            double part = (double)i / (double)steps;
            double cx = fromX + dx * part;
            double cz = fromZ + dz * part;
            double hereFloor = totalTicks <= 0.0 ? low : low - fallAfter(part * totalTicks);
            double top = hereFloor + height + (rising ? JUMP_APEX : 0.0);
            int fromCellX = (int)Math.floor(cx - halfWidth);
            int toCellX = (int)Math.floor(cx + halfWidth);
            int fromCellZ = (int)Math.floor(cz - halfWidth);
            int toCellZ = (int)Math.floor(cz + halfWidth);
            for (int x = fromCellX; x <= toCellX; ++x) {
                for (int z = fromCellZ; z <= toCellZ; ++z) {
                    double ticks;
                    long key = (long)x << 32 ^ (long)z & 0xFFFFFFFFL;
                    int known = -1;
                    for (int k = 0; k < seenCount; ++k) {
                        if (seen[k] != key) continue;
                        known = k;
                        break;
                    }
                    boolean overLanding = x == x(landing) && z == z(landing);
                    double bottom = overLanding ? landFloor : hereFloor;
                    double ceiling = overLanding && !rising ? low + height : top;
                    double arc = bottom;
                    if (hazards && !overLanding && (ticks = Math.min(1.0, part + 1.0 / (double)steps) * jumpTotal) > jumpUp) {
                        arc = Math.min(bottom, Math.max(landFloor, low + JUMP_APEX - fallAfter(ticks - jumpUp)));
                    }
                    if (known >= 0) {
                        lows[known] = Math.min(lows[known], bottom);
                        arcs[known] = Math.min(arcs[known], arc);
                        continue;
                    }
                    if (seenCount < seen.length) {
                        seen[seenCount] = key;
                        lows[seenCount] = bottom;
                        firsts[seenCount] = bottom;
                        highs[seenCount] = ceiling;
                        arcs[seenCount] = arc;
                        ++seenCount;
                        continue;
                    }
                    intruders(level, x, z, bottom, bottom, ceiling, low, probe, out);
                }
            }
        }
        for (int k = 0; k < seenCount; ++k) {
            intruders(level, (int)(seen[k] >> 32), (int)(seen[k] & 0xFFFFFFFFL), lows[k], firsts[k], highs[k], low, probe, out);
            if (!hazards || !(arcs[k] < lows[k] - 0.01)) continue;
            int x = (int)(seen[k] >> 32);
            int z = (int)(seen[k] & 0xFFFFFFFFL);
            for (int y = (int)Math.floor(arcs[k]); y < (int)Math.floor(lows[k]); ++y) {
                set(probe, x, y, z);
                if (!terrain().wounded(level, probe) || !(terrain().top(level, probe) <= 0.0) && !((double)y + terrain().top(level, probe) > arcs[k] + 0.01)) continue;
                out.add(fixed(probe));
            }
        }
    }

    private void intruders(W level, int x, int z, double bottom, double first, double ceiling, double low, C probe, List<P> out) {
        for (int y = (int)Math.floor(bottom); y <= (int)Math.floor(ceiling); ++y) {
            set(probe, x, y, z);
            if (terrain().intrudes(level, probe, first, ceiling)) {
                out.add(fixed(probe));
                continue;
            }
            if (!(bottom < first) || !terrain().intrudes(level, probe, bottom, ceiling) || !((double)y + terrain().top(level, probe) < low - 0.01)) continue;
            out.add(fixed(probe));
        }
    }

    final double clearing(W level, P at, P landing, Moves.Body body) {
        return clearing(level, at, landing, body, true);
    }

    final double clearing(W level, P at, P landing, Moves.Body body, boolean rising) {
        return clearing(level, at, landing, body, rising, new ArrayList<P>(4));
    }

    final double clearing(W level, P at, P landing, Moves.Body body, boolean rising, List<P> blocked) {
        blocked.clear();
        if (rising) {
            corridor(level, at, landing, body.height(), body.width(), blocked);
        } else {
            slide(level, at, landing, body.height(), body.width(), blocked);
        }
        if (blocked.isEmpty()) {
            return 0.0;
        }
        Moves.Digging digs = body.digging();
        if (!digs.allowed()) {
            return NO_WAY;
        }
        double price = 0.0;
        for (P cell : blocked) {
            if (!reachable(at, cell, body)) {
                return NO_WAY;
            }
            double ticks = price(level, cell, digs);
            if (ticks >= NO_WAY) {
                return NO_WAY;
            }
            price += ticks;
        }
        return price + fallen(level, blocked, digs);
    }

    final void column(W level, P at, double low, double high, List<P> out) {
        for (int y = (int)Math.floor(low); y <= (int)Math.floor(high); ++y) {
            P cell = pos(x(at), y, z(at));
            if (!terrain().intrudes(level, cell, low, high)) continue;
            out.add(cell);
        }
        twins(level, out);
    }

    private void twins(W level, List<P> out) {
        for (int i = out.size() - 1; i >= 0; --i) {
            P twin = terrain().doorTwin(level, out.get(i));
            if (twin == null || out.contains(twin)) continue;
            out.add(twin);
        }
    }

    final double clearing(W level, P at, double low, double high, Moves.Digging digs) {
        ArrayList<P> blocked = new ArrayList<P>(3);
        column(level, at, low, high, blocked);
        double price = 0.0;
        for (P cell : blocked) {
            P twin = terrain().doorTwin(level, cell);
            if (twin != null && blocked.indexOf(twin) < blocked.indexOf(cell)) continue;
            double ticks = price(level, cell, digs);
            if (ticks >= NO_WAY) {
                return NO_WAY;
            }
            price += ticks;
        }
        return price + fallen(level, blocked, digs);
    }

    final double price(W level, P cell, Moves.Digging digs) {
        S state = state(level, cell);
        if (terrain().leaky(level, cell, state)) {
            return NO_WAY;
        }
        if (!permits(digs, cell, state)) {
            return NO_WAY;
        }
        double ticks = ticks(level, cell, state, digs);
        return ticks >= NO_WAY ? ticks : ticks + tax(state);
    }

    final double fallen(W level, List<P> cells, Moves.Digging digs) {
        double price = 0.0;
        for (P cell : cells) {
            S state;
            P up = above(cell);
            if (cells.contains(up)) continue;
            for (int i = 0; i < TerrainRules.FALLING_STACK && terrain().falling(state = state(level, up)); ++i) {
                if (!permits(digs, up, state)) {
                    return NO_WAY;
                }
                double ticks = ticks(level, up, state, digs);
                if (ticks >= NO_WAY) {
                    return NO_WAY;
                }
                price += ticks + tax(state);
                up = above(up);
            }
        }
        return price;
    }

    private double tax(S state) {
        return cheap(state) ? 2.0 : 30.0;
    }

    final void broken(W level, P from, P to, double height, List<P> out) {
        broken(level, from, to, height, 0.6, Move.Kind.WALK, out);
    }

    final void broken(W level, P from, P to, double height, double width, Move.Kind kind, List<P> out) {
        if (kind == Move.Kind.DRY_SHAFT) {
            if (terrain().air(state(level, from)) && terrain().air(state(level, above(from)))) {
                P cell = below(from, 1);
                while (y(cell) >= y(to)) {
                    if (solid(level, cell)) {
                        out.add(cell);
                        break;
                    }
                    cell = below(cell, 1);
                }
            }
            return;
        }
        if (kind == Move.Kind.DOOR) {
            return;
        }
        if (kind == Move.Kind.LADDER) {
            rungBlocked(level, from, from, to, height, out);
            return;
        }
        if (kind == Move.Kind.JUMP || kind == Move.Kind.DROP) {
            if (kind == Move.Kind.JUMP) {
                corridor(level, from, to, height, width, out);
            } else {
                slide(level, from, to, height, width, out);
            }
            landing(level, to, height, out);
            return;
        }
        if (y(to) < y(from)) {
            column(level, to, terrain().footHeight(level, to), terrain().footHeight(level, from) + height, out);
            return;
        }
        double floor = terrain().footHeight(level, to);
        column(level, to, floor, floor + height, out);
        if (y(to) > y(from)) {
            column(level, from, floor, floor + height, out);
        }
    }

    private void landing(W level, P to, double height, List<P> out) {
        W after;
        if (terrain().door(level, to) || terrain().shutGate(level, to) || terrain().climbable(level, to)) {
            return;
        }
        after = out.isEmpty() ? level : carved(level, Set.copyOf(out));
        if (terrain().standable(after, to, height)) {
            return;
        }
        ArrayList<P> lift = new ArrayList<P>(3);
        column(after, to, y(to), (double)y(to) + height, lift);
        for (P each : lift) {
            if (out.contains(each)) continue;
            out.add(each);
        }
    }
}
