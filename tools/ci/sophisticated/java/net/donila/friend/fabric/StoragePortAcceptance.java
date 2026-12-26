package net.donila.friend.fabric;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.StorageVisit;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

public final class StoragePortAcceptance implements ModInitializer {
    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            String mode = System.getProperty("mcfriend.fixture");
            try {
                var level = server.overworld();
                if (mode.equals("installed")) {
                    exercise(level, "sophisticatedstorage:chest", 0);
                    exercise(level, "sophisticatedstorage:barrel", 5);
                    exercise(level, "sophisticatedbackpacks:backpack", 10);
                } else {
                    require(!StorageVisit.supported(level, level.getSharedSpawnPos()), "no adapter");
                }
                McFriend.LOGGER.info("CI_SOPHISTICATED_OK {}", mode);
            } catch (Throwable ex) {
                McFriend.LOGGER.error("CI_SOPHISTICATED_FAILED", ex);
            } finally {
                server.halt(false);
            }
        });
    }

    private static void exercise(ServerLevel level, String key, int offset) throws Exception {
        var owner = new UUID(171, 1);
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(owner, "Stock"), ClientInformation.createDefault()) {
            @Override public void displayClientMessage(Component text, boolean overlay) {}
        };
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(5).east(offset);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        who.moveTo(x + .5, y, z + 1.5, 0, 0);
        player.moveTo(x + .5, y, z + 2.5, 180, 0);
        var home = new HomeMemory.Home(x, z, y - 2, y + 2,
            new float[]{x-3, x+4, x+4, x-3}, new float[]{z-3, z-3, z+4, z+4},
            HomeGuess.Tier.HOME, 1, true, 1, owner);
        who.setOwnerId(owner);
        who.home().setDown2(home);
        who.home2();
        var id = ResourceLocation.parse(key);
        var state = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
        level.setBlock(pos, state, 2);
        var be = level.getBlockEntity(pos);
        require(be != null, key);
        if (key.endsWith("backpack")) {
            be.getClass().getMethod("setBackpack", ItemStack.class).invoke(be, new ItemStack(BuiltInRegistries.ITEM.get(id)));
        }
        if (key.endsWith("chest")) {
            level.setBlock(pos, state.setValue(ChestBlock.TYPE, ChestType.LEFT), 2);
            level.setBlock(pos.east(), state.setValue(ChestBlock.TYPE, ChestType.RIGHT), 2);
            Object second = level.getBlockEntity(pos.east());
            second.getClass().getMethod("joinWithChest", be.getClass()).invoke(second, be);
        }
        var adapter = new SophisticatedPort();
        var apples = new ItemStack(Items.APPLE, 13);
        apples.set(DataComponents.CUSTOM_NAME, Component.literal("Test apples"));
        who.bag().setItem(0, apples.copy());
        require(adapter.put(who, player, pos, 0, 8) == 0, "opt-in");
        require(HomeStorage.choose(player, home, pos, "storage_allow"), "allow");
        if (key.endsWith("chest")) require(HomeStorage.allowed(level, pos.east(), home), "paired permission");
        who.setOwnerId(new UUID(171, 2));
        require(adapter.put(who, player, pos, 0, 8) == 0 && who.bag().getItem(0).getCount() == 13,
                "ownership change blocks transfer even with an existing home grant");
        who.setOwnerId(owner);
        require(adapter.put(who, player, pos, 0, 8) == 8, key + " deposit");
        var target = key.endsWith("chest") ? pos.east() : pos;
        require(adapter.take(who, player, target, s -> s.is(Items.APPLE), 3) == 3, "take");
        require(who.bag().getItem(0).getCount() == 8 && ItemStack.isSameItemSameComponents(apples, who.bag().getItem(0)), "bag");
        var storage = ItemStorage.SIDED.find(level, pos, Direction.UP);
        try (var tx = Transaction.openOuter()) {
            require(storage.extract(ItemVariant.of(apples), 100, tx) == 5, "exact remainder with components");
        }
        require(who.tasks().storageVisit.choose(player, who, pos, "stock_food"), "visit");
        require(HomeStorage.choose(player, home, pos, "storage_deny"), "revoke");
        require(adapter.take(who, player, target, s -> true, 8) == 0, "revocation");
        require(HomeStorage.choose(player, home, pos, "storage_allow"), "restore");
        if (key.endsWith("chest")) {
            try (var tx = Transaction.openOuter()) {
                require(storage.insert(ItemVariant.of(Items.IRON_PICKAXE), 1, tx) == 1, "store a pickaxe");
                require(storage.insert(ItemVariant.of(Items.COBBLESTONE), 8, tx) == 8, "store blocks");
                tx.commit();
            }
            for (int i = 1; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
                who.bag().setItem(i, new ItemStack(Items.STICK, 64));
            }
            require(adapter.take(who, player, pos, s -> s.is(Items.IRON_PICKAXE), 1) == 1
                && who.bag().getItem(27).is(Items.IRON_PICKAXE), "tool slot");
            require(adapter.take(who, player, pos, s -> s.is(Items.COBBLESTONE), 8) == 8
                && who.bag().getItem(35).getCount() == 8, "block slot");
            be.getClass().getMethod("toggleLock").invoke(be);
            require(adapter.put(who, player, pos, 0, 2) == 0 && adapter.take(who, player, target, s -> true, 8) == 0, "locked");
        } else if (key.endsWith("barrel")) {
            Object wrapper = be.getClass().getMethod("getStorageWrapper").invoke(be);
            var wrapperType = Class.forName("net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper");
            Object upgrades = wrapperType.getMethod("getUpgradeHandler").invoke(wrapper);
            var handler = Class.forName("net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler");
            var filter = BuiltInRegistries.ITEM.get(ResourceLocation.parse("sophisticatedstorage:filter_upgrade"));
            handler.getMethod("setStackInSlot", int.class, ItemStack.class).invoke(upgrades, 0, new ItemStack(filter));
            Object upgrade = ((Map<?,?>)handler.getMethod("getSlotWrappers").invoke(upgrades)).get(0);
            Object logic = upgrade.getClass().getMethod("getFilterLogic").invoke(upgrade);
            logic.getClass().getMethod("setAllowList", boolean.class).invoke(logic, true);
            Object slots = logic.getClass().getMethod("getFilterHandler").invoke(logic);
            slots.getClass().getMethod("setStackInSlot", int.class, ItemStack.class).invoke(slots, 0, new ItemStack(Items.DIRT));
            require(adapter.put(who, player, pos, 0, 2) == 0 && who.bag().getItem(0).getCount() == 8, "input filter");
        } else {
            try (var tx = Transaction.openOuter()) {
                require(storage.insert(ItemVariant.of(Items.DIRT), 64000, tx) > 0, "fill");
                tx.commit();
            }
            who.bag().setItem(1, new ItemStack(Items.COAL, 17));
            require(adapter.put(who, player, pos, 1, 17) == 0 && who.bag().getItem(1).getCount() == 17, "full");
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new IllegalStateException(message);
    }
}
