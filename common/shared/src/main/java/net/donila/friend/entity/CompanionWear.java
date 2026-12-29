package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Both vanilla and manual damage can break several pieces in one hit. */
final class CompanionWear {
    private ArrayList<Runnable> reactions;
    private ItemStack observed;
    private Item tool;

    void damageArmor(Runnable damage) {
        if (reactions != null) {
            damage.run();
            return;
        }
        reactions = new ArrayList<>();
        try {
            damage.run();
        } finally {
            var pending = reactions;
            reactions = null;
            pending.forEach(Runnable::run);
        }
    }

    void broken(Runnable react) {
        if (reactions == null) react.run();
        else reactions.add(react);
    }

    static boolean eligible(ItemStack stack, boolean armor, boolean fire, boolean fireproof) {
        return armor && stack.isDamageableItem() && !(fire && fireproof);
    }

    static void manual(EquipmentSlot[] slots, Function<EquipmentSlot, ItemStack> worn,
                       Predicate<ItemStack> eligible, BiConsumer<ItemStack, EquipmentSlot> damage,
                       BiConsumer<Item, EquipmentSlot> broken) {
        for (EquipmentSlot slot : slots) {
            ItemStack stack = worn.apply(slot);
            if (!eligible.test(stack)) continue;
            Item item = stack.getItem();
            damage.accept(stack, slot);
            // The break callback is invoked before the native stack shrinks.
            if (stack.isEmpty()) broken.accept(item, slot);
        }
    }

    void consumed(ItemStack stack, Item item, Consumer<Item> broken) {
        if (stack == observed) {
            observed = null;
            tool = null;
        }
        broken.accept(item);
    }

    /** Fallback for external wear. A moved stack remains intact, a broken one is emptied and reset. */
    void observe(ItemStack current, Consumer<Item> broken) {
        if (tool != null && observed.isEmpty() && observed.getDamageValue() == 0) broken.accept(tool);
        observed = current;
        tool = current.isDamageableItem() && current.getDamageValue() > 0 ? current.getItem() : null;
    }
}
