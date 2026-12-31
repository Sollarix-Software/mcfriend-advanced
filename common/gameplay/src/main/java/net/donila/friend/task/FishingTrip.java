package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.LivingSocial;
import net.donila.friend.entity.SharedAccess;

/** One cast at a time. Nothing is paid out until a safe, loaded water tile and a real rod are rechecked. */
final class FishingTrip {
    final BoryaEntity who;
    final PlayWorld.Actor owner;
    private final String order;
    private final long started;
    private final Angling progress;
    private PlayWorld.Site site;
    private long bite;
    private int caught;
    private boolean done;
    private boolean displaying;

    private FishingTrip(BoryaEntity who, PlayWorld.Actor owner, String order) {
        this.who = who;
        this.owner = owner;
        this.order = order;
        this.started = ErrandWorld.time(who);
        this.progress = who.fish().angling;
    }

    static FishingTrip request(BoryaEntity who, PlayWorld.Actor owner, String order) {
        FishingTrip trip = new FishingTrip(who, owner, order);
        int tier = trip.progress.level();
        switch (order) {
            case "fun_fish_teach":
                if (tier > 0) return null;
                owner.tell("Поймай три рыбы на глазах у спутника");
                return trip;
            case "fun_fish_cook":
                if (tier < 8) return null;
                return trip;
            case "fun_fish_lake":
                if (tier < 6 || trip.progress.water.isEmpty()) return null;
                break;
            case "fun_fish_together":
                if (tier < 1) return null;
                break;
            case "fun_fish_sunset":
                if (WalkGifts.timeOfDay(who) % 24000L >= 12000L) {
                    owner.tell("Уже стемнело");
                    return null;
                }
                // fall through
            case "fun_fish_ten":
                if (tier < 6) return null;
                break;
            case "tournament":
                if (tier < 1) return null;
                break;
            default: return null;
        }
        if (!PlayWorld.hasRod(who)) {
            owner.tell("Дай Боре удочку");
            return null;
        }
        if (!PlayWorld.space(who)) {
            owner.tell("Проверь берег, удочку и место в мешке");
            return null;
        }
        trip.site = PlayWorld.shore(who, trip.progress, "fun_fish_lake".equals(order), "tournament".equals(order));
        if (trip.site == null) {
            owner.tell("Нет безопасного берега рядом");
            return null;
        }
        return trip;
    }

    boolean valid() {
        if (done || !Pastimes.safe(who) || !owner.active(who)
                || !SharedAccess.orders(who, owner.id)) return false;
        long age = ErrandWorld.time(who) - started;
        if (age < 0 || age > 24000 || age > 60 && !(who.tasks().current() instanceof LeisureTask)) return false;
        if ("fun_fish_sunset".equals(order) && WalkGifts.timeOfDay(who) % 24000L >= 12000L) return false;
        return owner.near(who, progress.level() < 6 || "fun_fish_together".equals(order) ? 16 : 128);
    }

    void lesson() {
        if (!"fun_fish_teach".equals(order) || !valid() || !owner.visibleTo(who) || !owner.near(who, 12)) return;
        progress.lessons = Math.min(3, progress.lessons + 1);
        HouseholdAccess.swing(who);
        owner.message(owner.tr("Наблюдение") + " " + progress.lessons + "/3");
        if (progress.level() > 0) {
            owner.tell("Теперь я умею рыбачить!");
            if (!PlayWorld.hasRod(who)) owner.tell("Дай Боре удочку");
            LivingSocial.record(who, owner.id, "lesson", "Ученик");
            stop();
        }
    }

    void tick() {
        if (!valid()) { stop(); return; }
        if ("fun_fish_teach".equals(order)) {
            owner.lookAtMe(who);
            return;
        }
        if ("fun_fish_cook".equals(order)) {
            owner.tell(PlayWorld.cook(who) ? "Улов в печи" : "Нужны рыба и свободная печь с топливом");
            stop();
            return;
        }
        cast(null);
        if (done || caught >= 10 && ("fun_fish_ten".equals(order) || "fun_fish_lake".equals(order))) stop();
    }

    boolean displaying() { return displaying; }

    void clearDisplay() {
        if (displaying) who.setHandLight(GiftAccess.empty());
        displaying = false;
    }

    void cast(PastimeRound tournament) {
        if (done) { clearDisplay(); return; }
        long now = ErrandWorld.time(who);
        if (!site.ready(who)) {
            clearDisplay();
            if (now - started > 600 || !site.approach(who, now)) {
                owner.tell("Нет безопасного берега рядом");
                done = true;
            }
            return;
        }
        if (!site.available(who) || !PlayWorld.hasRod(who) || !PlayWorld.space(who)) {
            owner.tell("Проверь берег, удочку и место в мешке");
            done = true;
            return;
        }
        if (!displaying && GiftAccess.offhand(who).isEmpty()) {
            // Render a detached copy. The usable rod stays in the bag and can only be worn out there.
            who.setHandLight(PlayWorld.rod(who).copy());
            displaying = true;
        }
        site.faceWater(who);
        if (bite == 0) {
            bite = now + site.delay(who, progress.level());
            HouseholdAccess.swing(who);
        }
        if (now % 10 == 0) site.bubbles(who, now >= bite - 20);
        if (now < bite) return;
        bite = 0;
        HouseholdAccess.swing(who);
        if (progress.level() < 3 && IdleWorld.random(who).nextInt(8) == 0) {
            owner.tell("Уплыла!");
            return;
        }
        int tier = progress.level();
        boolean firstFish = progress.favorite() < 0;
        int points = site.reel(who, progress);
        if (points < 0) { done = true; return; }
        if (points > 0 && points < 5) caught++;
        if (points > 0) who.earReaction(net.donila.friend.entity.EarStyle.JOY, 35);
        if (tournament != null) tournament.catchFish(ErrandWorld.id(who), points);
        if (tier != progress.level()) owner.tell(PastimeRules.SKILLS[progress.level() - 1]);
        if (firstFish && progress.favorite() >= 0) LivingSocial.record(who, owner.id, "fish", "Улов");
        if (points == 5) LivingSocial.record(who, owner.id, "treasure", "Сокровища");
        owner.message(who.getName().getString() + " · " + owner.tr("Улов") + " " + caught);
    }

    void stop() { Pastimes.cancel(who); }
    void release() {
        done = true;
        clearDisplay();
        who.stop();
        if (owner.active(who)) owner.message(Pastimes.stats(who, owner.id));
    }
}
