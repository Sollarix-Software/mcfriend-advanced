package net.donila.friend.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FormerOwnerPickaxe extends PickaxeRules {
    private FormerOwnerPickaxe() {
    }

    public static ItemStack newName() {
        ItemStack s = new ItemStack(Items.WOODEN_PICKAXE);
        s.setHoverName(Component.translatable("item.mcfriend.former_owner_pickaxe"));
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(
            Component.translatable("item.mcfriend.former_owner_pickaxe.lore")
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))
        )));
        s.getOrCreateTagElement("display").put("Lore", lore);
        s.getOrCreateTag().putBoolean(MARK, true);
        s.setDamageValue(initialDamage(s.getMaxDamage()));
        return s;
    }

    public static boolean she(ItemStack s) {
        if (!s.isEmpty() && s.is(Items.WOODEN_PICKAXE)) {
            CompoundTag d3 = s.getTag();
            return d3 != null && d3.getBoolean(MARK);
        } else {
            return false;
        }
    }

    public static boolean hid(ItemStack s) {
        return hidden(she(s));
    }

    public static int remained(ItemStack s) {
        return s.getMaxDamage() - s.getDamageValue();
    }
}
