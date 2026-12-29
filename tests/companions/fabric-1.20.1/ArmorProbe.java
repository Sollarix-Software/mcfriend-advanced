package net.donila.friend.entity;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorProbe {
    private ArmorProbe() {}

    private static void reorder() {
        var bag = new BoryaSack();
        var ordinary = new ItemStack(Items.WOODEN_SWORD);
        var better = ordinary.copy();
        better.enchant(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS, 2);
        // No datapack tags are loaded by the headless registry bootstrap.
        if (!net.donila.friend.task.StockTools.sword(ordinary) || BoryaSack.own2(ordinary) != BoryaSack.SWORD) {
            throw new AssertionError("sword must agree between storage and bag");
        }
        bag.setItem(BoryaSack.SWORD, ordinary);
        bag.setItem(0, better);
        bag.setItem(1, new ItemStack(Items.DIRT, 7));
        int[] events = {0};
        bag.addListener(changed -> {
            events[0]++;
            if (bag.getItem(BoryaSack.SWORD) != better || bag.getItem(BoryaSack.STOCK_SWORD) != ordinary
                    || !bag.getItem(0).isEmpty() || !bag.getItem(1).isEmpty() || bag.blockInCell() != 7) {
                throw new AssertionError("listener saw a partial swap or lost stack");
            }
        });
        if (!bag.atTake() || events[0] != 1 || bag.atTake() || events[0] != 1) {
            throw new AssertionError("one notification per completed reorder");
        }
        bag.setItem(2, new ItemStack(Items.APPLE));
        if (events[0] != 2) throw new AssertionError("ordinary setter notification suppressed");

        // A legacy or modded stack can be oversized before the next bag reorganization.
        var oversized = new BoryaSack();
        oversized.setItem(0, new ItemStack(Items.DIRT, 64));
        oversized.getItem(0).grow(6);
        if (!oversized.collectMoreBlock() || oversized.blockInCell() != 70
                || oversized.getItem(BoryaSack.BLOCK_1).getCount() != 64
                || oversized.getItem(BoryaSack.BLOCK_2).getCount() != 6) {
            throw new AssertionError("oversized stack dropped excess during reorganization");
        }
    }

    public static void verify() {
        reorder();
        var shieldKey = java.util.UUID.nameUUIDFromBytes("mcfriend:shield_slow".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (!shieldKey.equals(CompanionBindings.SHIELD_SLOW)
                || CompanionBindings.SHIELD_MODIFIER.getAmount() != -0.8) {
            throw new AssertionError("shield penalty or legacy modifier identity changed");
        }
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
