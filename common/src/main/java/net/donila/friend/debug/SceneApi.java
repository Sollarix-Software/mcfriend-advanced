package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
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
abstract class SceneApi {
    static float height(EntityType<?> type) { return type.getDimensions().height(); }

    static final ResourceKey<Enchantment> PROTECTION = Enchantments.PROTECTION;
    static final ResourceKey<Enchantment> POWER = Enchantments.POWER;
    static final ResourceKey<Enchantment> INFINITY = Enchantments.INFINITY;
    static final ResourceKey<Enchantment> EFFICIENCY = Enchantments.EFFICIENCY;
    static final ResourceKey<Enchantment> SHARPNESS = Enchantments.SHARPNESS;
    static final ResourceKey<Enchantment> SMITE = Enchantments.SMITE;

    static ItemStack enchant(Level world, ItemStack stack, ResourceKey<Enchantment> key, int level) {
        stack.enchant(world.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key), level);
        return stack;
    }

    static void spawn(ServerLevel world, Mob mob) {
        mob.finalizeSpawn(world, world.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
    }

    static void unbreakable(ItemStack stack) {
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
    }

    static Arrow arrow(ServerLevel world, Skeleton archer) {
        return new Arrow(world, archer, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
    }

    static void write(CompoundTag tag, Path path) throws IOException {
        NbtIo.writeCompressed(tag, path);
    }

    static boolean outsideCity(ServerLevel world3, BlockPos toward) {
        return !world3.structureManager().getStructureWithPieceAt(toward, h -> h.is(BuiltinStructures.ANCIENT_CITY)).isValid();
    }

    static Item trialKey() { return Items.TRIAL_KEY; }
    static Item ominousKey() { return Items.OMINOUS_TRIAL_KEY; }
}
