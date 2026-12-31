package net.donila.friend.task;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.wood.Request;

/**
 * Gift queue and replacement rules. Real stacks are matched by identity before
 * falling back to equivalent inventory entries, so two equal gifts stay distinct.
 */
public abstract class ToolGifts {
    final Tools.Pending pending = new Tools.Pending();
    abstract void loadStacks(BoryaEntity who);
    abstract void searchNearby(BoryaEntity who, long now);
    private void retryReturns(BoryaEntity who) {
        pending.temporaryGifts.entrySet().removeIf(entry ->
            wait.stream().noneMatch(gift -> gift.nowhere() && gift.what() == entry.getKey())
                && refund(who, new Tools.GiveBack(entry.getKey(), true)));
    }

    private boolean refund(BoryaEntity who, Tools.GiveBack gift) {
        java.util.UUID giver = pending.temporaryGifts.get(gift.what());
        // Before giver UUIDs were saved, a stack could only be dropped locally.
        if (giver == null) return pending.orphan(who, gift.what());
        ErrandWorld.Recipient target = new ErrandWorld.Recipient();
        target.player = pending.find(who, giver);
        if (target.player == null || !target.player.isAlive() || target.player.isSpectator()
                || pending.distanceSquared(who, target.player) > RETURN_DISTANCE_SQUARED) return false;
        int slot = pending.free(target.player);
        if (slot < 0) return false;
        pending.insert(target.player, slot, gift.what());
        return true;
    }

    private void returnTemporary(BoryaEntity who, Tools.GiveBack gift) {
        if (pending.temporaryGifts.containsKey(gift.what()) && refund(who, gift)) {
            pending.temporaryGifts.remove(gift.what());
        }
    }

    static boolean offered(BoryaEntity who, Tools.OnGround drop) {
        return drop.item.isAlive() && Drops.AGED.test(drop.item) && Drops.notFrom(who).test(drop.item)
                && drop.player != null && Tools.genus(drop.stack()) != null && !who.flowerTrash(drop.item);
    }

    static Set<String> materialTags(Genus genus, Result result, java.util.function.Function<Boolean,String> name) {
        if (result != Result.NOT_ALONG_STRENGTH) return Set.of();
        String material = name.apply(genus == Genus.AXE);
        if (material == null) return Set.of();
        return genus == Genus.SHOVEL ? Set.of("лопата", material) : Set.of(material);
    }

    final void consider(BoryaEntity who, long now, Tools.OnGround drop) {
        Tools.Genus genus = Tools.genus(drop.stack());
        if (drop.fits(who) || onPrepBreakTime(genus, now) || drop.player == null) return;
        Tools.Gift gift = drop.pickUp(who, genus, now);
        pending.temporaryGifts.put(gift.what(), drop.owner());
        wait.add(gift);
        McFriend.LOGGER.info("Боря: инструмент {} от тебя — класть некуда, мешок полон: подержу и верну", gift.what().getItem());
    }

    static boolean accepts(BoryaEntity who, Genus genus) {
        return genus != null && (genus != Genus.AXE || !waitAxe(who));
    }

    static boolean worn(boolean damageable, int max, int damage) {
        return damageable && max > 0 && max - damage < ALMOST * max;
    }

