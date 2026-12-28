package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

/** The same approach, digging, protection and reopening sequence on every loader. */
abstract class BurrowPlan<W, P, D, M> {
    enum Kind { HOME, WALL, DOWN }
    enum Step { GO, DIG, CALL, CLOSES, LYING }

    static final double HOME_NEAREST = 16.0;
    static final int WALL_NEAREST = 4;
    static final int DOWN_NEAREST = 2;
    static final double DIG_LONG = 60.0;
    static final int GO_LONG = 400;
    static final int PLACES = 5;
    static final int SWING = 6;
    final Kind kind;
    final P stands2;
    final List<P> dig2;
    final P lieDown;
    final D along;
    final List<P> closes2;
    final List<P> opens2;
    Step step2 = Step.GO;
    private int trip = -1;
    private int went;
    private int number;
    private int pause;
    static final double ANGRY_NEARBY = 5.0;
    private int pushed;
    private long pushedIn;
    boolean layDown;
    final BurrowSites<W,P,D,M> sites;

    BurrowPlan(BurrowSites<W,P,D,M> sites, Kind kind, P stands2, List<P> dig2, P lieDown, D along, List<P> closes2, List<P> opens2) {
        this.sites = sites;
        this.kind = kind;
        this.stands2 = stands2;
        this.dig2 = dig2;
        this.lieDown = lieDown;
        this.along = along;
        this.closes2 = closes2;
        this.opens2 = opens2;
    }

    @Override public String toString() {
        switch (kind) {
            case HOME: return "в дом, " + sites.label(lieDown);
            case WALL: return "ниша в стене у " + sites.label(stands2);
            case DOWN: return "канава у " + sites.label(stands2);
            default: throw new IllegalStateException(kind.name());
        }
    }

    boolean niche() { return kind == Kind.WALL; }

    void faceSkinTowardExit(BoryaEntity who) {
        for (D toward : sites.horizontal()) {
            if (sites.next(lieDown, toward).equals(stands2)) {
                sites.lay(who, lieDown, toward);
                return;
            }
        }
    }

    boolean digHome(Set<P> home) {
        if (home.isEmpty()) return false;
        if (home.contains(stands2)) return true;
        for (P p : dig2) {
            if (home.contains(p)) return true;
            for (D side : sites.sides()) {
                if (home.contains(sites.next(p, side))) return true;
            }
        }
        return false;
    }

    static <T> boolean reopen(List<T> entrance, Predicate<T> owned, Consumer<List<T>> save, Predicate<T> dig) {
        List<T> remaining = new ArrayList<>(entrance);
        while (!remaining.isEmpty() && !owned.test(remaining.get(0))) remaining.remove(0);
        save.accept(remaining);
        if (!remaining.isEmpty() && dig.test(remaining.get(0))) {
            remaining.remove(0);
            save.accept(remaining);
        }
        return remaining.isEmpty();
    }

    boolean tick(BoryaEntity who, W world3) {
        switch (this.step2) {
            case GO:
                return this.go2(who);
            case DIG:
                return this.dig(who, world3);
            case CALL:
                return this.call(who);
            case CLOSES:
                return this.closes(who, world3);
            default:
                return true;
        }
    }

    private boolean go2(BoryaEntity who) {
        if (sites.at(who, this.stands2)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.step2 = this.kind == Kind.HOME ? Step.CALL : Step.DIG;
            this.number = 0;
            return true;
        }
        if (this.trip < 0 || who.trip() != this.trip) {
            if (this.trip >= 0 || !sites.walk(who, this.stands2)) {
                McFriend.LOGGER.info("Боря: прячусь — до {} не дойти", this);
                return false;
            }
            this.trip = who.trip();
        }
        if (++this.went > GO_LONG) {
            who.stop();
            McFriend.LOGGER.info("Боря: прячусь — до {} не дошёл за {} с", this, 20);
            return false;
        }
        return true;
    }

    private boolean dig(BoryaEntity who, W world3) {
        while (this.number < this.dig2.size() && sites.air(world3, dig2.get(number))) {
            ++this.number;
        }
        if (this.number >= this.dig2.size()) {
            this.step2 = this.kind == Kind.DOWN ? Step.CLOSES : Step.CALL;
            this.number = 0;
            this.trip = -1;
            this.went = 0;
            if (this.kind == Kind.DOWN) {
                sites.lay(who, this.lieDown, this.along);
                this.layDown = true;
            }
            return true;
        }
        P where = this.dig2.get(this.number);
        if (sites.dig(who, world3, where, this)) {
            ++this.number;
        }
        return true;
    }

    private boolean call(BoryaEntity who) {
        if (sites.at(who, this.lieDown)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            sites.center(who, lieDown);
            if (this.kind == Kind.HOME) {
                sites.lay(who, this.lieDown, this.along);
                this.layDown = true;
                this.step2 = Step.LYING;
            } else {
                this.step2 = Step.CLOSES;
                this.number = 0;
            }
            return true;
        }
        if (this.trip < 0 || who.trip() != this.trip) {
            if (this.trip >= 0 || !sites.walk(who, this.lieDown)) {
                McFriend.LOGGER.info("Боря: прячусь — в {} не зайти", this);
                return false;
            }
            this.trip = who.trip();
        }
        if (++this.went > GO_LONG) {
            who.stop();
            return false;
        }
        return true;
    }

    private boolean closes(BoryaEntity who, W world3) {
        if (this.pause > 0) {
            --this.pause;
            return true;
        }
        while (this.number < this.closes2.size() && !sites.empty(world3, this.closes2.get(this.number))) {
            ++this.number;
        }
        if (this.number >= this.closes2.size()) {
            sites.remember(who, opens2, closes2);
            if (!this.layDown) {
                sites.lay(who, this.lieDown, this.along);
                this.layDown = true;
            }
            this.step2 = Step.LYING;
            McFriend.LOGGER.info("Боря: спрятался — {}", this);
            return true;
        }
        P whereTo = null;
        for (int i = this.number; i < this.closes2.size() && whereTo == null; ++i) {
            P where = this.closes2.get(i);
            if (!sites.empty(world3, where) || sites.angry(world3, where) != null) continue;
            whereTo = where;
        }
        if (whereTo == null) {
            long now2 = sites.time(world3);
            if (this.pushed < 2 && now2 >= this.pushedIn) {
                for (int i = this.number; i < this.closes2.size(); ++i) {
                    M angry = sites.angry(world3, this.closes2.get(i));
                    if (angry == null) continue;
                    ++this.pushed;
                    this.pushedIn = now2 + 12L;
                    sites.push(who, angry);
                    break;
                }
            }
            return true;
        }
        if (!sites.clearForBlock(who, whereTo)) {
            McFriend.LOGGER.info("Боря: прячусь — блок встал бы в меня, {}", this);
            return false;
        }
        if (!sites.place(who, world3, whereTo)) {
            McFriend.LOGGER.info("Боря: закрыться нечем — лежу как есть, {}", this);
            sites.remember(who, opens2, closes2);
            this.step2 = Step.LYING;
            return true;
        }
        this.pause = sites.hurt(who) || who.enemy().nearby(who, ANGRY_NEARBY) ? 0 : PLACES;
        return true;
    }

}
