package net.donila.friend.home;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;

/** The primary base, short-lived camp and history share one decision process on every version. */
public abstract class HomeState<P> {
    HomeMemory.Home home;
    HomeMemory.Home wait2;
    HomeMemory.Home temporaryHome;
    P awaitingCamp;
    int campEmpty;
    final List<HomeMemory.OldHome> old = new ArrayList<>();
    boolean manual;
    int tick2;
    double boryaX;
    double boryaZ;
    boolean hasPosition;
    HomeMemory.Question question = HomeMemory.Question.NO;
    HomeMemory.Home candidate;
    long questionUntil = -1L;
    double askedX = Double.NaN;
    double askedZ = Double.NaN;
    long nostalgiaUntil = -1L;
    static final double OTHER_BEHIND = 0.5;
    static final int NIGHTS_IN_A_ROW = 2;
    static final long NOT_WAS = 72000L;
    static final double WAS_BY = 16.0;
    static final double CAMP_RADIUS = 96.0;
    static final double CAMP_DISTANCE_FROM_HOME = 80.0;
    static final double OLD_HOME_RADIUS = 20.0;
    static final float CAMP_HALF_WIDTH = 14.0F;
    static final int MAX_OLD_HOMES = 8;
    static final String[] OLD_HOME_LINES = new String[]{
        "О, наш старый дом…",
        "Помнишь, как мы тут жили?",
        "Зашли проведать старый дом?",
        "Старая база. Сколько тут всего было…"
    };
    int nights;
    double otherX;
    double otherZ;
    long day = -1L;

    public HomeMemory.Home home() {
        if (this.temporaryHome != null) {
            if (this.home == null) {
                return this.temporaryHome;
            }
            if (this.hasPosition) {
                double campDistance = Math.hypot(this.boryaX - this.temporaryHome.x(), this.boryaZ - this.temporaryHome.z());
                double homeDistance = Math.hypot(this.boryaX - this.home.x(), this.boryaZ - this.home.z());
                if (campDistance <= CAMP_RADIUS && campDistance < homeDistance) {
                    return this.temporaryHome;
                }
            }
        }
        return this.home;
    }

    /** Changes in governance must not move the base or transfer a camp. */
    public void bindManager(java.util.UUID manager) {
        home = managed(home, manager);
        temporaryHome = managed(temporaryHome, manager);
    }

    private static HomeMemory.Home managed(HomeMemory.Home current, java.util.UUID manager) {
        if (current == null || manager == null || manager.equals(current.whose())) return current;
        return new HomeMemory.Home(current.x(), current.z(), current.lower(), current.top(),
            current.cornerX(), current.cornerZ(), current.tier(), current.chance(), current.spendsNight(),
            current.with(), manager);
    }

    public HomeMemory.Home primaryHome() {
        return this.home;
    }

    public HomeMemory.Home temporaryHome() {
        return this.temporaryHome;
    }

    public List<HomeMemory.OldHome> old() {
        return this.old;
    }

    public boolean manual() {
        return this.manual;
    }

    public HomeMemory.Question question(long now2) {
        if (this.question != HomeMemory.Question.NO && now2 >= this.questionUntil) {
            this.question = HomeMemory.Question.NO;
            this.candidate = null;
        }
        return this.question;
    }

    public void answerQuestion(BoryaEntity who, boolean isHome, long now2) {
        HomeMemory.Question type = this.question(now2);
        HomeMemory.Home place3 = this.candidate;
        this.question = HomeMemory.Question.NO;
        this.candidate = null;
        this.questionUntil = -1L;
        if (type == HomeMemory.Question.NO || place3 == null) {
            return;
        }

        if (isHome) {
            HomeMemory.Home asPrimary = new HomeMemory.Home(
                place3.x(),
                place3.z(),
                place3.lower(),
                place3.top(),
                place3.cornerX(),
                place3.cornerZ(),
                HomeGuess.Tier.HOME,
                1.0,
                place3.spendsNight(),
                place3.with(),
                place3.whose()
            );
            this.assignManually(who, asPrimary, now2);
            if (type == HomeMemory.Question.MOVE_HOUSE) {
                who.bubble().say2("Понял, переезжаем! Старый дом вычеркнул, теперь живём тут.");
            } else {
                who.bubble().say2("Как так? Ни стен, ни крыши... Но раз насовсем — значит наш дом!");
            }
        } else {
            this.temporaryHome = place3;
            who.bubble().say2(
                type == HomeMemory.Question.MOVE_HOUSE
                    ? "Ага, понял. Просто времянка, главный дом не трогаю."
                    : "Ладно, понял. Просто перекантуемся тут."
            );
        }
    }

    public void setDown2(HomeMemory.Home home) {
        this.home = home;
        this.wait2 = null;
        this.manual = false;
    }

    public void assignManually(BoryaEntity who, HomeMemory.Home home, long now2) {
        HomeMemory.Home was = this.home;
        if (was != null && home != null && Math.hypot(was.x() - home.x(), was.z() - home.z()) > 16.0) {
            this.archiveHome(was, now2);
        }
        this.home = home;
        this.wait2 = null;
        this.manual = true;
        this.nights = 0;
        this.question = HomeMemory.Question.NO;
        this.candidate = null;
        if (this.temporaryHome != null && home != null && Math.hypot(this.temporaryHome.x() - home.x(), this.temporaryHome.z() - home.z()) <= 20.0) {
            this.temporaryHome = null;
        }
        this.removeOldHome(home);
        this.written2(who, was, home, now2);
    }