    static <S> List<S> existing(BoryaEntity who, S hand, java.util.function.IntFunction<S> bag,
                                 java.util.function.Predicate<S> match) {
        List<S> all = new ArrayList<>();
        if (match.test(hand)) all.add(hand);
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            S stack = bag.apply(i);
            if (match.test(stack)) all.add(stack);
        }
        return all;
    }

    static <S> S extract(BoryaEntity who, S expected, boolean identity, S empty, S hand,
                          java.util.function.IntFunction<S> bag, java.util.function.Predicate<S> vacant,
                          java.util.function.BiPredicate<S,S> same, Runnable clearHand) {
        if (identity ? hand == expected : same.test(hand, expected)) {
            clearHand.run();
            return hand;
        }
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            S there = bag.apply(i);
            if (!vacant.test(there) && (identity ? there == expected : same.test(there, expected))) {
                Excess.ACCESS.clear(who, i);
                return there;
            }
        }
        return empty;
    }

    final void writePhrases(java.util.function.BiConsumer<String, Long> write) {
        phraseIn.forEach((genus, when) -> write.accept(genus.name, when));
    }

    final void reset(java.util.function.Predicate<String> exists, java.util.function.ToLongFunction<Genus> read) {
        phraseIn.clear();
        for (Genus genus : Genus.values()) {
            if (exists.test(genus.name)) phraseIn.put(genus, read.applyAsLong(genus));
        }
        wait.clear();
        pending.temporaryGifts.clear();
    }

    public static final long BREAK_TIME = 1200L;
    static final double RETURN_DISTANCE_SQUARED = 32.0 * 32.0;
    static final int IN_PLACE = 30;
    static final int WITH_TAKE = 12;
    static final int WAIT_HAND = 60;
    static final double ALMOST = 0.1;
    static final double ANGRY_NEAREST = 16.0;
    final List<Tools.Gift> wait = new ArrayList<>();
    final Map<Tools.Genus, Long> phraseIn = new EnumMap<>(Tools.Genus.class);
    static final int OCCUPIED_RECENTLY = 200;
    private long occupiedIn = -4611686018427387904L;
    public static volatile String lastHintText;

    static boolean waitAxe(BoryaEntity who) {
        Request r2 = who.firewood();
        return r2 != null && r2.step2 == Request.Step.AXE && "топор".equals(r2.question);
    }

    static boolean silent(BoryaEntity who) {
        return Flowers.trouble(who) || who.enemy().nearby(who, 16.0);
    }

    boolean free(BoryaEntity who) {
        return (Flowers.free(who) || Follow.selfStands(who))
            && !(who.tasks().current() instanceof Blocks)
            && (!(who.tasks().current() instanceof Pickup) || ErrandWorld.time(who) - this.occupiedIn > OCCUPIED_RECENTLY);
    }

    private void taskRemember(BoryaEntity who) {
        Task task2 = who.tasks().current();
        if (task2 != null
            && (!Flowers.free(who) || task2 instanceof Blocks)
            && !(task2 instanceof Pickup)
            && !(task2 instanceof Tool)
            && !(task2 instanceof Received)
            && !(task2 instanceof BringBack)
            && !(task2 instanceof HoldsFish)
            && !(task2 instanceof Follow)
            && !againWait(who)
            && !silent(who)) {
            this.occupiedIn = ErrandWorld.time(who);
        }
    }

    private static boolean onPrepMove(BoryaEntity who) {
        return who.tasks().current() instanceof Follow && !Follow.standsWithYou(who);
    }

    private static boolean againWait(BoryaEntity who) {
        Task task2 = who.tasks().current();
        return task2 instanceof Grumble || task2 instanceof GivesWay;
    }

    final boolean onPrepBreakTime(Tools.Genus genus, long now2) {
        Long was = this.phraseIn.get(genus);
        return was != null && now2 - was < BREAK_TIME;
    }

    public void withoutBreakTime() {
        this.phraseIn.clear();
    }

    public void pickedUp(BoryaEntity who, Drops.Taken take) {
        Tools.Genus genus = Tools.genus(take.what());
        if (genus != null && take.from() != null && !waitAxe(who)) {
            long now2 = ErrandWorld.time(who);
            this.wait.add(new Tools.Gift(Tools.single(take.what()), genus, take.from(), now2 - take.age(), now2, false));
            McFriend.LOGGER.info("Боря: инструмент {} от тебя — поднял", take.what().getItem());
        }
    }

    public void tick(BoryaEntity who) {
        loadStacks(who);
        if (!pending.temporaryGifts.isEmpty() && ErrandWorld.age(who) % 20 == 0 && !(who.tasks().current() instanceof Tool)) {
            retryReturns(who);
        }
        this.taskRemember(who);
        if (ErrandWorld.age(who) % 10 == 5) {
            if (!waitAxe(who) && !silent(who)) searchNearby(who, ErrandWorld.time(who));
        }

        if (!this.wait.isEmpty() && !(who.tasks().current() instanceof Tool)) {
            long now2 = ErrandWorld.time(who);
            Tools.Gift first = this.wait.get(0);
            if (silent(who)) {
                this.withoutHand(who, Tools.Mode.SILENT);
            } else if (this.allOnPrepBreakTime(now2)) {
                this.withoutHand(who, Tools.Mode.WITHOUT_HAND);
            } else if (!this.free(who) && !againWait(who)) {
                if (now2 - first.take() >= WITH_TAKE) {
                    this.withoutHand(who, onPrepMove(who) ? Tools.Mode.ON_PREP_MOVE : Tools.Mode.OCCUPIED);
                }
            } else {
                if (now2 - first.take() > WAIT_HAND) {
                    this.withoutHand(who, Tools.Mode.WITHOUT_HAND);
                }
            }
        }
    }

    boolean waitHand(BoryaEntity who) {
        if (!this.wait.isEmpty() && !silent(who) && !waitAxe(who)) {
            long now2 = ErrandWorld.time(who);
            return now2 - this.wait.get(0).take() <= WAIT_HAND && !this.allOnPrepBreakTime(now2);
        } else {
            return false;
        }
    }

    private boolean allOnPrepBreakTime(long now2) {
        for (Tools.Gift p : this.batch()) {
            if (!this.onPrepBreakTime(p.genus(), now2)) {
                return false;
            }
        }

        return true;
    }

    private List<Tools.Gift> batch() {
        Tools.Gift first = this.wait.get(0);
        List<Tools.Gift> batch = new ArrayList<>();

        for (Tools.Gift p : this.wait) {
            if (Math.abs(p.throwName() - first.throwName()) <= IN_PLACE) {
                batch.add(p);
            }
        }

        return batch;
    }

    void withoutHand(BoryaEntity who, Tools.Mode mode2) {
        Tools.Choice choice = this.choice(who, mode2);
        if (choice == null) {
            this.wait.clear();
        } else {
            this.accepted2(who, choice, mode2);
            this.threw2(who, choice);
            if (choice.kind() != null) {
                who.answer2(choice.kind(), choice.offFrom(), choice.mark2());
            }
        }
    }

    static Tools.Result rank(int count, int value, int best, int spare) {
        if (count == 0) return Tools.Result.THANKS;
        if (value > best) return Tools.Result.BEST_IN_DOES;
        if (count == 1) return Tools.Result.STOCK;
        return value > spare ? Tools.Result.BEST_STOCK : Tools.Result.THIRD;
    }

    private static Tools.Result compare(Tools.Group group, List<Tools.GiveBack> back) {
        group.own.sort(Comparator.comparingInt(Tools::weight).reversed());
        int count = group.own.size();
        Tools.Result result = rank(count, Tools.weight(group.selected),
            count == 0 ? 0 : Tools.weight(group.own.get(0)), count < 2 ? 0 : Tools.weight(group.own.get(1)));
        if (result == Tools.Result.THIRD) {
            back.add(new Tools.GiveBack(group.selected, false));
        } else {
            if (count >= 2) {
                int worst = count - 1;
                while (worst >= 0 && FormerOwnerPickaxe.she(group.own.get(worst))) worst--;
                if (worst >= 0) back.add(new Tools.GiveBack(group.own.remove(worst), false));
            }
            group.own.add(group.selected);
        }
        return result;
    }

    Tools.Choice choice(BoryaEntity who, Tools.Mode mode2) {
        if (wait.isEmpty()) return null;

        long now2 = ErrandWorld.time(who);
        List<Tools.Gift> batch = batch();
        Tools.Group group = new Tools.Group();
        for (Tools.Gift gift : batch) {
            if (gift.nowhere()) {
                if (pending.temporaryGifts.containsKey(gift.what())) group.whose.put(gift, gift.what());
            } else {
                group.was.computeIfAbsent(gift.genus(), genus -> Tools.exists(who, genus))
                    .stream().filter(stack -> !group.lifted.contains(stack) && GiftAccess.same(stack, gift.what()))
                    .findFirst().ifPresent(stack -> {
                        group.lifted.add(stack);
                        group.whose.put(gift, stack);
                    });
            }
        }
        group.was.values().forEach(stacks -> stacks.removeIf(group.lifted::contains));

        Map<Tools.Gift, Tools.Result> result2 = new IdentityHashMap<>();
        List<Tools.GiveBack> back = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        for (Tools.Gift gift : batch) {
            group.selected = group.whose.get(gift);
            if (group.selected == null) continue;
            Tools.Result result;
            if (gift.genus() == Tools.Genus.ROD_N) {
                result = !gift.nowhere() && who.fish().angling.level() > 0 ? Tools.Result.THANKS : Tools.Result.ROD_N;
            } else if (!BoryaSack.alongStrength(group.selected)) {
                result = Tools.Result.NOT_ALONG_STRENGTH;
                group.rejected.add(group.selected);
            } else if (gift.nowhere()) {
                result = Tools.Result.NOWHERE;
            } else {
                group.own = group.was.get(gift.genus());
                result = compare(group, back);
            }
            if (result == Tools.Result.ROD_N || result == Tools.Result.NOT_ALONG_STRENGTH || result == Tools.Result.NOWHERE) {
                back.add(new Tools.GiveBack(group.selected, gift.nowhere()));
            }
            result2.put(gift, result);
            word.append(group.selected.getItem()).append(' ').append(result)
                .append(onPrepBreakTime(gift.genus(), now2) ? " (перерыв)" : "").append("; ");
        }
        if (mode2 == Tools.Mode.SILENT) {
            back.removeIf(in -> !in.nowhere());
            group.rejected.clear();
            return new Tools.Choice(null, Collections.emptySet(), GiftAccess.empty(), false, false, back, batch, Collections.emptySet(), batch.get(0).offFrom(), group.rejected, word.toString());
        }

        List<Tools.Gift> loud = new ArrayList<>();

        for (Tools.Gift p : batch) {
            if (result2.containsKey(p) && !this.onPrepBreakTime(p.genus(), now2)) {
                loud.add(p);
            }
        }

        if (loud.isEmpty()) {
            return new Tools.Choice(null, Collections.emptySet(), GiftAccess.empty(), false, false, back, batch, Collections.emptySet(), batch.get(0).offFrom(), group.rejected, word.toString());
        }

        Set<Tools.Genus> sort = new LinkedHashSet<>();
        boolean leftBehind = false;

        for (Tools.Gift p : loud) {
            sort.add(p.genus());
            leftBehind |= result2.get(p).leftBehind();
        }

        Tools.Gift b = loud.get(0);
        group.selected = group.whose.get(b);
        Tools.Result result = result2.get(b);
        if (loud.size() >= 2 && leftBehind) {
            return new Tools.Choice(
                mode2 == Tools.Mode.OCCUPIED ? Lines.GIFT_OCCUPIED : Lines.GIFT_MANY,
                Collections.emptySet(),
                group.selected,
                false,
                false,
                back,
                batch,
                sort,
                batch.get(0).offFrom(),
                group.rejected,
                word.toString()
            );
        }

        if (mode2 == Tools.Mode.OCCUPIED && result.leftBehind()) {
            return new Tools.Choice(Lines.GIFT_OCCUPIED, Collections.emptySet(), group.selected, false, false, back, batch, sort, batch.get(0).offFrom(), group.rejected, word.toString());
        }

        if (result.leftBehind() && Tools.almost(group.selected)) {
            return new Tools.Choice(Lines.GIFT_ALMOST, Collections.emptySet(), group.selected, false, false, back, batch, sort, batch.get(0).offFrom(), group.rejected, word.toString());
        }

        boolean onPrepThing = result.hold() && result != Tools.Result.BEST_STOCK;
        return new Tools.Choice(
            b.genus() == Genus.ROD_N && result == Result.THANKS ? null : result == Result.ROD_N ? Lines.GIFT_ROD_N
                : result == Result.NOWHERE ? Lines.GIFT_NOWHERE
                : result == Result.NOT_ALONG_STRENGTH && b.genus() == Genus.SHOVEL ? Lines.SHOVEL_NOT_CAN
                : Lines.gift2(b.genus().name, result.phrase),
            Tools.mark2(b.genus(), result, group.selected), group.selected, onPrepThing, result.hold(),
            back, batch, sort, batch.get(0).offFrom(), group.rejected, word.toString()
        );
    }

    void accepted2(BoryaEntity who, Tools.Choice choice, Tools.Mode mode2) {
        long now2 = ErrandWorld.time(who);
        this.wait.removeAll(choice.batch());
        if (choice.kind() == Lines.GIFT_ROD_N && choice.offFrom() != null && who.fish().angling.level() == 0) {
            PlayWorld.Actor giver = new PlayWorld.Actor(choice.offFrom());
            if (net.donila.friend.entity.SharedAccess.orders(who, giver.id)) {
                giver.message("R → " + giver.tr("Рыбалка") + " → " + giver.tr("Научить рыбачить"));
            }
        }

        for (Tools.Genus r2 : choice.sort()) {
            this.phraseIn.put(r2, now2);
        }

        if (choice.kind() == null && mode2 != Tools.Mode.SILENT) {
            who.eyes().antic(9, 1.5F);
        }

        choice.notAlongStrength().forEach(s -> {
            Tools.Genus r2 = Tools.genus(s);
            String key = r2 == Tools.Genus.SHOVEL
                ? "mcfriend.gear.no_shovel"
                : (
                    r2 == Tools.Genus.HOE
                        ? "mcfriend.gear.no_hoe"
                        : (
                            r2 == Tools.Genus.PICKAXE
                                ? (
                                    !OpenSkills.mine()
                                        ? "mcfriend.gear.no_pickaxe_branch"
                                        : (!Pickaxe.can() ? "mcfriend.gear.no_pickaxe_learn" : "mcfriend.gear.no_pickaxe")
                                )
                                : "mcfriend.gear.no_axe"
                        )
                );
            lastHintText = key;
            Tools.hint(choice, key);
        });

        McFriend.LOGGER
            .info(
                "Боря: инструменты, {} — {}фраза {}, обратно {} шт.",
                new Object[]{mode2, choice.word(), choice.kind() == null ? "молча" : choice.kind().getPath(), choice.back().size()}
            );
    }

    void threw2(BoryaEntity who, Tools.Choice choice) {
        for (Tools.GiveBack in : choice.back()) {
            if (in.nowhere()) {
                returnTemporary(who, in);
                continue;
            }
            Tools.Group group = new Tools.Group();
            group.selected = Tools.takeOut(who, in.what(), true);
            if (group.selected.isEmpty()) group.selected = Tools.takeOut(who, in.what(), false);
            if (!group.selected.isEmpty()) {
                Toss.underFeet(who, group.selected, ErrandWorld.position(choice.offFrom() != null ? choice.offFrom() : who));
            }
        }
    }

    enum Result {
        THANKS("thanks"),
        STOCK("spare"),
        THIRD("third"),
        BEST_STOCK("better_spare"),
        BEST_IN_DOES("better_main"),
        NOT_ALONG_STRENGTH("too_good"),
        ROD_N(null),
        NOWHERE(null);

        final String phrase;

        Result(String phrase) {
            this.phrase = phrase;
        }

        boolean leftBehind() {
            return this == THANKS || this == STOCK || this == BEST_STOCK || this == BEST_IN_DOES;
        }

        boolean hold() {
            return this == THIRD || this == BEST_STOCK || this == NOT_ALONG_STRENGTH || this == ROD_N || this == NOWHERE;
        }
    }

    public enum Genus {
        PICKAXE("pickaxe"),
        AXE("axe"),
        SHOVEL("shovel"),
        HOE("hoe"),
        ROD_N("rod");

        final String name;

        Genus(String name) {
            this.name = name;
        }
    }
}
