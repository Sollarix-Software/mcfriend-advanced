package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

final class WalkGifts extends WalkingGiftTask {
    static long timeOfDay(BoryaEntity who) {
        return who.getEntityWorld().getTimeOfDay();
    }

    static boolean offered(BoryaEntity who) {
        return who.friendshipState().hasGift();
    }

    static ItemStack gift(String id, int count) {
        // Keep the 1.16.5 replacements in the same slots as the newer items.
        switch (id) {
            case "glow_berries": return new ItemStack(Items.WHEAT, count);
            case "glow_ink_sac": return new ItemStack(Items.INK_SAC, count);
            case "amethyst_shard": return new ItemStack(Items.QUARTZ, count);
            case "moss_block": return new ItemStack(Items.VINE, count);
            default: return new ItemStack(Registry.ITEM.get(new Identifier("minecraft", id)), count);
        }
    }
}
