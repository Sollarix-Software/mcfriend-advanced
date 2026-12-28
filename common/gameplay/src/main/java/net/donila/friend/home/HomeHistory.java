package net.donila.friend.home;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

public abstract class HomeHistory<W, P, U extends P, B> {
    abstract long time(BoryaEntity who);
    abstract boolean by(Zones.Zone zone, P player);
    abstract List<HomeEvents.Thing> inspect(BoryaEntity who, Awaits request);
    abstract Lines.Phrase choose(BoryaEntity who, Awaits request, boolean village);

    private Lines.Phrase phrase(BoryaEntity who, Awaits request) {
        Place place = request.place3();
        if (place.ready == null || place.readyEntry != request.entry()) {
            boolean village = request.entry() == HomeEvents.Entry.BEGAN && request.mark2().contains(OWN_IN_VILLAGE);
            place.ready = choose(who, request, village);
            place.readyEntry = request.entry();
        }
        return place.ready;
    }

    static boolean nearZone(Zones.Zone zone, double x, double y, double z) {
        return y >= zone.lower() - BY_BUILDING && y <= zone.top() + BY_BUILDING
            && HomeGuess.nearby(zone, x, z, BY_BUILDING);
    }

    final boolean withinHome(double x, double y, double z) {
        if (wait2 == null) return false;
        Zones.Zone zone = wait2.zones();
        return y >= zone.lower() - 1 && y <= zone.top() + 1 && HomeGuess.inside(zone, x, z);
    }

    static Set<String> villageMarks(Structures.Building building, java.util.function.BooleanSupplier nearby) {
        Set<String> marks = new LinkedHashSet<>();
        if (building != null && building.mark2().contains("деревня") || nearby.getAsBoolean()) {
            marks.add(OWN_IN_VILLAGE);
        }
        return marks;
    }

    abstract List<B> fresh(W world, BoryaEntity who, int radius, long since);
    abstract String furnishing(W world, B pos);
    abstract Structures.Building building(W world, B pos);
    abstract Structures.Building buildingAt(W world, HomeGuess.Score score);
    abstract Set<String> own(W world, HomeGuess.Score score);
    abstract boolean inside(HomeGuess.Score score, B pos);

    public static final String SETTLES = "дом обустраивает";
    public static final String ALMOST_HOME = "дом почти";
    public static final String BECAME_HOME = "дом стал";
    public static final int FAR_BORYA = 32;
    public static final long WINDOW = 2400L;
    public static final int NEED_BLOCK = 20;
    public static final double THRESHOLD_THING = 0.35;
    public static final double THRESHOLD_ALMOST = 0.65;
    public static final long AFTER_PREVIOUS = 6000L;
    public static final long DEFERRED = 1200L;
    public static final long BREAK_TIME = 12000L;
    private static final double THAT_ONE_SAME = 4.0;
    public static final int BY_BUILDING = 3;
    private final List<HomeEvents.Place> place2 = new ArrayList<>();
    private final List<double[]> higher = new ArrayList<>();
    private final List<double[]> home = new ArrayList<>();
    private long last = -4611686018427387904L;
    HomeEvents.Awaits wait2;
    private HomeEvents.Entry entry;
    private HomeEvents.Manner was;
    private Set<String> mark2 = Collections.emptySet();
    private String last2;
    private HomeEvents.Said sounded;
    static final String OWN_IN_VILLAGE = "свой в деревне";
    static final int BY_VILLAGE = 16;

    public HomeEvents.Manner was() {
        return this.was;
    }

    public HomeEvents.Entry entry() {
        return this.entry;
    }

    public Set<String> mark2() {
        return this.mark2;
    }

    public boolean wait2() {
        return this.wait2 != null;
    }

    public boolean youAtBuilding(P you) {
        return this.wait2 != null && you != null && by(this.wait2.zones(), you);
    }

    public Zones.Zone zones() {
        return this.wait2 == null ? null : this.wait2.zones();
    }

    public boolean deferred(long now2) {
        return this.wait2 != null && now2 - this.wait2.place3().deferred2 < DEFERRED;
    }

    public void deferred3(long now2) {
        if (this.wait2 != null) {
            this.wait2.place3().deferred2 = now2;
        }
    }

