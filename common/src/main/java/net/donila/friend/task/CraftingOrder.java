package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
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

public final class CraftingOrder implements Task {
    public static final int MAX_QUANTITY = 64;
    private static final int RETRY_TICKS = 20;
    private static final int MAX_BUFFER_STACKS = 128;
    private static final String SAVE_KEY = "CraftingOrder";

    private final List<ItemStack> supplies = new ArrayList<>();
    private final List<ItemStack> products = new ArrayList<>();
    private final Map<UUID, List<ItemStack>> refunds = new LinkedHashMap<>();
    private UUID owner;

    boolean hasRefund(UUID requester) {
        return refunds.containsKey(requester);
    }

    boolean claimRefund(UUID requester, Container inventory) {
        List<ItemStack> pending = refunds.get(requester);
        if (pending == null) return false;
        give(inventory, pending);
        inventory.setChanged();
        if (pending.isEmpty()) refunds.remove(requester);
        return true;
    }

    boolean startForHome(UUID requester, UUID resident, Item target, int count) {
        if (resident != null && !resident.equals(requester)) return false;
        if (refunds.containsKey(requester) || target == Items.AIR || count < 1 || count > MAX_QUANTITY) return false;
        if (owner != null) {
            if (resident == null || owner.equals(requester)) return false;
            if (!products.isEmpty() || !supplies.isEmpty()) {
                if (refunds.size() >= 16 || refunds.containsKey(owner)) return false;
                List<ItemStack> pending = new ArrayList<>(products);
                pending.addAll(supplies);
                refunds.put(owner, pending);
                products.clear();
                supplies.clear();
            }
            owner = null;
            heating = null;
            station = null;
            trip = -1;
        }
        return start(requester, target, count);
    }
    private Item item = Items.AIR;
    private int quantity;
    private int produced;
    private int heat;
    private boolean cancelled;
    private Component wait = Component.empty();
    private long retryAt;
    private int trip = -1;
    private long reachBy;
    private Item missingMaterial;
    private BlockPos station;
    private OrderPlanner.Step heating;
    private long readyAt;

    public boolean start(UUID requester, Item target, int count) {
        if (owner != null || target == Items.AIR || count < 1 || count > MAX_QUANTITY) return false;
        owner = requester;
        item = target;
        quantity = count;
        produced = 0;
        heat = 0;
        cancelled = false;
        retryAt = 0;
        wait = Component.translatable("mcfriend.order.working");
        missingMaterial = null;
        return true;
    }

    boolean active() {
        return owner != null && !cancelled && produced < quantity;
    }

    public boolean belongsTo(UUID requester) {
        return requester.equals(owner);
    }

    /** Optional supply integrations can inspect this while an order is waiting. */
    public Item missingMaterial() {
        return active() ? missingMaterial : null;
    }

    public boolean occupied() {
        return owner != null;
    }

    public void cancel(UUID requester) {
        if (belongsTo(requester)) cancelled = true;
    }

    public void dropOnDeath(BoryaEntity who) {
        List<ItemStack> drops = new ArrayList<>(products);
        drops.addAll(supplies);
        refunds.values().forEach(drops::addAll);
        refunds.clear();
        products.clear();
        supplies.clear();
        owner = null;
        heating = null;
        for (ItemStack stack : drops) {
            if (!stack.isEmpty()) who.spawnAtLocation(stack);
        }
    }

    public void collect(ServerPlayer player) {
        if (!belongsTo(player.getUUID()) || !occupied()) return;
        give(player, products);
        if (!active()) {
            give(player, supplies);
            if (supplies.isEmpty() && products.isEmpty()) owner = null;
        }
    }

    private static void give(ServerPlayer player, List<ItemStack> stacks) {
        give(player.getInventory(), stacks);
        player.getInventory().setChanged();
    }

