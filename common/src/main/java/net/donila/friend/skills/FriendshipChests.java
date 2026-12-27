package net.donila.friend.skills;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;

/** Пометки сундуков рамками и табличками. Нераспознанная табличка делает сундук личным. */
public final class FriendshipChests {
    private FriendshipChests() {
    }

    public static java.util.List<BlockPos> candidates(ServerLevel world, BlockPos center) {
        java.util.List<BlockPos> result = new java.util.ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -4, -16), center.offset(16, 4, 16))) {
            if (!world.hasChunkAt(pos)) continue;
            var block = world.getBlockState(pos).getBlock();
            if (block instanceof ChestBlock || block instanceof BarrelBlock) result.add(pos.immutable());
        }
        return result;
    }

    public static Container find(ServerLevel world, java.util.List<BlockPos> candidates, ItemStack stack) {
        Container exactFrame = null;
        Container exactSign = null;
        Container categoryFrame = null;
        Container categorySign = null;
        Container misc = null;
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String itemName = stack.getHoverName().getString();
        String category = categoryOfItem(itemId);
        for (BlockPos pos : candidates) {
            if (!world.hasChunkAt(pos)) continue;
            if (!(world.getBlockState(pos).getBlock() instanceof ChestBlock)
                && !(world.getBlockState(pos).getBlock() instanceof BarrelBlock)) {
                continue;
            }
            BlockEntity entity = world.getBlockEntity(pos);
            if (!(entity instanceof Container container)) {
                continue;
            }
            Mark mark = mark(world, pos);
            if (mark.personal) {
                continue;
            }
            if (mark.frameExact != null && ItemStack.isSameItemSameComponents(mark.frameExact, stack) && exactFrame == null) {
                exactFrame = container;
            } else if (mark.signText != null && FriendshipRules.exactItemName(mark.signText, itemName) && exactSign == null) {
                exactSign = container;
            } else if (mark.frameCategory != null && mark.frameCategory.equals(category) && categoryFrame == null) {
                categoryFrame = container;
            } else if (mark.signCategory != null && mark.signCategory.equals(category) && categorySign == null) {
                categorySign = container;
            } else if ("misc".equals(mark.signCategory) && misc == null) {
                misc = container;
            }
        }
        if (exactFrame != null) {
            return exactFrame;
        }
        if (exactSign != null) {
            return exactSign;
        }
        if (categoryFrame != null) {
            return categoryFrame;
        }
        if (categorySign != null) {
            return categorySign;
        }
        return misc;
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

    private static Mark mark(ServerLevel world, BlockPos pos) {
        Mark mark = new Mark();
        for (ItemFrame frame : world.getEntitiesOfClass(ItemFrame.class, new AABB(pos).inflate(1.1))) {
            ItemStack sample = frame.getItem();
            if (sample.isEmpty()) {
                continue;
            }
            mark.frameExact = sample;
            mark.frameCategory = categoryOfItem(BuiltInRegistries.ITEM.getKey(sample.getItem()).toString());
        }
        for (Direction direction : Direction.values()) {
            BlockPos signPos = pos.relative(direction);
            if (world.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
                String text = text(sign);
                if (text.isBlank()) {
                    continue;
                }
                String category = FriendshipRules.categoryOfSign(text);
                if (category == null && !looksLikeItem(text)) {
                    mark.personal = true;
                } else {
                    mark.signText = text;
                    mark.signCategory = category;
                }
            }
        }
        return mark;
    }

    private static boolean looksLikeItem(String text) {
        String normalized = FriendshipRules.normalizeSign(text);
        for (var item : BuiltInRegistries.ITEM) {
            if (FriendshipRules.exactItemName(normalized, Component.translatable(item.getDescriptionId()).getString())
                || FriendshipRules.exactItemName(normalized, BuiltInRegistries.ITEM.getKey(item).getPath().replace('_', ' '))) {
                return true;
            }
        }
        return false;
    }

    private static String text(SignBlockEntity sign) {
        StringBuilder front = new StringBuilder();
        StringBuilder back = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            front.append(sign.getFrontText().getMessage(i, false).getString()).append(' ');
            back.append(sign.getBackText().getMessage(i, false).getString()).append(' ');
        }
        String face = front.toString().trim();
        return face.isEmpty() ? back.toString().trim() : face;
    }

    private static final class Mark {
        ItemStack frameExact;
        String frameCategory;
        String signText;
        String signCategory;
        boolean personal;
    }
}
