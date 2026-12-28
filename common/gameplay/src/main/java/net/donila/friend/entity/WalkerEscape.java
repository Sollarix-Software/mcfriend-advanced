package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.platform.PositionText;

/** Avoid hazardous targets, resume an interrupted order and diagnose failed moves. */
abstract class WalkerEscape<P, B> {
    private final WalkerEntity who;

    WalkerEscape(WalkerEntity who) {
        this.who = who;
    }

    final boolean onPrepDanger() {
        for (P point : cells(contract(1.0E-4))) if (pain(point)) return true;
        return who.grounded() && dangerousFloor();
    }

    final P cooler(P destination) {
        Heat heat = Heat.of(who.walkWorld());
        if (temperature(heat, destination) < 3) {
            Route aside = outOfHeat(destination, heat);
            if (!aside.moves().isEmpty()) return end(aside.moves().get(aside.moves().size() - 1));
        }
        if (dangerous(destination)) {
            Route aside = outOfDanger(destination, 2);
            if (!aside.moves().isEmpty()) return end(aside.moves().get(aside.moves().size() - 1));
        }
        return destination;
    }

    final void calm() {
        who.fleeing = false;
        P goal = resume();
        UUID owner = who.resumeOwner;
        who.resumeGoal = null;
        who.resumeOwner = null;
        who.stop();
        if (goal != null) {
            McFriend.LOGGER.info(who.label() + "Ходок: продолжаю путь к {}", text(goal));
            send(goal, owner);
        }
    }

    final void jammed(Move move) {

        double floor = floor(cell());
        double from = Terrain.footHeight(who.walkWorld(), move.from());
        double to = Terrain.footHeight(who.walkWorld(), move.to());
        double rise = to - floor;
        double dx = move.to().getX() + 0.5 - who.getX();
        double dz = move.to().getZ() + 0.5 - who.getZ();
        double gap = Math.sqrt(dx * dx + dz * dz);
        double speed = who.flatSpeed();
        boolean here = who.walkCell().getX() == move.from().getX() && who.walkCell().getZ() == move.from().getZ();
        String why;
        if (!here) {
            why = "он не в клетке, из которой ход планировался — стоит в " + PositionText.format(who.walkCell());
        } else if (rise > 1.25) {
            why = String.format("подъём %.2f, а прыжок берёт %.2f — не допрыгнуть", rise, 1.25);
        } else if (againstWall()) {
            why = "упёрся в стену и продолжает толкаться";
        } else if (speed < 0.01) {
            why = "стоит на месте, но ни во что не упёрся — его держит что-то ещё";
        } else {
            why = "идёт, но не приближается — цель хода недостижима с этого места";
        }

        McFriend.LOGGER
            .info(
                who.label() + "Ходок: ЗАСТРЯЛ на ходу {} из {} | {} {} -> {}",
                new Object[]{who.step, who.route.size(), move.kind(), PositionText.format(move.from()), PositionText.format(move.to())}
            );
        McFriend.LOGGER.info("   где он:     {} = клетка {}", String.format("%.2f, %.2f, %.2f", who.getX(), who.getY(), who.getZ()), PositionText.format(who.walkCell()));
        McFriend.LOGGER
            .info(
                "   полы:       под ним {} | у начала хода {} | у цели {}",
                new Object[]{String.format("%.2f", floor), String.format("%.2f", from), String.format("%.2f", to)}
            );
        McFriend.LOGGER
            .info(
                "   подъём:     {} | переступает {} | прыжок берёт {}",
                new Object[]{
                    String.format("%+.2f", rise),
                    String.format("%.2f", stepHeight()),
                    String.format("%.2f", 1.25)
                }
            );
        McFriend.LOGGER
            .info(
                "   ход:        до цели {} | скорость {} | земля {} | упёрся {}",
                new Object[]{String.format("%.2f", gap), String.format("%.3f", speed), who.grounded(), againstWall()}
            );
        McFriend.LOGGER.info("   ВЫВОД:      {}", why);
    }

