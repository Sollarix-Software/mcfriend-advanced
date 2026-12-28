package net.donila.friend.task;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.GameCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class OreForYou extends OreDelivery<Item> {
    static boolean approach(BoryaEntity who, Player you, Parcel parcel) {
        if (you == null || !parcel.timeTo(who, you.position(), 2.0)) return false;
        BlockPos toward = Spots.near(who.level(), Spots.of(who.level()), you.blockPosition(), 1, 2, 2, 2, who.blockPosition(), who.getBbHeight());
        parcel.towardYouDat(who, toward != null ? toward : you.blockPosition(), you.position(), 2.0);
        return true;
    }

    @Override Map<Item, Integer> cargo(BoryaEntity who) { return who.pickaxe().own2(who); }

    @Override int reserve(BoryaEntity who, Map<Item, Integer> items) {
        return IronThings.leftBehindOneself(who, items);
    }

    @Override int give(BoryaEntity who, UUID owner, Item item, int amount) {
        Player you = MinePort.player(who, owner);
        if (you == null) return 0;
        ItemStack take = Toss.take(who.bag(), new ItemStack(item), Math.min(amount, GameCompat.stackLimit(item)));
        if (take.isEmpty()) return 0;
        int count = take.getCount();
        who.pickaxe().fromGave(item, count);
        Toss.underFeet(who, take, you.position());
        return count;
    }

    @Override void release(BoryaEntity who, UUID owner) {
        Player you = MinePort.player(who, owner);
        Gaze.release2(who, you != null ? you.getEyePosition() : null);
    }

    public static void pressed(BoryaEntity who, Player you) {
        if (who.level() instanceof ServerLevel world3) {
            who.pickaxe().oreYouDatIn = world3.getGameTime();
            who.pickaxe().oreYouDatWhomDat = you.getUUID();
        }
    }
}
