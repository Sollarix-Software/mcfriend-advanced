package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class FishingTable {
    private FishingTable() {}

    static int lure(ServerWorld world, ItemStack rod, BoryaEntity cat) {
        return EnchantmentHelper.getLure(rod) * 100;
    }

    static List<ItemStack> roll(ServerWorld world, BoryaEntity cat, ItemStack rod, BlockPos pool, boolean open) {
        int luck = EnchantmentHelper.getLuckOfTheSea(rod);
        LootContext context = new LootContext.Builder(world).random(world.random)
            .parameter(LootContextParameters.ORIGIN, Vec3d.ofCenter(pool))
            .parameter(LootContextParameters.TOOL, rod)
            .parameter(LootContextParameters.THIS_ENTITY, cat)
            .luck(luck).build(LootContextTypes.FISHING);
        // 1.16 hooks require a real player. Roll the vanilla pools without commandeering a player's cast.
        int fish = Math.max(0, 85 - luck), junk = Math.max(0, 10 - 2 * luck), treasure = open ? 5 + 2 * luck : 0;
        int choice = world.random.nextInt(Math.max(1, fish + junk + treasure));
        Identifier poolId = choice < junk ? LootTables.FISHING_JUNK_GAMEPLAY
            : choice < junk + fish ? LootTables.FISHING_FISH_GAMEPLAY : LootTables.FISHING_TREASURE_GAMEPLAY;
        return world.getServer().getLootManager().getTable(poolId).generateLoot(context);
    }

    static void snow(ServerWorld world, BoryaEntity cat, LivingEntity target) {
        SnowballEntity snowball = new SnowballEntity(world, cat);
        double rise = target.getY() + target.getHeight() * .55 - snowball.getY() + cat.squaredDistanceTo(target) * .008;
        snowball.setVelocity(target.getX() - cat.getX(), rise, target.getZ() - cat.getZ(), 1.4F, 3F);
        world.spawnEntity(snowball);
    }
}
