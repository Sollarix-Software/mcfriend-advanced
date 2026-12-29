package net.donila.friend.module.recovery;

import net.donila.friend.box.Box;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

final class CorpseTransfer {
    private static final int BAG_SLOTS = 27;

    private CorpseTransfer() {}

    static int carryOnce(RecoveryAdapter adapter, Object corpse, Container bag,
                         Map<UUID, RecoveryTarget> targets, boolean enabled) throws ReflectiveOperationException {
        if (!enabled || !(corpse instanceof net.minecraft.world.entity.Entity entity)) return 0;
        var identity = adapter.identify(corpse);
        if (identity == null) return 0;
        RecoveryTarget target = targets.get(identity.owner());
        if (target == null || target.transferUsed() || !"corpse".equals(target.provider())
                || !identity.death().equals(target.death()) || !entity.getUUID().equals(target.entity())) return 0;
        int moved = carry(adapter, corpse, bag);
        if (moved > 0) targets.put(identity.owner(), target.used());
        return moved;
    }

    private static int carry(RecoveryAdapter adapter, Object corpse, Container bag) throws ReflectiveOperationException {
        List<ItemStack> bagBefore = new ArrayList<>();
        for (int slot = 0; slot < Math.min(bag.getContainerSize(), BAG_SLOTS); slot++) {
            bagBefore.add(bag.getItem(slot).copy());
        }
        List<ItemStack> bagAfter = copies(bagBefore);
        List<SourceChange> changes = new ArrayList<>();
        int moved = 0;
        for (List<ItemStack> inventory : adapter.contents(corpse)) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack original = inventory.get(slot);
                if (original.isEmpty()) continue;
                ItemStack remaining = original.copy();
                insert(bag, bagAfter, remaining, false);
                insert(bag, bagAfter, remaining, true);
                int count = original.getCount() - remaining.getCount();
                if (count > 0) {
                    moved += count;
                    changes.add(new SourceChange(inventory, slot, original.copy(), remaining));
                }
            }
        }
        if (moved == 0) return 0;

        List<SourceChange> applied = new ArrayList<>();
        List<Integer> updatedSlots = new ArrayList<>();
        try {
            for (SourceChange change : changes) {
                change.inventory().set(change.slot(), change.after());
                applied.add(change);
            }
            for (int slot = 0; slot < bagAfter.size(); slot++) {
                if (ItemStack.matches(bagBefore.get(slot), bagAfter.get(slot))) continue;
                updatedSlots.add(slot);
                bag.setItem(slot, bagAfter.get(slot));
            }
            adapter.updateEquipment(corpse);
            bag.setChanged();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            try {
                for (SourceChange change : applied) change.inventory().set(change.slot(), change.before());
                for (int slot : updatedSlots) bag.setItem(slot, bagBefore.get(slot));
                adapter.updateEquipment(corpse);
                bag.setChanged();
            } catch (ReflectiveOperationException | RuntimeException rollback) {
                failure.addSuppressed(rollback);
                McFriend.LOGGER.error("Could not roll back a Corpse transfer", failure);
            }
            throw failure;
        }
        return moved;
    }

    private static List<ItemStack> copies(List<ItemStack> slots) {
        List<ItemStack> result = new ArrayList<>(slots.size());
        for (ItemStack stack : slots) result.add(stack.copy());
        return result;
    }

    private static void insert(Container bag, List<ItemStack> slots, ItemStack remaining, boolean empty) {
        for (int slot = 0; slot < slots.size() && !remaining.isEmpty(); slot++) {
            ItemStack existing = slots.get(slot);
            if (existing.isEmpty() != empty || !bag.canPlaceItem(slot, remaining)
                    || (!empty && !RecoveryVersion.sameStack(existing, remaining))) continue;
            int space = Box.capacity(bag, remaining) - existing.getCount();
            int count = Math.min(space, remaining.getCount());
            if (count <= 0) continue;
            if (empty) {
                ItemStack placed = remaining.copy();
                placed.setCount(count);
                slots.set(slot, placed);
            } else {
                existing.grow(count);
            }
            remaining.shrink(count);
        }
    }

    private record SourceChange(List<ItemStack> inventory, int slot, ItemStack before, ItemStack after) {}
}
