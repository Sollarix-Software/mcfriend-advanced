package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Подарок после прогулки: не чаще раза в сутки, редкий тир — раз в 100 минут. */
final class WalkGifts implements Task {
    private final HelpApproach approach = new HelpApproach();
    private PlayerEntity owner;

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
        if (!FriendshipProgress.unlocked()) return false;
        PlayerEntity player = FriendshipOwner.owner(who);
        if (player == null || !(who.getEntityWorld() instanceof ServerWorld)
            || !FriendshipProgress.active(FriendshipRules.WALK_GIFTS, who, player)
            || who.friendshipState().hasGift()) {
            return false;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        long day = world.getTimeOfDay() / FriendshipRules.DAY_TICKS;
        if (FriendshipProgress.lastGiftDay() == day) {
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
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.owner == null || !owner.isAlive() || owner.getEntityWorld() != who.getEntityWorld()
            || !FriendshipOwner.perkFor(who, owner) || !(who.getEntityWorld() instanceof ServerWorld)) {
            end(who);
            return;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (who.distanceTo(this.owner) > 3.0 || !who.canSee(owner)) {
            if (!approach.advance(who, owner.getX(), owner.getY(), owner.getZ(), 1.0)) end(who);
            return;
        }
        long day = world.getTimeOfDay() / FriendshipRules.DAY_TICKS;
        boolean rareReady = FriendshipProgress.rareGiftReady();
        int learned = 0;
        for (String id : FriendshipRules.NODES) {
            if (FriendshipProgress.learned(id)) {
                learned++;
            }
        }
        // Числовой кармы 1.1.5 ещё нет: ступень подарка опирается на число открытых узлов дружбы.
        int relation = learned >= 7 ? 90 : learned >= 5 ? 80 : 70;
        int tier = FriendshipRules.giftTier(relation, learned, who.getRandom().nextInt(100), rareReady);
        ItemStack gift = gift(who, tier);
        FriendshipMind.offerGift(who, this.owner, gift);
        FriendshipProgress.recordGift(day, tier == 3);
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
            Items.SWEET_BERRIES, Items.FEATHER, Items.WHEAT, Items.APPLE};
        return items[who.getRandom().nextInt(items.length)];
    }

    private static Item pleasant(BoryaEntity who) {
        Item[] items = {Items.IRON_NUGGET, Items.HONEYCOMB, Items.INK_SAC, Items.QUARTZ,
            Items.BOOK, Items.VINE, Items.ARROW};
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
