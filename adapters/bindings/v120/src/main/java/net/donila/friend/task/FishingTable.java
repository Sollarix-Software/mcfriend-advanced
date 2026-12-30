package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;

final class FishingTable {
    private FishingTable() {}

    static int lure(ServerLevel world, ItemStack rod, BoryaEntity cat) {
        return 100 * EnchantmentHelper.getFishingSpeedBonus(rod);
    }

    static int luck(ServerLevel world, ItemStack rod, BoryaEntity cat) {
        return EnchantmentHelper.getFishingLuckBonus(rod);
    }

    static boolean named(ItemStack item) {
        return item.hasCustomHoverName();
    }

    static List<ItemStack> loot(ServerLevel world, LootParams context) {
        return world.getServer().getLootData().getLootTable(BuiltInLootTables.FISHING).getRandomItems(context);
    }
}
