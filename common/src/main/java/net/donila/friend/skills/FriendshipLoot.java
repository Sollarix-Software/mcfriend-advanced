package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Спасённый лут владельца: пометка слотов, сундук дома и уведомление при входе. */
public final class FriendshipLoot {
    private FriendshipLoot() {
    }

    public static void mark(BoryaEntity borya, int slot) {
        if (!borya.friendshipState().rescuedSlots.contains(slot)) {
            borya.friendshipState().rescuedSlots.add(slot);
        }
    }

    public static void markChanged(BoryaEntity borya, ItemStack before, ItemStack leftover) {
        int taken = before.getCount() - leftover.getCount();
        if (taken <= 0) {
            return;
        }
        for (int slot = 0; slot < borya.bag().getContainerSize() && taken > 0; slot++) {
            ItemStack there = borya.bag().getItem(slot);
            if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, before)) {
                mark(borya, slot);
                taken -= there.getCount();
            }
        }
    }

    public static boolean rescued(BoryaEntity borya, int slot) {
        return borya.friendshipState().rescuedSlots.contains(slot);
    }

    public static boolean hasRescued(BoryaEntity borya) {
        return !borya.friendshipState().rescuedSlots.isEmpty();
    }

    public static void save(BoryaEntity borya, CompoundTag nbt) {
        State state = borya.friendshipState();
        if (!state.rescuedSlots.isEmpty()) {
            nbt.putIntArray("rescuedLootOwner", state.rescuedSlots.stream().mapToInt(Integer::intValue).toArray());
        }
        if (state.pendingLootNotice != null && !state.pendingLootNotice.isEmpty()) {
            nbt.putString("pendingLootNotice", state.pendingLootNotice);
        }
        if (state.lootDeath != null) {
            nbt.putLong("lootGuardDeath", state.lootDeath.asLong());
            nbt.putLong("lootGuardUntil", state.lootGuardUntil);
        }
    }

    public static void load(BoryaEntity borya, CompoundTag nbt) {
        State state = borya.friendshipState();
        state.rescuedSlots.clear();
        if (nbt.contains("rescuedLootOwner")) {
            for (int slot : nbt.getIntArray("rescuedLootOwner")) {
                state.rescuedSlots.add(slot);
            }
        }
        state.pendingLootNotice = nbt.contains("pendingLootNotice") ? nbt.getString("pendingLootNotice") : "";
        state.lootDeath = nbt.contains("lootGuardDeath") ? BlockPos.of(nbt.getLong("lootGuardDeath")) : null;
        state.lootGuardUntil = nbt.getLong("lootGuardUntil");
    }

    public static void stashHome(BoryaEntity borya) {
        if (!(borya.level() instanceof ServerLevel world) || !hasRescued(borya)) {
            return;
        }
        BoryaSack bag = (BoryaSack) borya.bag();
        List<Integer> leftover = new ArrayList<>();
        boolean storedAny = false;
        for (int slot : List.copyOf(borya.friendshipState().rescuedSlots)) {
            ItemStack stack = bag.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remain = putHome(world, borya, stack);
            if (remain.getCount() < stack.getCount()) {
                storedAny = true;
            }
            bag.setItem(slot, remain);
            if (!remain.isEmpty()) {
                leftover.add(slot);
            }
        }
        borya.friendshipState().rescuedSlots.clear();
        borya.friendshipState().rescuedSlots.addAll(leftover);
        if (leftover.isEmpty() && storedAny) {
            borya.friendshipState().pendingLootNotice = "chest";
        } else if (!leftover.isEmpty()) {
            borya.friendshipState().pendingLootNotice = storedAny ? "partial" : "bag";
        }
    }

    public static boolean returnTo(BoryaEntity borya, net.minecraft.world.entity.player.Player player) {
        if (!FriendshipOwner.isOwner(borya, player) || !hasRescued(borya)) {
            return false;
        }
        BoryaSack bag = (BoryaSack) borya.bag();
        for (int slot : List.copyOf(borya.friendshipState().rescuedSlots)) {
            ItemStack stack = bag.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack leftover = player.getInventory().add(stack) ? ItemStack.EMPTY : stack;
            if (!leftover.isEmpty()) {
                player.drop(leftover, false);
            }
            bag.setItem(slot, ItemStack.EMPTY);
        }
        borya.friendshipState().rescuedSlots.clear();
        borya.friendshipState().pendingLootNotice = "";
        return true;
    }

    private static ItemStack putHome(ServerLevel world, BoryaEntity borya, ItemStack stack) {
        var home = borya.home().home();
        if (home == null) {
            return stack;
        }
        BlockPos center = BlockPos.containing(home.x(), borya.getY(), home.z());
        ItemStack remaining = stack.copy();
        Container fallback = null;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -4, -16), center.offset(16, 4, 16))) {
            var block = world.getBlockState(pos).getBlock();
            if (!(block instanceof ChestBlock) && !(block instanceof BarrelBlock)) {
                continue;
            }
            BlockEntity entity = world.getBlockEntity(pos);
            if (!(entity instanceof Container container)) {
                continue;
            }
            if (empty(container)) {
                remaining = insert(container, remaining);
                if (remaining.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            } else if (fallback == null && hasSpace(container, remaining)) {
                fallback = container;
            }
        }
        if (fallback != null && !remaining.isEmpty()) {
            remaining = insert(fallback, remaining);
        }
        return remaining;
    }

    private static boolean empty(Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasSpace(Container container, ItemStack stack) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack there = container.getItem(i);
            if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, stack)
                && there.getCount() < there.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack insert(Container container, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int i = 0; i < container.getContainerSize() && !remaining.isEmpty(); i++) {
            ItemStack there = container.getItem(i);
            if (there.isEmpty()) {
                container.setItem(i, remaining.copy());
                remaining = ItemStack.EMPTY;
            } else if (ItemStack.isSameItemSameComponents(there, remaining)
                && there.getCount() < there.getMaxStackSize()) {
                int move = Math.min(remaining.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(move);
                remaining.shrink(move);
            }
        }
        container.setChanged();
        return remaining;
    }

    public static final class State {
        public final List<Integer> rescuedSlots = new ArrayList<>();
        public String pendingLootNotice = "";
        public BlockPos lootDeath;
        public long lootGuardUntil;
        public long lastShareFood;
        public long lastShareTorch;
        public long lastDangerCreep;
        public long lastDangerLava;
        public long lastDangerCliff;
        public long lastHousehold;
        public long lastDoorClose;
        public long campRestSince = -1L;
        public int campHealed;
        public long campCooldownUntil;
        public long walkDistance;
        public long outingReturnedAt = -1L;
        public boolean giftOffered;
        public ItemStack pendingGift = ItemStack.EMPTY;
        public long giftOfferUntil;
        public long forgiveHitUntil;
        public long apologyUntil;
        public long treatUntil;
        public double followWalk;
    }
}