    final void crash(Move move) {
        who.tally.crashed++;
        B box = expand(0.02);
        List<P> touched = new ArrayList<>(2);
        for (P p : cells(box)) {
            for (B part : boxes(p)) {
                if (intersects(part, p, box)) {
                    touched.add(copy(p));
                    break;
                }
            }
        }
        List<P> paid = new ArrayList<>(6);
        plannedBreaks(move, paid);
        P guilty = null;
        boolean known = false;
        for (P p : touched) {
            if (paid.contains(p)) {
                guilty = p;
                known = true;
                break;
            }
            if (guilty == null) guilty = p;
        }
        double offX = who.getX() - (move.from().getX() + 0.5);
        double offZ = who.getZ() - (move.from().getZ() + 0.5);
        double along = offX * who.leapX + offZ * who.leapZ;
        double side = -offX * who.leapZ + offZ * who.leapX;
        double takeoff = Terrain.footHeight(who.walkWorld(), move.from());
        double landing = Terrain.footHeight(who.walkWorld(), move.to());
        double flat = distance(move);
        double air = move.kind() == Move.Kind.DROP ? Moves.fallTicks(takeoff - landing) : Moves.jumpTicks(landing - takeoff);
        double planned = air <= 0.0 ? 0.0 : flat / air;
        String why;
        if (guilty == null) why = "коробка ни во что не упирается — упёрся кто-то другой, не блок";
        else if (known) why = "план ЗНАЛ про эту клетку и заплатил за снос, а руки её не сломали";
        else if (who.getY() < takeoff - 0.01) why = String.format("дуга ушла ниже пола отрыва на %.2f — коридор туда не смотрит", takeoff - who.getY());
        else if (Math.abs(side) > who.stepWidth() / 2.0) why = String.format("снесло вбок на %.2f, а коридор щупал полосу шириной %.2f", Math.abs(side), who.stepWidth());
        else why = "ни одна из известных причин не подходит";
        McFriend.LOGGER.info(who.label() + "Ходок: УДАР на тике {} | ход {} {} -> {}", new Object[]{who.airTicks, move.kind(), PositionText.format(move.from()), PositionText.format(move.to())});
        McFriend.LOGGER.info("   задел:      {}", (touched.isEmpty() ? "ничего" : (touched).toString()));
        if (guilty != null) {
            McFriend.LOGGER.info("   это:        {} | в коридоре: {}", blockName(guilty), (known ? "ДА" : "нет"));
        }
        McFriend.LOGGER.info("   где он:     {} | вбок {} | прошёл {} из {}", new Object[]{String.format("%.2f, %.2f, %.2f", who.getX(), who.getY(), who.getZ()), String.format("%+.2f", side), String.format("%.2f", along), String.format("%.2f", flat)});
        McFriend.LOGGER.info("   высота:     ноги {} | пол отрыва {} | пол посадки {}", new Object[]{String.format("%.2f", who.getY()), String.format("%.2f", takeoff), String.format("%.2f", landing)});
        McFriend.LOGGER.info("   скорость:   оторвался {} | план закладывал {}", String.format("%.3f", who.launchSpeed), String.format("%.3f", planned));
        McFriend.LOGGER.info("   ВЫВОД:      {}", why);
    }

    abstract P cell();
    abstract P resume();
    abstract P end(Move m);
    abstract P copy(P p);
    abstract String text(P p);
    abstract void send(P p, UUID id);
    abstract boolean pain(P p);
    abstract boolean dangerousFloor();
    abstract boolean dangerous(P p);
    abstract int temperature(Heat heat, P p);
    abstract Route outOfHeat(P p, Heat heat);
    abstract Route outOfDanger(P p, int range);
    abstract B contract(double d);
    abstract B expand(double d);
    abstract Iterable<P> cells(B b);
    abstract Iterable<B> boxes(P p);
    abstract boolean intersects(B part, P p, B box);
    abstract boolean againstWall();
    abstract double floor(P p);
    abstract double stepHeight();
    abstract double distance(Move m);
    abstract String blockName(P p);
    abstract void plannedBreaks(Move m, List<P> paid);
}
