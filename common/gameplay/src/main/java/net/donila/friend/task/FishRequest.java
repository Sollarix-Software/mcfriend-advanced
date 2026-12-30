package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

/** One minute to answer a request and one acknowledgement for the matching player. */
public abstract class FishRequest {
    final Angling angling = new Angling();
    public static final long MINUTE = 1200L;
    static final long WAIT = 300L;
    long waitTo = -1L;
    Fish.Gift gift2;
    private long takeIn = Long.MIN_VALUE;
    private UUID takeOffFrom;

    public boolean task2(BoryaEntity.PickedUp p) {
        return Fish.fish(p.what()) && p.offFrom() != null && ErrandWorld.id(p.offFrom()).equals(this.takeOffFrom) && p.whenName() >= this.takeIn && p.whenName() - this.takeIn <= MINUTE;
    }

    public static boolean aboutItFish(Lines.Phrase phrase) {
        return phrase != null && !phrase.empty() && phrase.text().toLowerCase(Locale.ROOT).contains("сколько дашь рыбы");
    }

    public void willSay(BoryaEntity who, Lines.Phrase phrase) {
        if (aboutItFish(phrase)) {
            this.waitTo = ErrandWorld.time(who) + Math.round(phrase.lasts() * 20.0F) + MINUTE;
            this.gift2 = null;
            McFriend.LOGGER.info("Боря: сказал про рыбу — минуту жду рыбу, до тика {}", this.waitTo);
        }
    }

    public boolean wait2(long now2) {
        return this.waitTo >= 0L && now2 <= this.waitTo;
    }

    public void pickedUp(BoryaEntity who, Drops.Taken take) {
        long now2 = ErrandWorld.time(who);
        if (this.wait2(now2) && take.from() != null && Fish.fish(take.what())) {
            this.waitTo = -1L;
            this.takeIn = now2;
            this.takeOffFrom = ErrandWorld.id(take.from());
            Task task2 = who.tasks().current();
            if (task2 instanceof Eat && ((Eat) task2).asked3()) {
                McFriend.LOGGER.info("Боря: рыба — ответ на просьбу еды, без «я в деле»");
            } else if (Flowers.trouble(who)) {
                McFriend.LOGGER.info("Боря: рыба молча, беда: {}", task2 == null ? "-" : task2.name());
            } else if (task2 instanceof Follow && !Flowers.free(who)) {
                who.eyes().antic(9, 1.5F);
                this.gift2 = Fish.gift(take, now2 + 200L);
                McFriend.LOGGER.info("Боря: рыба на ходу: улыбка, встанете за 10 с — «я в деле»");
            } else if (!Flowers.free(who) && !(task2 instanceof Grumble) && !(task2 instanceof GivesWay)) {
                who.eyes().antic(9, 1.5F);
                McFriend.LOGGER.info("Боря: рыба молча, занят: {}", task2 == null ? "-" : task2.name());
            } else {
                this.gift2 = Fish.gift(take, now2 + WAIT);
                McFriend.LOGGER.info("Боря: рыба — сейчас «я в деле»");
            }
        }
    }

    boolean existsGift(long now2) {
        if (this.gift2 != null && now2 > this.gift2.to()) {
            this.gift2 = null;
        }

        return this.gift2 != null;
    }

    Fish.Gift gift2() {
        return this.gift2;
    }

    void forgets() {
        this.gift2 = null;
    }

    public void reset() {
        this.waitTo = -1L;
        this.gift2 = null;
    }

}
