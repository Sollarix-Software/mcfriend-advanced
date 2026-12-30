package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Appearance;
import net.donila.friend.skills.OpenSkills;

public abstract class CatchUp {
    public static final double FAR = 60.0;
    public static final double FAR_ON_PREP_RUN = 20.0;
    public static volatile boolean ON_PREP_RUN_ONLY_NEARBY = true;
    static final double RUN_OFF_FROM = 4.0;
    static final double RUN_TO = 12.0;
    static final double RUN_BEHIND_3_WITH = 15.0;
    static final long ON_PREP_RUN_NOT_OFTEN = 60L;
    public static final double HOME_FAR = 120.0;
    static final int HOME_AROUND = 6;
    static final double NEAREST = 10.0;
    static final double FAR2 = 16.0;
    static final int DROP_OFF = 4;
    static final double OVERVIEW = 80.0;
    static final int CHECK = 20;
    static final int ATTEMPTS = 32;
    static final Map<UUID, String> REFUSAL = new ConcurrentHashMap<>();
    static final Map<UUID, Long> REFUSAL_IN = new ConcurrentHashMap<>();
    static final long REFUSAL_TIME_N_IN = 200L;
    static final Map<UUID, String> FAR_REFUSAL = new ConcurrentHashMap<>();
    static final Map<UUID, Trail> YOU_WAS = new ConcurrentHashMap<>();
    static final Map<UUID, Long> ON_PREP_RUN_IN = new ConcurrentHashMap<>();
    static final double BEHIND_BACK_N_NOT_NEAREST = 1.5;
    static final int BEHIND_BACK_N_GO_AROUND = 300;
    static final int CHOICE_OFF_FROM = 16;
    static final int CHOICE_TO = 64;
    static final double SCREEN_N = 40.0;
    public static volatile boolean NOT_ON_PREP_EYE = true;
    static final int GO_AROUND = 2000;
    static final int[] THERE_TO_AND_BACK = new int[]{0, 1, -1};
    static final double DOWN_NEAREST = 3.0;
    static final double DOWN_FAR = 7.5;

    static boolean holdNearby(BoryaEntity who) {
        return !ON_PREP_RUN_ONLY_NEARBY || who.switched("ходить за мной") || Appearance.firstBottom(ErrandWorld.level(who)) || who.mine().self().trainingNights(who);
    }

