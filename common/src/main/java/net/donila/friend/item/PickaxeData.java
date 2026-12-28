package net.donila.friend.item;
import net.donila.friend.platform.NbtCompat;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

final class PickaxeData extends PickaxeRules {
    private PickaxeData() {}

    static void set(ItemStack stack, Component name, Component description) {
        stack.set(DataComponents.ITEM_NAME, name);
        stack.set(DataComponents.LORE, new ItemLore(List.of(description)));
        CompoundTag mark = new CompoundTag();
        mark.putBoolean(MARK, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(mark));
    }

    static boolean marked(ItemStack stack, String key) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && NbtCompat.flag(data.copyTag(), key);
    }
}
