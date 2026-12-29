package net.donila.friend.entity;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorProbe {
    private ArmorProbe() {}

    public static void verify() {
        for (float[] pair : new float[][]{{-1, 0}, {0, 0}, {0.5F, 1}, {7.99F, 1}, {8, 2}, {23, 5}}) {
            if (CompanionState.armorWear(pair[0]) != pair[1]) throw new AssertionError("armor wear for " + pair[0]);
        }
        var iron = new ItemStack(Items.IRON_HELMET);
        var netherite = new ItemStack(Items.NETHERITE_CHESTPLATE);
        if (!CompanionBindings.canWear(iron, true) || !CompanionBindings.canWear(netherite, false)
                || CompanionBindings.canWear(netherite, true) || CompanionBindings.canWear(ItemStack.EMPTY, false)
                || CompanionBindings.canWear(new ItemStack(Items.ELYTRA), false)) {
            throw new AssertionError("armor type or fire protection");
        }
        iron.getOrCreateTag().putBoolean("Unbreakable", true);
        if (CompanionBindings.canWear(iron, false)) throw new AssertionError("unbreakable armor");

        CompanionWear wear = new CompanionWear();
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.HEAD};
        var armor = new java.util.EnumMap<EquipmentSlot, ItemStack>(EquipmentSlot.class);
        armor.put(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        armor.put(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        var replacement = new ItemStack(Items.DIAMOND_HELMET);
        var events = new java.util.ArrayList<EquipmentSlot>();
        wear.damageArmor(() -> CompanionWear.manual(slots, armor::get, stack -> true,
            (stack, slot) -> stack.shrink(1),
            (item, slot) -> wear.broken(() -> {
                events.add(slot);
                if (slot == EquipmentSlot.FEET) armor.put(EquipmentSlot.HEAD, replacement);
            })));
        if (replacement.isEmpty() || !events.equals(java.util.List.of(slots))) throw new AssertionError("armor replaced mid-hit");

        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamageValue(tool.getMaxDamage() - 1);
        var tools = new java.util.ArrayList<net.minecraft.world.item.Item>();
        wear.observe(tool, tools::add);
        wear.observe(ItemStack.EMPTY, tools::add);
        if (!tools.isEmpty()) throw new AssertionError("moving the pickaxe counted as breakage");
        for (boolean tracked : new boolean[]{true, false}) {
            var held = tool.copy();
            if (tracked) wear.observe(held, tools::add);
            held.shrink(1);
            held.setDamageValue(0);
            wear.consumed(held, Items.IRON_PICKAXE, tools::add);
            wear.observe(ItemStack.EMPTY, tools::add);
        }
        if (tools.size() != 2) throw new AssertionError("expected exactly one event per broken pickaxe");
    }
}
