package net.donila.friend.task;

import net.donila.friend.skills.StoredItems;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.platform.NbtCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class CraftingOrder extends CraftingJob<ServerLevel, ServerPlayer, Item, ItemStack, Component, BlockPos, Container> {
    public CraftingOrder() { super(Items.AIR, Component.empty()); }

    @Override Component message(String key) { return Component.translatable(key); }
    @Override Item missing(OrderPlanner.Plan plan) { return plan.missing(); }
    @Override long time(ServerLevel level) { return level.getGameTime(); }
    @Override Component shortage(OrderPlanner.Plan plan) {
        return plan.fuelMissing() ? Component.translatable("mcfriend.order.fuel")
            : Component.translatable("mcfriend.order.missing", (plan.missing() == null ? item : plan.missing()).getDescription());
    }

    boolean claimRefund(UUID requester, Container inventory) {
        return refundTo(requester, pending -> {
            give(inventory, pending);
            inventory.setChanged();
        });
    }

    @Override void drop(BoryaEntity who, ItemStack stack) {
        who.spawnAtLocation(stack);
    }

    public void collect(ServerPlayer player) { collect(player, player.getUUID()); }

    @Override void deliver(ServerPlayer player, List<ItemStack> stacks) {
        give(player.getInventory(), stacks);
        player.getInventory().setChanged();
    }

    private static final OrderDelivery<Container, ItemStack> DELIVERY = new OrderDelivery<Container, ItemStack>() {
        int size(Container inventory) { return inventory.getContainerSize(); }
        ItemStack get(Container inventory, int slot) { return inventory.getItem(slot); }
        boolean empty(ItemStack item) { return item.isEmpty(); }
        boolean same(ItemStack a, ItemStack b) { return GameCompat.same(a, b); }
        int limit(ItemStack item) { return item.getMaxStackSize(); }
        int count(ItemStack item) { return item.getCount(); }
        void merge(ItemStack present, ItemStack item, int n) { present.grow(n); item.shrink(n); }
        void fill(Container inventory, int slot, ItemStack item, int n) { inventory.setItem(slot, item.split(n)); }
    };

    static void give(Container inventory, List<ItemStack> stacks) {
        DELIVERY.give(inventory, stacks);
    }

    @Override int amount(ItemStack stack) { return stack.getCount(); }
    @Override Component progress(int ready, Component state) {
        return Component.translatable("mcfriend.order.progress",
            item.getDescription(), produced, quantity, ready, state);
    }

    @Override ServerLevel server(BoryaEntity who) { return MinePort.server(who); }
    @Override void finished(ServerPlayer player) { player.sendSystemMessage(status()); }

    @Override ServerPlayer ownerPlayer(ServerLevel level) { return level.getServer().getPlayerList().getPlayer(owner); }
    @Override boolean inWorld(ServerLevel level, ServerPlayer player) {
        return player.serverLevel() == level && player.isAlive()
            && !player.isSpectator();
    }
    @Override double range(BoryaEntity who, ServerPlayer player) { return who.distanceToSqr(player); }

    @Override void work(BoryaEntity who, ServerLevel level, ServerPlayer player) {
        List<Slot> slots = stock(who, level, player);
        OrderPlanner.Plan plan = plan(level, slots);
        execute(who, level, player, slots, plan);
    }

    @Override BlockPos locate(ServerLevel level, BoryaEntity who, boolean smelting) {
        BlockPos center = who.blockPosition();
        return smelting ? Furnace.freeNearby(level, center, null) : WoodenThings.craftingTableNearby(level, center);
    }

    @Override boolean inReach(ServerLevel level, BoryaEntity who) {
        return closeEnough(station.distToCenterSqr(who.position()), () -> Box.visible(level, who.getEyePosition(), station));
    }

    @Override boolean approach(ServerLevel level, BoryaEntity who) {
        BlockPos approach = WoodenThings.whereGettingUp(level, who, station);
        return approach != null && who.sendTo(approach);
    }

    @Override boolean currentRecipe(ServerLevel level, OrderPlanner.Step step) {
        return true;
    }

    @Override void completed(ServerLevel level, BoryaEntity who, boolean smelting) {
        Gaze.eye3(who, Vec3.atCenterOf(station));
        who.swing(InteractionHand.MAIN_HAND);
        level.playSound(null, station, smelting ? SoundEvents.FURNACE_FIRE_CRACKLE : SoundEvents.WOOD_HIT,
            SoundSource.BLOCKS, 0.6F, 1.0F);
        Gaze.release2(who, Vec3.atCenterOf(station));
    }

    @Override boolean usable(ServerLevel level, ServerPlayer player, BlockPos pos, boolean smelting) {
        return pos != null && level.isLoaded(pos) && level.mayInteract(player, pos)
            && (smelting ? Furnace.free(level, pos) : level.getBlockState(pos).is(Blocks.CRAFTING_TABLE));
    }

    static boolean equal(ItemStack a, ItemStack b) { return ItemStack.matches(a, b); }

    record Slot(Container container, int index, List<ItemStack> buffer) {
        ItemStack get() { return container == null ? buffer.get(index) : container.getItem(index); }

        void set(ItemStack stack) {
            if (container == null) {
                buffer.set(index, stack);
            } else {
                container.setItem(index, stack);
                container.setChanged();
            }
        }
    }

    @Override Container bag(BoryaEntity who) { return who.bag(); }
    @Override int bagLimit() { return HouseholdChests.SLOT_SACK; }
    @Override int size(Container inventory) { return inventory.getContainerSize(); }
    @Override ItemStack get(Container inventory, int index) { return inventory.getItem(index); }
    @Override Slot slot(Container inventory, int index, List<ItemStack> buffer) { return new Slot(inventory, index, buffer); }
    @Override Iterable<BlockPos> positions(ServerLevel level, int cx, int cz) {
        var chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) return java.util.Collections.emptyList();
        return chunk.getBlockEntities().keySet().stream().sorted().toList();
    }
    @Override boolean authorized(ServerLevel level, ServerPlayer player, BlockPos pos, HomeMemory.Home home) {
        return BoryaBed.inHome(home, pos) && level.mayInteract(player, pos)
            && net.donila.friend.box.HomeStorage.allowed(level, pos, home);
    }
    @Override Container storage(ServerLevel level, BlockPos pos) {
        var entity = level.getBlockEntity(pos);
        if (!(entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity)) return null;
        if (!Box.mineAccessible(level, pos)) return null;
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock chest
            && ChestBlock.getContainer(chest, state, level, pos, false) == null) return null;
        return (Container) entity;
    }

    OrderPlanner.Plan plan(ServerLevel level, List<Slot> slots) {
        return new OrderPlanner(level).plan(item, snapshot(slots), heat);
    }

    @Override List<ItemStack> snapshot(List<Slot> slots) {
        return new ArrayList<>(slots.stream().map(slot -> slot.get().copy()).toList());
    }

    @Override boolean consume(ItemStack stack, OrderPlanner.Debit debit) {
        if (!GameCompat.same(stack, debit.stack()) || stack.getCount() < debit.stack().getCount()) return false;
        stack.shrink(debit.stack().getCount());
        return true;
    }

    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override void apply(Slot slot, ItemStack value) { slot.set(value); }
    @Override ItemStack result(OrderPlanner.Step step) { return step.output().copy(); }
    @Override void returnRemainders(OrderPlanner.Step step) {
        for (ItemStack remainder : step.remainders()) supplies.add(remainder.copy());
    }

    private final StoredItems.Recovery unread = new StoredItems.Recovery("CraftingOrderRecovery");

    public void save(CompoundTag entity, HolderLookup.Provider registries) {
        unread.save(entity);
        writeOrder(new CompanionTag(entity), (tag, key, stacks) ->
            tag.value().put(key, saveStacks(stacks, registries)));
    }

    public void load(CompoundTag entity, HolderLookup.Provider registries) {
        unread.load(entity);
        readOrder(new CompanionTag(entity), (tag, key, stacks) -> readStacks(tag, key, stacks, registries));
    }

    @Override String itemName() { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    @Override Item itemByKey(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
    }

    private static ListTag saveStacks(List<ItemStack> stacks, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) list.add(StoredItems.save(registries, stack));
        return list;
    }

    private void readStacks(CompanionTag tag, String key, List<ItemStack> stacks, HolderLookup.Provider registries) {
        ListTag list = NbtCompat.list(tag.value(), key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = StoredItems.read(registries, entry);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            } else {
                CompanionTag recovery = new CompanionTag();
                if (tag.uuid("Requester") != null) recovery.putUuid("Requester", tag.uuid("Requester"));
                if (tag.uuid("Owner") != null) recovery.putUuid("Owner", tag.uuid("Owner"));
                if (tag.contains("Item")) recovery.putString("Item", tag.getString("Item"));
                recovery.value().put(key, entry);
                unread.keep(recovery.value());
            }
        }
    }
}
