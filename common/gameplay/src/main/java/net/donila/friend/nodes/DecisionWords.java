package net.donila.friend.nodes;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.donila.friend.diary.Diary;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.donila.friend.talk.TalkAction;

/** Version-independent decision tree operators. Words supplies access to the world and inventory. */
public abstract class DecisionWords {
    DecisionWords() {}

    static final String YES = "да";
    static final String NO = "нет";
    static final int COSTLY_EVERY = 20;
    private static final Set<String> METERS = Set.of("сытость", "отношения", "желание внимания");
    static final double FAR = 64.0;
    static final int LOOK_GIVING = 30;
    private static final Set<String> EVENTS = Set.of("игрок дал");
    static final int FULL = 20;

    static boolean modestPortion(String value, boolean gift) {
        String portion = gift ? (value == null ? "" : value.trim()) : value;
        if ("скромное".equals(portion) || (gift && portion.isEmpty())) return true;
        if ("сытное".equals(portion)) return false;
        throw new IllegalArgumentException((gift ? "отдавать" : "есть")
            + " можно «скромное» или «сытное», а не «" + value + "»");
    }

    static String giftMode(String how) {
        String mode = how == null ? "" : how.trim();
        if ("число".equals(mode) || "сколько не хватает".equals(mode) || "половину своего".equals(mode)) return mode;
        throw new IllegalArgumentException("отдавать можно «число», «сколько не хватает» или «половину своего», а не «" + how + "»");
    }

    static int giftCount(String mode, int count, java.util.function.IntSupplier deficit,
                         java.util.function.IntSupplier total) {
        if ("сколько не хватает".equals(mode)) return deficit.getAsInt();
        if ("половину своего".equals(mode)) return Math.max(1, total.getAsInt() / 2);
        return count;
    }

    static String yes(boolean answer) {
        return answer ? "да" : "нет";
    }

    private static String meter(String name) {
        if (!METERS.contains(name)) {
            throw new IllegalArgumentException("показателя «" + name + "» у Бори нет");
        } else {
            return name;
        }
    }

    private static Meter reading(Run run, String name) {
        if (Meters.RELATIONS.equals(name)) {
            java.util.UUID player = run.participant();
            if (player != null) return run.who.relations().trust(player);
        }
        return run.who.meters().get(name);
    }

    public static Question meterBelow(String meter, double number) {
        String name = meter(meter);
        return run -> yes(reading(run, name).value() < number);
    }

    public static Question meterAbove(String meter, double number) {
        String name = meter(meter);
        return run -> yes(reading(run, name).value() > number);
    }

    public static Question belt(String meter, double[] edges, String... answers) {
        String name = meter(meter);
        if (answers.length != edges.length + 1) {
            throw new IllegalArgumentException("у «" + name + "» поясов " + (edges.length + 1) + ", а ответов " + answers.length);
        } else {
            return run -> {
                Meter m = reading(run, name);
                if (!Arrays.equals(m.edges(), edges)) {
                    throw new IllegalStateException(
                        "границы поясов «"
                            + name
                            + "» у показателя "
                            + Arrays.toString(m.edges())
                            + ", а у этой ноды "
                            + Arrays.toString(edges)
                            + " — собранное из нод протухло, пересобери мод"
                    );
                } else {
                    return answers[m.level()];
                }
            };
        }
    }

    public static Question sumBelow(String first, String second, double number) {
        String a = meter(first);
        String b = meter(second);
        return run -> yes(reading(run, a).value() + reading(run, b).value() < number);
    }

    public static Action changeMeter(String meter, double delta) {
        String name = meter(meter);
        if (Meters.RELATIONS.equals(name)) {
            return instant(run -> {
                // Credit the actual respondent, even if another player has since moved closer.
                if (run.listener == null) return;
                run.who.relations().response(run.listener, delta, !run.gift().isEmpty(), Words.time(run));
            });
        }
        return instant(run -> run.who.meters().get(name).add(delta));
    }

    public static Question switchOn(String name) {
        if (!"ходить за мной".equals(name) && !"брать из моих сундуков".equals(name)) {
            throw new IllegalArgumentException("галочки «" + name + "» у Бори нет");
        } else {
            return run -> yes(run.who.switched(name));
        }
    }

    public static Question playerNear(double blocks) {
        return run -> {
            run.player = Words.nearest(run.who, blocks);
            return yes(run.player != null);
        };
    }

    public static Action goTo(String where) {
        return switch (where) {
            case "сундук" -> new ChestWords.Walk();
            case "игрок" -> new Words.PlayerWalk(4.0);
            default -> throw new IllegalArgumentException("идти к «" + where + "» мод пока не умеет");
        };
    }

