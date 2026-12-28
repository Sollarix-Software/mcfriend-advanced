package net.donila.friend.nodes;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.task.Gaze;

/** Decision-tree actions with version-independent waits, transfers, meals and pursuit. */
public abstract class ItemActions extends DecisionWords {
    public static Question costly(Question question) {
        return new Question() {
            private int askedAt = Integer.MIN_VALUE;
            private String answer;
            private final Words.Handoff focus = new Words.Handoff();

            @Override
            public String ask(Run run) {
                int now = Words.age(run.who);
                if (this.answer != null && now >= this.askedAt && now - this.askedAt < 20) {
                    run.player = focus.player;
                    return this.answer;
                } else {
                    this.answer = question.ask(run);
                    this.askedAt = now;
                    focus.player = run.player;
                    return this.answer;
                }
            }
        };
    }

    public static Action lookAt(String what, double seconds, double until) {
        final int from = (int)Math.round(Math.max(0.0, seconds) * 20.0);
        final int to = (int)Math.round(Math.max(0.0, until) * 20.0);
        return new Action() {
            private int left;

            @Override
            public Step start(Run run) {
                this.goals2(run);
                this.left = to > from ? from + Words.random(run, to - from + 1) : from;
                return this.left <= 0 ? Step.DONE : Step.RUNNING;
            }

            @Override
            public Step tick(Run run) {
                if (--this.left > 0) {
                    return Step.RUNNING;
                }

                run.who.eyes().release2();
                run.lookAt = null;
                return Step.DONE;
            }

            @Override
            public void stop(Run run) {
                if (this.left > 0) {
                    run.who.eyes().release2();
                    run.lookAt = null;
                }
            }

            @Override
            public boolean gazes() {
                return true;
            }

            @Override
            public String doing() {
                return "смотрит";
            }

            private void goals2(Run run) {
                if ("вперёд себя".equals(what)) {
                    run.who.eyes().release2();
                    run.lookAt = null;
                } else {
                    if (!"игрока".equals(what)) {
                        throw new IllegalArgumentException("смотреть на «" + what + "» мод пока не умеет");
                    }

                    if (run.player == null) {
                        run.player = Words.nearest(run.who, 64.0);
                    }

                    if (run.player != null) {
                        run.who.eyes().look2(run.player);
                    }

                    run.lookAt = run.player;
                }
            }
        };
    }

    public static Question foodThatFits() {
        return run -> {
            Meter satiety = run.who.meters().get("сытость");
            return satiety == null ? "нет" : yes(!Food.best(run.who.bag(), satiety.max() - satiety.value()).isEmpty());
        };
    }

    public static Action eat(String how) {
        return eating(false, modestPortion(how, false));
    }

    public static Action eatGift() {
        return eating(true, false);
    }

    public static Action giveBack() {
        return instant(run -> {
            if (run.gift().isEmpty()) {
                McFriend.LOGGER.info("Боря: «вернуть ту вещь» — а вещи и не давали; иду дальше");
                return;
            }
            Words.Handoff hand = new Words.Handoff();
            hand.out = Toss.take(run.who.bag(), run.gift(), run.gift().getCount());
            if (hand.out.isEmpty()) {
                McFriend.LOGGER.info("Боря: «вернуть ту вещь» — {} в мешке нет; иду дальше", Words.name(run.gift()));
                return;
            }
            hand.player = run.giver() != null ? run.giver() : run.player;
            send(run, hand);
        });
    }

