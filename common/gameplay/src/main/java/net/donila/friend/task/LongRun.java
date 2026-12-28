package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class LongRun extends LongRunWorld {
    static final long FIRST = 2400L;
    static final long AGAIN = 3600L;
    static final long STANDS = 3600L;
    static final double NOT_ON_PREP_PLACE = 30.0;
    static final int BACK = 10;
    static final double BY_HOME = 16.0;
    static final double LISTEN2 = 10.0;
    static final int TIME_N_IN = 20;
    static final long WAIT_TIME_N_IN = 200L;
    private int said;
    private UUID whose;
    private long written = -4611686018427387904L;
    private String wait2 = "";
    private long waitIn = -4611686018427387904L;

    public long run() {
        return this.run;
    }

    public long stands() {
        return this.stands;
    }

    public boolean second() {
        return this.second;
    }

    public int said() {
        return this.said;
    }

    public void setDown2(long run, long stands, boolean second) {
        this.run = run;
        this.stands = stands;
        this.second = second;
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % 20 == 0 && ErrandWorld.server(who)) {
            ErrandWorld.Recipient companion = new ErrandWorld.Recipient();
            companion.player = who.nearbyOwner(-1.0);
            if (companion.player == null) {
                this.youWas.clear();
            } else {
                this.written2(who, companion);
                if (companion.player.isSleeping()) {
                    this.withBegan("ты лёг");
                } else {
                    HomeMemory.Home home = who.home().home();
                    if (home != null && Math.hypot(companion.player.getX() - home.x(), companion.player.getZ() - home.z()) <= 16.0) {
                        this.withBegan("ты у дома");
                    } else {
                        if (inPlace(who, companion) && this.run2(who, companion)) {
                            this.run += 20L;
                            this.stands = 0L;
                        } else {
                            this.stands += 20L;
                            if (this.stands >= 3600L) {
                                this.withBegan("3 минуты не бежали");
                                return;
                            }
                        }

                        if (this.run >= (this.second ? 3600L : 2400L)) {
                            this.say2(who, companion);
                        }
                    }
                }
            }
        }
    }

    private void written2(BoryaEntity who, ErrandWorld.Recipient companion) {
        long now2 = ErrandWorld.time(who);
        if (!ErrandWorld.id(companion.player).equals(this.whose) || now2 - this.written > 25L) {
            this.youWas.clear();
        }

        this.whose = ErrandWorld.id(companion.player);
        this.written = now2;
        this.youWas.addLast(ErrandWorld.position(companion.player));

        while (this.youWas.size() > 11) {
            this.youWas.removeFirst();
        }
    }

    static boolean inPlace(BoryaEntity who, ErrandWorld.Recipient companion) {
        Task task2 = who.tasks().current();
        return who.distanceTo(companion.player) <= 60.0
            && (task2 == null || task2 instanceof Follow || task2 instanceof NothingToDo)
            && !who.ordered()
            && !who.isSleeping()
            && !who.inFaint()
            && !who.byHome()
            && !who.mine().cannotBehindByYou()
            && !who.weather().inSheltered()
            && who.wasNearby();
    }

    private boolean run2(BoryaEntity who, ErrandWorld.Recipient companion) {
        if (youWas.size() <= BACK || !running(who, companion.player)) return false;
        return Math.hypot(youWas.getLast().x - youWas.getFirst().x, youWas.getLast().z - youWas.getFirst().z) > NOT_ON_PREP_PLACE;
    }

    private void say2(BoryaEntity who, ErrandWorld.Recipient companion) {
        long now2 = ErrandWorld.time(who);
        if (!inPlace(who, companion)) {
            this.wait2(now2, "Боря занят своим или не рядом");
        } else if (who.bubble().say()) {
            this.wait2(now2, "Боря говорит другое");
        } else if (!who.angrySilent(null) && !who.silentWithoutYouDat() && who.said().may(Lines.LONG_RUN, now2)) {
            double was = who.distanceTo(companion.player);
            if (was > 10.0 && !Teleport.behindBackN(who, companion.player, 10.0)) {
                this.wait2(now2, "до тебя дальше 10 блоков, а за спину не перенести: ты смотришь на него или места нет");
            } else {
                long seconds = this.run / 20L;
                if (!Remark.say2(who, Lines.LONG_RUN, null)) {
                    this.wait2(now2, "фраза не сказалась");
                } else {
                    McFriend.LOGGER
                        .info(
                            "Боря: долгий бег — {} с бега в счёт, спрашиваю, куда мы так долго бежим{}; до тебя {} бл (было {})",
                            new Object[]{
                                seconds,
                                this.second ? " (снова)" : "",
                                String.format(Locale.ROOT, "%.1f", who.distanceTo(companion.player)),
                                String.format(Locale.ROOT, "%.1f", was)
                            }
                        );
                    this.run = 0L;
                    this.stands = 0L;
                    this.second = true;
                    this.said++;
                    this.wait2 = "";
                }
            }
        } else {
            this.wait2(now2, "Боря сейчас молчит");
        }
    }

    private void wait2(long now2, String whySo) {
        if (!whySo.equals(this.wait2) || now2 - this.waitIn >= 200L) {
            this.wait2 = whySo;
            this.waitIn = now2;
            McFriend.LOGGER.info("Боря: долгий бег — пора спросить, куда бежим, но ждёт: {}", whySo);
        }
    }

    private void withBegan(String whySo) {
        if (this.run > 0L || this.second) {
            McFriend.LOGGER
                .info(
                    "Боря: долгий бег — счёт с нуля: {} (было {} с бега в счёт{})",
                    new Object[]{whySo, this.run / 20L, this.second ? ", первая фраза была" : ""}
                );
        }

        this.run = 0L;
        this.stands = 0L;
        this.second = false;
    }
}
