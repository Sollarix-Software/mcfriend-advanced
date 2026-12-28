package net.donila.friend.home;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;

/** Home selection, relocation, memories and the save format for every game version. */
public final class HomeMemory extends HomeAccess implements CompanionTag.Stored {
    public static final String FOUND = "дом нашёл";
    public static final String MOVE_HOUSE = "дом переезд";
    public static final String TIER = "дом ступень";
    private List<HomeGuess.Score> last = List.of();
    public List<HomeGuess.Score> last() {
        return this.last;
    }

    @Override
    boolean assess(BoryaEntity who, List<HomeGuess.Score> allNearby, long now2) {
        List<HomeGuess.Score> nearby = new ArrayList<>();
        for (HomeGuess.Score o : allNearby) {
            if (!this.inOldHome(o)) {
                nearby.add(o);
            }
        }
        this.last = allNearby;
        this.nights2(nearby);
        HomeMemory.Home suggested = this.offer(nearby, now2);
        if (one(suggested, this.home)) {
            this.home = suggested;
            this.wait2 = null;
        } else if (this.wait2 != null && one(suggested, this.wait2)) {
            HomeMemory.Home was = this.home;
            this.written2(who, was, suggested, now2);
            if (was != null && suggested != null && !was.thereSame(suggested)) {
                if (Math.hypot(was.x() - suggested.x(), was.z() - suggested.z()) > 16.0) {
                    this.archiveHome(was, now2);
                }
                this.nights = 0;
            }

            this.home = suggested;
            this.wait2 = null;
            if (this.home != null && this.temporaryHome != null && Math.hypot(this.temporaryHome.x() - this.home.x(), this.temporaryHome.z() - this.home.z()) <= 20.0) {
                this.temporaryHome = null;
                who.bubble().say2("Ого, достроились! Ну всё, теперь это наш настоящий дом.");
            }
        } else {
            this.wait2 = suggested;
        }

        this.checkRelocation(who, score -> howHome(score, now2), nearby, now2);
        this.checkCamp(who, nearby, now2);
        this.checkOldHome(who, now2);
        return true;
    }

    private HomeMemory.Home offer(List<HomeGuess.Score> nearby, long now2) {
        if (this.manual && this.home != null) {
            if (visible(this.home)) {
                for (HomeGuess.Score o : nearby) {
                    if (o.exists(HomeGuess.Clue.BOX)
                        && o.tier().ordinal() >= HomeGuess.Tier.ALMOST_HOME.ordinal()
                        && this.thatOne(this.home, o)) {
                        return new HomeMemory.Home(
                            this.home.x(),
                            this.home.z(),
                            o.zones().lower(),
                            o.zones().top(),
                            toFloats(o.zones().x()),
                            toFloats(o.zones().z()),
                            HomeGuess.Tier.HOME,
                            1.0,
                            o.exists(HomeGuess.Clue.SPENDS_NIGHT) || this.home.spendsNight(),
                            this.home.with(),
                            this.home.whose()
                        );
                    }
                }

                HomeMemory.Home updated = surveyHome();
                return new HomeMemory.Home(
                    this.home.x(),
                    this.home.z(),
                    Math.min(this.home.lower(), updated.lower()),
                    Math.max(this.home.top(), updated.top()),
                    updated.cornerX(),
                    updated.cornerZ(),
                    HomeGuess.Tier.HOME,
                    1.0,
                    this.home.spendsNight(),
                    this.home.with(),
                    this.home.whose()
                );
            }

            return this.home;
        }

        if (this.home != null && this.nights >= 2 && this.notWas(now2)) {
            HomeGuess.Score newName = nearby.isEmpty() ? null : nearby.get(0);
            if (newName != null && newName.tier().ordinal() >= HomeGuess.Tier.ALMOST_HOME.ordinal() && !this.thatOne(this.home, newName)) {
                return this.howHome(newName, now2);
            }
        }

        if (this.home == null) {
            for (HomeGuess.Score o : nearby) {
                if (o.exists(HomeGuess.Clue.SPENDS_NIGHT) && o.exists(HomeGuess.Clue.BOX)) {
                    return this.howHome(o, now2);
                }
            }
        }

        boolean saw22 = this.home != null && visible(this.home);
        if (this.home != null && !saw22 && bedAtHome()) {
            return this.home;
        }

        HomeMemory.Home current = this.home;
        if (saw22) {
            HomeGuess.Score found = null;

            for (HomeGuess.Score o : nearby) {
                if (this.thatOne(this.home, o)) {
                    found = o;
                    break;
                }
            }

            current = found != null
                ? this.howHome(found, now2)
                : new HomeMemory.Home(
                    this.home.x(),
                    this.home.z(),
                    this.home.lower(),
                    this.home.top(),
                    this.home.cornerX(),
                    this.home.cornerZ(),
                    HomeGuess.Tier.BUILDING,
                    0.0,
                    false,
                    this.home.with(),
                    this.home.whose()
                );
        }

        HomeGuess.Score best2 = nearby.isEmpty() ? null : nearby.get(0);
        return best2 == null
                || best2.tier().ordinal() < HomeGuess.Tier.ALMOST_HOME.ordinal()
                || current != null && (this.thatOne(current, best2) || !(best2.chance() * 0.5 > current.chance() + 0.05))
            ? current
            : this.howHome(best2, now2);
    }