    static void give(Container inventory, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int slot = 0; slot < Math.min(36, inventory.getContainerSize()) && !stack.isEmpty(); slot++) {
                    ItemStack present = inventory.getItem(slot);
                    if (pass == 0 && !present.isEmpty() && ItemStack.isSameItemSameComponents(present, stack)) {
                        int moved = Math.min(stack.getCount(), present.getMaxStackSize() - present.getCount());
                        if (moved > 0) {
                            present.grow(moved);
                            stack.shrink(moved);
                        }
                    } else if (pass == 1 && present.isEmpty()) {
                        inventory.setItem(slot, stack.split(stack.getMaxStackSize()));
                    }
                }
            }
        }
        stacks.removeIf(ItemStack::isEmpty);
    }

    public Component status() {
        if (owner == null) return Component.translatable("mcfriend.order.empty");
        Component state = cancelled ? Component.translatable("mcfriend.order.cancelled")
            : active() ? wait : Component.translatable("mcfriend.order.complete");
        int ready = products.stream().mapToInt(ItemStack::getCount).sum();
        return Component.translatable("mcfriend.order.progress",
            item.getDescription(), produced, quantity, ready, state);
    }

    @Override public String name() { return "Изготавливает заказ"; }
    @Override public int rank() { return 12; }

    @Override
    public boolean claims(BoryaEntity who) {
        return active() && who.level() instanceof ServerLevel level
            && level.getGameTime() >= retryAt && requester(level, who) != null
            && HouseholdChests.mayWork(who);
    }

    @Override public void begin(BoryaEntity who) {}

    @Override
    public boolean done(BoryaEntity who) {
        return !claims(who);
    }

    @Override
    public void end(BoryaEntity who) {
        stopWalking(who);
        heating = null;
    }

    private ServerPlayer requester(ServerLevel level, BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home != null && home.whose() != null && !owner.equals(home.whose())) return null;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        return player != null && player.serverLevel() == level && player.isAlive()
            && !player.isSpectator() && who.distanceToSqr(player) <= 64 * 64 ? player : null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel level) || !claims(who) || who.tickCount % RETRY_TICKS != 0) return;
        ServerPlayer player = requester(level, who);
        if (player == null) return;
        work(who, level, player);
        if (!active()) player.sendSystemMessage(status());
    }

    void work(BoryaEntity who, ServerLevel level, ServerPlayer player) {
        List<Slot> slots = stock(who, level, player);
        OrderPlanner.Plan plan = plan(level, slots);
        OrderPlanner.Step step = plan.step();
        if (step == null) {
            missingMaterial = plan.fuelMissing() ? null : plan.missing();
            Component shortage = plan.fuelMissing() ? Component.translatable("mcfriend.order.fuel")
                : Component.translatable("mcfriend.order.missing", (plan.missing() == null ? item : plan.missing()).getDescription());
            pause(level, shortage);
            return;
        }

        missingMaterial = null;
        boolean smelting = step.ticks() > 0;
        if (!usable(level, player, station, smelting)) {
            stopWalking(who);
            heating = null;
            BlockPos center = who.blockPosition();
            station = smelting ? Furnace.freeNearby(level, center, null)
                : WoodenThings.craftingTableNearby(level, center);
        }
        if (!usable(level, player, station, smelting)) {
            pause(level, Component.translatable(smelting ? "mcfriend.order.furnace" : "mcfriend.order.table"));
            return;
        }

        if (station.distToCenterSqr(who.position()) > 9 || !Box.visible(level, who.getEyePosition(), station)) {
            heating = null;
            if (trip >= 0 && level.getGameTime() >= reachBy) {
                pause(level, Component.translatable("mcfriend.order.unreachable"));
                return;
            }
            if (trip < 0 || who.trip() != trip) {
                BlockPos approach = WoodenThings.whereGettingUp(level, who, station);
                if (approach == null || !who.sendTo(approach)) {
                    pause(level, Component.translatable("mcfriend.order.unreachable"));
                } else {
                    trip = who.trip();
                    reachBy = level.getGameTime() + 1200;
                }
            }
            return;
        }
        stopWalking(who);
        if (smelting && !sameWork(heating, step)) {
            heating = step;
            readyAt = level.getGameTime() + step.ticks();
            wait = Component.translatable("mcfriend.order.smelting");
            return;
        }
        if (smelting && level.getGameTime() < readyAt) return;

        if (!commit(slots, step)) {
            pause(level, Component.translatable("mcfriend.order.buffer"));
            return;
        }
        heating = null;
        wait = Component.translatable("mcfriend.order.working");
        Gaze.eye3(who, Vec3.atCenterOf(station));
        who.swing(InteractionHand.MAIN_HAND);
        level.playSound(null, station, smelting ? SoundEvents.FURNACE_FIRE_CRACKLE : SoundEvents.WOOD_HIT,
            SoundSource.BLOCKS, 0.6F, 1.0F);
        Gaze.release2(who, Vec3.atCenterOf(station));
    }

    private void pause(ServerLevel level, Component reason) {
        wait = reason;
        retryAt = level.getGameTime() + 100;
        heating = null;
    }

    private void stopWalking(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
    }

    private static boolean usable(ServerLevel level, ServerPlayer player, BlockPos pos, boolean smelting) {
        return pos != null && level.isLoaded(pos) && level.mayInteract(player, pos)
            && (smelting ? Furnace.free(level, pos) : level.getBlockState(pos).is(Blocks.CRAFTING_TABLE));
    }

    private static boolean sameWork(OrderPlanner.Step previous, OrderPlanner.Step next) {
        if (previous == null || previous.recipe() != next.recipe() || previous.debits().size() != next.debits().size()
            || !ItemStack.matches(previous.output(), next.output())) return false;
        for (int i = 0; i < next.debits().size(); i++) {
            if (!ItemStack.matches(previous.debits().get(i).stack(), next.debits().get(i).stack())) return false;
        }
        return true;
    }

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

    List<Slot> stock(BoryaEntity who, ServerLevel level, ServerPlayer player) {
        List<Slot> slots = new ArrayList<>();
        addSupplies(slots);
        addSlots(slots, who.bag(), HouseholdChests.SLOT_SACK);

        HomeMemory.Home home = who.home().home();
        if (home == null || !owner.equals(home.whose()) || !who.byHome()) return slots;
        int x = (int) Math.floor(home.x());
        int z = (int) Math.floor(home.z());
        for (int cx = (x - 24) >> 4; cx <= (x + 24) >> 4; cx++) {
            for (int cz = (z - 24) >> 4; cz <= (z + 24) >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntities().keySet().stream().sorted().toList()) {
                    if (!BoryaBed.inHome(home, pos) || !level.mayInteract(player, pos) || !net.donila.friend.box.HomeStorage.allowed(level, pos, home)) continue;
                    var entity = chunk.getBlockEntities().get(pos);
                    if (!(entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity)) continue;
                    CompoundTag tag = entity.saveWithoutMetadata(level.registryAccess());
                    if (tag.contains("Lock") || tag.contains("LootTable")) continue;
                    var state = level.getBlockState(pos);
                    if (state.getBlock() instanceof ChestBlock chest
                        && ChestBlock.getContainer(chest, state, level, pos, false) == null) continue;
                    Container container = (Container) entity;
                    addSlots(slots, container, container.getContainerSize());
                }
            }
        }
        return slots;
    }

    void addSupplies(List<Slot> slots) {
        for (int i = 0; i < supplies.size(); i++) slots.add(new Slot(null, i, supplies));
    }

    private static void addSlots(List<Slot> slots, Container container, int limit) {
        for (int i = 0; i < Math.min(limit, container.getContainerSize()); i++) {
            if (!container.getItem(i).isEmpty()) slots.add(new Slot(container, i, null));
        }
    }

    OrderPlanner.Plan plan(ServerLevel level, List<Slot> slots) {
        return new OrderPlanner(level).plan(item, snapshot(slots), heat);
    }

    private static List<ItemStack> snapshot(List<Slot> slots) {
        return new ArrayList<>(slots.stream().map(slot -> slot.get().copy()).toList());
    }

    boolean commit(List<Slot> slots, OrderPlanner.Step step) {
        if (!active() || step.output().isEmpty()) return false;
        List<ItemStack> after = snapshot(slots);
        var changed = new java.util.LinkedHashSet<Integer>();
        for (OrderPlanner.Debit debit : step.debits()) {
            if (debit.slot() >= slots.size()) return false;
            ItemStack stack = after.get(debit.slot());
            if (!ItemStack.isSameItemSameComponents(stack, debit.stack()) || stack.getCount() < debit.stack().getCount()) return false;
            stack.shrink(debit.stack().getCount());
            changed.add(debit.slot());
        }
        int retained = supplies.size();
        for (int slot : changed) {
            if (slots.get(slot).buffer() == supplies && after.get(slot).isEmpty()) retained--;
        }
        if (retained + step.remainders().size() + (step.target() ? 0 : 1) > MAX_BUFFER_STACKS) return false;

        for (int slot : changed) slots.get(slot).set(after.get(slot));
        supplies.removeIf(ItemStack::isEmpty);
        for (ItemStack remainder : step.remainders()) supplies.add(remainder.copy());
        if (step.target()) {
            products.add(step.output().copy());
            produced += step.output().getCount();
        } else {
            supplies.add(step.output().copy());
        }
        heat = step.heat();
        return true;
    }

    void save(CompoundTag entity, HolderLookup.Provider registries) {
        if (owner == null && refunds.isEmpty()) return;
        CompoundTag tag = new CompoundTag();
        ListTag archived = new ListTag();
        refunds.forEach((requester, stacks) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Requester", requester);
            entry.put("Stacks", saveStacks(stacks, registries));
            archived.add(entry);
        });
        tag.put("Refunds", archived);
        entity.put(SAVE_KEY, tag);
        if (owner == null) return;
        tag.putUUID("Owner", owner);
        tag.putString("Item", BuiltInRegistries.ITEM.getKey(item).toString());
        tag.putInt("Quantity", quantity);
        tag.putInt("Produced", produced);
        tag.putInt("Heat", heat);
        tag.putBoolean("Cancelled", cancelled);
        tag.put("Supplies", saveStacks(supplies, registries));
        tag.put("Products", saveStacks(products, registries));
    }

    void load(CompoundTag entity, HolderLookup.Provider registries) {
        CompoundTag tag = entity.getCompound(SAVE_KEY);
        supplies.clear();
        products.clear();
        refunds.clear();
        ListTag archived = tag.getList("Refunds", Tag.TAG_COMPOUND);
        for (int i = 0; i < archived.size(); i++) {
            CompoundTag entry = archived.getCompound(i);
            if (!entry.hasUUID("Requester")) continue;
            List<ItemStack> pending = new ArrayList<>();
            readStacks(entry.getList("Stacks", Tag.TAG_COMPOUND), pending, registries);
            if (!pending.isEmpty()) refunds.computeIfAbsent(entry.getUUID("Requester"), key -> new ArrayList<>()).addAll(pending);
        }
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        if (owner == null) return;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Item"));
        item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        quantity = Math.clamp(tag.getInt("Quantity"), 1, MAX_QUANTITY);
        produced = Math.max(0, tag.getInt("Produced"));
        heat = Math.max(0, tag.getInt("Heat"));
        cancelled = item == Items.AIR || tag.getBoolean("Cancelled");
        wait = Component.translatable("mcfriend.order.working");
        readStacks(tag.getList("Supplies", Tag.TAG_COMPOUND), supplies, registries);
        readStacks(tag.getList("Products", Tag.TAG_COMPOUND), products, registries);
    }

    private static ListTag saveStacks(List<ItemStack> stacks, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) list.add(stack.save(registries));
        return list;
    }

    private static void readStacks(ListTag list, List<ItemStack> stacks, HolderLookup.Provider registries) {
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registries, list.getCompound(i)).ifPresent(stacks::add);
        }
    }
}
