package net.donila.friend.skills;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class RescueAcceptance {
    public static void run(ServerLevel level) {
        for (int initial : new int[]{63, 64}) {
            var owner = player(level, 1);
            var who = companion(level, owner);
            who.bag().setItem(0, new ItemStack(Items.DIAMOND, initial));
            check(FriendshipLoot.rescue(who, new ItemStack(Items.DIAMOND)).isEmpty(), "rescue");
            CompoundTag saved = new CompoundTag();
            FriendshipLoot.save(who, saved);
            FriendshipLoot.load(who, saved);
            check(FriendshipLoot.hasRescued(who), "saved rescue");
            check(!FriendshipLoot.returnTo(who, player(level, 2)), "nearby foreign player");
            owner.moveTo(who.getX() + 6, who.getY(), who.getZ(), 0, 0);
            check(!FriendshipLoot.returnTo(who, owner), "owner outside handover range");
            owner.moveTo(who.getX() + 5, who.getY(), who.getZ(), 0, 0);
            check(FriendshipLoot.returnTo(who, owner), "owner at handover range");
            check(!FriendshipLoot.returnTo(who, owner), "repeat");
            check(owner.getInventory().countItem(Items.DIAMOND) == 1, "only new diamond returned");
            check(who.bag().getItem(0).getCount() == initial, "old stack intact");
        }

        var owner = player(level, 3);
        var who = companion(level, owner);
        who.bag().setItem(0, new ItemStack(Items.DIAMOND, 2));
        CompoundTag old = new CompoundTag();
        old.putIntArray("rescuedLootOwner", new int[]{0, 0, 1, -1, 999});
        FriendshipLoot.load(who, old);
        who.bag().getItem(0).grow(1);
        who.bag().setItem(1, new ItemStack(Items.GOLD_INGOT));
        CompoundTag migrated = new CompoundTag();
        FriendshipLoot.save(who, migrated);
        FriendshipLoot.load(who, migrated);
        check(FriendshipLoot.returnTo(who, owner), "legacy rescue survives resave");
        check(owner.getInventory().countItem(Items.DIAMOND) == 2, "legacy count");
        check(who.bag().getItem(0).getCount() == 1 && who.bag().getItem(1).is(Items.GOLD_INGOT), "later additions");
        System.out.println("CI_RESCUE_AMOUNTS_OK");
        for (int apples : new int[]{64, 63, 61}) checkGift(level, apples);
        System.out.println("CI_GIFT_REMAINDER_OK");
    }

    private static void checkGift(ServerLevel level, int apples) {
        var owner = player(level, 4);
        var who = companion(level, owner);
        for (int i = 0; i < 36; i++) owner.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        owner.getInventory().setItem(1, new ItemStack(Items.APPLE, apples));
        who.friendshipState().pendingGift = new ItemStack(Items.APPLE, 3);
        who.friendshipState().giftOffered = true;
        UseEntityCallback.EVENT.invoker().interact(owner, level, InteractionHand.OFF_HAND, who, null);
        check(!who.friendshipState().giftOffered && who.friendshipState().pendingGift.isEmpty(), "claimed once");
        var drops = level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(4),
            item -> item.isAlive() && item.getItem().is(Items.APPLE));
        int dropped = drops.stream().mapToInt(item -> item.getItem().getCount()).sum();
        check(owner.getInventory().countItem(Items.APPLE) == 64, "accepted portion");
        check(dropped == apples + 3 - 64, "gift remainder");
        drops.forEach(ItemEntity::discard);
    }

    public static void beforeRestart(ServerLevel level, CompoundTag root) {
        var owner = player(level, 81);
        var who = companion(level, owner);
        long now = level.getGameTime();
        try (var scope = WorldSkills.activate(who)) {
            OpenSkills.opens2(OpenSkills.BORYA, FriendshipRules.UNLOCK);
            OpenSkills.opens2(FriendshipRules.BRANCH, FriendshipRules.QUICK_RECONCILE);
            var skills = WorldSkills.get();
            skills.friendshipDay = level.getDayTime() / FriendshipRules.DAY_TICKS;
            skills.friendshipDayXp = 0;
            for (int ticks : new int[]{1, 2, 100}) {
                int before = skills.friendshipDayXp;
                skills.friendshipCooldowns.remove("peace");
                who.friendshipState().apologyUntil = 0;
                who.playerHits().restore(java.util.Map.of(owner.getUUID(), now + ticks), now);
                check(FriendshipMind.apologize(who, owner), "accept apology " + ticks);
                check(!FriendshipMind.apologize(who, owner), "duplicate apology " + ticks);
                check(who.playerHits().activeRefusals(now).get(owner.getUUID()) == now + Math.max(1, ticks / 2),
                        "refusal time " + ticks);
                check(skills.friendshipDayXp == before + FriendshipRules.XP_GIFT_OR_PEACE, "peace xp " + ticks);
            }
            skills.friendshipCooldowns.remove("peace");
            skills.friendshipDayXp = FriendshipRules.DAILY_XP_CAP - 1;
            who.friendshipState().apologyUntil = 0;
            check(FriendshipMind.apologize(who, owner), "capped apology");
            check(skills.friendshipDayXp == FriendshipRules.DAILY_XP_CAP, "daily cap");
            who.playerHits().clearRefusal(owner.getUUID());
            who.friendshipState().giftOffered = true;
            who.friendshipState().giftOfferUntil = now + 2400;
            who.friendshipState().pendingGift = new ItemStack(Items.APPLE, 3);
            var state = new CompoundTag();
            FriendshipLoot.save(who, state);
            root.put("FriendshipProbe", state);
            root.putLong("PeaceUntil", skills.friendshipCooldowns.get("peace"));
            System.out.println("CI_APOLOGY_OK ticks=1,2,100 cap=" + skills.friendshipDayXp);
        }
    }

    public static void afterRestart(ServerLevel level, CompoundTag root) {
        var owner = player(level, 81);
        var who = companion(level, owner);
        try (var scope = WorldSkills.activate(who)) {
            var skills = WorldSkills.get();
            check(skills.friendshipDayXp == FriendshipRules.DAILY_XP_CAP, "daily cap restored");
            check(java.util.Objects.equals(skills.friendshipCooldowns.get("peace"), root.getLong("PeaceUntil")),
                    "peace cooldown restored");
            skills.friendshipDayXp = 0; // Isolate the source cooldown from the daily cap.
            check(!FriendshipEvents.addXp(who, owner, 1, "peace", FriendshipRules.CD_GIFT_OR_PEACE), "relogin cooldown");
            FriendshipLoot.load(who, root.getCompound("FriendshipProbe"));
            check(who.friendshipState().apologyUntil > level.getGameTime(), "apology cooldown restored");
            check(who.friendshipState().giftOffered && who.friendshipState().giftOfferUntil > level.getGameTime(), "offer restored");
            for (int i = 0; i < 2; i++)
                UseEntityCallback.EVENT.invoker().interact(owner, level, InteractionHand.OFF_HAND, who, null);
            check(owner.getInventory().countItem(Items.APPLE) == 3, "pending gift issued exactly once");
            var saved = new CompoundTag();
            FriendshipLoot.save(who, saved);
            check(!saved.contains("pendingGift"), "no replay after saving again");
            System.out.println("CI_GIFT_RESTART_OK apples=3");
        }
    }

    private static ServerPlayer player(ServerLevel level, long id) {
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(new UUID(0, id), "Owner" + id),
            ClientInformation.createDefault());
        var pos = level.getSharedSpawnPos().above(8);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        return player;
    }

    // EntityType.create leaves the companion at the origin, while a player starts near world spawn.
    private static BoryaEntity companion(ServerLevel level, ServerPlayer owner) {
        var who = Objects.requireNonNull(ModEntities.BORYA.create(level));
        who.setOwnerId(owner.getUUID());
        who.moveTo(owner.getX() + 1, owner.getY(), owner.getZ(), 0, 0);
        return who;
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
