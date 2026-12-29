package net.donila.friend.skills;
import net.donila.friend.platform.NbtCompat;

import java.util.Map;
import java.util.UUID;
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

/** Спасённый лут владельца: пометка слотов, сундук дома и уведомление при входе. */
public final class FriendshipLoot {
    private FriendshipLoot() {
    }

    /** Attached to the dropped entity, never to the item a player can pick up. */
    public interface DropOrigin {
        UUID mcfriend$deathOwner();
        void mcfriend$markDeathOwner(UUID owner);
    }

    public static void rememberDeathDrop(ServerPlayer player, ItemEntity entity) {
        ((DropOrigin) entity).mcfriend$markDeathOwner(player.getUUID());
    }

    static boolean belongsTo(ItemEntity drop, Player player) {
        return player.getUUID().equals(((DropOrigin) drop).mcfriend$deathOwner());
    }

    static ItemStack rescue(BoryaEntity borya, ItemStack incoming) {
        BoryaSack bag = (BoryaSack) borya.bag();
        return STORE.credit(bag, borya.friendshipState().marks, incoming, bag::addItem);
    }

    public static boolean rescued(BoryaEntity borya, int slot) {
        return borya.friendshipState().rescuedSlots.contains(slot);
    }

    public static boolean hasRescued(BoryaEntity borya) {
        return !borya.friendshipState().rescuedSlots.isEmpty();
    }

    public static void save(BoryaEntity borya, CompoundTag nbt) {
        State state = borya.friendshipState();
        state.unread.save(nbt);
        if (state.lootOwner != null && (state.lootDeath != null || hasRescued(borya) || !state.pendingLootNotice.isEmpty())) {
            nbt.putUUID("lootGuardOwner", state.lootOwner);
        }
        if (state.giftOffered && !state.pendingGift.isEmpty()) {
            nbt.put("pendingGift", StoredItems.save(borya, state.pendingGift));
            nbt.putLong("giftOfferUntil", state.giftOfferUntil);
        }
        nbt.putLong("apologyUntil", state.apologyUntil);
        if (!state.rescuedSlots.isEmpty()) {
            ListTag amounts = new ListTag();
            state.rescuedAmounts.forEach((slot, stack) -> {
                CompoundTag entry = new CompoundTag();
                entry.putInt("Slot", slot);
                entry.put("Stack", StoredItems.save(borya, stack));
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
        state.unread.load(nbt);
        state.lootOwner = nbt.hasUUID("lootGuardOwner") ? nbt.getUUID("lootGuardOwner") : null;
        state.apologyUntil = nbt.getLong("apologyUntil");
        state.pendingGift = NbtCompat.contains(nbt, "pendingGift", 10)
            ? StoredItems.load(borya, nbt.getCompound("pendingGift")).orElse(ItemStack.EMPTY)
            : ItemStack.EMPTY;
        state.giftOffered = !state.pendingGift.isEmpty();
        if (!state.giftOffered && NbtCompat.contains(nbt, "pendingGift", 10)) {
            CompoundTag entry = new CompoundTag();
            entry.put("pendingGift", nbt.getCompound("pendingGift"));
            entry.putLong("giftOfferUntil", nbt.getLong("giftOfferUntil"));
            state.unread.keep(entry);
        }
        state.giftOfferUntil = nbt.getLong("giftOfferUntil");
        state.rescuedSlots.clear();
        state.rescuedAmounts.clear();
        ListTag amounts = NbtCompat.list(nbt, "rescuedAmounts", 10);
        for (int i = 0; i < amounts.size(); i++) {
            CompoundTag entry = amounts.getCompound(i);
            int slot = entry.getInt("Slot");
            StoredItems.load(borya, entry.getCompound("Stack"))
                .ifPresentOrElse(stack -> state.rescuedAmounts.put(slot, stack), () -> {
                    CompoundTag saved = entry.copy();
                    if (state.lootOwner != null) saved.putUUID("lootGuardOwner", state.lootOwner);
                    state.unread.keep(saved);
                });
        }
        if (nbt.contains("rescuedLootOwner")) {
            STORE.restore(borya.bag(), state.marks, nbt.getIntArray("rescuedLootOwner"), !nbt.contains("rescuedAmounts"));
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
        State state = borya.friendshipState();
        state.pendingLootNotice = STORE.stashMarked(bag, state.marks,
                stack -> putHome(world, borya, stack), state.pendingLootNotice);
    }

    static boolean mayCollect(BoryaEntity borya, Player player) {
        UUID saved = borya.friendshipState().lootOwner;
        return FriendshipOwner.isOwner(borya, player) && LootRecovery.mayCollect(saved, player.getUUID());
    }

    public static boolean returnTo(BoryaEntity borya, Player player) {
        State state = borya.friendshipState();
        UUID owner = state.recipient(() -> FriendshipOwner.ownerId(borya));
        if (!hasRescued(borya)) return false;
        BoryaSack bag = (BoryaSack) borya.bag();
        int[] slots = state.rescuedSlots.stream().mapToInt(Integer::intValue).toArray();
        boolean moved = LootRecovery.deliver(borya, new FriendshipMind.FriendshipView(player), owner, slots, slot ->
            STORE.giveMarked(bag, state.marks, slot, rescued -> player.getInventory().add(rescued),
                    rescued -> player.drop(rescued, false) != null), bag::setChanged);
        if (moved) state.pendingLootNotice = "";
        return moved;
    }

    private static ItemStack putHome(ServerLevel world, BoryaEntity borya, ItemStack stack) {
        var home = borya.home().home();
        if (home == null) {
            return stack;
        }
        BlockPos center = BlockPos.containing(home.x(), borya.getY(), home.z());
        return STORE.stash(BlockPos.betweenClosed(center.offset(-16, -4, -16), center.offset(16, 4, 16)), pos -> {
            var block = world.getBlockState(pos).getBlock();
            if (!(block instanceof ChestBlock) && !(block instanceof BarrelBlock)) return null;
            BlockEntity entity = world.getBlockEntity(pos);
            return entity instanceof Container container ? container : null;
        }, stack);
    }

    private static final RescueStore<Container, ItemStack> STORE = new RescueStore<Container, ItemStack>() {
        int size(Container items) { return items.getContainerSize(); }
        ItemStack get(Container items, int slot) { return items.getItem(slot); }
        void set(Container items, int slot, ItemStack stack) { items.setItem(slot, stack); }
        ItemStack copy(ItemStack stack) { return stack.copy(); }
        int count(ItemStack stack) { return stack.getCount(); }
        int limit(ItemStack stack) { return stack.getMaxStackSize(); }
        boolean compatible(ItemStack first, ItemStack second) { return net.donila.friend.platform.GameCompat.same(first, second); }
        ItemStack split(ItemStack stack, int amount) { return stack.split(amount); }
        void increase(ItemStack stack, int amount) { stack.grow(amount); }
        void decrease(ItemStack stack, int amount) { stack.shrink(amount); }
        void changed(Container items) { items.setChanged(); }
        ItemStack emptyStack() { return ItemStack.EMPTY; }
    };

    public static final class State extends LootRecovery.Guard<BlockPos> {
        private final StoredItems.Recovery unread = new StoredItems.Recovery("FriendshipItemRecovery");
        private final RescueStore.Marks<ItemStack> marks = new RescueStore.Marks<>();
        private final Map<Integer, ItemStack> rescuedAmounts = marks.amounts;
        public final List<Integer> rescuedSlots = marks.slots;
        public String pendingLootNotice = "";
        UUID lastOwner;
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
        final FriendshipActivity activity = new FriendshipActivity();
    }
}
