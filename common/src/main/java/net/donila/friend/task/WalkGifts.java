package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.donila.friend.skills.WorldSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Подарок после прогулки: не чаще раза в сутки, редкий тир — раз в 100 минут. */
final class WalkGifts implements Task {
    private Player owner;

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
        Player player = FriendshipOwner.owner(who);
        if (player == null || !(who.level() instanceof ServerLevel world)
            || !FriendshipProgress.active(FriendshipRules.WALK_GIFTS, who, player)
            || who.friendshipState().giftOffered) {
            return false;
        }
        long day = world.getDayTime() / FriendshipRules.DAY_TICKS;
        if (WorldSkills.get().lastGiftDay == day) {
            return false;
        }
        boolean outing = !who.byHome() && who.distanceTo(player) <= 6.0;
        if (!outing) {
            return false;
        }
        this.owner = player;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.owner == null || !(who.level() instanceof ServerLevel world)) {
            return;
        }
        who.getNavigation().moveTo(this.owner, 1.0);
        if (who.distanceTo(this.owner) > 3.0) {
            return;
        }
        WorldSkills skills = WorldSkills.get();
        long day = world.getDayTime() / FriendshipRules.DAY_TICKS;
        boolean rareReady = skills.rareGiftActiveTicks >= FriendshipRules.RARE_GIFT_ACTIVE_TICKS;
        int learned = 0;
        for (String id : FriendshipRules.NODES) {
            if (FriendshipProgress.learned(id)) {
                learned++;
            }
        }
        int karma = 70;
        int tier = FriendshipRules.giftTier(karma, learned, who.getRandom().nextInt(100), rareReady);
        ItemStack gift = gift(who, tier);
        FriendshipMind.offerGift(who, this.owner, gift);
        skills.lastGiftDay = day;
        if (tier == 3) {
            skills.lastRareGiftDay = day;
            skills.rareGiftActiveTicks = 0;
        }
        skills.changed();
        this.owner = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.owner = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.owner == null;
    }

    private static ItemStack gift(BoryaEntity who, int tier) {
        return switch (tier) {
            case 3 -> new ItemStack(rare(who));
            case 2 -> new ItemStack(pleasant(who), 1 + who.getRandom().nextInt(2));
            default -> new ItemStack(cozy(who), 1 + who.getRandom().nextInt(3));
        };
    }

    private static Item cozy(BoryaEntity who) {
        Item[] items = {Items.POPPY, Items.DANDELION, Items.CORNFLOWER, Items.LILY_OF_THE_VALLEY,
            Items.SWEET_BERRIES, Items.FEATHER, Items.GLOW_BERRIES, Items.APPLE};
        return items[who.getRandom().nextInt(items.length)];
    }

    private static Item pleasant(BoryaEntity who) {
        Item[] items = {Items.IRON_NUGGET, Items.HONEYCOMB, Items.GLOW_INK_SAC, Items.AMETHYST_SHARD,
            Items.BOOK, Items.MOSS_BLOCK, Items.ARROW};
        return items[who.getRandom().nextInt(items.length)];
    }

    private static Item rare(BoryaEntity who) {
        Item[] items = {Items.NAME_TAG, Items.MUSIC_DISC_CAT, Items.MUSIC_DISC_BLOCKS, Items.MUSIC_DISC_CHIRP,
            Items.MUSIC_DISC_FAR, Items.MUSIC_DISC_MALL, Items.MUSIC_DISC_MELLOHI, Items.MUSIC_DISC_STAL,
            Items.MUSIC_DISC_STRAD, Items.MUSIC_DISC_WARD, Items.MUSIC_DISC_WAIT, Items.SADDLE,
            Items.COMPASS, Items.CLOCK};
        return items[who.getRandom().nextInt(items.length)];
    }
}
