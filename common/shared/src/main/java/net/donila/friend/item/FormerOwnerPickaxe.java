package net.donila.friend.item;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FormerOwnerPickaxe extends PickaxeRules {
    private FormerOwnerPickaxe() {
    }

    public static ItemStack newName() {
        ItemStack s = new ItemStack(Items.WOODEN_PICKAXE);
        PickaxeData.set(s, Component.translatable("item.mcfriend.former_owner_pickaxe"),
            Component.translatable("item.mcfriend.former_owner_pickaxe.lore")
                .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)));
        s.setDamageValue(initialDamage(s.getMaxDamage()));
        return s;
    }

    public static boolean she(ItemStack s) {
        return !s.isEmpty() && s.is(Items.WOODEN_PICKAXE) && PickaxeData.marked(s, MARK);
    }

    public static boolean hid(ItemStack s) {
        return hidden(she(s));
    }

    public static int remained(ItemStack s) {
        return s.getMaxDamage() - s.getDamageValue();
    }
}