    public HomeEvents.Said atReady(BoryaEntity who) {
        if (this.wait2 == null) {
            return null;
        }

        HomeEvents.Awaits emph = this.wait2;
        Lines.Phrase phrase = phrase(who, emph);
        List<HomeEvents.Thing> thing = phrase.onPrepThing() ? inspect(who, emph) : Collections.emptyList();
        return new HomeEvents.Said(phrase, thing, emph.place3(), emph.entry());
    }

    public String ready() {
        return this.wait2 != null && this.wait2.place3().ready != null && this.wait2.place3().readyEntry == this.wait2.entry()
            ? this.wait2.place3().ready.text()
            : null;
    }

    public String saidLast() {
        return this.last2;
    }

    public void say(HomeEvents.Said said) {
        this.sounded = said;
    }

    public void finishedSaying() {
        this.sounded = null;
    }

    public void reset2() {
        this.last = -4611686018427387904L;
        this.place2.clear();
        this.higher.clear();
        this.home.clear();
        this.wait2 = null;
        this.entry = null;
        this.was = null;
        this.mark2 = Collections.emptySet();
        this.last2 = null;
        this.sounded = null;
    }

    final void checkHome(BoryaEntity who, U player, W world3, List<HomeGuess.Score> nearby, long now2) {
        List<double[]> past = new ArrayList<>(this.higher);
        List<double[]> wereHome = new ArrayList<>(this.home);
        this.higher.clear();
        this.home.clear();

        for (HomeGuess.Score o : nearby) {
            if (!usable(o)) {
                continue;
            }

            if (o.chance() >= THRESHOLD_ALMOST) {
                this.higher.add(middle(o));
            }

            if (this.tier(o) == HomeGuess.Tier.HOME) {
                this.home.add(middle(o));
            }
        }

        if (!this.entryFirst(who, world3, nearby, now2)) {
            this.entrySecond(who, world3, nearby, past, now2);
            this.entryThird(who, world3, nearby, wereHome, now2);
        }

        this.inQueue(world3, player, nearby, now2);
    }

    public static boolean built(int fresh, int cells) { return fresh >= NEED_BLOCK && fresh * 2 >= cells; }

    private boolean entryFirst(BoryaEntity who, W world3, List<HomeGuess.Score> nearby, long now2) {
        if (now2 - this.last < BREAK_TIME) {
            return false;
        }
        List<B> fresh = fresh(world3, who, FAR_BORYA, now2 - WINDOW);
        if (fresh.isEmpty()) {
            return false;
        }
        for (B p : fresh) {
            Manner how;
            HomeGuess.Score o;
            String state = furnishing(world3, p);
            if (state == null || (o = zones(nearby, p)) == null || !o.exists(HomeGuess.Clue.BOX) || o.chance() < THRESHOLD_THING || o.features().nature() < 0.5f || this.place3(o) != null || otherHome(who, o)) continue;
            float foreign = o.features().foreign();
            float nature = o.features().nature() - foreign;
            Structures.Building building2 = building(world3, p);
            LinkedHashSet<String> mark2 = new LinkedHashSet<String>();
            if (building2 != null) {
                how = Manner.FOREIGN;
                mark2.addAll(building2.mark2());
            } else if (nature >= 0.5f) {
                how = Manner.CAVE;
            } else {
                if (!(foreign >= 0.5f)) continue;
                how = Manner.FOREIGN;
                mark2.add("чужая постройка");
            }
            this.event(who, o, how, mark2, now2, String.format(Locale.ROOT, "поставил %s%s; стены: природа %.0f%%, чужое %.0f%%", state, building2 == null || building2.parts2().isEmpty() ? "" : "; часть " + building2.parts2(), Float.valueOf(nature * 100.0f), Float.valueOf(foreign * 100.0f)));
            return true;
        }
        for (HomeGuess.Score o : nearby) {
            if (!usable(o) || this.place3(o) != null || otherHome(who, o)) continue;
            int fresh2 = 0;
            for (B p : fresh) {
                if (!inside(o, p)) continue;
                ++fresh2;
            }
            if (!built(fresh2, o.zones().cell2())) continue;
            this.event(who, o, Manner.BUILDING, own(world3, o), now2, String.format(Locale.ROOT, "%d свежих из %d", fresh2, o.zones().cell2()));
            return true;
        }
        return false;
    }

