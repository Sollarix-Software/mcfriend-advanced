package net.donila.friend.task;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.module.SeasonAccess;
import net.minecraft.block.AbstractGlassBlock;
import net.minecraft.block.Block;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.tag.Tag;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;

public final class SeasonalWork extends SeasonCycle {
    static long dayTime(BoryaEntity who) {
        return who.getEntityWorld().getTimeOfDay();
    }

    static LocalSeason localSeason(BoryaEntity who) {
        ServerWorld world = (ServerWorld)who.getEntityWorld();
        SeasonAccess.Calendar calendar = SeasonAccess.calendar(world, world.getRegistryKey(), world.getTime(), true);
        if (calendar == null) return null;
        Object biome = world.getRegistryManager().get(Registry.BIOME_KEY)
            .getKey(world.getBiome(who.getBlockPos())).orElse(null);
        if (!SeasonAccess.legacyBiome(biome, false)) return null;
        boolean tropical = SeasonAccess.legacyBiome(biome, true);
        String dimension = world.getRegistryKey().getValue().toString();
        return new LocalSeason(calendar, tropical, dimension);
    }

    static Reserves reserves(BoryaEntity who) {
        ServerWorld world = (ServerWorld)who.getEntityWorld();
        return reserves(who, () -> WoodenThings.chestHome(who, world), pos -> {
            Object block = world.getBlockEntity(pos);
            return block instanceof Inventory ? (Inventory)block : null;
        }, Inventory::size, Inventory::getStack, Food::edible, WoodenThings::log, ItemStack::getCount);
    }

    @SuppressWarnings("unchecked")
    static boolean canPlant(ServerWorld world, BlockPos pos, Block crop) {
        return plantingAllowed(() -> SeasonAccess.calendar(world, world.getRegistryKey(), world.getTime(), true) == null
                || SeasonAccess.fertile(Registry.BLOCK.getId(crop).toString(), crop.getDefaultState(), world, pos, true), () -> {
            Object tag = SeasonAccess.greenhouseTag(true);
            return height -> {
                Block cover = world.getBlockState(pos.up(height)).getBlock();
                return tag == null ? cover instanceof AbstractGlassBlock : cover.isIn((Tag<Block>)tag);
            };
        });
    }

    public static void save(BoryaEntity who, NbtCompound tag) {
        saveSeasons(who, new CompanionTag(tag));
    }

    public static void load(BoryaEntity who, NbtCompound tag) {
        loadSeasons(who, new CompanionTag(tag));
    }
}
