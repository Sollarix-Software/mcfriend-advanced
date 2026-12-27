package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.home.HomeMemory.Home;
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
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.AABB;

/** Пометки сундуков рамками и табличками. Нераспознанная табличка делает сундук личным. */
public final class FriendshipChests {
    private FriendshipChests() {
    }

    public static final class Candidate {
        private final BlockPos pos;
        private final Mark mark;
        private final net.minecraft.world.level.block.entity.BlockEntity original;

        private Candidate(ServerLevel world, BlockPos pos, Mark mark) {
            this.original = world.getBlockEntity(pos);
            this.pos = pos.immutable();
            this.mark = mark;
        }
    }

    public static List<Candidate> candidates(ServerLevel world, BlockPos center, Home home) {
        List<Candidate> result = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -4, -16), center.offset(16, 4, 16))) {
            if (!world.hasChunkAt(pos)) continue;
            var block = world.getBlockState(pos).getBlock();
            if (!(block instanceof ChestBlock || block instanceof BarrelBlock) || !HomeStorage.allowed(world, pos, home)) continue;
            Mark mark = mark(world, pos);
            if (mark.personal) continue;
            BlockPos other = HomeStorage.other(world, pos);
            if (!other.equals(pos) && mark(world, other).personal) continue;
            result.add(new Candidate(world, pos, mark));
        }
        return result;
    }

    public static Container find(ServerLevel world, Home home, List<Candidate> candidates, ItemStack stack) {
        String category = categoryOfItem(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        String name = stack.getHoverName().getString();
        BlockPos best = null;
        int priority = Integer.MAX_VALUE;
        for (Candidate candidate : candidates) {
            Mark mark = candidate.mark;
            int rank;
            if (mark.frameExact != null && ItemStack.isSameItemSameComponents(mark.frameExact, stack)) rank = 0;
            else if (mark.signText != null && FriendshipRules.exactItemName(mark.signText, name)) rank = 1;
            else if (category.equals(mark.frameCategory)) rank = 2;
            else if (category.equals(mark.signCategory)) rank = 3;
            else if ("misc".equals(mark.signCategory)) rank = 4;
            else continue;
            if (rank >= priority) continue;
            if (!world.hasChunkAt(candidate.pos) || world.getBlockEntity(candidate.pos) != candidate.original) continue;
            Container box = Box.at(world, home, candidate.pos);
            if (box == null || !hasSpace(box, stack)) continue;
            best = candidate.pos;
            priority = rank;
            if (rank == 0) break;
        }
        // Never cache permission or a live container across bag slots.
        return best == null ? null : Box.at(world, home, best);
    }

    private static boolean hasSpace(Container box, ItemStack stack) {
        int limit = Math.min(box.getMaxStackSize(), stack.getMaxStackSize());
        for (int i = 0; i < box.getContainerSize(); i++) {
            if (!box.canPlaceItem(i, stack)) continue;
            ItemStack existing = box.getItem(i);
            if (existing.getCount() < limit && (existing.isEmpty() || ItemStack.isSameItemSameComponents(existing, stack))) return true;
        }
        return false;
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
            if (world.hasChunkAt(signPos) && world.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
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