    public static Action comeTo(double blocks) {
        return new Words.PlayerWalk(blocks);
    }

    public static Question chestNear(String whose, double blocks) {
        if (!"игрока".equals(whose)) {
            throw new IllegalArgumentException("сундуки «" + whose + "» книжка мест пока не различает");
        } else {
            return new ChestWords.Near(blocks);
        }
    }

    public static Action putIntoChest(String rule) {
        return new ChestWords.Put(new ChestWords.Filter(Rules.of(rule)));
    }

    public static Action waitFor(double seconds, double until) {
        final int from = (int)Math.round(Math.max(0.0, seconds) * 20.0);
        final int to = (int)Math.round(Math.max(0.0, until) * 20.0);
        return new Action() {
            private int waited;
            private int ticks;

            @Override
            public Step start(Run run) {
                this.waited = 0;
                this.ticks = to > from ? from + Words.random(run, to - from + 1) : from;
                return this.ticks <= 0 ? Step.DONE : Step.RUNNING;
            }

            @Override
            public Step tick(Run run) {
                return ++this.waited >= this.ticks ? Step.DONE : Step.RUNNING;
            }

            @Override
            public String doing() {
                return "ждёт";
            }
        };
    }

    public static Question happened(String what, String rule, double minutes) {
        event(what);
        if (minutes < 0.0) {
            throw new IllegalArgumentException("«" + what + "» за " + minutes + " минут — назад журнал не смотрит");
        }

        long within = Math.round(minutes * 60.0 * 20.0);
        if (within > Diary.life(what)) {
            throw new IllegalArgumentException(
                "нода спрашивает про «"
                    + what
                    + "» за "
                    + minutes
                    + " минут, а журнал помнит его "
                    + Diary.life(what) / 1200.0
                    + ". Ответ был бы враньём — укороти вопрос или удлини память события"
            );
        }

        Predicate<Diary.Entry> fits = anything(rule) ? entry -> true : Words.byRule(Rules.of(rule));
        return run -> yes(run.who.diary().happened(Words.time(run), what, within, fits));
    }

    private static String event(String name) {
        if (!EVENTS.contains(name)) {
            throw new IllegalArgumentException("события «" + name + "» мод не записывает. Есть: " + String.join(", ", EVENTS));
        } else {
            return name;
        }
    }

    private static boolean anything(String rule) {
        return rule == null || rule.isBlank() || "что-нибудь".equals(rule);
    }

    public static Action talk(String name, String task, String wait, double seconds, String eye, double look, String... answers) {
        boolean waiting = switch (wait) {
            case "да" -> true;
            case "нет" -> false;
            default -> throw new IllegalArgumentException("ждать ответа — «да» или «нет», а не «" + wait + "»");
        };

        boolean looking = switch (eye == null ? "" : eye.trim()) {
            case "да", "" -> true;
            case "нет" -> false;
            default -> throw new IllegalArgumentException("зрительный контакт — «да» или «нет», а не «" + eye + "»");
        };
        if (name.isBlank()) {
            throw new IllegalArgumentException("у разговора нет имени — не понять, куда писать промт");
        }

        int held = look > 0.0 ? (int)Math.round(look * 20.0) : 0;
        return new TalkAction(name.trim(), task, Arrays.asList(answers), waiting, (int)Math.round(seconds), looking, held);
    }

    public static Question flagSet(String name) {
        return run -> yes(run.who.notes().flag(name));
    }

    public static Action setFlag(String name) {
        return instant(run -> run.who.notes().flag(name, true));
    }

    public static Action clearFlag(String name) {
        return instant(run -> run.who.notes().flag(name, false));
    }

    public static Question markSet(String name) {
        return run -> yes(run.who.notes().mark(name, Words.time(run)));
    }

    public static Action setMark(String name, double seconds) {
        return instant(run -> run.who.notes().mark(name, seconds, Words.time(run)));
    }

    public static Question counterReached(String name, double number) {
        return run -> yes(run.who.notes().count(name) >= number);
    }

    public static Action countUp(String name) {
        return instant(run -> run.who.notes().bump(name));
    }

    public static Action resetCounters() {
        return instant(run -> run.who.notes().resetAll());
    }

    static Action instant(Consumer<Run> what) {
        return new Action() {
            @Override
            public Step start(Run run) {
                what.accept(run);
                return Step.DONE;
            }

            @Override
            public Step tick(Run run) {
                return Step.DONE;
            }
        };
    }
}
