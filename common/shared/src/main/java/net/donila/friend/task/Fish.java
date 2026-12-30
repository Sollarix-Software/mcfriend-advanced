package net.donila.friend.task;

import net.donila.friend.drop.Drops;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Fish extends FishRequest {
    public static boolean fish(ItemStack what) {
        return what.is(Items.COD) || what.is(Items.COOKED_COD) || what.is(Items.SALMON) || what.is(Items.COOKED_SALMON) || what.is(Items.TROPICAL_FISH);
    }

    static Gift gift(Drops.Taken take, long until) {
        return new Gift(take.what().copyWithCount(1), take.from(), until);
    }

    public void save(CompoundTag tag) {
        tag.putLong("РыбаДо", this.waitTo);
        angling.save(new net.donila.friend.platform.CompanionTag(tag));
    }

    public void load(CompoundTag tag) {
        this.waitTo = tag.contains("РыбаДо") ? tag.getLong("РыбаДо") : -1L;
        angling.load(new net.donila.friend.platform.CompanionTag(tag));
        this.gift2 = null;
    }

    record Gift(ItemStack what, Player offFrom, long to) {
    }
}