    private void entrySecond(BoryaEntity who, W world3, List<HomeGuess.Score> nearby, List<double[]> past, long now2) {
        for (HomeGuess.Score o : nearby) {
            if (usable(o) && !(o.chance() < THRESHOLD_ALMOST) && hold(past, o) && !otherHome(who, o)) {
                HomeEvents.Place m = this.place3(o);
                if (m == null) {
                    if (now2 - this.last < BREAK_TIME) {
                        continue;
                    }

                    Set<String> building2 = new LinkedHashSet<>();
                    HomeEvents.Manner how = howArranged(world3, o, building2);
                    m = this.event(
                        who, o, how, building2, now2, String.format(Locale.ROOT, "место уже %.0f%%, а пункт 1 про него не звучал", o.chance() * 100.0)
                    );
                }

                if (!m.placed[HomeEvents.Entry.ALMOST.ordinal()]) {
                    m.placed[HomeEvents.Entry.ALMOST.ordinal()] = true;
                    Set<String> mark2 = new LinkedHashSet<>(m.mark2);
                    mark2.add(o.tier().word2);
                    this.mark2 = Collections.unmodifiableSet(mark2);
                    who.diary()
                        .write(
                            now2,
                            "дом почти",
                            String.join(", ", mark2),
                            "",
                            1,
                            "",
                            String.format(Locale.ROOT, "%.0f%%, у %.0f %.0f", o.chance() * 100.0, m.x, m.z)
                        );
                    return;
                }
            }
        }
    }

    private void entryThird(BoryaEntity who, W world3, List<HomeGuess.Score> nearby, List<double[]> wereHome, long now2) {
        for (HomeGuess.Score o : nearby) {
            if (usable(o) && hold(this.home, o) && hold(wereHome, o) && !otherHome(who, o)) {
                HomeEvents.Place m = this.place3(o);
                if (m == null) {
                    if (now2 - this.last < BREAK_TIME) {
                        continue;
                    }

                    Set<String> building2 = new LinkedHashSet<>();
                    HomeEvents.Manner how = howArranged(world3, o, building2);
                    m = this.event(
                        who,
                        o,
                        how,
                        building2,
                        now2,
                        String.format(Locale.ROOT, "место уже дом, %.0f%%, а пункт 1 про него не звучал", o.chance() * 100.0)
                    );
                }

                if (!m.placed[HomeEvents.Entry.HOME.ordinal()]) {
                    Set<String> mark2 = new LinkedHashSet<>(m.mark2);
                    mark2.add(o.tier().word2);
                    String where = String.format(Locale.ROOT, "%.0f%%, у %.0f %.0f", o.chance() * 100.0, m.x, m.z);
                    if (!m.placed[HomeEvents.Entry.ALMOST.ordinal()]) {
                        m.placed[HomeEvents.Entry.ALMOST.ordinal()] = true;
                        who.diary().write(now2, "дом почти", String.join(", ", mark2), "", 1, "", where + ", вместе с пунктом 3");
                    }

                    m.placed[HomeEvents.Entry.HOME.ordinal()] = true;
                    this.mark2 = Collections.unmodifiableSet(mark2);
                    who.diary().write(now2, "дом стал", String.join(", ", mark2), "", 1, "", where);
                    return;
                }
            }
        }
    }

    private HomeGuess.Tier tier(HomeGuess.Score o) {
        HomeEvents.Place m = this.place3(o);
        if (m == null) {
            return o.tier();
        }

        m.tier = HomeGuess.tier(o.chance(), m.tier);
        return m.tier;
    }

    private static boolean hold(List<double[]> past, HomeGuess.Score o) {
        double[] with = middle(o);

        for (double[] was : past) {
            if (Math.hypot(was[0] - with[0], was[1] - with[1]) <= 4.0 || HomeGuess.inside(o.zones(), was[0], was[1])) {
                return true;
            }
        }

        return false;
    }

