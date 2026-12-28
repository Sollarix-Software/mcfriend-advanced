package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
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

public final class CraftingOrder extends CraftingJob<ServerWorld, ServerPlayerEntity, Item, ItemStack, Text, BlockPos, Inventory> {
    public CraftingOrder() { super(Items.AIR, new net.minecraft.text.LiteralText("")); }

    @Override Text message(String key) { return new net.minecraft.text.TranslatableText(key); }
    @Override Item missing(OrderPlanner.Plan plan) { return plan.missing(); }
    @Override long time(ServerWorld level) { return level.getTime(); }
    @Override Text shortage(OrderPlanner.Plan plan) {
        return plan.fuelMissing() ? new net.minecraft.text.TranslatableText("mcfriend.order.fuel")
            : new net.minecraft.text.TranslatableText("mcfriend.order.missing", new net.minecraft.text.TranslatableText((plan.missing() == null ? item : plan.missing()).getTranslationKey()));
    }

    boolean claimRefund(UUID requester, Inventory inventory) {
        return refundTo(requester, pending -> {
            give(inventory, pending);
            inventory.markDirty();
        });
    }

    @Override void drop(BoryaEntity who, ItemStack stack) {
        who.dropStack(stack);
    }

    public void collect(ServerPlayerEntity player) { collect(player, player.getUuid()); }

    @Override void deliver(ServerPlayerEntity player, List<ItemStack> stacks) {
        give(player.inventory, stacks);
        player.inventory.markDirty();
    }

    private static final OrderDelivery<Inventory, ItemStack> DELIVERY = new OrderDelivery<Inventory, ItemStack>() {
        int size(Inventory inventory) { return inventory.size(); }
        ItemStack get(Inventory inventory, int slot) { return inventory.getStack(slot); }
        boolean empty(ItemStack item) { return item.isEmpty(); }
        boolean same(ItemStack a, ItemStack b) { return net.donila.friend.entity.BoryaSack.canMerge(a, b); }
        int limit(ItemStack item) { return item.getMaxCount(); }
        int count(ItemStack item) { return item.getCount(); }
        void merge(ItemStack present, ItemStack item, int n) { present.increment(n); item.decrement(n); }
        void fill(Inventory inventory, int slot, ItemStack item, int n) { inventory.setStack(slot, item.split(n)); }
    };

    static void give(Inventory inventory, List<ItemStack> stacks) {
        DELIVERY.give(inventory, stacks);
    }

    @Override int amount(ItemStack stack) { return stack.getCount(); }
    @Override Text progress(int ready, Text state) {
        return new net.minecraft.text.TranslatableText("mcfriend.order.progress",
            new net.minecraft.text.TranslatableText(item.getTranslationKey()), produced, quantity, ready, state);
    }

    @Override ServerWorld server(BoryaEntity who) { return MinePort.server(who); }
    @Override void finished(ServerPlayerEntity player) { player.sendMessage(status(), false); }

    @Override ServerPlayerEntity ownerPlayer(ServerWorld level) { return level.getServer().getPlayerManager().getPlayer(owner); }
    @Override boolean inWorld(ServerWorld level, ServerPlayerEntity player) {
        return player.getEntityWorld() == level && player.isAlive()
            && !player.isSpectator();
    }
    @Override double range(BoryaEntity who, ServerPlayerEntity player) { return who.squaredDistanceTo(player); }

    @Override void work(BoryaEntity who, ServerWorld level, ServerPlayerEntity player) {
        List<Slot> slots = stock(who, level, player);
        OrderPlanner.Plan plan = plan(level, slots);
        execute(who, level, player, slots, plan);
    }

    @Override BlockPos locate(ServerWorld level, BoryaEntity who, boolean smelting) {
        BlockPos center = who.getBlockPos();
        return smelting ? Furnace.freeNearby(level, center, null) : WoodenThings.craftingTableNearby(level, center);
    }

    @Override boolean inReach(ServerWorld level, BoryaEntity who) {
        return closeEnough(Vec3d.ofCenter(station).squaredDistanceTo(who.getPos()), () -> Box.visible(level, who.getCameraPosVec(1.0F), station));
    }

    @Override boolean approach(ServerWorld level, BoryaEntity who) {
        BlockPos approach = WoodenThings.whereGettingUp(level, who, station);
        return approach != null && who.sendTo(approach);
    }