    private void nights2(List<HomeGuess.Score> nearby) {
        long day = dayTime() / 24000L;
        if (this.day < 0L || day < this.day) {
            this.day = day;
        } else if (day != this.day) {
            HomeGuess.Score there2 = null;
            if (this.home != null && day - this.day == 1L) {
                for (HomeGuess.Score o : nearby) {
                    if (o.exists(HomeGuess.Clue.SPENDS_NIGHT) && o.tier().ordinal() >= HomeGuess.Tier.ALMOST_HOME.ordinal() && !this.thatOne(this.home, o)) {
                        there2 = o;
                        break;
                    }
                }
            }

            if (there2 == null) {
                this.nights = 0;
            } else {
                double cx = 0.0;
                double cz = 0.0;
                int n = there2.zones().x().length;

                for (int i = 0; i < n; i++) {
                    cx += there2.zones().x()[i] / n;
                    cz += there2.zones().z()[i] / n;
                }

                this.nights = this.nights > 0 && Math.hypot(cx - this.otherX, cz - this.otherZ) <= 9.0 ? this.nights + 1 : 1;
                this.otherX = cx;
                this.otherZ = cz;
            }

            this.day = day;
        }
    }

    private boolean notWas(long now2) {
        long wasThere = lastVisit();
        return wasThere == Long.MIN_VALUE || now2 - wasThere >= 72000L;
    }

    private HomeMemory.Home howHome(HomeGuess.Score o, long now2) {
        Zones.Zone z2 = o.zones();
        double cx = 0.0;
        double cz = 0.0;
        float[] ux = new float[z2.x().length];
        float[] uz = new float[z2.z().length];

        for (int i = 0; i < ux.length; i++) {
            cx += z2.x()[i] / ux.length;
            cz += z2.z()[i] / uz.length;
            ux[i] = (float)z2.x()[i];
            uz[i] = (float)z2.z()[i];
        }

        boolean thatOneSame = this.home != null && this.thatOne(this.home, o);
        HomeGuess.Tier tier = thatOneSame ? HomeGuess.tier(o.chance(), this.home.tier()) : o.tier();
        return new HomeMemory.Home(
            thatOneSame ? this.home.x() : cx,
            thatOneSame ? this.home.z() : cz,
            z2.lower(),
            z2.top(),
            ux,
            uz,
            tier,
            o.chance(),
            o.exists(HomeGuess.Clue.SPENDS_NIGHT),
            thatOneSame ? this.home.with() : now2,
            ownerId()
        );
    }

    @Override public void writeState(CompanionTag tag) {
        tag.putInt("ДомНочей", this.nights);
        tag.putDouble("ДомДругойX", this.otherX);
        tag.putDouble("ДомДругойZ", this.otherZ);
        tag.putLong("ДомДень", this.day);
        tag.putBoolean("ДомРучной", this.manual);
        if (!Double.isNaN(this.askedX) && !Double.isNaN(this.askedZ)) {
            tag.putDouble("ДомСпросилX", this.askedX);
            tag.putDouble("ДомСпросилZ", this.askedZ);
        }
        if (this.home != null) {
            tag.put("Дом", saveHome(this.home));
        }
        if (this.temporaryHome != null) {
            tag.put("Времянка", saveHome(this.temporaryHome));
        }
        if (!this.old.isEmpty()) {
            List<CompanionTag> list2 = new ArrayList<>();
            for (HomeMemory.OldHome st : this.old) {
                CompanionTag eh = new CompanionTag();
                eh.putDouble("x", st.x());
                eh.putDouble("z", st.z());
                eh.putLong("с", st.with());
                list2.add(eh);
            }
            tag.putChildren("СтарыеДома", list2);
        }
    }

