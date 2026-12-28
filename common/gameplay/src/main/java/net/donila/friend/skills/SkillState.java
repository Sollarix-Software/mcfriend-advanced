package net.donila.friend.skills;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One record per active companion or shared world. Persistence belongs to WorldSkills. */
public abstract class SkillState extends SkillStorage {
    static final ThreadLocal<WorldSkills> ACTIVE = new ThreadLocal<>();

    public static final class Scope implements AutoCloseable {
        private final WorldSkills previous = ACTIVE.get();

        Scope(WorldSkills active) {
            ACTIVE.set(active);
        }

        @Override
        public void close() {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    static final String NAME = "mcfriend_skills";
    volatile List<String> opens2 = List.of();
    volatile int pointsFear;
    volatile int levelNFear;
    volatile int experienceFear;
    volatile List<Integer> wallShow;
    volatile List<String> nodeShow;
    volatile Integer tierFearShow;
    volatile boolean lockFearBroke;
    volatile long livedThrough = -1L;
    volatile long clockWas = -1L;
    /** Время мира на прошлом тике {@link BoryaProgress#tick}; не сохраняется, после загрузки -1. */
    volatile long gameClockWas = -1L;
    /** На прошлом тике в верхнем мире кто-то из игроков спал; не сохраняется. */
    volatile boolean sleptWas;
    /** Сколько тиков добавили командой /time add после прошлого тика {@link BoryaProgress#tick}; не сохраняется. */
    volatile long timeAdded;
    volatile int pointsBoryaTake;
    volatile int pointsBoryaShow;
    volatile Integer tierBoryaShow;
    volatile int pointsMine;
    volatile int levelNMine;
    volatile int experienceMine;
    volatile List<Integer> wallMineShow;
    volatile List<String> nodeMineShow;
    volatile Integer tierMineShow;
    volatile boolean pickaxeMineShow;
    volatile long inPlaceInMine;
    volatile List<String> oreLearns = List.of();
    volatile boolean firstCoal;
    volatile boolean firstIron;
    volatile boolean firstLapis;
    volatile List<String> firstOre = List.of();
    volatile boolean firstDigWait;
    volatile long windowMineOpensMs;
    volatile boolean returnWiggle;
    volatile long firstDigWaitSms;
    volatile int earnedGarden;
    volatile int buildingPointsEarned;
    volatile int earnedHerd;
    volatile Integer tierGardenShow;
    volatile Integer tierHerdShow;
    volatile long pointsGardenAfter;
    volatile long pointsHerdAfter;
    volatile boolean reactionGardenOpens;
    volatile boolean reactionHerdOpens;
    volatile int reactionGardenTier;
    volatile int reactionHerdTier;
    volatile int earnedFriendship;
    volatile int friendshipXp;
    volatile int friendshipDayXp;
    volatile long friendshipDay = -1L;
    volatile long lastGiftDay = -1L;
    volatile long lastRareGiftDay = -1L;
    volatile long friendshipNightDay = -1L;
    volatile long rareGiftActiveTicks;
    final Map<String, Long> friendshipCooldowns = new HashMap<>();
}
