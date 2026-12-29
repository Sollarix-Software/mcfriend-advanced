package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

/** Vanilla API used to prepare debug scenes. */
abstract class SceneApi {
    static float height(EntityType<?> type) { return type.getDimensions().height; }

    static ItemStack enchant(Level world, ItemStack stack, Enchantment key, int level) {
        stack.enchant(key, level);
        return stack;
    }

    static void unbreakable(ItemStack stack) {
        // The third HideFlags bit hides the unbreakable tooltip, as in Unbreakable(false).
        var tag = stack.getOrCreateTag();
        tag.putBoolean("Unbreakable", true);
        tag.putInt("HideFlags", tag.getInt("HideFlags") | 4);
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
}
