package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

final class WalkGifts extends WalkingGiftTask {
    static long timeOfDay(BoryaEntity who) {
        return who.level().getDayTime();
    }

    static boolean offered(BoryaEntity who) {
        return who.friendshipState().giftOffered;
    }

    static ItemStack gift(String id, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceIds.vanilla(id)), count);
    }
}
