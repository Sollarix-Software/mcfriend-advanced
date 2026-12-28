package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Point at an ore, wait for the owner and approach only if the owner stays put. */
abstract class OreDisplay<U,V,P> implements Task {
    abstract U your(BoryaEntity who);
    abstract V position(U player);
    abstract boolean moved(U player, V from);
    abstract void send(BoryaEntity who, P cell);
    abstract boolean close(BoryaEntity who, P cell);
    abstract void look(BoryaEntity who, boolean player);
    abstract boolean lost(BoryaEntity who);
    abstract P offset(int dx, int dy, int dz);
    abstract boolean safe(BoryaEntity who, P cell);
    abstract double distance(BoryaEntity who, P cell);
    Underground.Display show;
    U you;
    int with;
    int finishedSayingIn = -1;
    boolean ended;
    V youWhere;
    int youStandsWith;
    P towardOre;
    int trip = -1;
    boolean onPrepYouDat;
    int againLeadIn;

    @Override
    public String name() {
        return "показывает руду";
    }

    @Override
    public String doing() {
        return this.towardOre != null ? "подошёл к руде" : "глядит на руду";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this
            ? !this.ended
            : who.underGround().wait2() != null
                && Underground.free(who)
                && your(who) != null
                && !who.bubble().say()
                && !who.youDatNotSaw(this)
                && who.underGround().showFit(who, 5.0);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.show = who.underGround().takeNow(who);
        this.you = your(who);
        this.with = ErrandWorld.age(who);
        this.ended = this.show == null || this.you == null;
        this.towardOre = null;
        this.trip = -1;
        this.onPrepYouDat = false;
        this.againLeadIn = ErrandWorld.age(who) + 40;
        this.finishedSayingIn = -1;
        if (!this.ended) {
            this.youWhere = position(you);
            this.youStandsWith = ErrandWorld.age(who);
            who.stop();
            who.crouch(true);
            who.lookForNowSay(this.show.point(), this);
            who.bubble().notFar(this, ErrandWorld.position(who), 5.0);
            Set<String> need = new HashSet<>(show.need());
            need.remove("под");
            if (!Remark.say2(who, this.show.kind(), this, this.show.need(), need, this.show.word(), this.show.gaze(), this.show.voice())) {
                who.bubble().withoutPlace(this);
                this.ended = true;
            } else {
                who.pickaxe().show(who, this.show.where(), Underground.ore(ErrandWorld.level(who).getBlockState(this.show.where())));
                McFriend.LOGGER.info("Боря: под землёй — показываю руду {}, {}", this.show.need(), PositionText.format(this.show.where()));
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && this.show != null && this.you != null) {
            int now2 = ErrandWorld.age(who);
            if (this.finishedSayingIn < 0 && !who.bubble().my(this)) {
                this.finishedSayingIn = now2;
            }

            boolean GO = moved(you, youWhere);
            if (GO) {
                this.youWhere = position(you);
                this.youStandsWith = now2;
                if (this.towardOre != null || now2 - this.with >= 30 && !who.bubble().my(this)) {
                    this.ended = true;
                    return;
                }
            }

            boolean lava = Lines.MINE_LAVA_BY.equals(this.show.kind()) || Lines.MINE_LAVA_BEHIND.equals(this.show.kind());
            if (this.towardOre == null && !GO && !lava && now2 - this.youStandsWith >= 30 && !who.bubble().say()) {
                this.towardOre = this.cellAtOre(who);
                if (this.towardOre == null) {
                    this.ended = true;
                    return;
                }

                who.crouch(false);
                send(who, towardOre);
                this.trip = who.trip();
            }

            boolean byOre = this.towardOre != null && close(who, towardOre);
            if (this.towardOre != null && !byOre) {
                look(who, false);
            } else if (byOre) {
                who.crouch(true);
                if (now2 >= this.againLeadIn) {
                    this.onPrepYouDat = !this.onPrepYouDat;
                    this.againLeadIn = now2 + 40;
                }

                look(who, onPrepYouDat);
            } else {
                who.crouch(true);
                look(who, false);
            }
        }
    }

    private P cellAtOre(BoryaEntity who) {
        P best = null;
        double bestTowardOre = Double.MAX_VALUE;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    P toward = offset(dx, dy, dz);
                    if ((dx != 0 || dy != 0 || dz != 0) && safe(who, toward)) {
                        double towardOre = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (best == null
                            || towardOre < bestTowardOre - 0.01
                            || towardOre < bestTowardOre + 0.01 && distance(who, toward) < distance(who, best)) {
                            best = toward;
                            bestTowardOre = towardOre;
                        }
                    }
                }
            }
        }

        return best;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended
            || this.you == null
            || lost(who)
            || ErrandWorld.age(who) - this.with > 200 && this.finishedSayingIn >= 0 && ErrandWorld.age(who) - this.finishedSayingIn > 120;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.crouch(false);
        if (this.show != null) {
            Gaze.release2(who, this.show.point());
        }

        this.show = null;
        this.you = null;
        this.towardOre = null;
        this.trip = -1;
    }
}
