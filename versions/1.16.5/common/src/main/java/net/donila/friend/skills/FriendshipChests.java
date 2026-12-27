package net.donila.friend.skills;

import java.util.Locale;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.registry.Registry;

/** Only an explicit sign may opt a home container into sorting. */
public final class FriendshipChests {
    private FriendshipChests() {}

    public static boolean accepts(ServerWorld world, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty() || stack.hasTag() || stack.getMaxCount() <= 1) return false;
        String category = categoryOfItem(Registry.ITEM.getId(stack.getItem()).toString());
        boolean marked = false;
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.offset(side);
            if (!world.getChunkManager().isChunkLoaded(neighbor.getX() >> 4, neighbor.getZ() >> 4)) return false;
            if (!(world.getBlockEntity(neighbor) instanceof SignBlockEntity)) continue;
            SignBlockEntity sign = (SignBlockEntity) world.getBlockEntity(neighbor);
            StringBuilder label = new StringBuilder();
            for (int line = 0; line < 4; line++) label.append(sign.getTextOnRow(line).getString()).append(' ');
            String text = label.toString().trim();
            if (!FriendshipRules.exactItemName(text, stack.getName().getString())
                    && !category.equals(FriendshipRules.categoryOfSign(text))) return false;
            marked = true;
        }
        return marked;
    }

    static String categoryOfItem(String itemId) {
        if (itemId == null) {
            return "misc";
        }
        String id = itemId.toLowerCase();
        if (id.contains("ore") || id.contains("ingot") || id.contains("raw_")) {
            return "ores";
        }
        if (id.contains("log") || id.contains("planks") || id.contains("wood")) {
            return "wood";
        }
        if (id.contains("stone") || id.contains("cobble") || id.contains("brick")) {
            return "stone";
        }
        if (id.contains("bread") || id.contains("cooked") || id.contains("apple") || id.contains("stew")) {
            return "food";
        }
        if (id.contains("seed") || id.contains("wheat") || id.contains("carrot") || id.contains("flower")) {
            return "crops";
        }
        if (id.contains("dirt") || id.contains("sand") || id.contains("gravel")) {
            return "dirt";
        }
        if (id.contains("coal") || id.contains("charcoal")) {
            return "fuel";
        }
        if (id.contains("bone") || id.contains("rotten") || id.contains("leather") || id.contains("feather")) {
            return "mobs";
        }
        return "misc";
    }

}
