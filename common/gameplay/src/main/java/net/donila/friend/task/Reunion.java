package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

abstract class Reunion {
    static final double APART = 60.0;
    static final long LONG = 12000L;
    static final double MET = 8.0;
    static final long WAIT_MET = 3600L;
    static final int TIME_N_IN = 20;
    long apart;
    private long nearbyWith = -1L;

    public long apart() {
        return this.apart;
    }

    public void apart(long tick2) {
        this.apart = tick2;
        this.nearbyWith = -1L;
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who) && ErrandWorld.age(who) % 20 == 0) {
            ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
            owner.player = who.nearbyOwner(-1.0);
            if (owner.player != null && !who.keepsDistance(ErrandWorld.id(owner.player))) {
                double far = who.distanceTo(owner.player);
                long now2 = ErrandWorld.time(who);
                if (far > 60.0) {
                    this.nearbyWith = -1L;
                    if (!wait2(who)) {
                        this.apart += 20L;
                    }
                } else if (this.apart < 12000L) {
                    this.apart = 0L;
                    this.nearbyWith = -1L;
                } else {
                    if (this.nearbyWith < 0L) {
                        this.nearbyWith = now2;
                    }

                    if (far <= 8.0 && !who.isSleeping() && !who.inFaint() && Sights.sawYouDat(who, owner.player)) {
                        long minutes = this.apart / 1200L;
                        if (Remark.say2(who, Lines.LONG_PATH, null)) {
                            McFriend.LOGGER.info("Боря: долго шёл к тебе — {} мин врозь, дошёл: радуюсь", minutes);
                            this.apart = 0L;
                            this.nearbyWith = -1L;
                        }
                    } else {
                        if (now2 - this.nearbyWith > 3600L) {
                            McFriend.LOGGER.info("Боря: долгая разлука — пришёл ближе {} бл, а встречи нет 3 мин: забыл", 60);
                            this.apart = 0L;
                            this.nearbyWith = -1L;
                        }
                    }
                }
            }
        }
    }

    static boolean wait2(BoryaEntity who) {
        return who.byHome() || who.mine().cannotBehindByYou() || who.isSleeping();
    }

}
