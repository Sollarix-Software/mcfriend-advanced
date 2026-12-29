package net.donila.friend.task;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.module.FriendModules;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;

public final class PersonalLootTest {
    private static ServerPlayer player(ServerLevel level, int id) {
        return new ServerPlayer(level.getServer(), level, new GameProfile(new UUID(170, id), "Owner" + id), ClientInformation.createDefault()) {
            @Override public void displayClientMessage(Component text, boolean overlay) {}
        };
    }

    public static void run(ServerLevel level) {
        var first = player(level, 1);
        var second = player(level, 2);
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(5);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        who.moveTo(x + .5, y, z + 1.5, 0, 0);
        first.moveTo(x + .5, y, z + 2.5, 180, 0);
        second.moveTo(x + .5, y, z + 2.5, 180, 0);
        who.home().setDown2(new HomeMemory.Home(x, z, y - 2, y + 2,
            new float[]{x-3, x+4, x+4, x-3}, new float[]{z-3, z-3, z+4, z+4},
            HomeGuess.Tier.HOME, 1, true, 1, first.getUUID()));
        who.home2();
        if (!(who.tasks().lootr instanceof LootrOrder order)) {
            throw new AssertionError("Expected the companion's Lootr integration");
        }
        require(order.action(second, who) == null, "foreign profile");
        FriendModules.setOption("lootr", false);
        require(order.action(first, who) == null, "disabled");
        FriendModules.setOption("lootr", true);
        for (String type : new String[]{"lootr_chest", "lootr_barrel"}) {
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("lootr", type));
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            var target = level.getBlockEntity(pos);
            var provider = (ILootrBlockEntity) target;
            provider.setLootTableInternal(BuiltInLootTables.SIMPLE_DUNGEON, 170L);
            var mine = LootrAPI.getInventory(provider, first);
            var theirs = LootrAPI.getInventory(provider, second);
            require(mine != null && theirs != null && mine != theirs, "distinct inventories");
            mine.clearContent();
            theirs.clearContent();
            mine.setItem(0, new ItemStack(Items.DIAMOND, 3));
            mine.setItem(1, new ItemStack(Items.GOLD_INGOT, 4));
            theirs.setItem(0, new ItemStack(Items.EMERALD, 9));
            for (int i = 0; i < BoryaSkills.bagSlots(); i++) who.bag().setItem(i, new ItemStack(Items.DIRT, 64));
            require(!order.choose(first, who, "lootr_collect") && mine.getItem(0).getCount() == 3, "full bag");
            who.bag().setItem(0, ItemStack.EMPTY);
            if (type.equals("lootr_chest")) {
                level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
                require(!order.choose(first, who, "lootr_collect"), "blocked lid");
                level.removeBlock(pos.above(), false);
            }
            require(order.choose(first, who, "lootr_collect"), "order " + type);
            require(order.collect(who, second, target) == 0, "unauthorized collection");
            require(order.collect(who, first, target) == 3 && mine.getItem(1).getCount() == 4, "partial pickup");
            require(order.choose(first, who, "lootr_cancel"), "stop");
            first.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 63));
            who.bag().getItem(0).grow(2);
            order.deliver(who, first);
            require(first.getInventory().countItem(Items.DIAMOND) == 66
                && who.bag().getItem(0).getCount() == 2, "partial stack and unrelated pickup");
            who.bag().setItem(0, ItemStack.EMPTY);
            order.end(who);
            require(order.choose(first, who, "lootr_collect"), "revisit");
            require(order.collect(who, first, target) == 4, "remaining loot");
            order.deliver(who, first);
            require(order.collect(who, first, target) == 0, "empty on repeat");
            require(LootrAPI.getInventory(provider, first).isEmpty()
                    && LootrAPI.getInventory(provider, second).countItem(Items.EMERALD) == 9, "no cross-profile changes");
            require(first.getInventory().countItem(Items.DIAMOND) == 66
                    && first.getInventory().countItem(Items.GOLD_INGOT) == 4, "exact delivery");
            order.end(who);
            first.getInventory().clearContent();
            level.removeBlock(pos, false);
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new IllegalStateException(message);
    }
}
