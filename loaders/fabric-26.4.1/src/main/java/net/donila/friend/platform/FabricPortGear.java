package net.donila.friend.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;

public sealed interface FabricPortGear {
    record TieredItem(ToolMaterial getTier) implements FabricPortGear {}
    record ArmorItem(ArmorMaterial getMaterial, EquipmentSlot getEquipmentSlot,
                 double getDefense, double getToughness) implements FabricPortGear {}

    java.util.List<ToolMaterial> TOOLS = java.util.List.of(ToolMaterial.WOOD, ToolMaterial.STONE, ToolMaterial.COPPER, ToolMaterial.IRON,
            ToolMaterial.GOLD, ToolMaterial.DIAMOND, ToolMaterial.NETHERITE);
    java.util.List<ArmorMaterial> ARMOR = java.util.List.of(ArmorMaterials.LEATHER, ArmorMaterials.CHAINMAIL, ArmorMaterials.COPPER,
            ArmorMaterials.IRON, ArmorMaterials.GOLD, ArmorMaterials.DIAMOND,
            ArmorMaterials.TURTLE_SCUTE, ArmorMaterials.NETHERITE);

    static FabricPortGear classify(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var wearable = stack.get(DataComponents.EQUIPPABLE);
        if (wearable != null && wearable.slot().isArmor()) {
            var asset = wearable.assetId().orElse(null);
            for (var material : ARMOR) {
                if (!material.assetId().equals(asset)) continue;
                double[] points = new double[2];
                stack.forEachModifier(wearable.slot(), (attribute, modifier) -> {
                    if (attribute.equals(Attributes.ARMOR)) points[0] += modifier.amount();
                    if (attribute.equals(Attributes.ARMOR_TOUGHNESS)) points[1] += modifier.amount();
                });
                return new ArmorItem(material, wearable.slot(), points[0], points[1]);
            }
        }
        var repair = stack.get(DataComponents.REPAIRABLE);
        if (repair == null || !(stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES))) return null;
        var key = repair.items().unwrapKey().orElse(null);
        for (var material : TOOLS) {
            if (material.repairItems().equals(key)) return new TieredItem(material);
        }
        return null;
    }
}
