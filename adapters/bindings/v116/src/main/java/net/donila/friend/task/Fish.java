/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.shim.Stacks;

import net.donila.friend.drop.Drops;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;

public final class Fish extends FishRequest {
    public static boolean fish(ItemStack what) {
        return what.getItem() == Items.COD || what.getItem() == Items.COOKED_COD || what.getItem() == Items.SALMON || what.getItem() == Items.COOKED_SALMON || what.getItem() == Items.TROPICAL_FISH;
    }

    static Gift gift(Drops.Taken take, long until) {
        return new Gift(Stacks.copyWithCount(take.what(), 1), take.from(), until);
    }

    public void save(NbtCompound tag) {
        tag.putLong("РыбаДо", this.waitTo);
        angling.save(new net.donila.friend.platform.CompanionTag(tag));
    }

    public void load(NbtCompound tag) {
        this.waitTo = tag.contains("РыбаДо") ? tag.getLong("РыбаДо") : -1L;
        angling.load(new net.donila.friend.platform.CompanionTag(tag));
        this.gift2 = null;
    }

    record Gift(ItemStack what, PlayerEntity offFrom, long to) {
    }
}

