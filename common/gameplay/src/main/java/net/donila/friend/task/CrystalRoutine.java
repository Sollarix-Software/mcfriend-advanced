package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

abstract class CrystalRoutine<P> implements Task {
    abstract Iterable<P> amethyst(BoryaEntity who);
    abstract Iterable<P> crystals(BoryaEntity who);
    abstract P above(P point);
    abstract P below(BoryaEntity who);
    abstract boolean standable(BoryaEntity who, P point);
    abstract boolean amethystUnderfoot(BoryaEntity who);
    abstract boolean crystal(BoryaEntity who, P point);
    abstract String name(P point);
    abstract double distance(BoryaEntity who, P point);
    abstract double distanceSquared(BoryaEntity who, P point);
    abstract P place3(BoryaEntity who, P point);
    abstract void send(BoryaEntity who, P point);
    abstract void sound(BoryaEntity who, P point, float pitch);
    abstract void look(BoryaEntity who, P point);
    abstract void release(BoryaEntity who, P point);
    abstract void speak(BoryaEntity who, P point);
    abstract void swing(BoryaEntity who);

    static final int RANK = 11;
    static final int RUN_TICK = 160;
    static final int PLAYS_TICK = 900;
    static final int PHRASE_TIME_N_IN = 400;
    private Manner how;
    private final ErrandWorld.Recipient listener = new ErrandWorld.Recipient();
    private int with;
    private boolean ended;
    private int trip = -1;
    private List<P> whereTo = List.of();
    private int step2;
    private P crystal;
    static final int TOUCHES_IT_TIME_N = 3;
    private int touches;
    private final Map<P, Integer> touchesIt = new HashMap<>();
    static final int REMEMBERS_TICK = 1200;
    private int touchesItIn;
    static final double TOOK_OUT = 2.5;
    static final double STEPPED_TO_TOOK_OUT = 3.0;
    static final double WITH_STOCK = 2.2;
    private boolean steppedTo2;
    private final Set<P> cannotReach = new HashSet<>();
    private int phraseIn;

    @Override
    public String name() {
        return "играет с кристаллами";
    }

    @Override
    public String doing() {
        return this.how == Manner.RUN ? "бегает по кристаллам" : "играет с кристаллами";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        } else if (Underground.free(who) && !who.bubble().say()) {
            listener.player = Underground.you(who);
            return listener.player != null && who.distanceTo(listener.player) <= 8.0 && (who.building22().ring(who) || who.building22().play(who));
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        listener.player = Underground.you(who);
        this.with = ErrandWorld.age(who);
        this.ended = listener.player == null;
        this.trip = -1;
        this.step2 = 0;
        this.crystal = null;
        this.phraseIn = -400;
        if (!this.ended) {
            if (who.building22().ring(who)) {
                this.how = Manner.RUN;
                this.ring(who, below(who), 1.0F);
                boolean willSay = Remark.say2(who, Lines.MINE_GEODE, this, Set.of("зазвенел"), Set.of("зазвенел"));
                who.met().met(Lines.MINE_GEODE);
                List<P> floor2 = new ArrayList<>();

                for (P r2 : amethyst(who)) {
                    P feet = above(r2);
                    if (distanceSquared(who, r2) <= 49.0 && standable(who, feet)) {
                        floor2.add(feet);
                    }
                }

                Collections.shuffle(floor2, new Random(IdleWorld.random(who).nextLong()));
                this.whereTo = floor2.subList(0, Math.min(5, floor2.size()));
                McFriend.LOGGER.info("Боря: жеода — зазвенело под лапой{}, бегаю: {} мест", willSay ? ", сказал" : "", this.whereTo.size());
                this.far2(who);
            } else {
                this.how = Manner.PLAYS;
                this.touchesIt.values().removeIf(tr -> ErrandWorld.age(who) - tr > 1200 || tr > ErrandWorld.age(who));
                this.touches = 0;
                this.cannotReach.clear();
                this.crystal = this.next(who, null);
                this.ended = this.crystal == null;
                if (!this.ended) {
                    this.alongWillReach(who);
                    McFriend.LOGGER.info("Боря: жеода — ты стоишь, играю с кристаллом {}", name(this.crystal));
                }
            }
        }
    }

    private void far2(BoryaEntity who) {
        if (this.step2 >= this.whereTo.size()) {
            this.ended = true;
        } else {
            who.hurry(true);
            send(who, this.whereTo.get(this.step2++));
            this.trip = who.trip();
        }
    }

    private P next(BoryaEntity who, P except) {
        P best2 = null;
        int whenName = Integer.MAX_VALUE;

        for (P toward : crystals(who)) {
            int tr = this.touchesIt.getOrDefault(toward, Integer.MIN_VALUE);
            if (!toward.equals(except) && !this.cannotReach.contains(toward) && tr < whenName && this.tookOut(who, toward)) {
                whenName = tr;
                best2 = toward;
            }
        }

        return best2;
    }