    @Override boolean currentRecipe(ServerWorld level, OrderPlanner.Step step) {
        return level.getRecipeManager().get(step.recipe().getId()).orElse(null) == step.recipe();
    }

    @Override void completed(ServerWorld level, BoryaEntity who, boolean smelting) {
        Gaze.eye3(who, Vec3d.ofCenter(station));
        who.swingHand(Hand.MAIN_HAND);
        level.playSound(null, station, smelting ? SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE : SoundEvents.BLOCK_WOOD_HIT,
            SoundCategory.BLOCKS, 0.6F, 1.0F);
        Gaze.release2(who, Vec3d.ofCenter(station));
    }

    @Override boolean usable(ServerWorld level, ServerPlayerEntity player, BlockPos pos, boolean smelting) {
        return pos != null && level.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) && level.canPlayerModifyAt(player, pos)
            && (smelting ? Furnace.free(level, pos) : level.getBlockState(pos).isOf(Blocks.CRAFTING_TABLE));
    }

    static boolean equal(ItemStack a, ItemStack b) { return ItemStack.areEqual(a, b); }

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

    @Override Inventory bag(BoryaEntity who) { return who.bag(); }
    @Override int bagLimit() { return net.donila.friend.skills.BoryaSkills.bagSlots(); }
    @Override int size(Inventory inventory) { return inventory.size(); }
    @Override ItemStack get(Inventory inventory, int index) { return inventory.getStack(index); }
    @Override Slot slot(Inventory inventory, int index, List<ItemStack> buffer) { return new Slot(inventory, index, buffer); }
    @Override Iterable<BlockPos> positions(ServerWorld level, int cx, int cz) {
        if (!level.getChunkManager().isChunkLoaded(cx, cz)) return java.util.Collections.emptyList();
        net.minecraft.world.chunk.WorldChunk chunk = level.getChunk(cx, cz);
        if (chunk == null) return java.util.Collections.emptyList();
        return chunk.getBlockEntities().keySet().stream().sorted().collect(java.util.stream.Collectors.toList());
    }
    @Override boolean authorized(ServerWorld level, ServerPlayerEntity player, BlockPos pos, HomeMemory.Home home) {
        return BoryaBed.inHome(home, pos) && level.canPlayerModifyAt(player, pos)
            && net.donila.friend.box.HomeStorage.allowed(level, pos, home);
    }
    @Override Inventory storage(ServerWorld level, BlockPos pos) {
        net.minecraft.block.entity.BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity)) return null;
        NbtCompound tag = entity.writeNbt(new NbtCompound());
        if (locked(tag.contains("Lock"), tag.contains("LootTable"))) return null;
        net.minecraft.block.BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock
            && ChestBlock.getInventory((ChestBlock) state.getBlock(), state, level, pos, false) == null) return null;
        return (Inventory) entity;
    }

    OrderPlanner.Plan plan(ServerWorld level, List<Slot> slots) {
        return new OrderPlanner(level).plan(item, snapshot(slots), heat);
    }

    @Override List<ItemStack> snapshot(List<Slot> slots) {
        return new ArrayList<>(slots.stream().map(slot -> slot.get().copy()).collect(java.util.stream.Collectors.toList()));
    }

    @Override boolean consume(ItemStack stack, OrderPlanner.Debit debit) {
        if (!net.donila.friend.entity.BoryaSack.canMerge(stack, debit.stack()) || stack.getCount() < debit.stack().getCount()) return false;
        stack.decrement(debit.stack().getCount());
        return true;
    }

    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override void apply(Slot slot, ItemStack value) { slot.set(value); }
    @Override ItemStack result(OrderPlanner.Step step) { return step.output().copy(); }
    @Override void returnRemainders(OrderPlanner.Step step) {
        for (ItemStack remainder : step.remainders()) supplies.add(remainder.copy());
    }

    public void save(NbtCompound entity) {
        writeOrder(new CompanionTag(entity), (tag, key, stacks) ->
            tag.value().put(key, saveStacks(stacks)));
    }

    public void load(NbtCompound entity) {
        readOrder(new CompanionTag(entity), (tag, key, stacks) ->
            readStacks(tag.value().getList(key, 10), stacks));
    }

    @Override String itemName() { return Registry.ITEM.getId(item).toString(); }
    @Override Item itemByKey(String name) {
        Identifier id = Identifier.tryParse(name);
        return id == null ? Items.AIR : Registry.ITEM.get(id);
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
