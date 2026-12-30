package net.donila.friend.skills;
import java.util.Arrays;

public final class BoryaProgress {
    static final long STEP2 = 6000L;
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    private static final String[] BEHIND_POINTS = new String[]{
        "и1", "и2", "и3", "и4", "и5", "бой", "шахта", "добыча", BoryaSkills.BED, BoryaSkills.BEAST, BoryaSkills.BAG_II, BoryaSkills.BAG_III, BoryaSkills.BUILD_UNLOCK,
        BoryaSkills.FRIENDSHIP_UNLOCK, BoryaSkills.FIRST_AID, BoryaSkills.RETURN_ITEMS, BoryaSkills.TACZ_SINGLE, BoryaSkills.TACZ_RELOAD, BoryaSkills.TACZ_SEQUENCE
    };

    private BoryaProgress() {
    }

    static long need(int points) {
        return STEP2 * points * (points + 1) / 2L;
    }

    static void boryaExists(long dayTime) {
        WorldSkills p = WorldSkills.get();
        if (!WALL && p.livedThrough < 0L) {
            p.livedThrough = 0L;
            p.clockWas = dayTime;
            p.changed();
        }
    }

    /** /time add: время, которое явно промотали командой, Боря прожил. Засчитывается на ближайшем тике. */
    public static void timeAdded(int ticks) {
        if (ticks > 0) {
            WorldSkills.get().timeAdded += ticks;
        }
    }

    static void tickWorld(long clock, long gameClock, java.util.function.BooleanSupplier sleeping) {
        tick(clock, gameClock, WorldSkills.get().livedThrough >= 0L && sleeping.getAsBoolean());
    }

    static void tick(long clock, long gameClock, boolean sleeping) {
        WorldSkills p = WorldSkills.get();
        long added = p.timeAdded;
        p.timeAdded = 0L;
        if (p.livedThrough >= 0L) {
            long pastTense = clock - p.clockWas;
            p.clockWas = clock;
            long ticksPassed = p.gameClockWas >= 0L ? gameClock - p.gameClockWas : 0L;
            p.gameClockWas = gameClock;
            // Ночь, пропущенная сном, и время, промотанное /time add, прожиты. Прочий скачок часов дня (/time set)
            // Боря не прожил: засчитываем не больше тиков, чем прошло по времени мира, которое команды не двигают.
            boolean nightSlept = p.sleptWas && pastTense <= 24000L;
            boolean timeAdd = added > 0L && pastTense >= added && pastTense - added <= ticksPassed;
            p.sleptWas = sleeping;
            if (!nightSlept && !timeAdd) {
                pastTense = Math.min(pastTense, ticksPassed);
            }
            if (pastTense > 0L) {
                p.livedThrough += pastTense;
                p.changed();
            }
        }
    }

    static void clockShift(long dayTime) {
        WorldSkills p = WorldSkills.get();
        if (p.livedThrough >= 0L) {
            p.clockWas = dayTime;
            p.changed();
        }
    }

    public static long livedTicks() { return WorldSkills.get().livedThrough; }

    public static int earned() {
        long livedThrough = WorldSkills.get().livedThrough;
        int points = 0;

        while (livedThrough >= need(points + 1)) {
            points++;
        }

        return points;
    }

    public static float share2() {
        long livedThrough = WorldSkills.get().livedThrough;
        if (livedThrough <= 0L) {
            return 0.0F;
        }

        long was = need(earned());
        return (float)(livedThrough - was) / (float)(need(earned() + 1) - was);
    }

    public static int points() {
        return Math.max(0, earned() - WorldSkills.get().pointsBoryaTake);
    }

    public static boolean existsWhatTake() {
        for (String id : BEHIND_POINTS) {
            if (reachable(id)) {
                return true;
            }
        }

        return false;
    }

    public static boolean existsOnPrepWhatSpend() {
        return points() > 0 && existsWhatTake();
    }

    public static boolean reachable(String id) {
        if (!Arrays.asList(BEHIND_POINTS).contains(id)) return false;
        if (BoryaSkills.BAG_III.equals(id) && !BoryaSkills.learned(BoryaSkills.BAG_II)) return false;
        if (BuildingProgress.upgrade(id)) return false;
        if (!SkillIntegrations.available(id)) return false;
        if (OpenSkills.opens("borya", id)) {
            return false;
        } else if (id.length() == 2 && id.charAt(0) == 'и' && Character.isDigit(id.charAt(1))) {
            int st = id.charAt(1) - '0';
            return st == 1 || OpenSkills.opens("borya", "и" + (st - 1));
        } else {
            return true;
        }
    }

    public static synchronized boolean take2(String id) {
        if (points() > 0 && reachable(id)) {
            WorldSkills p = WorldSkills.get();
            p.pointsBoryaTake++;
            OpenSkills.opens2("borya", id);
            p.changed();
            return true;
        } else {
            return false;
        }
    }

    public static synchronized int newPoints() {
        WorldSkills p = WorldSkills.get();
        int earned = earned();
        if (earned <= p.pointsBoryaShow) {
            return 0;
        }

        p.pointsBoryaShow = earned;
        p.changed();
        return earned;
    }
}
