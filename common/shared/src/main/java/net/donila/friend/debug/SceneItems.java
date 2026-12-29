package net.donila.friend.debug;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Scene equipment is identical for commands and automated checks. */
final class SceneItems extends SceneApi {
    private SceneItems() {}

    static ItemStack helmet() {
        ItemStack stack = new ItemStack(Items.LEATHER_HELMET);
        unbreakable(stack);
        return stack;
    }

    static void equipHelmet(Mob mob) {
        mob.setItemSlot(EquipmentSlot.HEAD, helmet());
        mob.setDropChance(EquipmentSlot.HEAD, 0.0F);
    }

    static Item key(boolean ominous) {
        return ominous ? ominousKey() : trialKey();
    }
}