    public static void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % CHECK == 0
            && ErrandWorld.server(who)
            && !who.ordered()
            && !who.isSleeping()
            && !who.bed().carry2()
            && !Teleport.windowOpens(who)) {
            if (Sleep.nights(Sleep.level(who))) {
                who.bed().check(who);
            }

            if (!Sleep.timeToSleep(who)) {
                Task task2 = who.tasks().current();
                ErrandWorld.Recipient route = new ErrandWorld.Recipient();
                route.player = who.nearbyOwner(-1.0);
                if (route.player != null && who.keepsDistance(ErrandWorld.id(route.player))) route.player = null;
                boolean notWillReach = task2 instanceof Follow && ((Follow)task2).notWillReach(who);
                boolean run2 = route.player != null && running(who, route);
                boolean onPrepRun = run2
                    && !notWillReach
                    && holdNearby(who)
                    && who.distanceTo(route.player) > FAR_ON_PREP_RUN
                    && who.distanceTo(route.player) <= FAR
                    && onPrepRunMay(who, route, task2 instanceof Follow);
                if (route.player != null && (!(who.distanceTo(route.player) <= FAR) || notWillReach || onPrepRun)) {
                    if (task2 != null && !(task2 instanceof NothingToDo) && !(task2 instanceof Follow)) {
                        farRefusal(who, "занят делом «" + task2.name() + "»");
                    } else if (who.byHome()) {
                        farRefusal(who, "живёт у дома без тебя");
                    } else if (who.ownMine().inTrip()) {
                        farRefusal(who, "в походе в свою шахту");
                    } else if (who.mine().cannotBehindByYou()) {
                        farRefusal(who, "ты в шахте, ему туда нельзя — ждёт, пока выйдешь");
                    } else if (who.onFootAfterDeaths()) {
                        if (notWillReach && !who.existsPickaxe() && Where.underGround(Sleep.level(who), ErrandWorld.block(who))) {
                            if (Teleport.above(who)) {
                                who.tasks().interrupted(who, "наверх после твоей смерти");
                                McFriend.LOGGER.info("Боря: после твоей смерти под землёй дороги нет, кирки нет — наверх над собой, дальше пешком");
                            } else {
                                farRefusal(who, "после смерти под землёй без кирки — наверху над ним места не нашлось");
                            }
                        } else {
                            farRefusal(who, "после твоей смерти — пешком, пока не ближе 60");
                        }
                    } else if (who.weather().inSheltered()) {
                        farRefusal(who, "в укрытии от дождя");
                    } else if (!who.wasNearby() && !who.mine().mayJump(who)) {
                        farRefusal(who, "рядом с тобой не был — сперва дойдёт сам");
                    } else if (Teleport.saw(route.player, ErrandWorld.position(who), ErrandWorld.height(who))) {
                        farRefusal(who, "ты смотришь в его сторону");
                    } else {
                        boolean youUnderGround = Cramped.underGround(Sleep.level(who), ErrandWorld.block(route.player));
                        if (youUnderGround && !OpenSkills.mine()) {
                            farRefusal(who, "ты под землёй, а навыка «Шахта» нет");
                        } else {
                            Teleport search = new Teleport(who, route.player);
                            route.target = notWillReach ? search.walkable(false, FAR2) : search.surfaceNearPlayer();
                            if (route.target == null && !notWillReach && youUnderGround) {
                                route.target = search.walkable(false, FAR2);
                            }

                            if (route.target == null) {
                                farRefusal(who, "места рядом с тобой, где ты не видишь, не нашлось");
                            } else {
                                double was = who.distanceTo(route.player);
                                who.tasks().interrupted(who, "телепорт к тебе");
                                who.stop();
                                Teleport.moveTo(who, route.target);
                                if (onPrepRun) {
                                    ON_PREP_RUN_IN.put(ErrandWorld.id(who), ErrandWorld.time(who));
                                }

                                FAR_REFUSAL.remove(ErrandWorld.id(who));

                                McFriend.LOGGER
                                    .info(
                                        "Боря: {} — был в {} бл, стал в {} бл, {}",
                                        new Object[]{
                                            notWillReach ? "дороги нет, телепорт к тебе" : (onPrepRun ? "ты бежишь, телепорт к тебе" : "телепорт к тебе"),
                                            String.format("%.0f", was),
                                            String.format("%.1f", who.distanceTo(route.player)),
                                            PositionText.format(route.target)
                                        }
                                    );
                            }
                        }
                    }
                } else {
                    FAR_REFUSAL.remove(ErrandWorld.id(who));
                }
            }
        }
    }

    private static void farRefusal(BoryaEntity who, String whySo) {
        String was = FAR_REFUSAL.get(ErrandWorld.id(who));
        if (!whySo.equals(was)) {
            FAR_REFUSAL.put(ErrandWorld.id(who), whySo);
            McFriend.LOGGER.info("Боря: перенос к тебе не вышел — {}", whySo);
        }
    }

    private static boolean running(BoryaEntity who, ErrandWorld.Recipient route) {
        Trail trail = YOU_WAS.computeIfAbsent(ErrandWorld.id(who), key -> new Trail());
        return trail.recordStep(ErrandWorld.id(route.player), ErrandWorld.time(who), route.player.getX(), route.player.getZ());
    }

    static final class Trail {
        private UUID owner;
        private long last;
        private int size;
        private final double[] xs = new double[4];
        private final double[] zs = new double[4];

        boolean recordStep(UUID player, long time, double x, double z) {
            if (!player.equals(owner) || time - last > 25L || time < last) size = 0;
            owner = player;
            last = time;
            if (size == xs.length) {
                System.arraycopy(xs, 1, xs, 0, size - 1);
                System.arraycopy(zs, 1, zs, 0, size - 1);
                size--;
            }
            xs[size] = x;
            zs[size++] = z;
            if (size < xs.length) return false;
            for (int i = 1; i < size; i++) {
                double step = Math.hypot(xs[i] - xs[i - 1], zs[i] - zs[i - 1]);
                if (step < RUN_OFF_FROM || step > RUN_TO) return false;
            }
            return Math.hypot(x - xs[0], z - zs[0]) >= RUN_BEHIND_3_WITH;
        }
    }

    private static boolean onPrepRunMay(BoryaEntity who, ErrandWorld.Recipient route, boolean following) {
        Long previous = ON_PREP_RUN_IN.get(ErrandWorld.id(who));
        if (following && previous != null && ErrandWorld.time(who) - previous < ON_PREP_RUN_NOT_OFTEN) return false;
        return !Where.underGround(Sleep.level(who), ErrandWorld.block(route.player))
            && !Where.underGround(Sleep.level(who), ErrandWorld.block(who));
    }

    static void reportFailure(BoryaEntity who, long now2, String whySo) {
        String was = REFUSAL.get(ErrandWorld.id(who));
        Long whenName = REFUSAL_IN.get(ErrandWorld.id(who));
        if (!whySo.equals(was) || whenName == null || now2 - whenName >= 200L) {
            REFUSAL.put(ErrandWorld.id(who), whySo);
            REFUSAL_IN.put(ErrandWorld.id(who), now2);
            McFriend.LOGGER.info("Боря: перенос к тебе не вышел — {}", whySo);
        }
    }
}
