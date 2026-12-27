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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.inventory.Inventory;
import net.minecraft.util.Hand;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.util.math.Vec3d;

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

    boolean claimRefund(UUID requester, Inventory inventory) {
        List<ItemStack> pending = refunds.get(requester);
        if (pending == null) return false;
        give(inventory, pending);
        inventory.markDirty();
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
    private Text wait = new net.minecraft.text.LiteralText("");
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
        wait = new net.minecraft.text.TranslatableText("mcfriend.order.working");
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
            if (!stack.isEmpty()) who.dropStack(stack);
        }
    }

    public void collect(ServerPlayerEntity player) {
        if (!belongsTo(player.getUuid()) || !occupied()) return;
        give(player, products);
        if (!active()) {
            give(player, supplies);
            if (supplies.isEmpty() && products.isEmpty()) owner = null;
        }
    }

    private static void give(ServerPlayerEntity player, List<ItemStack> stacks) {
        give(player.inventory, stacks);
        player.inventory.markDirty();
    }

    static void give(Inventory inventory, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int slot = 0; slot < Math.min(36, inventory.size()) && !stack.isEmpty(); slot++) {
                    ItemStack present = inventory.getStack(slot);
                    if (pass == 0 && !present.isEmpty() && net.donila.friend.entity.BoryaSack.canMerge(present, stack)) {
                        int moved = Math.min(stack.getCount(), present.getMaxCount() - present.getCount());
                        if (moved > 0) {
                            present.increment(moved);
                            stack.decrement(moved);
                        }
                    } else if (pass == 1 && present.isEmpty()) {
                        inventory.setStack(slot, stack.split(stack.getMaxCount()));
                    }
                }
            }
        }
        stacks.removeIf(ItemStack::isEmpty);
    }

    public Text status() {
        if (owner == null) return new net.minecraft.text.TranslatableText("mcfriend.order.empty");
        Text state = cancelled ? new net.minecraft.text.TranslatableText("mcfriend.order.cancelled")
            : active() ? wait : new net.minecraft.text.TranslatableText("mcfriend.order.complete");
        int ready = products.stream().mapToInt(ItemStack::getCount).sum();
        return new net.minecraft.text.TranslatableText("mcfriend.order.progress",
            item.getName(), produced, quantity, ready, state);
    }

    @Override public String name() { return "Изготавливает заказ"; }
    @Override public int rank() { return 12; }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(who.getEntityWorld() instanceof ServerWorld)) return false;
        ServerWorld level = (ServerWorld) who.getEntityWorld();
        return active()
            && level.getTime() >= retryAt && requester(level, who) != null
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

    private ServerPlayerEntity requester(ServerWorld level, BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home != null && home.whose() != null && !owner.equals(home.whose())) return null;
        ServerPlayerEntity player = level.getServer().getPlayerManager().getPlayer(owner);
        return player != null && player.getEntityWorld() == level && player.isAlive()
            && !player.isSpectator() && who.squaredDistanceTo(player) <= 64 * 64 ? player : null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!claims(who) || who.age % RETRY_TICKS != 0) return;
        ServerWorld level = (ServerWorld) who.getEntityWorld();
        ServerPlayerEntity player = requester(level, who);
        if (player == null) return;
        work(who, level, player);
        if (!active()) player.sendMessage(status(), false);
    }

    void work(BoryaEntity who, ServerWorld level, ServerPlayerEntity player) {
        List<Slot> slots = stock(who, level, player);
        OrderPlanner.Plan plan = plan(level, slots);
        OrderPlanner.Step step = plan.step();
        if (step == null) {
            missingMaterial = plan.fuelMissing() ? null : plan.missing();
            Text shortage = plan.fuelMissing() ? new net.minecraft.text.TranslatableText("mcfriend.order.fuel")
                : new net.minecraft.text.TranslatableText("mcfriend.order.missing", (plan.missing() == null ? item : plan.missing()).getName());
            pause(level, shortage);
            return;
        }

        missingMaterial = null;
        boolean smelting = step.ticks() > 0;
        if (!usable(level, player, station, smelting)) {
            stopWalking(who);
            heating = null;
            BlockPos center = who.getBlockPos();
            station = smelting ? Furnace.freeNearby(level, center, null)
                : WoodenThings.craftingTableNearby(level, center);
        }
        if (!usable(level, player, station, smelting)) {
            pause(level, new net.minecraft.text.TranslatableText(smelting ? "mcfriend.order.furnace" : "mcfriend.order.table"));
            return;
        }

        if (Vec3d.ofCenter(station).squaredDistanceTo(who.getPos()) > 9 || !Box.visible(level, who.getCameraPosVec(1.0F), station)) {
            heating = null;
            if (trip >= 0 && level.getTime() >= reachBy) {
                pause(level, new net.minecraft.text.TranslatableText("mcfriend.order.unreachable"));
                return;
            }
            if (trip < 0 || who.trip() != trip) {
                BlockPos approach = WoodenThings.whereGettingUp(level, who, station);
                if (approach == null || !who.sendTo(approach)) {
                    pause(level, new net.minecraft.text.TranslatableText("mcfriend.order.unreachable"));
                } else {
                    trip = who.trip();
                    reachBy = level.getTime() + 1200;
                }
            }
            return;
        }
        stopWalking(who);
        if (smelting && !sameWork(heating, step)) {
            heating = step;
            readyAt = level.getTime() + step.ticks();
            wait = new net.minecraft.text.TranslatableText("mcfriend.order.smelting");
            return;
        }
        if (smelting && level.getTime() < readyAt) return;

        if (level.getRecipeManager().get(step.recipe().getId()).orElse(null) != step.recipe() || !commit(slots, step)) {
            pause(level, new net.minecraft.text.TranslatableText("mcfriend.order.buffer"));
            return;
        }
        heating = null;
        wait = new net.minecraft.text.TranslatableText("mcfriend.order.working");
        Gaze.eye3(who, Vec3d.ofCenter(station));
        who.swingHand(Hand.MAIN_HAND);
        level.playSound(null, station, smelting ? SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE : SoundEvents.BLOCK_WOOD_HIT,
            SoundCategory.BLOCKS, 0.6F, 1.0F);
        Gaze.release2(who, Vec3d.ofCenter(station));
    }

    private void pause(ServerWorld level, Text reason) {
        wait = reason;
        retryAt = level.getTime() + 100;
        heating = null;
    }

    private void stopWalking(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
    }

    private static boolean usable(ServerWorld level, ServerPlayerEntity player, BlockPos pos, boolean smelting) {
        return pos != null && level.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) && level.canPlayerModifyAt(player, pos)
            && (smelting ? Furnace.free(level, pos) : level.getBlockState(pos).isOf(Blocks.CRAFTING_TABLE));
    }

    private static boolean sameWork(OrderPlanner.Step previous, OrderPlanner.Step next) {
        if (previous == null || previous.recipe() != next.recipe() || previous.debits().size() != next.debits().size()
            || !ItemStack.areEqual(previous.output(), next.output())) return false;
        for (int i = 0; i < next.debits().size(); i++) {
            if (!ItemStack.areEqual(previous.debits().get(i).stack(), next.debits().get(i).stack())) return false;
        }
        return true;
    }

    record Slot(Inventory container, int index, List<ItemStack> buffer) {
        ItemStack get() { return container == null ? buffer.get(index) : container.getStack(index); }

        void set(ItemStack stack) {
            if (container == null) {
                buffer.set(index, stack);
            } else {
                container.setStack(index, stack);
                container.markDirty();
            }
        }
    }

    List<Slot> stock(BoryaEntity who, ServerWorld level, ServerPlayerEntity player) {
        List<Slot> slots = new ArrayList<>();
        addSupplies(slots);
        addSlots(slots, who.bag(), net.donila.friend.skills.BoryaSkills.bagSlots());

        HomeMemory.Home home = who.home().home();
        if (home == null || !owner.equals(home.whose()) || !who.byHome()) return slots;
        int x = (int) Math.floor(home.x());
        int z = (int) Math.floor(home.z());
        for (int cx = (x - 24) >> 4; cx <= (x + 24) >> 4; cx++) {
            for (int cz = (z - 24) >> 4; cz <= (z + 24) >> 4; cz++) {
                if (!level.getChunkManager().isChunkLoaded(cx, cz)) continue;
                net.minecraft.world.chunk.WorldChunk chunk = level.getChunk(cx, cz);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntities().keySet().stream().sorted().collect(java.util.stream.Collectors.toList())) {
                    if (!BoryaBed.inHome(home, pos) || !level.canPlayerModifyAt(player, pos) || Box.trapped(level, pos)) continue;
                    net.minecraft.block.entity.BlockEntity entity = chunk.getBlockEntities().get(pos);
                    if (!(entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity)) continue;
                    NbtCompound tag = entity.writeNbt(new NbtCompound());
                    if (tag.contains("Lock") || tag.contains("LootTable")) continue;
                    net.minecraft.block.BlockState state = level.getBlockState(pos);
                    if (state.getBlock() instanceof ChestBlock
                        && ChestBlock.getInventory((ChestBlock) state.getBlock(), state, level, pos, false) == null) continue;
                    Inventory container = (Inventory) entity;
                    addSlots(slots, container, container.size());
                }
            }
        }
        return slots;
    }

    void addSupplies(List<Slot> slots) {
        for (int i = 0; i < supplies.size(); i++) slots.add(new Slot(null, i, supplies));
    }

    private static void addSlots(List<Slot> slots, Inventory container, int limit) {
        for (int i = 0; i < Math.min(limit, container.size()); i++) {
            if (!container.getStack(i).isEmpty()) slots.add(new Slot(container, i, null));
        }
    }

    OrderPlanner.Plan plan(ServerWorld level, List<Slot> slots) {
        return new OrderPlanner(level).plan(item, snapshot(slots), heat);
    }

    private static List<ItemStack> snapshot(List<Slot> slots) {
        return new ArrayList<>(slots.stream().map(slot -> slot.get().copy()).collect(java.util.stream.Collectors.toList()));
    }

    boolean commit(List<Slot> slots, OrderPlanner.Step step) {
        if (!active() || step.output().isEmpty()) return false;
        List<ItemStack> after = snapshot(slots);
        java.util.Set<Integer> changed = new java.util.LinkedHashSet<>();
        for (OrderPlanner.Debit debit : step.debits()) {
            if (debit.slot() >= slots.size()) return false;
            ItemStack stack = after.get(debit.slot());
            if (!net.donila.friend.entity.BoryaSack.canMerge(stack, debit.stack()) || stack.getCount() < debit.stack().getCount()) return false;
            stack.decrement(debit.stack().getCount());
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

    public void save(NbtCompound entity) {
        if (owner == null && refunds.isEmpty()) return;
        NbtCompound tag = new NbtCompound();
        NbtList archived = new NbtList();
        refunds.forEach((requester, stacks) -> {
            NbtCompound entry = new NbtCompound();
            entry.putUuid("Requester", requester);
            entry.put("Stacks", saveStacks(stacks));
            archived.add(entry);
        });
        tag.put("Refunds", archived);
        entity.put(SAVE_KEY, tag);
        if (owner == null) return;
        tag.putUuid("Owner", owner);
        tag.putString("Item", Registry.ITEM.getId(item).toString());
        tag.putInt("Quantity", quantity);
        tag.putInt("Produced", produced);
        tag.putInt("Heat", heat);
        tag.putBoolean("Cancelled", cancelled);
        tag.put("Supplies", saveStacks(supplies));
        tag.put("Products", saveStacks(products));
    }

    public void load(NbtCompound entity) {
        NbtCompound tag = entity.getCompound(SAVE_KEY);
        supplies.clear();
        products.clear();
        refunds.clear();
        NbtList archived = tag.getList("Refunds", 10);
        for (int i = 0; i < archived.size(); i++) {
            NbtCompound entry = archived.getCompound(i);
            if (!entry.containsUuid("Requester")) continue;
            List<ItemStack> pending = new ArrayList<>();
            readStacks(entry.getList("Stacks", 10), pending);
            if (!pending.isEmpty()) refunds.computeIfAbsent(entry.getUuid("Requester"), key -> new ArrayList<>()).addAll(pending);
        }
        owner = tag.containsUuid("Owner") ? tag.getUuid("Owner") : null;
        if (owner == null) return;
        Identifier id = Identifier.tryParse(tag.getString("Item"));
        item = id == null ? Items.AIR : Registry.ITEM.get(id);
        quantity = net.minecraft.util.math.MathHelper.clamp(tag.getInt("Quantity"), 1, MAX_QUANTITY);
        produced = Math.max(0, tag.getInt("Produced"));
        heat = Math.max(0, tag.getInt("Heat"));
        cancelled = item == Items.AIR || tag.getBoolean("Cancelled");
        wait = new net.minecraft.text.TranslatableText("mcfriend.order.working");
        readStacks(tag.getList("Supplies", 10), supplies);
        readStacks(tag.getList("Products", 10), products);
    }

    private static NbtList saveStacks(List<ItemStack> stacks) {
        NbtList list = new NbtList();
        for (ItemStack stack : stacks) list.add(stack.writeNbt(new NbtCompound()));
        return list;
    }

    private static void readStacks(NbtList list, List<ItemStack> stacks) {
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = ItemStack.fromNbt(list.getCompound(i));
            if (!stack.isEmpty()) stacks.add(stack);
        }
    }
}
