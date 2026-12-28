package net.donila.friend.task;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.platform.ResourceIds;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.module.SeasonAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class SeasonalWork extends SeasonCycle {
    private static final TagKey<Biome> BLACKLISTED = TagKey.create(Registries.BIOME, ResourceIds.of(ID, "blacklisted_biomes"));
    private static final TagKey<Biome> TROPICAL = TagKey.create(Registries.BIOME, ResourceIds.of(ID, "tropical_biomes"));

    static long dayTime(BoryaEntity who) {
        return who.level().getDayTime();
    }

    static LocalSeason localSeason(BoryaEntity who) {
        ServerLevel world = (ServerLevel)who.level();
        SeasonAccess.Calendar calendar = SeasonAccess.calendar(world, world.dimension(), world.getGameTime(), false);
        if (calendar == null) return null;
        var biome = world.getBiome(who.blockPosition());
        if (biome.is(BLACKLISTED)) return null;
        boolean tropical = biome.is(TROPICAL);
        String dimension = world.dimension().location().toString();
        return new LocalSeason(calendar, tropical, dimension);
    }

    static Reserves reserves(BoryaEntity who) {
        ServerLevel world = (ServerLevel)who.level();
        return reserves(who, () -> WoodenThings.chestHome(who, world), pos -> {
            Object block = world.getBlockEntity(pos);
            return block instanceof Container ? (Container)block : null;
        }, Container::getContainerSize, Container::getItem, Food::edible, WoodenThings::log, ItemStack::getCount);
    }

    @SuppressWarnings("unchecked")
    static boolean canPlant(ServerLevel world, BlockPos pos, Block crop) {
        return plantingAllowed(() -> SeasonAccess.calendar(world, world.dimension(), world.getGameTime(), false) == null
                || SeasonAccess.fertile(BuiltInRegistries.BLOCK.getKey(crop).toString(), crop.defaultBlockState(), world, pos, false), () -> {
            Object tag = SeasonAccess.greenhouseTag(false);
            return tag == null ? null : height -> world.getBlockState(pos.above(height)).is((TagKey<Block>)tag);
        });
    }

    public static void save(BoryaEntity who, CompoundTag tag) {
        saveSeasons(who, new CompanionTag(tag));
    }

    public static void load(BoryaEntity who, CompoundTag tag) {
        loadSeasons(who, new CompanionTag(tag));
    }
}
