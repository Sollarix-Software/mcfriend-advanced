package net.donila.friend.item;

import net.donila.friend.platform.NbtCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class PickaxeData extends PickaxeRules {
    private PickaxeData() {}

    static void set(ItemStack stack, Component name, Component description) {
        stack.setHoverName(name);
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(description)));
        stack.getOrCreateTagElement("display").put("Lore", lore);
        stack.getOrCreateTag().putBoolean(MARK, true);
    }

    static boolean marked(ItemStack stack, String key) {
        CompoundTag data = stack.getTag();
        return data != null && NbtCompat.flag(data, key);
    }
}
