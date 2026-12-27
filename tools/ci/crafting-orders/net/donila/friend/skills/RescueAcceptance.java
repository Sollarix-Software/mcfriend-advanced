package net.donila.friend.skills;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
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
            var who = Objects.requireNonNull(ModEntities.BORYA.create(level));
            who.setOwnerId(owner.getUUID());
            who.bag().setItem(0, new ItemStack(Items.DIAMOND, initial));
            check(FriendshipLoot.rescue(who, new ItemStack(Items.DIAMOND)).isEmpty(), "rescue");
            CompoundTag saved = new CompoundTag();
            FriendshipLoot.save(who, saved);
            FriendshipLoot.load(who, saved);
            check(!FriendshipLoot.returnTo(who, player(level, 2)), "foreign player");
            check(FriendshipLoot.returnTo(who, owner), "owner");
            check(!FriendshipLoot.returnTo(who, owner), "repeat");
            check(owner.getInventory().countItem(Items.DIAMOND) == 1, "only new diamond returned");
            check(who.bag().getItem(0).getCount() == initial, "old stack intact");
        }

        var owner = player(level, 3);
        var who = Objects.requireNonNull(ModEntities.BORYA.create(level));
        who.setOwnerId(owner.getUUID());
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
        var pos = level.getSharedSpawnPos().above(8);
        owner.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        var who = Objects.requireNonNull(ModEntities.BORYA.create(level));
        who.setOwnerId(owner.getUUID());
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

    private static ServerPlayer player(ServerLevel level, long id) {
        return new ServerPlayer(level.getServer(), level, new GameProfile(new UUID(0, id), "Owner" + id),
            ClientInformation.createDefault());
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
