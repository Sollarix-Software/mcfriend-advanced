package net.donila.friend.task;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.McFriend;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.LevelResource;

public final class CraftingOrderAcceptance implements ModInitializer {
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000167");

    private int exitCode = 1;

    @Override
    public void onInitialize() {
        // The dev server can retain launcher threads after saving and closing the world.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Runtime.getRuntime().halt(exitCode));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Path restart = server.getWorldPath(LevelResource.ROOT).resolve("order-acceptance.nbt");
            try {
                if (Files.exists(restart)) {
                    StorageAcceptance.run(server.overworld(), true);
                    afterRestart(server.overworld(), NbtIo.readCompressed(restart, NbtAccounter.unlimitedHeap()));
                    McFriend.LOGGER.info("CI_CRAFTING_ORDER_RESTART_OK");
                    passed(server);
                } else {
                    StorageAcceptance.run(server.overworld(), false);
                    interruptedMeal(server.overworld());
                    net.donila.friend.skills.RescueAcceptance.run(server.overworld());
                    furnace(server.overworld());
                    piston(server.overworld());
                    waiting(server.overworld());
                    reload(server, restart);
                }
            } catch (Exception failure) {
                fail(server, failure);
            }
        });
    }

    private void reload(MinecraftServer server, Path restart) {
        var selected = List.copyOf(server.getPackRepository().getSelectedIds());
        var withoutFixture = selected.stream().filter(id -> !id.equals("file/orders")).toList();
        require(selected.size() == withoutFixture.size() + 1, "fixture selected at startup");
        var order = new CraftingOrder();
        order.start(OWNER, Items.NAUTILUS_SHELL, 1);
        var bag = new SimpleContainer(new ItemStack(Items.BLAZE_POWDER));
        require(order.plan(server.overworld(), slots(order, bag)).step() != null, "custom recipe before reload");
        server.reloadResources(withoutFixture).thenCompose(ignored -> {
            require(order.plan(server.overworld(), slots(order, bag)).step() == null, "removed recipe unavailable");
            require(bag.getItem(0).getCount() == 1, "reload did not debit stock");
            return server.reloadResources(selected);
        }).whenComplete((ignored, failure) -> {
            if (failure != null) {
                fail(server, failure);
                return;
            }
            try {
                require(order.plan(server.overworld(), slots(order, bag)).step() != null, "same order sees restored recipe");
                NbtIo.writeCompressed(beforeRestart(server.overworld()), restart);
                McFriend.LOGGER.info("CI_CRAFTING_ORDER_PHASE_ONE_OK");
                passed(server);
            } catch (Exception error) {
                fail(server, error);
            }
        });
    }

    private void passed(MinecraftServer server) {
        exitCode = 0;
        server.halt(false);
    }

    private static void fail(MinecraftServer server, Throwable failure) {
        McFriend.LOGGER.error("CI_CRAFTING_ORDER_FAILED", failure);
        server.halt(false);
    }

    private static void interruptedMeal(ServerLevel level) {
        for (boolean removed : new boolean[]{false, true}) {
            var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
            var hunger = who.meters().get("сытость");
            hunger.set(5);
            who.bag().setItem(0, new ItemStack(Items.COOKED_BEEF, 2));
            var meal = new Eat();
            meal.begin(who);
            require(who.getMainHandItem().is(Items.COOKED_BEEF), "meal visual copy");
            boolean interrupted = false;
            for (int tick = 0; tick < 240 && !meal.done(who); tick++) {
                meal.tick(who);
                if (who.isUsingItem()) {
                    who.stopUsingItem();
                    if (removed) who.bag().setItem(0, ItemStack.EMPTY);
                    interrupted = true;
                }
            }
            require(interrupted && meal.done(who), "meal finished after interrupted animation");
            require(who.getMainHandItem().isEmpty(), "visual copy removed");
            require(removed ? hunger.value() == 5 : hunger.value() > 5, "satiety follows real food");
            require(who.bag().getItem(0).getCount() == (removed ? 0 : 1), "consume exactly one real portion");
            meal.end(who);
        }
        McFriend.LOGGER.info("CI_INTERRUPTED_MEAL_OK");
    }

    private static void furnace(ServerLevel level) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(15);
        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        var furnace = (net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity) level.getBlockEntity(pos);
        who.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        who.bag().setItem(0, new ItemStack(Items.CHARCOAL, 12));
        furnace.setItem(0, new ItemStack(Items.POTATO));
        for (var fuel : List.of(Items.COAL, Items.CHARCOAL)) {
            furnace.setItem(1, new ItemStack(fuel, 64));
            HouseholdHelp.fuel(who, level, pos, furnace);
            require(furnace.getItem(1).is(fuel) && furnace.getItem(1).getCount() == 64
                && who.bag().getItem(0).getCount() == 12, "occupied fuel preserved");
        }
        furnace.setItem(1, new ItemStack(Items.CHARCOAL, 62));
        HouseholdHelp.fuel(who, level, pos, furnace);
        require(furnace.getItem(1).getCount() == 64 && who.bag().getItem(0).getCount() == 10,
            "only two charcoal fit");
        furnace.clearContent();
        level.removeBlock(pos, false);
        level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
        HouseholdHelp.fuel(who, level, pos, furnace);
        require(who.bag().getItem(0).getCount() == 10, "replaced furnace rejected");
        level.removeBlock(pos, false);
        McFriend.LOGGER.info("CI_FURNACE_CONSERVATION_OK");
    }

    private static void piston(ServerLevel level) {
        var owner = new ServerPlayer(level.getServer(), level, new GameProfile(OWNER, "Orders"), ClientInformation.createDefault());
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(4);
        who.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        who.home().setDown2(new HomeMemory.Home(pos.getX(), pos.getZ(), pos.getY() - 2, pos.getY() + 2,
            new float[]{pos.getX() - 2, pos.getX() + 3, pos.getX() + 3, pos.getX() - 2},
            new float[]{pos.getZ() - 2, pos.getZ() - 2, pos.getZ() + 3, pos.getZ() + 3},
            HomeGuess.Tier.HOME, 1.0, true, level.getGameTime(), OWNER));
        who.home2();
        var chestPos = pos.west();
        var tablePos = pos.east();
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(tablePos, Blocks.CRAFTING_TABLE.defaultBlockState());
        var chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        require(chest != null, "placed home chest");
        chest.setItem(0, new ItemStack(Items.OAK_LOG));
        chest.setItem(1, new ItemStack(Items.COBBLESTONE, 4));
        chest.setItem(2, new ItemStack(Items.IRON_INGOT));

        var order = who.tasks().craftingOrder();
        require(order.start(OWNER, Items.PISTON, 1), "start piston");
        var bag = who.bag();
        for (int i = 0; i < HouseholdChests.SLOT_SACK; i++) bag.setItem(i, new ItemStack(Items.DIRT, 64));
        bag.setItem(0, new ItemStack(Items.REDSTONE, 64));

        var stock = order.stock(who, level, owner);
        var step = order.plan(level, stock).step();
        require(step != null && !step.target() && step.output().is(Items.OAK_PLANKS)
            && step.output().getCount() == 4, "plan intermediate planks");
        order.work(who, level, owner);
        require(chest.getItem(0).isEmpty(), "commit planks at workstation while bag is full");
        order.cancel(UUID.randomUUID());
        require(order.active(), "another player cannot cancel");

        stock = order.stock(who, level, owner);
        step = order.plan(level, stock).step();
        require(step != null && step.target(), "replan piston");
        order.work(who, level, owner);
        require(!order.active(), "commit piston at workstation while bag is full");
        require(chest.isEmpty() && bag.getItem(0).getCount() == 63, "chest and bag debited exactly");
        CompoundTag tag = tag(level, order);
        require(stack(level, tag, "Products").is(Items.PISTON), "piston output");
        ItemStack surplus = stack(level, tag, "Supplies");
        require(surplus.is(Items.OAK_PLANKS) && surplus.getCount() == 1, "surplus plank");
        level.removeBlock(chestPos, false);
        level.removeBlock(tablePos, false);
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
        death(level, saved);
        return saved;
    }

    private static void death(ServerLevel level, CompoundTag saved) {
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(20);
        who.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        who.tasks().craftingOrder().load(saved, level.registryAccess());
        who.bag().setItem(0, new ItemStack(Items.POTATO));
        require(level.addFreshEntity(who), "spawn order holder");
        who.die(level.damageSources().generic());
        require(who.perished() && who.tasks().craftingOrder().occupied(), "faint retains order");
        who.kill();
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            who.getBoundingBox().inflate(3));
        for (var item : List.of(Items.POTATO, Items.BAKED_POTATO, Items.BUCKET)) {
            require(drops.stream().map(e -> e.getItem()).filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount).sum() == 1, "wrong final drop count for " + item);
        }
        require(!who.tasks().craftingOrder().occupied(), "death drains order");
        McFriend.LOGGER.info("CI_ORDER_DEATH_OK");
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

        var next = UUID.randomUUID();
        require(!order.startForHome(next, null, Items.DIRT, 1)
            && !order.startForHome(next, next, Items.AIR, 1), "invalid takeover rejected");
        require(order.startForHome(next, next, Items.DIRT, 1), "resident can replace stale order");
        var persisted = new CompoundTag();
        order.save(persisted, level.registryAccess());
        order = new CraftingOrder();
        order.load(persisted, level.registryAccess());
        var refund = new SimpleContainer(1);
        require(!order.claimRefund(next, refund) && refund.isEmpty(), "new resident cannot take refund");
        require(order.claimRefund(OWNER, refund) && refund.getItem(0).getCount() == 2
            && refund.getItem(0).is(Items.BAKED_POTATO), "products reserved across save");
        refund.clearContent();
        require(order.claimRefund(OWNER, refund) && refund.getItem(0).is(Items.BUCKET)
            && !order.claimRefund(OWNER, refund) && order.belongsTo(next), "overflow returned once");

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
