package net.donila.friend.task;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.skills.FriendshipChests;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

final class StorageAcceptance {
    private static final UUID OWNER = new UUID(169, 1);
    private static final UUID NEIGHBOR = new UUID(169, 2);

    static void run(ServerLevel level, boolean restart) {
        BlockPos pos = level.getSharedSpawnPos().above(10);
        level.getChunkAt(pos);
        var home = home(pos, OWNER);
        if (restart) {
            require(!HomeStorage.allowed(level, pos, home), "denial after restart");
            require(HomeStorage.allowed(level, pos, home(pos, NEIGHBOR)), "independent profile");
            return;
        }
        var owner = new ServerPlayer(level.getServer(), level, new GameProfile(OWNER, "Storage"), ClientInformation.createDefault()) {
            String mark;
            @Override public void displayClientMessage(net.minecraft.network.chat.Component message, boolean overlay) {
                require(overlay, "action bar overlay");
                mark = message.getString();
            }
        };
        owner.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + 2.5, 180, 0);
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        who.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        who.setOwnerId(OWNER);
        who.home().setDown2(home);
        who.home2();
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT), 2);
        level.setBlock(pos.east(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT), 2);
        var chest = Box.at(level, home, pos);
        require(chest != null && chest.getContainerSize() == 54, "paired inventory");
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
        var food = new ItemStack(Items.APPLE);
        level.setBlock(pos.north(), Blocks.OAK_SIGN.defaultBlockState(), 2);
        var sign = (net.minecraft.world.level.block.entity.SignBlockEntity) level.getBlockEntity(pos.north());
        sign.setText(sign.getFrontText().setMessage(0, net.minecraft.network.chat.Component.literal("food")), true);
        var marked = FriendshipChests.candidates(level, pos, home);
        require(FriendshipChests.find(level, home, marked, food) != null, "marked storage");
        for (int i = 1; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.DIRT, 64));
        require(FriendshipChests.find(level, home, marked, food) == null, "full storage skipped");
        for (int i = 1; i < chest.getContainerSize(); i++) chest.setItem(i, ItemStack.EMPTY);
        var visit = new ToTheChest();
        visit.began2(who, pos);
        require(HomeStorage.choose(owner, home, pos, "storage_deny"), "wheel denial");
        require(net.minecraft.network.chat.Component.translatable("mcfriend.storage.denied").getString().equals(owner.mark),
                "denied mark sent to owner");
        require(!HomeStorage.allowed(level, pos.east(), home), "other half blocked");
        require(FriendshipChests.find(level, home, marked, food) == null, "sorting ignored revoked permission");
        level.removeBlock(pos.north(), false);
        var other = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        other.setOwnerId(NEIGHBOR);
        other.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 1.5, 0, 0);
        other.home().setDown2(home(pos, NEIGHBOR));
        other.home2();
        require(who.allowsControl(owner) && !other.allowsControl(owner), "personal companion selection");
        require(HomeStorage.action(owner, other.home().home(), pos) == null, "foreign owner cannot see mark");
        require(Box.at(level, who.home().home(), pos) == null
                && Box.at(level, other.home().home(), pos.east()).countItem(Items.IRON_INGOT) == 8,
                "same paired chest, separate permissions");
        require(HomeStorage.action(owner, home, pos).id().equals("storage_allow"), "owner sees correct wheel action");
        require(visit.tick(level, who, c -> c.clearContent()) == ToTheChest.Result.NOT_STEPPED_TO
                && chest.getItem(0).getCount() == 8, "revocation in transit");
        require(HomeStorage.choose(owner, home, pos, "storage_allow") && HomeStorage.allowed(level, pos.east(), home), "both allowed");
        var barrel = pos.west();
        level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
        var box = Box.at(level, home, barrel);
        var stack = new ItemStack(Items.APPLE, 7);
        box.setItem(0, new ItemStack(Items.BREAD));
        require(Excess.rank(who, barrel, box, stack) > Excess.rank(who, pos, chest, stack), "category");
        HomeStorage.remember(who, pos, stack);
        require(Excess.rank(who, barrel, box, stack) < Excess.rank(who, pos, chest, stack), "origin first");
        for (int i = 0; i < box.getContainerSize(); i++) box.setItem(i, new ItemStack(Items.DIRT, 64));
        require(Excess.inBoxN(box, stack.copy()).getCount() == 7, "full barrel");
        visit.began2(who, barrel);
        level.removeBlock(barrel, false);
        level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
        require(visit.tick(level, who, c -> c.clearContent()) == ToTheChest.Result.NOT_STEPPED_TO, "replacement");
        var overflow = net.donila.friend.skills.BoryaSkills.bagSlots();
        if (overflow < 27) {
            var sample = new ItemStack(Items.CLAY_BALL, 6);
            who.bag().setItem(overflow, sample.copy());
            HomeStorage.remember(who, pos, sample);
            who.inventory().chestUnreachable(who, pos, level.getGameTime());
            var fallback = pos.north();
            level.setBlockAndUpdate(fallback, Blocks.CHEST.defaultBlockState());
            var destination = Box.at(level, home, fallback);
            require(Excess.placed2(who, destination, false, fallback, 16) == 6
                && destination.countItem(Items.CLAY_BALL) == 6 && who.bag().getItem(overflow).isEmpty(), "reachable fallback");
        }
        require(HomeStorage.choose(owner, home, pos, "storage_deny"), "save rule");
    }

    private static HomeMemory.Home home(BlockPos p, UUID owner) {
        int x = p.getX(), z = p.getZ();
        return new HomeMemory.Home(x, z, p.getY() - 2, p.getY() + 2,
            new float[]{x-3, x+4, x+4, x-3}, new float[]{z-3, z-3, z+4, z+4},
            HomeGuess.Tier.HOME, 1, true, 1, owner);
    }

    private static void require(boolean value, String message) {
        if (!value) throw new IllegalStateException(message);
    }
}
