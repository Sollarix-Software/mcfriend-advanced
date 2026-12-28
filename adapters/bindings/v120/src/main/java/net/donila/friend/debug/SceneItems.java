package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

/** Vanilla API used to prepare debug scenes. */
final class SceneItems {
    private SceneItems() {}

    static final Enchantment PROTECTION = Enchantments.ALL_DAMAGE_PROTECTION;
    static final Enchantment POWER = Enchantments.POWER_ARROWS;
    static final Enchantment INFINITY = Enchantments.INFINITY_ARROWS;
    static final Enchantment EFFICIENCY = Enchantments.BLOCK_EFFICIENCY;
    static final Enchantment SHARPNESS = Enchantments.SHARPNESS;
    static final Enchantment SMITE = Enchantments.SMITE;

    static ItemStack enchant(Level world, ItemStack stack, Enchantment key, int level) {
        stack.enchant(key, level);
        return stack;
    }

    static void spawn(ServerLevel world, Mob mob) {
        mob.finalizeSpawn(world, world.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
    }

    static void helmet(ItemStack stack) {
        stack.getOrCreateTag().putBoolean("Unbreakable", false);
    }

    static Arrow arrow(ServerLevel world, Skeleton archer) {
        return new Arrow(world, archer);
    }

    static void write(CompoundTag tag, Path path) throws IOException {
        NbtIo.writeCompressed(tag, path.toFile());
    }

    static boolean outsideCity(ServerLevel world3, BlockPos toward) {
        return !world3.structureManager().getStructureWithPieceAt(toward, BuiltinStructures.ANCIENT_CITY).isValid();
    }

    static Item key(boolean ominous) {
        String name = ominous ? "ominous_trial_key" : "trial_key";
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(name)).orElse(Items.AIR);
    }
}
