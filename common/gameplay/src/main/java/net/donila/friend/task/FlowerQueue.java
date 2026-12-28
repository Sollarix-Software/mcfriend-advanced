package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

/** Gift timing, grouping a bouquet by throw time, and selecting a special remark. */
public abstract class FlowerQueue<K> extends GiftAvailability {
    public static final int USUALLY2 = 10;
    public static final int SPECIAL = 3;
    public static final long PAUSE = 1200L;
    public static final int IN_PLACE = 30;
    static final long WAIT = 300L;
    public static final float FACE_SKIN_SECONDS = 1.5F;
    private static final double NEARBY = 10.0;
    static final long ON_PREP_MOVE_WAIT = 200L;
    private final List<Flowers.Gift> wait = new ArrayList<>();
    int said;
    final Map<K, Integer> special = new HashMap<>();
    long phraseIn = -4611686018427387904L;

    abstract K flower(String name);
    abstract String name(K kind);
    abstract K kindOf(Drops.Taken take);
    abstract K kindOf(Flowers.Gift gift);
    abstract K kindOf(Flowers.Choice choice);
    abstract void met(BoryaEntity who, K kind);
    abstract int seen(BoryaEntity who, K kind);
    abstract Flowers.Gift gift(Drops.Taken take, K kind, long now, long until);
    abstract void nearby(BoryaEntity who, java.util.function.BiConsumer<K, Integer> found);
    abstract Flowers.Choice special(K kind, int number);
    abstract Flowers.Choice choice(K kind, Set<String> marks, Flowers.Gift first);

    public int said() {
        return this.said;
    }

    public void said(int howMany) {
        this.said = howMany;
    }

    public int special3(String name) {
        return this.special.getOrDefault(flower(name), 0);
    }

    public void special3(String name, int howMany) {
        this.special.put(flower(name), howMany);
    }

    public void withoutPause() {
        this.phraseIn = -4611686018427387904L;
    }

    private boolean special2(K kind) {
        return Lines.FLOWERS_SPECIAL.contains(name(kind));
    }

    private boolean ended(K kind) {
        return special2(kind) ? this.special.getOrDefault(kind, 0) >= SPECIAL : this.said >= USUALLY2;
    }

    static int expression(String name) {
        if ("wither_rose".equals(name)) return 16;
        return "torchflower".equals(name) ? 6 : 9;
    }

    public void pickedUp(BoryaEntity who, Drops.Taken take) {
        K kind = kindOf(take);
        if (kind != null && take.from() != null) {
            Toss.take(who.bag(), take.what(), take.what().getCount());
            long now2 = ErrandWorld.time(who);
            Task task2 = who.tasks().current();
            if (trouble(who)) {
                met(who, kind);
                McFriend.LOGGER.info("Боря: цветок {} молча, беда: {}", name(kind), task2 == null ? "-" : task2.name());
            } else if (task2 instanceof Follow && !free(who) && now2 - this.phraseIn >= PAUSE && !this.ended(kind)) {
                who.eyes().antic(expression(name(kind)), 1.5F);
                this.wait.add(gift(take, kind, now2, now2 + ON_PREP_MOVE_WAIT));
                McFriend.LOGGER.info("Боря: цветок {} на ходу: улыбка, встанете за 10 с — фраза", name(kind));
            } else if (now2 - this.phraseIn < PAUSE || this.ended(kind) || !free(who) && !(task2 instanceof Grumble) && !(task2 instanceof GivesWay)) {
                met(who, kind);
                who.eyes().antic(expression(name(kind)), 1.5F);
                McFriend.LOGGER.info("Боря: цветок {} молча, лицом: {}", name(kind), task2 == null ? "-" : task2.name());
            } else {
                this.wait.add(gift(take, kind, now2, now2 + WAIT));
                McFriend.LOGGER.info("Боря: цветок {} ждёт фразы", name(kind));
            }
        }
    }

    boolean wait2(long now2) {
        this.wait.removeIf(p -> now2 > p.to());
        return !this.wait.isEmpty();
    }

    Flowers.Gift first() {
        return this.wait.get(0);
    }

    void forgets() {
        this.wait.clear();
    }

    Flowers.Choice choice(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        Flowers.Gift first = this.first();
        Set<K> kind2 = new LinkedHashSet<>();

        for (Flowers.Gift p : this.wait) {
            if (Math.abs(p.throwName() - first.throwName()) <= IN_PLACE) {
                kind2.add(kindOf(p));
            }
        }

        nearby(who, (kind, age) -> {
            if (kind != null && Math.abs(now2 - age - first.throwName()) <= IN_PLACE) kind2.add(kind);
        });

        for (K kind : kind2) {
            if (special2(kind) && !ended(kind)) return special(kind, special.getOrDefault(kind, 0) + 1);
        }

        if (said >= USUALLY2) return null;
        if (kind2.size() > 1) return new Flowers.Choice(Lines.FLOWERS_VARIOUS, Set.of(), first.what());
        K kind = kindOf(first);
        return special2(kind) ? null : choice(kind, seen(who, kind) == 0 ? Set.of("первый такой") : Set.of(), first);
    }

    void willSay(BoryaEntity who, Flowers.Choice choice) {
        this.phraseIn = ErrandWorld.time(who);
        if (special2(kindOf(choice))) {
            this.special.merge(kindOf(choice), 1, Integer::sum);
        } else {
            this.said++;
        }

        for (Flowers.Gift p : this.wait) {
            who.met().met(p.kind());
        }

        McFriend.LOGGER.info("Боря: цветок, фраза из {}: обычных {} из {}, особые {}", new Object[]{choice.kind().getPath(), this.said, 10, this.special});
        this.wait.clear();
    }

}
