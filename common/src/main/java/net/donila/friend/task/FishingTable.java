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
        return Math.round(20 * EnchantmentHelper.getFishingTimeReduction(world, rod, cat));
    }

    static int luck(ServerLevel world, ItemStack rod, BoryaEntity cat) {
        return EnchantmentHelper.getFishingLuckBonus(world, rod, cat);
    }

    static boolean named(ItemStack item) {
        return item.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
    }

    static List<ItemStack> loot(ServerLevel world, LootParams context) {
        return world.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(context);
    }
}
