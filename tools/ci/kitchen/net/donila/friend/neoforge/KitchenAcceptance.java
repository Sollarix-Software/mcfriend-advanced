package net.donila.friend.neoforge;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.module.FriendModules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

@EventBusSubscriber(modid = "mcfriend")
public final class KitchenAcceptance {
    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        try {
            exercise(event.getServer().overworld());
            McFriend.LOGGER.info("CI_DELIGHT_KITCHEN_OK");
        } catch (Throwable ex) {
            McFriend.LOGGER.error("CI_DELIGHT_KITCHEN_FAILED", ex);
        } finally {
            event.getServer().halt(false);
        }
    }

    private static void exercise(ServerLevel level) {
        var owner = new UUID(174, 1);
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(owner, "Cook"), ClientInformation.createDefault()) {
            @Override public void displayClientMessage(net.minecraft.network.chat.Component text, boolean overlay) {}
        };
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(5);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        who.moveTo(x + .5, y, z + 1.5, 0, 0);
        player.moveTo(x + .5, y, z + 2.5, 180, 0);
        who.home().setDown2(new HomeMemory.Home(x, z, y - 2, y + 2,
            new float[]{x-3, x+4, x+4, x-3}, new float[]{z-3, z-3, z+4, z+4},
            HomeGuess.Tier.HOME, 1, true, 1, owner));
        who.home2();
        level.setBlockAndUpdate(pos.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos.east().below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(id("cooking_pot")).defaultBlockState());
        level.setBlockAndUpdate(pos.east(), BuiltInRegistries.BLOCK.get(id("cutting_board")).defaultBlockState());
        var pot = (CookingPotBlockEntity) level.getBlockEntity(pos);
        var inv = pot.getInventory();
        var bag = who.bag();
        bag.setItem(0, new ItemStack(Items.BEEF, 2));
        bag.setItem(1, new ItemStack(Items.CARROT, 2));
        bag.setItem(2, new ItemStack(Items.POTATO, 2));
        bag.setItem(3, new ItemStack(Items.BOWL, 2));
        bag.setItem(4, new ItemStack(Items.STICK));
        require(DelightKitchen.find(player, who) == null, "wrong tool");
        bag.setItem(4, new ItemStack(BuiltInRegistries.ITEM.get(id("iron_knife"))));
        inv.setStackInSlot(8, new ItemStack(Items.DIRT, 64));
        require(DelightKitchen.find(player, who) == null && bag.getItem(0).getCount() == 2, "blocked output");
        inv.setStackInSlot(8, ItemStack.EMPTY);
        var order = who.tasks().kitchen;
        require(order.action(player, who) != null, "wheel");
        FriendModules.setOption("farmersdelight", false);
        require(order.action(player, who) == null, "disabled");
        FriendModules.setOption("farmersdelight", true);
        var kitchen = DelightKitchen.find(player, who);
        require(kitchen != null && !kitchen.step(player, who), "native kitchen started");
        require(bag.getItem(4).getDamageValue() == 1, "knife damage");
        for (int i = 0; i < 4; i++) require(bag.getItem(i).getCount() == 1, "one debit per input");
        require(bag.countItem(BuiltInRegistries.ITEM.get(id("minced_beef"))) == 1, "extra minced beef");
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        require(!kitchen.valid(player, who) && inv.getStackInSlot(7).is(Items.BOWL), "cooling retains ingredients");
        level.setBlockAndUpdate(pos.below(), Blocks.MAGMA_BLOCK.defaultBlockState());
        for (int i = 0; i < 600; i++) CookingPotBlockEntity.cookingTick(level, pos, pot.getBlockState(), pot);
        var stew = BuiltInRegistries.ITEM.get(id("beef_stew"));
        require(inv.getStackInSlot(8).is(stew) && inv.getStackInSlot(7).isEmpty(), "served in one bowl");
        require(inv.getStackInSlot(8).getCraftingRemainingItem().is(Items.BOWL), "bowl remainder");
        require(kitchen.step(player, who) && player.getInventory().countItem(stew) == 1
            && inv.getStackInSlot(8).isEmpty(), "one portion delivered");
    }

    private static ResourceLocation id(String key) { return ResourceLocation.fromNamespaceAndPath("farmersdelight", key); }
    private static void require(boolean value, String message) {
        if (!value) throw new IllegalStateException(message);
    }
}
