package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

public final class Afar extends AfarWorld {
    static final int RANK = 1;
    static final double FAR = 32.0;
    static final int CHECK = 4;
    static final int AFTER_THAT = 20;
    private boolean willSay;
    private int afterThat;
    private boolean ended = true;

    @Override
    public String name() {
        return "издали";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return this.who2 == null ? "" : "смотрит на " + ErrandWorld.description(this.who2);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (ErrandWorld.age(who) % 4 != 0) {
            return false;
        }

        if (who.notToTalk()) {
            return false;
        }

        if (who.water().occupied(who)) {
            return false;
        }

        if (who.weather().inDryByRain()) {
            return false;
        }

        Task now2 = who.tasks().current();
        return now2 != null && !(now2 instanceof NothingToDo) ? false : whomGen(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.who2 = whomGen(who);
        this.willSay = false;
        this.afterThat = 20;
        this.ended = this.who2 == null;
        if (!this.ended) {
            long now2 = ErrandWorld.time(who);
            Lines.Phrase phrase = Lines.aboutIt(this.who2, who.met(), IdleWorld.random(who));
            if (phrase.empty()) {
                this.ended = true;
            } else {
                who.said().willSay(Lines.name(this.who2), now2);
                who.met().met(Lines.name(this.who2));
                who.bubble().say2(phrase, this);
                who.eyes().look2(this.who2);
                who.eyes().antic(phrase.gazeBegan(), phrase.runThrough(0));
                this.willSay = true;
                McFriend.LOGGER.info("Боря: заметил издалека {} — «{}»", Lines.name(this.who2), phrase.text());
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended) {
            if (this.who2 != null && ErrandWorld.active(this.who2)) {
                who.eyes().look2(this.who2);
                if (!who.bubble().say()) {
                    if (--this.afterThat <= 0) {
                        this.ended = true;
                    }
                }
            } else {
                this.ended = true;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.eyes().release2();
        this.who2 = null;
        this.ended = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }
}