    private HomeEvents.Manner howArranged(W world3, HomeGuess.Score o, Set<String> building2) {
        Structures.Building games = buildingAt(world3, o);
        if (games != null) {
            if (o.features().nature() < 0.5F) {
                building2.addAll(own(world3, o));
                return HomeEvents.Manner.BUILDING;
            } else {
                building2.addAll(games.mark2());
                return HomeEvents.Manner.FOREIGN;
            }
        } else {
            float foreign = o.features().foreign();
            if (o.features().nature() - foreign >= 0.5F) {
                return HomeEvents.Manner.CAVE;
            } else if (foreign >= 0.5F) {
                building2.add("чужая постройка");
                return HomeEvents.Manner.FOREIGN;
            } else {
                return HomeEvents.Manner.BUILDING;
            }
        }
    }

    private void inQueue(W world3, U player, List<HomeGuess.Score> nearby, long now2) {
        HomeGuess.Score choice = null;
        HomeEvents.Place place3 = null;
        HomeEvents.Entry which2 = null;
        boolean thereYou = false;

        for (HomeGuess.Score o : nearby) {
            if (!usable(o)) {
                continue;
            }

            HomeEvents.Place m = this.place3(o);
            HomeEvents.Entry p = m == null ? null : m.next(now2);
            if (p != null) {
                boolean you = by(o.zones(), player);
                if (choice == null || you && !thereYou) {
                    choice = o;
                    place3 = m;
                    which2 = p;
                    thereYou = you;
                }
            }
        }

        if (choice != null) {
            if (this.wait2 == null || this.wait2.place3() == place3 || thereYou && !this.youAtBuilding(player)) {
                Set<String> mark2 = new LinkedHashSet<>(place3.mark2);
                if (place3.mark2.contains(HomeEvents.Manner.FOREIGN.word2) && choice.features().nature() < 0.5F) {
                    mark2 = new LinkedHashSet<>();
                    mark2.add(HomeEvents.Manner.BUILDING.word2);
                    mark2.addAll(own(world3, choice));
                }

                mark2.add(choice.tier().word2);
                this.wait2 = new HomeEvents.Awaits(which2, Collections.unmodifiableSet(mark2), choice.zones(), place3);
                this.entry = which2;
            }
        }
    }

    public HomeEvents.Said sayYouDat(BoryaEntity who, Object whose) {
        if (this.wait2 == null) {
            return null;
        }

        HomeEvents.Awaits emph = this.wait2;
        this.wait2 = null;
        emph.place3().willSay[emph.entry().ordinal()] = time(who);
        Lines.Phrase phrase = phrase(who, emph);
        emph.place3().ready = null;
        emph.place3().readyEntry = null;
        List<HomeEvents.Thing> thing = phrase.onPrepThing() ? inspect(who, emph) : Collections.emptyList();
        McFriend.LOGGER
            .info(
                "Боря: дом — {}{} — {}{}",
                new Object[]{
                    String.join(", ", emph.mark2()),
                    emph.entry() == HomeEvents.Entry.ALMOST ? " (почти дом)" : (emph.entry() == HomeEvents.Entry.HOME ? " (стало домом)" : ""),
                    phrase.piece2().isEmpty() ? "реплики нет, молчит" : "«" + phrase.text() + "»",
                    phrase.onPrepThing() ? "; новых вещей " + thing.size() : ""
                }
            );
        who.bubble().sayWithFaceSkin(phrase, whose);
        this.last2 = phrase.text();
        return new HomeEvents.Said(phrase, thing, emph.place3(), emph.entry());
    }

    private HomeEvents.Place event(BoryaEntity who, HomeGuess.Score o, HomeEvents.Manner how, Set<String> building2, long now2, String whySo) {
        Set<String> own = new LinkedHashSet<>();
        own.add(how.word2);
        own.addAll(building2);
        Set<String> mark2 = new LinkedHashSet<>(own);
        mark2.add(o.tier().word2);
        double[] middle = middle(o);
        HomeEvents.Place m = new HomeEvents.Place(middle[0], middle[1], Collections.unmodifiableSet(own));
        m.placed[HomeEvents.Entry.BEGAN.ordinal()] = true;
        m.tier = o.tier();
        this.place2.add(m);
        this.last = now2;
        this.was = how;
        this.mark2 = Collections.unmodifiableSet(mark2);
        who.diary()
            .write(
                now2,
                "дом обустраивает",
                String.join(", ", mark2),
                "",
                1,
                "",
                String.format(Locale.ROOT, "%s, у %.0f %.0f", whySo, middle[0], middle[1])
            );
        return m;
    }

