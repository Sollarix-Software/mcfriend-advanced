package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;

/** Queue thanks only for gifts that were not requested as food. */
public abstract class ValuableQueue {
    public static final long BREAK_TIME = 1200L;
    static final long WAIT_FREE = 600L;
    static final String GOLD = "золотое яблоко";
    private final Deque<Valuables.Gift> wait = new ArrayDeque<>();
    private final Map<String, Long> phraseIn = new HashMap<>();

    public void pickedUp(BoryaEntity who, Drops.Taken take) {
        String mark = Valuables.mark(take.what());
        if (mark != null && take.from() != null) {
            boolean APPLE = Valuables.apple(take);
            if (!APPLE || !who.hunger().waitAnswer() && !(who.tasks().current() instanceof Eat && ((Eat) who.tasks().current()).asked3())) {
                long now2 = ErrandWorld.time(who);
                if (Flowers.trouble(who) || Tools.silent(who)) {
                    McFriend.LOGGER.info("Боря: ценное {} от тебя — молча, беда", mark);
                } else if (this.onPrepBreakTime(mark, now2)) {
                    who.eyes().antic(9, 1.5F);
                    McFriend.LOGGER.info("Боря: ценное {} от тебя — перерыв, молча и с улыбкой", mark);
                } else {
                    this.wait.add(Valuables.gift(take, mark, now2));
                    McFriend.LOGGER.info("Боря: ценное {} от тебя — поднял, скажу", mark);
                }
            }
        }
    }

    Valuables.Gift first(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);

        while (!this.wait.isEmpty()) {
            Valuables.Gift p = this.wait.peek();
            if (now2 - p.whenName() <= WAIT_FREE && !this.onPrepBreakTime(p.mark(), now2) && p.offFrom() != null && p.offFrom().isAlive()) {
                return p;
            }

            this.wait.poll();
            McFriend.LOGGER.info("Боря: ценное {} — так и не сказал, молча", p.mark());
        }

        return null;
    }

    void willSay(Valuables.Gift p, long now2) {
        this.wait.remove(p);
        this.phraseIn.put(p.mark(), now2);
    }

    void forgets(Valuables.Gift p) {
        this.wait.remove(p);
    }

    static Set<String> mark2(Valuables.Gift p) {
        return GOLD.equals(p.mark()) ? Set.of() : Set.of(p.mark());
    }

    private boolean onPrepBreakTime(String mark, long now2) {
        Long was = this.phraseIn.get(mark);
        return was != null && now2 - was < BREAK_TIME;
    }

    public void withoutBreakTime() {
        this.phraseIn.clear();
        this.wait.clear();
    }

}
