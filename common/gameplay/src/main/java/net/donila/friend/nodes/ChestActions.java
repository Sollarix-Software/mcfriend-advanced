package net.donila.friend.nodes;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.place.Book;
import net.donila.friend.task.Gaze;

abstract class ChestActions {
    static final String FULL = "полон";
    static final String UNREACHABLE = "не подойти";
    static final double REACH = 3.5;
    static final int INNER = 1;
    static final int OUTER = 2;
    static final int DOWN = 3;
    static final int UP = 3;
    static final int GIVE_UP = 1200;
    static final int BEFORE = 12;
    static final int AFTER = 8;
    static final int SLOT_PAUSE = 6;

    private static boolean approach(Run run, ChestWords.Target target) {
        double closest = Double.MAX_VALUE;
        target.best = null;
        for (int dx = -OUTER; dx <= OUTER; dx++) {
            for (int dz = -OUTER; dz <= OUTER; dz++) {
                int flat = dx * dx + dz * dz;
                if (flat < INNER * INNER || flat > OUTER * OUTER) continue;
                for (int dy = -DOWN; dy <= UP; dy++) {
                    double distance = target.probe(run, dx, dy, dz);
                    if (distance < closest) {
                        closest = distance;
                        target.best = target.spot;
                    }
                }
            }
        }
        return target.best != null;
    }

    static final class Near implements Question {
        private final double within;

        Near(double within) {
            this.within = within;
        }

        @Override
        public String ask(Run run) {
            if (run.chest != null) {
                return "да";
            }

            Book book = Book.of(run.level);
            long now = Words.time(run);
            run.chest = book.nearestOwn(
                ChestWords.origin(run.who),
                this.within,
                where -> !book.found(where, "полон", now) && !book.found(where, "не подойти", now) && Box.at(run.level, run.who.home().home(), where) != null
            );
            return run.chest != null ? "да" : "нет";
        }
    }

    static final class Put implements Action {
        private final ChestWords.Filter filter;
        private Phase phase = Phase.OPEN;

        private int waited;
        private boolean lifted;
        private boolean over;

        Put(ChestWords.Filter filter) {
            this.filter = filter;
        }

        @Override
        public Step start(Run run) {
            filter.chest = run.chest;
            this.waited = 0;
            this.over = false;
            this.phase = Phase.OPEN;
            if (filter.chest == null) {
                return Step.DONE;
            }

            Box.open(run.level, filter.chest);
            this.lifted = true;
            return Step.RUNNING;
        }

        @Override
        public Step tick(Run run) {
            if (this.over) {
                this.over = false;
                return Step.DONE;
            }

            BoryaEntity who = run.who;
            switch (this.phase) {
                case OPEN:
                    Gaze.eye3(who, ChestWords.centre(filter.chest));
                    if (++this.waited >= BEFORE) {
                        this.phase = Phase.PUT;
                    }
                    break;
                case PUT:
                    Gaze.eye3(who, ChestWords.centre(filter.chest));
                    filter.box = Box.at(run.level, who.home().home(), filter.chest);
                    if (filter.box == null) {
                        this.shut(run);
                        this.finish(run);
                    } else if (++this.waited >= SLOT_PAUSE) {
                        this.waited = 0;
                        int put = Box.moveOne(who.bag(), filter.box, filter.rule);
                        if (put > 0) {
                            ChestWords.swing(who);
                            McFriend.LOGGER.info("Боря: убрал {} в сундук {}", put, PositionText.format(filter.chest));
                            if (Box.has(who.bag(), filter.rule)) {
                                break;
                            }
                        } else {
                            McFriend.LOGGER.info("Боря: сундук {} полон", PositionText.format(filter.chest));
                            Book.of(run.level).looked(filter.chest, java.util.Collections.singleton("полон"), Words.time(run));
                        }

                        this.waited = 0;
                        this.phase = Phase.CLOSE;
                    }
                    break;
                case CLOSE:
                    Gaze.eye3(who, ChestWords.centre(filter.chest));
                    if (++this.waited >= AFTER) {
                        this.shut(run);
                        this.finish(run);
                    }
            }

            return Step.RUNNING;
        }

        @Override
        public void stop(Run run) {
            if (run.level != null) {
                this.shut(run);
            }

            if (filter.chest != null) {
                Gaze.release2(run.who, ChestWords.centre(filter.chest));
            }
        }

        @Override
        public String doing() {
            return this.phase.said;
        }

        @Override
        public boolean gazes() {
            return true;
        }

        private void finish(Run run) {
            if (filter.chest != null) {
                Gaze.release2(run.who, ChestWords.centre(filter.chest));
            }

            run.chest = null;
            this.over = true;
        }

        private void shut(Run run) {
            if (this.lifted && filter.chest != null) {
                Box.close(run.level, filter.chest);
                this.lifted = false;
            }
        }

        private enum Phase {
            OPEN("открывает"),
            PUT("складывает"),
            CLOSE("закрывает");

            final String said;

            Phase(String said) {
                this.said = said;
            }
        }
    }

    static final class Walk implements Action {
        private int trip = -1;
        private int walked;
        private boolean failed;
        private final ChestWords.Target target = new ChestWords.Target();

        @Override
        public Step start(Run run) {
            this.trip = -1;
            this.walked = 0;
            this.failed = false;
            return this.go(run);
        }

        @Override
        public Step tick(Run run) {
            return this.go(run);
        }

        @Override
        public void stop(Run run) {
            if (this.mine(run.who)) {
                run.who.stop();
            }

            Gaze.release2(run.who, target.gaze);
        }

        @Override
        public String doing() {
            return "идёт к сундуку";
        }

        @Override
        public boolean gazes() {
            return true;
        }

        private boolean mine(BoryaEntity who) {
            return this.trip >= 0 && who.trip() == this.trip;
        }

        private Step go(Run run) {
            if (this.failed) {
                this.failed = false;
                Gaze.release2(run.who, target.gaze);
                return Step.done("не дошёл");
            }

            target.chest = run.chest;
            BoryaEntity who = run.who;
            if (target.chest == null) {
                Gaze.release2(who, target.gaze);
                return Step.done("не дошёл");
            }

            Gaze.eye3(who, ChestWords.centre(target.chest));
            target.gaze = who.eyes().point();
            boolean close = target.distance(who) <= REACH * REACH;
            if (close && target.visible(run)) {
                if (this.mine(who)) {
                    who.stop();
                }

                return Step.done("дошёл");
            } else if (this.mine(who)) {
                if (++this.walked <= GIVE_UP) {
                    return Step.RUNNING;
                }

                McFriend.LOGGER.info("Боря: до сундука в {} не дойти", PositionText.format(target.chest));
                this.skip(run);
                return Step.RUNNING;
            } else {
                if (!approach(run, target)) {
                    McFriend.LOGGER.info("Боря: к сундуку в {} не подойти так, чтобы достать", PositionText.format(target.chest));
                    this.skip(run);
                    return Step.RUNNING;
                } else {
                    target.send(who);
                    this.trip = who.trip();
                    this.walked = 0;
                    return Step.RUNNING;
                }
            }
        }

        private void skip(Run run) {
            Book.of(run.level).looked(target.chest, java.util.Collections.singleton("не подойти"), Words.time(run));
            run.chest = null;
            this.failed = true;
        }
    }
}
