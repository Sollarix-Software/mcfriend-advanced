package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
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

    private record DeathDrop(UUID owner, ItemStack original) {}
    private static final Map<ItemEntity, DeathDrop> deaths = new WeakHashMap<>();

    public static void rememberDeathDrop(ServerPlayer player, ItemEntity entity) {
        deaths.put(entity, new DeathDrop(player.getUUID(), entity.getItem().copy()));
    }

    static boolean belongsTo(ItemEntity drop, Player player) {
        DeathDrop origin = deaths.get(drop);
        return origin != null && origin.owner().equals(player.getUUID())
            && ItemStack.isSameItemSameComponents(origin.original(), drop.getItem())
            && drop.getItem().getCount() <= origin.original().getCount();
    }

    static ItemStack rescue(BoryaEntity borya, ItemStack incoming) {
        BoryaSack bag = (BoryaSack) borya.bag();
        int[] counts = new int[bag.getContainerSize()];
        for (int i = 0; i < counts.length; i++) {
            ItemStack current = bag.getItem(i);
            if (ItemStack.isSameItemSameComponents(current, incoming)) counts[i] = current.getCount();
        }
        ItemStack left = bag.addItem(incoming.copy());
        int remaining = incoming.getCount() - left.getCount();
        State state = borya.friendshipState();
        for (int i = 0; i < counts.length && remaining > 0; i++) {
            ItemStack current = bag.getItem(i);
            if (!ItemStack.isSameItemSameComponents(current, incoming)) continue;
            int delta = Math.min(remaining, current.getCount() - counts[i]);
            if (delta <= 0) continue;
            ItemStack prior = state.rescuedAmounts.get(i);
            int previous = prior != null && ItemStack.isSameItemSameComponents(prior, current)
                ? Math.min(prior.getCount(), counts[i]) : 0;
            state.rescuedAmounts.put(i, current.copyWithCount(previous + delta));
            if (!state.rescuedSlots.contains(i)) state.rescuedSlots.add(i);
            remaining -= delta;
        }
        return left;
    }

    private static int quantity(State state, int slot, ItemStack current) {
        ItemStack expected = state.rescuedAmounts.get(slot);
        if (expected == null) return 0;
        return ItemStack.isSameItemSameComponents(expected, current)
            ? Math.min(expected.getCount(), current.getCount()) : 0;
    }

    public static boolean rescued(BoryaEntity borya, int slot) {
        return borya.friendshipState().rescuedSlots.contains(slot);
    }

    public static boolean hasRescued(BoryaEntity borya) {
        return !borya.friendshipState().rescuedSlots.isEmpty();
    }

    public static void save(BoryaEntity borya, CompoundTag nbt) {
        State state = borya.friendshipState();
        if (state.giftOffered && !state.pendingGift.isEmpty()) {
            nbt.put("pendingGift", state.pendingGift.save(borya.registryAccess()));
            nbt.putLong("giftOfferUntil", state.giftOfferUntil);
        }
        nbt.putLong("apologyUntil", state.apologyUntil);
        if (!state.rescuedSlots.isEmpty()) {
            ListTag amounts = new ListTag();
            state.rescuedAmounts.forEach((slot, stack) -> {
                CompoundTag entry = new CompoundTag();
                entry.putInt("Slot", slot);
                entry.put("Stack", stack.save(borya.registryAccess()));
                amounts.add(entry);
            });
            nbt.put("rescuedAmounts", amounts);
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
        state.apologyUntil = nbt.getLong("apologyUntil");
        state.pendingGift = nbt.contains("pendingGift", 10)
            ? ItemStack.parse(borya.registryAccess(), nbt.getCompound("pendingGift")).orElse(ItemStack.EMPTY)
            : ItemStack.EMPTY;
        state.giftOffered = !state.pendingGift.isEmpty();
        state.giftOfferUntil = nbt.getLong("giftOfferUntil");
        state.rescuedSlots.clear();
        state.rescuedAmounts.clear();
        ListTag amounts = nbt.getList("rescuedAmounts", 10);
        for (int i = 0; i < amounts.size(); i++) {
            CompoundTag entry = amounts.getCompound(i);
            int slot = entry.getInt("Slot");
            ItemStack.parse(borya.registryAccess(), entry.getCompound("Stack"))
                .ifPresent(stack -> state.rescuedAmounts.put(slot, stack));
        }
        if (nbt.contains("rescuedLootOwner")) {
            for (int slot : nbt.getIntArray("rescuedLootOwner")) {
                if (slot < 0 || slot >= borya.bag().getContainerSize() || state.rescuedSlots.contains(slot)) continue;
                if (!nbt.contains("rescuedAmounts")) {
                    // Legacy saves marked the entire slot. Freeze its current contents once,
                    // before any new items are inserted and before the next save.
                    ItemStack original = borya.bag().getItem(slot);
                    if (!original.isEmpty()) state.rescuedAmounts.put(slot, original.copy());
                }
                if (state.rescuedAmounts.containsKey(slot)) state.rescuedSlots.add(slot);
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
            int count = quantity(borya.friendshipState(), slot, stack);
            if (count == 0) continue;
            ItemStack remain = putHome(world, borya, stack.copyWithCount(count));
            if (remain.getCount() < count) {
                storedAny = true;
            }
            stack.shrink(count - remain.getCount());
            bag.setChanged();
            if (!remain.isEmpty()) {
                leftover.add(slot);
                borya.friendshipState().rescuedAmounts.put(slot, remain.copy());
            }
        }
        borya.friendshipState().rescuedSlots.clear();
        borya.friendshipState().rescuedSlots.addAll(leftover);
        borya.friendshipState().rescuedAmounts.keySet().retainAll(leftover);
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
            int count = quantity(borya.friendshipState(), slot, stack);
            if (count == 0) continue;
            ItemStack rescued = stack.split(count);
            player.getInventory().add(rescued);
            if (!rescued.isEmpty()) player.drop(rescued, false);
        }
        bag.setChanged();
        borya.friendshipState().rescuedSlots.clear();
        borya.friendshipState().rescuedAmounts.clear();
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
        private final Map<Integer, ItemStack> rescuedAmounts = new HashMap<>();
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