    private static CompanionTag saveHome(HomeMemory.Home homeMarker) {
        CompanionTag d3 = new CompanionTag();
        d3.putDouble("x", homeMarker.x());
        d3.putDouble("z", homeMarker.z());
        d3.putInt("низ", homeMarker.lower());
        d3.putInt("верх", homeMarker.top());
        d3.putIntArray("углыX", bit(homeMarker.cornerX()));
        d3.putIntArray("углыZ", bit(homeMarker.cornerZ()));
        d3.putString("ступень", savedTier(homeMarker.tier()));
        d3.putDouble("вероятность", homeMarker.chance());
        d3.putBoolean("ночует", homeMarker.spendsNight());
        d3.putLong("с", homeMarker.with());
        if (homeMarker.whose() != null) {
            d3.putUuid("чей", homeMarker.whose());
        }
        return d3;
    }

    private static HomeMemory.Home loadHome(CompanionTag d3) {
        HomeGuess.Tier tier;
        try {
            tier = HomeGuess.Tier.fromSavedName(d3.getString("ступень"));
        } catch (IllegalArgumentException trouble) {
            tier = HomeGuess.Tier.BUILDING;
        }
        return new HomeMemory.Home(
            d3.getDouble("x"),
            d3.getDouble("z"),
            d3.getInt("низ"),
            d3.getInt("верх"),
            numbers(d3.getIntArray("углыX")),
            numbers(d3.getIntArray("углыZ")),
            tier,
            d3.getDouble("вероятность"),
            d3.getBoolean("ночует"),
            d3.getLong("с"),
            d3.uuid("чей")
        );
    }

    @Override public void readState(CompanionTag tag) {
        this.home = null;
        this.wait2 = null;
        this.temporaryHome = null;
        this.old.clear();
        this.question = HomeMemory.Question.NO;
        this.candidate = null;
        this.nights = tag.getInt("ДомНочей");
        this.otherX = tag.getDouble("ДомДругойX");
        this.otherZ = tag.getDouble("ДомДругойZ");
        this.day = tag.contains("ДомДень") ? tag.getLong("ДомДень") : -1L;
        this.manual = tag.getBoolean("ДомРучной");
        this.askedX = tag.contains("ДомСпросилX") ? tag.getDouble("ДомСпросилX") : Double.NaN;
        this.askedZ = tag.contains("ДомСпросилZ") ? tag.getDouble("ДомСпросилZ") : Double.NaN;
        if (tag.contains("Дом")) {
            this.home = loadHome(tag.child("Дом"));
        }
        if (tag.contains("Времянка")) {
            this.temporaryHome = loadHome(tag.child("Времянка"));
        }
        for (CompanionTag entry : tag.children("СтарыеДома")) {
            if (this.old.size() == MAX_OLD_HOMES) break;
            this.old.add(new OldHome(entry.getDouble("x"), entry.getDouble("z"), entry.getLong("с")));
        }
    }

    static {
        Diary.category2("дом нашёл", Diary.Category.IMPRESSIONS);
        Diary.category2("дом переезд", Diary.Category.IMPRESSIONS);
        Diary.category2("дом ступень", Diary.Category.IMPRESSIONS);
    }

    @Override
    void checkCamp(BoryaEntity who, List<HomeGuess.Score> nearby, long now2) {
        if (this.temporaryHome != null && this.home != null
            && Math.hypot(this.temporaryHome.x() - this.home.x(), this.temporaryHome.z() - this.home.z()) <= 20.0) {
            this.temporaryHome = null;
            this.campEmpty = 0;
        }

        if (this.temporaryHome != null && visible(this.temporaryHome)) {
            if (campStillExists()) {
                this.campEmpty = 0;
            } else if (++this.campEmpty >= 2) {
                this.temporaryHome = null;
                this.campEmpty = 0;
                who.bubble().say2("Сворачиваем лагерь? Понял.");
            }
        }

        findCamp(who, nearby, now2);
    }

