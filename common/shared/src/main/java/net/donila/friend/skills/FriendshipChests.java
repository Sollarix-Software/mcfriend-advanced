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
        private final ChestLabels<ItemStack> mark;
        private final net.minecraft.world.level.block.entity.BlockEntity original;

        private Candidate(ServerLevel world, BlockPos pos, ChestLabels<ItemStack> mark) {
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
            ChestLabels<ItemStack> mark = mark(world, pos);
            if (mark.personal) continue;
            BlockPos other = HomeStorage.other(world, pos);
            if (!other.equals(pos) && mark(world, other).personal) continue;
            result.add(new Candidate(world, pos, mark));
        }
        return result;
    }

    public static Container find(ServerLevel world, Home home, List<Candidate> candidates, ItemStack stack) {
        String category = FriendshipRules.categoryOfItem(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        String name = stack.getHoverName().getString();
        Candidate best = ChestLabels.best(candidates,
            candidate -> candidate.mark.rank(category, name, stack, HomeStorage::same), candidate -> {
                if (!world.hasChunkAt(candidate.pos) || world.getBlockEntity(candidate.pos) != candidate.original) return false;
                Container box = Box.at(world, home, candidate.pos);
                return box != null && hasSpace(box, stack);
            });
        // Never cache permission or a live container across bag slots.
        return best == null ? null : Box.at(world, home, best.pos);
    }

    private static boolean hasSpace(Container box, ItemStack stack) {
        int limit = Math.min(box.getMaxStackSize(), stack.getMaxStackSize());
        for (int i = 0; i < box.getContainerSize(); i++) {
            if (!box.canPlaceItem(i, stack)) continue;
            ItemStack existing = box.getItem(i);
            if (existing.getCount() < limit && (existing.isEmpty() || HomeStorage.same(existing, stack))) return true;
        }
        return false;
    }

    private static ChestLabels<ItemStack> mark(ServerLevel world, BlockPos pos) {
        ChestLabels<ItemStack> mark = new ChestLabels<>(FriendshipChests::looksLikeItem);
        mark.frames(world.getEntitiesOfClass(ItemFrame.class, new AABB(pos).inflate(1.1)),
            ItemFrame::getItem, ItemStack::isEmpty, sample -> BuiltInRegistries.ITEM.getKey(sample.getItem()).toString());
        mark.signs(Direction.values(), direction -> {
            BlockPos signPos = pos.relative(direction);
            return world.hasChunkAt(signPos) && world.getBlockEntity(signPos) instanceof SignBlockEntity sign
                ? text(sign) : "";
        });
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
}