    public static Action giveTo(String rule, String how, int count, String which) {
        Words.Filter filter = new Words.Filter(rule);
        String mode = giftMode(how);
        boolean modest = modestPortion(which, true);
        return instant(run -> {
            if (run.player == null) run.player = Words.nearest(run.who, 64.0);
            if (run.player == null) {
                McFriend.LOGGER.info("Боря: «отдать игроку» — а игрока рядом нет; иду дальше");
                return;
            }
            Words.Handoff hand = new Words.Handoff();
            hand.player = run.player;
            double mark = 0;
            for (int i = 0; i < Words.size(run); i++) {
                hand.stack = Words.get(run, i);
                if (hand.stack.isEmpty() || !filter.fits.test(hand.stack)) continue;
                double value = Food.restores(hand.stack);
                if (hand.selected.isEmpty() || (modest ? value < mark : value > mark)) {
                    mark = value;
                    hand.selected = hand.stack;
                }
            }
            if (hand.selected.isEmpty()) {
                McFriend.LOGGER.info("Боря: «отдать игроку» — {} в мешке нет; иду дальше", rule);
                return;
            }
            int want = giftCount(mode, count, () -> toFill(hand),
                () -> Box.count(run.who.bag(), stack -> Words.same(stack, hand.selected)));
            hand.out = Toss.take(run.who.bag(), hand.selected, want);
            if (hand.out.isEmpty()) {
                McFriend.LOGGER.info("Боря: «отдать игроку» — просил себя отдать {} шт., а отдавать нечего; иду дальше", want);
                return;
            }
            send(run, hand);
        });
    }

    private static void send(Run run, Words.Handoff hand) {
        if (hand.player != null) run.who.eyes().lookedAround2(hand.eyes(), 30);
        Toss.toss(run.who, hand.out, hand.player == null ? null : hand.target());
        McFriend.LOGGER.info("Боря: отдал {} {}", Toss.name(hand.out),
            hand.player == null ? "просто наземь" : "человеку " + hand.player.getName().getString());
    }

    private static int toFill(Words.Handoff hand) {
        double gives = Food.restores(hand.selected) * 2.0;
        if (gives <= 0.0) return 1;
        return Math.max(1, (int)Math.ceil(Math.max(0, 20 - hand.hunger()) / gives));
    }

    private static Action eating(boolean gift, boolean modest) {
        return new Action() {
            private final Words.Meal meal = new Words.Meal();
            private boolean dressed;
            private int pause, waited, chewed, chewing;

            private void select(Run run) {
                meal.food = Words.empty();
                if (gift) {
                    if (!run.gift().isEmpty()) {
                        for (int i = 0; i < Words.size(run); i++) {
                            if (Words.same(Words.get(run, i), run.gift())) {
                                meal.food = Words.get(run, i);
                                return;
                            }
                        }
                    }
                    McFriend.LOGGER.info("Боря: «съесть ту вещь» — {}",
                        run.gift().isEmpty() ? "а вещи и не давали; иду дальше" : "«" + Words.name(run.gift()) + "» в мешке нет; иду дальше");
                    return;
                }
                Meter satiety = run.who.meters().get("сытость");
                double room = satiety == null ? 10.0 : satiety.max() - satiety.value();
                meal.food = modest ? Food.modest(run.who.bag(), room) : Food.best(run.who.bag(), room);
                if (meal.food.isEmpty()) meal.food = Food.smallest(run.who.bag());
            }

            @Override
            public Step start(Run run) {
                select(run);
                if (meal.food.isEmpty()) return Step.DONE;
                meal.held = Words.hand(run);
                if (meal.held.isEmpty() || run.who.stow(meal.held).isEmpty()) {
                    meal.costume = Words.single(meal.food);
                    Words.dress(run, meal.costume, 0.0F);
                    this.dressed = true;
                }

                this.pause = Settings.get().eatPause();
                this.waited = 0;
                this.chewed = 0;
                this.chewing = Math.max(1, Food.chewTicks(meal.food) - 1);
                return Step.RUNNING;
            }

            @Override
            public Step tick(Run run) {
                if (meal.food.isEmpty()) {
                    this.undress(run);
                    return Step.DONE;
                }

                if (this.waited < this.pause) {
                    this.waited++;
                    if (this.waited == this.pause && this.dressed) {
                        Words.begin(run);
                    }

                    return Step.RUNNING;
                } else {
                    if (++this.chewed < this.chewing) {
                        return Step.RUNNING;
                    }

                    if (this.dressed && !run.who.isUsingItem()) {
                        this.undress(run);
                        return Step.DONE;
                    }

                    if (this.dressed) {
                        Words.end(run);
                    }

                    String name = Words.name(meal.food);
                    double gives = Food.eat(run.who.bag(), meal.food);
                    Meter satiety = run.who.meters().get("сытость");
                    if (satiety != null) {
                        satiety.add(gives);
                    }

                    run.who.tired().ate(run.who);
                    Words.burp(run);
                    McFriend.LOGGER.info("Боря: съел {} — сытости прибыло {}", name, String.format("%.1f", gives));
                    this.undress(run);
                    return Step.DONE;
                }
            }

            @Override
            public void stop(Run run) {
                Words.end(run);
                this.undress(run);
            }

            private void undress(Run run) {
                meal.food = Words.empty();
                if (this.dressed) {
                    this.dressed = false;
                    if (Words.hand(run) == meal.costume) {
                        Words.dress(run, Words.empty(), 2.0F);
                    } else {
                        for (int i = 0; i < Words.size(run); i++) {
                            if (Words.get(run, i) == meal.costume) {
                                Words.clear(run, i);
                                break;
                            }
                        }
                    }

                    meal.costume = Words.empty();
                }
            }

            @Override
            public String doing() {
                return "ест";
            }
        };
    }

