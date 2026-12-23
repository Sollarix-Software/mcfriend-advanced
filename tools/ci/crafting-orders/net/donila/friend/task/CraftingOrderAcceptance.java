package net.donila.friend.task;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

public final class CraftingOrderAcceptance implements ModInitializer {
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000167");

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Path restart = server.getWorldPath(LevelResource.ROOT).resolve("order-acceptance.nbt");
            try {
                if (Files.exists(restart)) {
                    afterRestart(server.overworld(), NbtIo.readCompressed(restart, NbtAccounter.unlimitedHeap()));
                    McFriend.LOGGER.info("CI_CRAFTING_ORDER_RESTART_OK");
                } else {
                    piston(server.overworld());
                    waiting(server.overworld());
                    NbtIo.writeCompressed(beforeRestart(server.overworld()), restart);
                    McFriend.LOGGER.info("CI_CRAFTING_ORDER_PHASE_ONE_OK");
                }
            } catch (Exception failure) {
                McFriend.LOGGER.error("CI_CRAFTING_ORDER_FAILED", failure);
            } finally {
                server.halt(false);
            }
        });
    }

    private static void piston(ServerLevel level) {
        CraftingOrder order = new CraftingOrder();
        require(order.start(OWNER, Items.PISTON, 1), "start piston");
        var bag = new SimpleContainer(new ItemStack(Items.OAK_LOG), new ItemStack(Items.COBBLESTONE, 4));
        var chest = new SimpleContainer(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE));
        var stock = slots(order, bag, chest);
        var step = order.plan(level, stock).step();
        require(step != null && !step.target() && step.output().is(Items.OAK_PLANKS)
            && step.output().getCount() == 4, "plan intermediate planks");
        require(order.commit(stock, step), "commit planks");
        order.cancel(UUID.randomUUID());
        require(order.active(), "another player cannot cancel");

        stock = slots(order, bag, chest);
        step = order.plan(level, stock).step();
        require(step != null && step.target(), "replan piston");
        require(order.commit(stock, step), "commit piston");
        require(bag.isEmpty() && chest.isEmpty(), "inputs debited exactly");
        CompoundTag tag = tag(level, order);
        require(stack(level, tag, "Products").is(Items.PISTON), "piston output");
        ItemStack surplus = stack(level, tag, "Supplies");
        require(surplus.is(Items.OAK_PLANKS) && surplus.getCount() == 1, "surplus plank");
    }

    private static void waiting(ServerLevel level) {
        var order = new CraftingOrder();
        order.start(OWNER, Items.CRAFTING_TABLE, 1);
        var empty = new SimpleContainer(1);
        var missing = order.plan(level, slots(order, empty));
        require(missing.step() == null && missing.missing() != null && order.active(), "shortage pauses order");
        order.cancel(OWNER);
        require(!order.active() && tag(level, order).getBoolean("Cancelled"), "cancellation persisted");

        var cycle = new CraftingOrder();
        cycle.start(OWNER, Items.BARRIER, 1);
        var ids = level.getRecipeManager().getRecipes().stream().map(holder -> holder.id().toString()).toList();
        require(ids.contains("orders:cycle_a") && ids.contains("orders:cycle_b"), "cycle datapack loaded");
        require(cycle.plan(level, slots(cycle, empty)).step() == null && empty.isEmpty(), "cycle spends nothing");

        var full = new SimpleContainer(new ItemStack(Items.COBBLESTONE, 64));
        var delivery = new ArrayList<>(List.of(new ItemStack(Items.PISTON)));
        CraftingOrder.give(full, delivery);
        require(delivery.size() == 1 && delivery.getFirst().getCount() == 1, "full inventory retains delivery");
        full.setItem(0, ItemStack.EMPTY);
        CraftingOrder.give(full, delivery);
        require(delivery.isEmpty() && full.getItem(0).is(Items.PISTON), "retry delivers exactly once");
    }

    private static CompoundTag beforeRestart(ServerLevel level) {
        CraftingOrder order = new CraftingOrder();
        order.start(OWNER, Items.BAKED_POTATO, 2);
        var bag = new SimpleContainer(2);
        bag.setItem(0, new ItemStack(Items.POTATO, 2));
        bag.setItem(1, new ItemStack(Items.LAVA_BUCKET));
        var stock = slots(order, bag);
        var step = order.plan(level, stock).step();
        require(step != null && step.ticks() == 200 && step.debits().size() == 2, "plan first furnace batch");
        require(order.commit(stock, step) && order.active(), "commit only first potato");
        require(bag.getItem(0).getCount() == 1 && bag.getItem(1).isEmpty(), "one potato and fuel consumed");
        require(stack(level, tag(level, order), "Supplies").is(Items.BUCKET), "fuel remainder");
        CompoundTag saved = new CompoundTag();
        order.save(saved, level.registryAccess());
        saved.put("Bag", bag.createTag(level.registryAccess()));
        return saved;
    }

    private static void afterRestart(ServerLevel level, CompoundTag saved) {
        var order = new CraftingOrder();
        order.load(saved, level.registryAccess());
        require(order.belongsTo(OWNER) && order.active(), "owner and running state restored");
        var bag = new SimpleContainer(2);
        bag.fromTag(saved.getList("Bag", Tag.TAG_COMPOUND), level.registryAccess());
        var stock = slots(order, bag);
        var step = order.plan(level, stock).step();
        require(step != null && step.debits().size() == 1, "resume using persisted fuel credit");
        require(order.commit(stock, step) && !order.active() && bag.isEmpty(), "finish exactly one more batch");
        CompoundTag result = tag(level, order);
        require(result.getInt("Produced") == 2 && result.getList("Products", Tag.TAG_COMPOUND).size() == 2,
            "exact progress and result across restart");
        require(stack(level, result, "Supplies").is(Items.BUCKET), "exact fuel remainder across restart");

        var cancelled = new CraftingOrder();
        cancelled.load(saved, level.registryAccess());
        cancelled.cancel(OWNER);
        require(!cancelled.commit(slots(cancelled, new SimpleContainer(1)), step)
            && stack(level, tag(level, cancelled), "Products").is(Items.BAKED_POTATO),
            "cancel preserves produced batch");
    }

    private static List<CraftingOrder.Slot> slots(CraftingOrder order, SimpleContainer... containers) {
        var slots = new ArrayList<CraftingOrder.Slot>();
        order.addSupplies(slots);
        for (SimpleContainer container : containers) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                slots.add(new CraftingOrder.Slot(container, i, null));
            }
        }
        return slots;
    }

    private static CompoundTag tag(ServerLevel level, CraftingOrder order) {
        CompoundTag saved = new CompoundTag();
        order.save(saved, level.registryAccess());
        return saved.getCompound("CraftingOrder");
    }

    private static ItemStack stack(ServerLevel level, CompoundTag tag, String key) {
        return ItemStack.parse(level.registryAccess(), tag.getList(key, Tag.TAG_COMPOUND).getCompound(0))
            .orElseThrow();
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalStateException(reason);
    }
}
