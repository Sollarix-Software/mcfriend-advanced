package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipEvents;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;

/** Подарок после прогулки: не чаще раза в сутки, редкий тир — раз в 100 минут. */
abstract class WalkingGiftTask implements Task {
    private static final String[] COZY = {
        "poppy", "dandelion", "cornflower", "lily_of_the_valley",
        "sweet_berries", "feather", "glow_berries", "apple"
    };
    private static final String[] PLEASANT = {
        "iron_nugget", "honeycomb", "glow_ink_sac", "amethyst_shard",
        "book", "moss_block", "arrow"
    };
    private static final String[] RARE = {
        "name_tag", "music_disc_cat", "music_disc_blocks", "music_disc_chirp",
        "music_disc_far", "music_disc_mall", "music_disc_mellohi", "music_disc_stal",
        "music_disc_strad", "music_disc_ward", "music_disc_wait", "saddle",
        "compass", "clock"
    };

    private final HelpApproach approach = new HelpApproach();
    private final ErrandWorld.Recipient owner = new ErrandWorld.Recipient();

    @Override
    public String name() {
        return "Подарки с прогулок";
    }

    @Override
    public int rank() {
        return 8;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!approach.ready(who)) return false;
        if (!FriendshipProgress.unlocked() || !ErrandWorld.server(who) || WalkGifts.offered(who)) return false;
        owner.player = FriendshipOwner.owner(who);
        return owner.player != null && FriendshipEvents.active(FriendshipRules.WALK_GIFTS, who, owner.player)
            && !who.keepsDistance(ErrandWorld.id(owner.player))
            && FriendshipProgress.lastGiftDay() != day(who)
            && !who.byHome() && who.distanceTo(owner.player) <= 6.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (owner.player == null || !owner.player.isAlive() || !ErrandWorld.sameLevel(owner.player, who)
            || who.keepsDistance(ErrandWorld.id(owner.player))
            || !FriendshipOwner.perkFor(who, owner.player) || !ErrandWorld.server(who)) {
            end(who);
            return;
        }
        if (who.distanceTo(owner.player) > 3.0 || !ErrandWorld.visible(who, owner.player)) {
            if (!approach.advance(who, owner.player.getX(), owner.player.getY(), owner.player.getZ(), 1.0)) end(who);
            return;
        }
        long day = day(who);
        boolean rareReady = FriendshipProgress.rareGiftReady();
        int learned = 0;
        for (String id : FriendshipRules.NODES) {
            if (FriendshipProgress.learned(id)) {
                learned++;
            }
        }
        // Числовой кармы 1.1.5 ещё нет: ступень подарка опирается на число открытых узлов дружбы.
        int relation = learned >= 7 ? 90 : learned >= 5 ? 80 : 70;
        int tier = FriendshipRules.giftTier(relation, learned, IdleWorld.random(who).nextInt(100), rareReady);
        String[] pool = tier == 3 ? RARE : tier == 2 ? PLEASANT : COZY;
        String id = pool[IdleWorld.random(who).nextInt(pool.length)];
        int count = tier == 3 ? 1 : 1 + IdleWorld.random(who).nextInt(tier == 2 ? 2 : 3);
        FriendshipMind.offerGift(who, owner.player, WalkGifts.gift(id, count));
        FriendshipProgress.recordGift(day, tier == 3);
        owner.player = null;
    }

    @Override
    public void end(BoryaEntity who) {
        owner.player = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return owner.player == null;
    }

    private static long day(BoryaEntity who) {
        return WalkGifts.timeOfDay(who) / FriendshipRules.DAY_TICKS;
    }
}