    static final class PlayerWalk implements Action {
        static final double DEFAULT = 4.0;
        static final double NEAREST = 1.0;
        static final double FARTHEST = 16.0;
        static final double REAIM = 3.0;
        static final int CHECK = 10;
        static final int GIVE_UP = 1200;
        private final double close;
        private final int inner;
        private final int outer;
        private final double reaim;
        private final Words.Handoff focus = new Words.Handoff();
        private int trip = -1;
        private int walked;
        private int nextCheck;

        PlayerWalk(double blocks) {
            double want = Math.max(1.0, Math.min(16.0, blocks));
            this.outer = (int)Math.round(want);
            this.inner = Math.max(1, this.outer - 2);
            this.close = Math.max(1.0, want - 1.0);
            this.reaim = Math.max(1.0, Math.min(3.0, this.close));
        }

        @Override
        public Step start(Run run) {
            focus.player = run.player != null ? run.player : Words.nearest(run.who, 64.0);
            this.trip = -1;
            this.walked = 0;
            if (focus.player == null) {
                return Step.done("не дошёл");
            }

            run.player = focus.player;
            return this.close(run) ? Step.done("дошёл") : this.aim(run);
        }

        @Override
        public Step tick(Run run) {
            BoryaEntity who = run.who;
            if (!focus.removed() && focus.player.isAlive()) {
                Gaze.eye3(who, focus.player);
                if (this.close(run)) {
                    this.stop(run);
                    return Step.done("дошёл");
                }

                if (!this.mine(who)) {
                    Gaze.release2(who, focus.player);
                    return Step.done(who.distanceTo(focus.player) <= this.outer + 1.0 ? "дошёл" : "не дошёл");
                }

                if (++this.walked > 1200) {
                    this.stop(run);
                    return Step.done("не дошёл");
                }

                if (Words.age(who) >= this.nextCheck) {
                    this.nextCheck = Words.age(who) + 10;
                    if (focus.movement() > this.reaim * this.reaim) {
                        return this.aim(run);
                    }
                }

                return Step.RUNNING;
            } else {
                this.stop(run);
                return Step.done("не дошёл");
            }
        }

        @Override
        public void stop(Run run) {
            if (this.mine(run.who)) {
                run.who.stop();
            }

            Gaze.release2(run.who, focus.player);
        }

        @Override
        public String doing() {
            return "идёт к игроку";
        }

        @Override
        public boolean gazes() {
            return true;
        }

        private boolean close(Run run) {
            return run.who.distanceTo(focus.player) <= this.close;
        }

        private boolean mine(BoryaEntity who) {
            return this.trip >= 0 && who.trip() == this.trip;
        }

        private Step aim(Run run) {
            BoryaEntity who = run.who;
            if (!focus.find(who, inner, outer)) {
                this.stop(run);
                return Step.done("не дошёл");
            } else {
                focus.send(who);
                focus.track();
                this.trip = who.trip();
                this.nextCheck = Words.age(who) + 10;
                return Step.RUNNING;
            }
        }
    }
}