    @Override
    boolean campAllowed(List<HomeGuess.Score> nearby, double vx, double vz) {
        if (this.inOldHome(vx, vz)) {
            this.awaitingCamp = null;
            return false;
        }
        if (this.home != null && Math.hypot(vx - this.home.x(), vz - this.home.z()) <= CAMP_DISTANCE_FROM_HOME) {
            this.awaitingCamp = null;
            return false;
        }
        return true;
    }

    @Override
    void settleCamp(BoryaEntity who, Home newCamp, long now2) {
        Home hadCamp = this.temporaryHome;
        this.temporaryHome = newCamp;
        if (this.home == null) {
            if (hadCamp == null) {
                this.question = HomeMemory.Question.CAMP;
                this.candidate = newCamp;
                this.questionUntil = now2 + 900L;
                who.bubble().say2("О, лагерь разбили? Мы тут надолго или так, перекантоваться?");
            } else {
                who.bubble().say2("Ладно, перенесли лагерь сюда.");
            }
        } else if (hadCamp != null) {
            who.bubble().say2("Перебираемся? Старую времянку забыл, теперь лагерь тут.");
        } else {
            who.bubble().say2("Ага, тут временный лагерь. А главный дом я помню.");
        }
    }

    private void checkOldHome(BoryaEntity who, long now2) {
        // Вспоминает старый дом сам Боря, когда он там вместе с игроком: игрок, возродившийся у старого дома,
        // пока Боря спит в новом, не должен ни слышать реплику издалека, ни тратить на неё перерыв.
        if (this.old.isEmpty() || now2 < this.nostalgiaUntil || who.isSleeping() || ownerDistance(who) > 16.0) {
            return;
        }
        for (HomeMemory.OldHome st : this.old) {
            if (Math.hypot(who.getX() - st.x(), who.getZ() - st.z()) <= 16.0
                && Math.hypot(ownerX() - st.x(), ownerZ() - st.z()) <= 16.0) {
                this.nostalgiaUntil = now2 + 12000L;
                who.bubble().say2(OLD_HOME_LINES[who.getRandom().nextInt(OLD_HOME_LINES.length)]);
                return;
            }
        }
    }

    @Override
    void expand(Home d3, int x, int y, int z) {
        float minX = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (float v : d3.cornerX()) {
            if (v < minX) minX = v;
            if (v > maxX) maxX = v;
        }
        for (float v : d3.cornerZ()) {
            if (v < minZ) minZ = v;
            if (v > maxZ) maxZ = v;
        }
        if (!Float.isFinite(minX) || !Float.isFinite(minZ)) {
            minX = (float)(d3.x() - CAMP_HALF_WIDTH);
            maxX = (float)(d3.x() + CAMP_HALF_WIDTH);
            minZ = (float)(d3.z() - CAMP_HALF_WIDTH);
            maxZ = (float)(d3.z() + CAMP_HALF_WIDTH);
        }
        float x0 = Math.min(minX, x - 4.0F);
        float x1 = Math.max(maxX, x + 5.0F);
        float z0 = Math.min(minZ, z - 4.0F);
        float z1 = Math.max(maxZ, z + 5.0F);
        HomeMemory.Home expanded = new HomeMemory.Home(
            d3.x(),
            d3.z(),
            Math.min(d3.lower(), y - 2),
            Math.max(d3.top(), y + 4),
            new float[]{x0, x1, x1, x0},
            new float[]{z0, z0, z1, z1},
            d3.tier(),
            d3.chance(),
            d3.spendsNight(),
            d3.with(),
            d3.whose()
        );
        if (d3 == this.temporaryHome) {
            this.temporaryHome = expanded;
        } else {
            this.home = expanded;
        }
    }

    public enum Question {
        NO,
        CAMP,
        MOVE_HOUSE
    }

    public record OldHome(double x, double z, long with) {
    }

    public record Home(
        double x, double z, int lower, int top, float[] cornerX, float[] cornerZ, HomeGuess.Tier tier, double chance, boolean spendsNight, long with, UUID whose
    ) {
        boolean thereSame(HomeMemory.Home other) {
            return other != null && Math.hypot(this.x - other.x, this.z - other.z) <= 3.0;
        }
    }
}