    public void forgets() {
        this.home = null;
        this.wait2 = null;
        this.temporaryHome = null;
        this.awaitingCamp = null;
        this.campEmpty = 0;
        this.old.clear();
        this.manual = false;
        this.nights = 0;
        this.question = HomeMemory.Question.NO;
        this.candidate = null;
    }

    static boolean one(HomeMemory.Home a, HomeMemory.Home b) {
        return a != null && b != null ? a.thereSame(b) && a.tier() == b.tier() : a == b;
    }

    void written2(BoryaEntity who, HomeMemory.Home was, HomeMemory.Home became, long now2) {
        if (became != null) {
            String where = String.format(Locale.ROOT, "%.0f %.0f", became.x(), became.z());
            if (was == null) {
                who.diary()
                    .write(
                        now2,
                        "дом нашёл",
                        became.tier().word2,
                        "",
                        1,
                        "",
                        String.format(Locale.ROOT, "%.0f%%%s, у %s", became.chance() * 100.0, became.spendsNight() ? ", ты тут ночуешь" : "", where)
                    );
            } else if (!was.thereSame(became)) {
                who.diary()
                    .write(
                        now2,
                        "дом переезд",
                        became.tier().word2,
                        "",
                        1,
                        "",
                        String.format(Locale.ROOT, "%.0f%%%s, у %s", became.chance() * 100.0, became.spendsNight() ? ", ты тут ночуешь" : "", where)
                    );
            } else {
                who.diary()
                    .write(
                        now2,
                        "дом ступень",
                        was.tier().word2 + " → " + became.tier().word2,
                        "",
                        1,
                        "",
                        String.format(Locale.ROOT, "%.0f%%, у %s", became.chance() * 100.0, where)
                    );
            }
        }
    }

    public static float[] toFloats(double[] a) {
        float[] b = new float[a.length];

        for (int i = 0; i < a.length; i++) {
            b[i] = (float)a[i];
        }

        return b;
    }

    static int[] bit(float[] a) {
        int[] b = new int[a.length];

        for (int i = 0; i < a.length; i++) {
            b[i] = Float.floatToIntBits(a[i]);
        }

        return b;
    }

    static float[] numbers(int[] b) {
        float[] a = new float[b.length];

        for (int i = 0; i < b.length; i++) {
            a[i] = Float.intBitsToFloat(b[i]);
        }

        return a;
    }

    void archiveHome(HomeMemory.Home former, long now2) {
        if (former == null) {
            return;
        }
        this.removeOldHome(former);
        this.old.add(new HomeMemory.OldHome(former.x(), former.z(), now2));
        while (this.old.size() > MAX_OLD_HOMES) {
            this.old.remove(0);
        }
    }

    void removeOldHome(HomeMemory.Home place3) {
        if (place3 != null) {
            this.old.removeIf(st -> Math.hypot(st.x() - place3.x(), st.z() - place3.z()) <= OLD_HOME_RADIUS);
        }
    }

    boolean inOldHome(double x, double z) {
        for (HomeMemory.OldHome st : this.old) {
            if (Math.hypot(st.x() - x, st.z() - z) <= OLD_HOME_RADIUS) {
                return true;
            }
        }
        return false;
    }

    boolean inOldHome(HomeGuess.Score o) {
        double cx = 0.0;
        double cz = 0.0;
        int n = o.zones().x().length;
        if (n == 0) {
            return false;
        }
        for (int i = 0; i < n; i++) {
            cx += o.zones().x()[i] / n;
            cz += o.zones().z()[i] / n;
        }
        return this.inOldHome(cx, cz);
    }

    boolean thatOne(HomeMemory.Home home, HomeGuess.Score o) {
        if (home == null) {
            return false;
        }

        if (HomeGuess.inside(o.zones(), home.x(), home.z())) {
            return true;
        }

        double cx = 0.0;
        double cz = 0.0;
        int n = o.zones().x().length;

        for (int i = 0; i < n; i++) {
            cx += o.zones().x()[i] / n;
            cz += o.zones().z()[i] / n;
        }

        return Math.hypot(cx - home.x(), cz - home.z()) <= 3.0;
    }

    void checkRelocation(BoryaEntity who, java.util.function.Function<HomeGuess.Score, HomeMemory.Home> describe, List<HomeGuess.Score> nearby, long now2) {
        if (this.home == null || this.question(now2) != HomeMemory.Question.NO) {
            return;
        }
        for (HomeGuess.Score o : nearby) {
            if (!o.exists(HomeGuess.Clue.BOX) || o.tier().ordinal() < HomeGuess.Tier.ALMOST_HOME.ordinal()) {
                continue;
            }
            if (this.thatOne(this.home, o)) {
                continue;
            }
            HomeMemory.Home newName = describe.apply(o);
            if (Math.hypot(newName.x() - this.home.x(), newName.z() - this.home.z()) <= 32.0) {
                continue;
            }
            boolean seriously = o.exists(HomeGuess.Clue.SPENDS_NIGHT) || this.nights >= 2;
            if (!seriously) {
                continue;
            }
            if (!Double.isNaN(this.askedX) && Math.hypot(newName.x() - this.askedX, newName.z() - this.askedZ) <= 20.0) {
                continue;
            }
            this.question = HomeMemory.Question.MOVE_HOUSE;
            this.candidate = newName;
            this.questionUntil = now2 + 1200L;
            this.askedX = newName.x();
            this.askedZ = newName.z();
            who.bubble().say2("Ого, мы переезжаем? Или это просто времянка?");
            return;
        }
    }
}
