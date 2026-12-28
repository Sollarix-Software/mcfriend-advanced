package net.donila.friend.task;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.IronThings;
import net.donila.friend.task.Parcel;
import net.donila.friend.task.Spots;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class OreForYou extends OreDelivery<Item> {
    static boolean approach(BoryaEntity who, PlayerEntity you, Parcel parcel) {
        if (you == null || !parcel.timeTo(who, you.getPos(), 2.0)) return false;
        BlockPos toward = Spots.near(who.getEntityWorld(), Spots.of(who.getEntityWorld()), you.getBlockPos(), 1, 2, 2, 2, who.getBlockPos(), who.getHeight());
        parcel.towardYouDat(who, toward != null ? toward : you.getBlockPos(), you.getPos(), 2.0);
        return true;
    }

    @Override Map<Item, Integer> cargo(BoryaEntity who) { return who.pickaxe().own2(who); }

    @Override int reserve(BoryaEntity who, Map<Item, Integer> items) {
        return IronThings.leftBehindOneself(who, items);
    }

    @Override int give(BoryaEntity who, UUID owner, Item item, int amount) {
        PlayerEntity you = MinePort.player(who, owner);
        if (you == null) return 0;
        ItemStack take = Toss.take(who.bag(), new ItemStack(item), Math.min(amount, item.getMaxCount()));
        if (take.isEmpty()) return 0;
        int count = take.getCount();
        who.pickaxe().fromGave(item, count);
        Toss.underFeet(who, take, you.getPos());
        return count;
    }

    @Override void release(BoryaEntity who, UUID owner) {
        PlayerEntity you = MinePort.player(who, owner);
        Gaze.release2(who, you != null ? new Vec3d(you.getX(), you.getEyeY(), you.getZ()) : null);
    }

    public static void pressed(BoryaEntity who, PlayerEntity you) {
        World world = who.getEntityWorld();
        if (world instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)world;
            who.pickaxe().oreYouDatIn = world3.getTime();
            who.pickaxe().oreYouDatWhomDat = you.getUuid();
        }
    }
}