    private boolean tookOut(BoryaEntity who, P toward) {
        return distance(who, toward) <= 2.5 || place3(who, toward) != null;
    }

    private void cross(BoryaEntity who) {
        this.touches = 0;
        P other = this.next(who, this.crystal);
        if (other != null) {
            release(who, this.crystal);
            McFriend.LOGGER
                .info("Боря: жеода — потрогал {} {} раза, к другому кристаллу {}", new Object[]{name(this.crystal), 3, name(other)});
            this.crystal = other;
            who.crouch(false);
            this.alongWillReach(who);
        }
    }

    private void alongWillReach(BoryaEntity who) {
        this.steppedTo2 = false;
        if (distance(who, this.crystal) <= 2.2) {
            who.stop();
            this.steppedTo2 = true;
        } else {
            P toward = place3(who, this.crystal);
            if (toward != null && !toward.equals(ErrandWorld.block(who))) {
                who.hurry(false);
                send(who, toward);
                this.trip = who.trip();
            } else {
                who.stop();
                this.steppedTo2 = true;
            }
        }
    }

    private void cannotReach2(BoryaEntity who, double far) {
        this.cannotReach.add(this.crystal);
        P other = this.next(who, this.crystal);
        McFriend.LOGGER
            .info(
                "Боря: жеода — до кристалла {} не достать, {} бл; {}",
                new Object[]{
                    name(this.crystal),
                    String.format(Locale.ROOT, "%.2f", far),
                    other == null ? "других нет, кончил" : "к другому " + name(other)
                }
            );
        if (other == null) {
            this.ended = true;
        } else {
            release(who, this.crystal);
            this.crystal = other;
            this.touches = 0;
            who.crouch(false);
            this.alongWillReach(who);
        }
    }

    private void ring(BoryaEntity who, P where, float height) {
        float howAtWalking = 0.5F + IdleWorld.random(who).nextFloat() * 1.2F;
        sound(who, where, howAtWalking);
        McFriend.LOGGER
            .info(
                "Боря: жеода — шаг по аметисту и звон в {} ({}), высота {}",
                new Object[]{
                    name(where),
                    this.how == Manner.RUN ? "бегает" : "трогает лапой",
                    String.format(Locale.ROOT, "%.2f", howAtWalking)
                }
            );
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && listener.player != null) {
            if (!listener.player.isAlive() || who.distanceTo(listener.player) > 8.0) {
                this.ended = true;
            } else if (this.how == Manner.RUN) {
                if (ErrandWorld.age(who) % 6 == 0 && amethystUnderfoot(who)) {
                    this.ring(who, below(who), 0.6F + IdleWorld.random(who).nextFloat() * 1.2F);
                }

                if (who.trip() != this.trip || who.goalsMove() == null) {
                    this.far2(who);
                }

                if (ErrandWorld.age(who) - this.with > 160) {
                    this.ended = true;
                }
            } else if (who.building22().youByGeode(who) && ErrandWorld.age(who) - this.with <= 900 && crystal(who, this.crystal)) {
                look(who, this.crystal);
                double far = distance(who, this.crystal);
                if (far > 2.5) {
                    if (!this.steppedTo2 && who.trip() == this.trip && who.goalsMove() != null) {
                        return;
                    }

                    this.steppedTo2 = true;
                    if (far > 3.0) {
                        this.cannotReach2(who, far);
                        return;
                    }
                }

                who.crouch(true);
                if (ErrandWorld.age(who) >= this.touchesItIn) {
                    this.touchesItIn = ErrandWorld.age(who) + 25 + IdleWorld.random(who).nextInt(25);
                    swing(who);
                    this.ring(who, this.crystal, 0.5F + IdleWorld.random(who).nextFloat() * 1.5F);
                    if (ErrandWorld.age(who) - this.phraseIn >= 400 && !who.bubble().say()) {
                        speak(who, this.crystal);
                        if (Remark.say2(who, Lines.MINE_GEODE_PLAYS, this)) {
                            this.phraseIn = ErrandWorld.age(who);
                        }
                    }

                    this.touchesIt.put(this.crystal, ErrandWorld.age(who));
                    if (++this.touches >= 3) {
                        this.cross(who);
                    }
                }
            } else {
                this.ended = true;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.crouch(false);
        if (this.crystal != null) {
            release(who, this.crystal);
        }

        this.trip = -1;
        listener.player = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || listener.player == null;
    }

    private enum Manner {
        RUN,
        PLAYS;
    }
}