    private HomeEvents.Place place3(HomeGuess.Score o) {
        double[] with = middle(o);

        for (HomeEvents.Place m : this.place2) {
            if (Math.hypot(m.x - with[0], m.z - with[1]) <= 4.0 || HomeGuess.inside(o.zones(), m.x, m.z)) {
                return m;
            }
        }

        return null;
    }

    private static boolean otherHome(BoryaEntity who, HomeGuess.Score o) {
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return false;
        }

        double[] with = middle(o);
        return Math.hypot(home.x() - with[0], home.z() - with[1]) > 4.0 && !HomeGuess.inside(o.zones(), home.x(), home.z());
    }

    final void writeHistory(CompanionTag tag) {
        CompanionTag with = new CompanionTag();
        List<CompanionTag> list2 = new ArrayList<>();

        for (HomeEvents.Place m : this.place2) {
            CompanionTag point = new CompanionTag();
            point.putDouble("x", m.x);
            point.putDouble("z", m.z);
            point.putStrings("метки", m.mark2);
            byte[] placed = new byte[m.placed.length];

            for (int i = 0; i < placed.length; i++) {
                placed[i] = (byte)(m.placed[i] ? 1 : 0);
            }

            point.value().putByteArray("положен", placed);
            long[] willSay = (long[])m.willSay.clone();
            if (this.sounded != null && this.sounded.place3 == m) {
                willSay[this.sounded.entry.ordinal()] = -1L;
            }

            point.value().putLongArray("сказан", willSay);
            long[] cell2 = new long[m.inspects.size()];
            int[] sign = new int[cell2.length];
            int k = 0;

            for (java.util.Map.Entry<Long, Integer> o : m.inspects.entrySet()) {
                cell2[k] = o.getKey();
                sign[k] = o.getValue();
                k++;
            }

            point.value().putLongArray("осмотрено", cell2);
            point.putIntArray("знаки", sign);
            point.putLong("отложено", m.deferred2);
            point.value().putByte("ступень", (byte)(m.tier == null ? -1 : m.tier.ordinal()));
            list2.add(point);
        }

        with.putChildren("места", list2);
        with.putLong("последнее", this.last);
        tag.put("СобытияДома", with);
    }

    final void readHistory(CompanionTag tag, long now2) {
        this.place2.clear();
        this.higher.clear();
        this.home.clear();
        this.wait2 = null;
        this.sounded = null;
        this.last = -4611686018427387904L;
        if (tag.contains("СобытияДома")) {
            CompanionTag with = tag.child("СобытияДома");
            for (CompanionTag point : with.children("объявлено")) {
                HomeEvents.Place m = new HomeEvents.Place(point.getDouble("x"), point.getDouble("z"), Collections.emptySet());
                m.placed[HomeEvents.Entry.BEGAN.ordinal()] = true;
                m.willSay[HomeEvents.Entry.BEGAN.ordinal()] = now2;
                this.place2.add(m);
            }

            for (CompanionTag point : with.children("места")) {
                Set<String> own = new LinkedHashSet<>(point.strings("метки"));
                HomeEvents.Place m = new HomeEvents.Place(point.getDouble("x"), point.getDouble("z"), Collections.unmodifiableSet(own));
                if (!point.contains("положен")) {
                    long whenName = point.getLong("первыйДосказан");
                    m.placed[HomeEvents.Entry.BEGAN.ordinal()] = true;
                    m.willSay[HomeEvents.Entry.BEGAN.ordinal()] = whenName < 0L ? -1L : Math.min(whenName, now2);
                    if (point.getBoolean("почти")) {
                        m.placed[HomeEvents.Entry.ALMOST.ordinal()] = true;
                        m.willSay[HomeEvents.Entry.ALMOST.ordinal()] = now2;
                    }
                } else {
                    byte[] placed = HomeEvents.placed(point.value());
                    long[] willSay = HomeEvents.spoken(point.value());

                    for (int k = 0; k < m.placed.length; k++) {
                        m.placed[k] = k < placed.length && placed[k] != 0;
                        m.willSay[k] = k < willSay.length && willSay[k] >= 0L ? Math.min(willSay[k], now2) : -1L;
                    }

                    long[] cell2 = HomeEvents.inspected(point.value());
                    int[] sign = point.getIntArray("знаки");

                    for (int k = 0; k < cell2.length && k < sign.length; k++) {
                        m.inspects.put(cell2[k], sign[k]);
                    }

                    if (point.contains("отложено")) {
                        m.deferred2 = Math.min(point.getLong("отложено"), now2);
                    }

                    int tier = point.contains("ступень") ? HomeEvents.tierIndex(point.value()) : -1;
                    if (tier >= 0 && tier < HomeGuess.Tier.values().length) {
                        m.tier = HomeGuess.Tier.values()[tier];
                    }
                }

                this.place2.add(m);
            }

            if (with.contains("последнее")) {
                this.last = Math.min(with.getLong("последнее"), now2);
            }
        }
    }

    private HomeGuess.Score zones(List<HomeGuess.Score> nearby, B p) {
        for (HomeGuess.Score o : nearby) {
            if (usable(o) && inside(o, p)) {
                return o;
            }
        }

        return null;
    }

    static boolean usable(HomeGuess.Score o) {
        return o != null
            && o.zones() != null
            && o.features() != null
            && o.tier() != null
            && o.zones().x() != null
            && o.zones().z() != null
            && o.zones().x().length > 0
            && o.zones().x().length == o.zones().z().length;
    }

    static double[] middle(HomeGuess.Score o) {
        double cx = 0.0;
        double cz = 0.0;
        int n = o.zones().x().length;

        for (int i = 0; i < n; i++) {
            cx += o.zones().x()[i] / n;
            cz += o.zones().z()[i] / n;
        }

        return new double[]{cx, cz};
    }

    static {
        Diary.category2("дом обустраивает", Diary.Category.IMPRESSIONS);
        Diary.category2("дом почти", Diary.Category.IMPRESSIONS);
        Diary.category2("дом стал", Diary.Category.IMPRESSIONS);
    }

    record Awaits(HomeEvents.Entry entry, Set<String> mark2, Zones.Zone zones, HomeEvents.Place place3) {
    }

    public enum Manner {
        BUILDING("строит сам"),
        CAVE("пещера"),
        FOREIGN("чужой дом");

        public final String word2;

        Manner(String word2) {
            this.word2 = word2;
        }
    }

    static final class Place {
        final double x;
        final double z;
        final Set<String> mark2;
        final boolean[] placed = new boolean[HomeEvents.Entry.values().length];
        final long[] willSay = new long[HomeEvents.Entry.values().length];
        final Map<Long, Integer> inspects = new HashMap<>();
        long deferred2 = -4611686018427387904L;
        HomeGuess.Tier tier;
        Lines.Phrase ready;
        HomeEvents.Entry readyEntry;

        Place(double x, double z, Set<String> mark2) {
            this.x = x;
            this.z = z;
            this.mark2 = mark2;
            Arrays.fill(this.willSay, -1L);
        }

        HomeEvents.Entry next(long now2) {
            for (HomeEvents.Entry p : HomeEvents.Entry.values()) {
                int i = p.ordinal();
                if (!this.placed[i]) {
                    return null;
                }

                if (this.willSay[i] < 0L) {
                    return i > 0 && now2 - this.willSay[i - 1] < AFTER_PREVIOUS ? null : p;
                }
            }

            return null;
        }
    }

    public static final class Said {
        private final Lines.Phrase phrase;
        private final List<HomeEvents.Thing> thing;
        final HomeEvents.Place place3;
        final HomeEvents.Entry entry;

        private Said(Lines.Phrase phrase, List<HomeEvents.Thing> thing, HomeEvents.Place place3, HomeEvents.Entry entry) {
            this.phrase = phrase;
            this.thing = thing;
            this.place3 = place3;
            this.entry = entry;
        }

        public void unsaid(long now2) {
            this.place3.willSay[this.entry.ordinal()] = -1L;
            this.place3.ready = this.phrase;
            this.place3.readyEntry = this.entry;
            this.place3.deferred2 = now2;
        }

        public Lines.Phrase phrase() {
            return this.phrase;
        }

        public List<HomeEvents.Thing> thing() {
            return this.thing;
        }

        public void inspects(HomeEvents.Thing thing2) {
            for (long cell : thing2.cell2()) {
                this.place3.inspects.put(cell, thing2.sign());
            }
        }
    }
}
