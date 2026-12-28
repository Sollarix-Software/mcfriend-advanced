package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

abstract class CaveInspection implements Task {
    private final LooksOver.Target site = new LooksOver.Target();
    static final int RANK = 11;
    static final int FIRST_NOT_FEW = 40;
    static final int LONG = 240;
    static final double ALONG_WILL_REACH = 2.5;
    static final double YOU_I_WILL_GO = 0.6;
    static final int LOOKED_AROUND = 30;
    private Underground.Meeting met;
    private int with;
    private boolean willSay;
    private boolean finishedSaying;
    private boolean sounded;
    private boolean ended;
    private int trip = -1;
    private int lookedAroundIn;
    private int goals2;
    static final int GOALS_FAR = 10;
    static final int GOALS = 4;
    static final double YOU_NEAREST = 8.0;
    static final int FIRST_SID = 60;
    private int crouch = -1;

    @Override
    public String name() {
        return "разглядывает";
    }

    @Override
    public String doing() {
        if (this.met == null) {
            return "";
        }

        switch (this.met.how()) {
            case FIRST: return "видит впервые";
            case STANDS: return "разглядывает";
            default: return "вспоминает";
        }
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        }

        site.candidate = Underground.you(who);
        return who.underGround().met() != null && Underground.free(who) && site.candidate != null && who.distanceTo(site.candidate) <= 8.0 && !who.bubble().say();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.met = who.underGround().takeMet();
        site.you = Underground.you(who);
        this.with = ErrandWorld.age(who);
        this.willSay = false;
        this.finishedSaying = false;
        this.sounded = false;
        this.trip = -1;
        site.look3 = null;
        this.lookedAroundIn = 0;
        site.goals = List.of();
        this.goals2 = 0;
        this.ended = this.met == null || site.you == null;
        if (!this.ended) {
            site.youWhere = ErrandWorld.position(site.you);
            this.crouch = -1;
            if (this.met.how() != Underground.Manner.STANDS && this.met.mob() == null) {
                who.stop();
            }

            Lines.Phrase phrase = this.phrase(who);
            if (phrase != null && !phrase.empty()) {
                if (this.met.how() == Underground.Manner.RECALL) {
                    who.said().willSay(Lines.MINE_RECALL, ErrandWorld.time(who));
                    who.met().met(Lines.MINE_RECALL);
                } else {
                    who.said().willSay(this.met.kind(), ErrandWorld.time(who));
                }

                if (this.met.how() == Underground.Manner.STANDS) {
                    who.met().met(this.met.kind());
                }

                if (this.met.mob() != null) {
                    who.lookForNowSay(ErrandWorld.eyes(this.met.mob()), this);
                } else if (this.met.how() == Underground.Manner.FIRST) {
                    site.goals = LooksOver.goalsInCave(who, this.met.kind());
                    if (phrase.onPrepRails() && ErrandWorld.server(who)) site.rails(who);

                    McFriend.LOGGER
                        .info(
                            "Боря: под землёй — {} впервые, гляжу: {}",
                            this.met.kind().getPath(),
                            site.goals.isEmpty()
                                ? "не на что, оглядываюсь"
                                : site.goals.size() + ", ближний " + site.first()
                        );
                    if (!site.goals.isEmpty()) {
                        site.look3 = site.goals.get(0);
                        this.goals2 = 1;
                        this.lookedAroundIn = ErrandWorld.age(who) + 30;
                        who.eyes().lookOver(site.look3, 2);
                    }
                }

                who.bubble().sayWithFaceSkin(phrase, this, this.met.kind().getPath());
                this.willSay = true;
                who.building22().began(who, this.met);
                McFriend.LOGGER.info("Боря: под землёй {} — {}: «{}»", new Object[]{this.doing(), this.met.kind().getPath(), phrase.text()});
            } else {
                this.counted(who);
                this.ended = true;
            }
        }
    }

    private Lines.Phrase phrase(BoryaEntity who) {
        if (this.met.how() == Underground.Manner.RECALL) {
            Set<String> marks = Set.of(this.met.mark());
            return Lines.aboutIt(Lines.MINE_RECALL, who, who.met(), IdleWorld.random(who), marks, marks);
        }
        return this.met.mob() != null && this.met.kind().equals(Lines.name(this.met.mob()))
            ? Lines.aboutIt(this.met.mob(), who.met(), IdleWorld.random(who))
            : Lines.aboutIt(this.met.kind(), who, who.met(), IdleWorld.random(who), this.met.exists(), this.met.need());
    }

    private void counted(BoryaEntity who) {
        if (this.met.how() != Underground.Manner.STANDS && !who.building22().counted(who, this.met.kind())) {
            who.met().met(this.met.kind());
        }

        who.underGround().tookPlace(this.met.kind());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && site.you != null) {
            if (!ErrandWorld.sameLevel(site.you, who)) {
                McFriend.LOGGER.info("Боря: под землёй — ты в другом мире, разглядывать бросаю");
                this.ended = true;
            } else {
                boolean youIWillGo = ErrandWorld.position(site.you).distanceTo(site.youWhere) > 0.6;
                if (who.bubble().whose() == this) {
                    this.sounded = true;
                }

                if (this.willSay && !this.finishedSaying && !who.bubble().my(this)) {
                    if (!this.sounded) {
                        McFriend.LOGGER.info("Боря: под землёй — фразу ({}) не сказал, встреча не считается", this.met.kind().getPath());
                        this.ended = true;
                        return;
                    }

                    this.finishedSaying = true;
                    if (this.met.how() != Underground.Manner.STANDS) {
                        this.counted(who);
                    }
                }

                if (!(who.distanceTo(site.you) > 8.0) || this.sounded && !this.finishedSaying) {
                    switch (this.met.how()) {
                        case FIRST:
                            if (this.met.mob() != null && this.met.mob().isAlive()) {
                                Gaze.at(who, ErrandWorld.eyes(this.met.mob()));
                                if (this.alongWillReach(who) && this.crouch < 0) {
                                    this.crouch = ErrandWorld.age(who);
                                }
                            } else {
                                this.lookedAround(who);
                            }

                            boolean lookedEnough = this.met.mob() == null ? ErrandWorld.age(who) - this.with >= 40 : this.crouch >= 0 && ErrandWorld.age(who) - this.crouch >= 60;
                            if (this.finishedSaying && lookedEnough) {
                                this.ended = true;
                            }
                            break;
                        case STANDS:
                            if (youIWillGo || this.met.mob() == null || !this.met.mob().isAlive()) {
                                this.ended = true;
                                return;
                            }

                            Gaze.at(who, ErrandWorld.eyes(this.met.mob()));
                            this.alongWillReach(who);
                            break;
                        case RECALL:
                            if (this.finishedSaying) {
                                this.ended = true;
                            }
                    }
                } else {
                    McFriend.LOGGER
                        .info("Боря: под землёй — ты в {} бл, бросаю разглядывать, иду к тебе", String.format(Locale.ROOT, "%.0f", who.distanceTo(site.you)));
                    this.ended = true;
                }
            }
        }
    }

    private boolean alongWillReach(BoryaEntity who) {
        if (!(who.distanceTo(this.met.mob()) > 2.5)) {
            who.stop();
            who.crouch(true);
            return true;
        }

        if (this.trip < 0 || who.trip() != this.trip) {
            site.toward = Spots.near(ErrandWorld.level(who), Spots.of(ErrandWorld.level(who)), ErrandWorld.block(this.met.mob()), 1, 2, 3, 2, ErrandWorld.block(who), ErrandWorld.height(who));
            if (site.toward == null) {
                who.crouch(true);
                return true;
            }

            who.crouch(false);
            ErrandWorld.send(who, site.toward);
            this.trip = who.trip();
        }

        return false;
    }

    private void lookedAround(BoryaEntity who) {
        if (ErrandWorld.age(who) >= this.lookedAroundIn) {
            this.lookedAroundIn = ErrandWorld.age(who) + 30;
            if (!site.goals.isEmpty()) {
                site.look3 = site.goals.get(this.goals2 % site.goals.size());
                this.goals2++;
            } else {
                float turns = IdleWorld.yaw(who) + (IdleWorld.random(who).nextFloat() - 0.5F) * 200.0F;
                double up = IdleWorld.random(who).nextFloat() * 0.8;
                site.direction(who, turns, up);
            }
        }

        if (site.look3 != null) {
            if (!site.goals.isEmpty()) {
                who.eyes().lookOver(site.look3, 2);
            } else {
                Gaze.at(who, site.look3);
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || site.you == null || !site.you.isAlive() || ErrandWorld.age(who) - this.with > 240;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.met != null && this.willSay && !this.finishedSaying && !this.sounded) {
            who.bubble().breakOff(this);
        } else if (this.met != null && this.met.how() == Underground.Manner.FIRST && this.willSay && !this.finishedSaying) {
            who.underGround().interrupted(this.met.kind(), this.met.mark());
        }

        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.crouch(false);
        if (this.met != null && this.met.mob() != null) {
            Gaze.release2(who, ErrandWorld.eyes(this.met.mob()));
        }

        if (site.look3 != null) {
            Gaze.release2(who, site.look3);
        }

        this.met = null;
        site.you = null;
        site.look3 = null;
        this.trip = -1;
    }

    /** Skip the scan on versions without pointed dripstone and lush cave blocks. */
    interface Features<V> {
        V visible(int dx, int dy, int dz, boolean karst);
        double distance(V point);
        V lower(V point, double amount);
    }

    static <V> List<V> features(Object kind, java.util.function.Supplier<List<V>> landmarks, Features<V> features) {
        boolean karst = Lines.MINE_KARST.equals(kind);
        if (!karst && !Lines.MINE_LUSH.equals(kind)) return landmarks.get();
        if (features == null) return java.util.Collections.emptyList();
        List<V> points = new ArrayList<>();
        for (int dx = -GOALS_FAR; dx <= GOALS_FAR; dx++) {
            for (int dy = -GOALS_FAR; dy <= GOALS_FAR; dy++) {
                for (int dz = -GOALS_FAR; dz <= GOALS_FAR; dz++) {
                    if (dx * dx + dy * dy + dz * dz > GOALS_FAR * GOALS_FAR) continue;
                    V point = features.visible(dx, dy, dz, karst);
                    if (point != null) points.add(point);
                }
            }
        }
        points.sort(Comparator.comparingDouble(features::distance));
        List<V> result = new ArrayList<>();
        for (int i = 0; i < Math.min(GOALS, points.size()); i++) {
            V point = points.get(i);
            result.add(karst ? features.lower(point, 0.3) : point);
        }
        return java.util.Collections.unmodifiableList(result);
    }
}
