package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.task.CraftingOrder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public final class StoredItemsProbe {
    private StoredItemsProbe() {}

    public static void verify() {
        var access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.setDamageValue(123);
        pick.setHoverName(Component.literal("Кирка"));
        pick.enchant(Enchantments.BLOCK_EFFICIENCY, 2);
        for (ItemStack stack : new ItemStack[]{pick, new ItemStack(Items.DIRT, 64)}) {
            CompoundTag prefix = new CompoundTag();
            prefix.putByte("Место", (byte)27);
            CompoundTag saved = (CompoundTag)StoredItems.save(access, stack, prefix);
            CompoundTag expected = new CompoundTag();
            expected.putByte("Место", (byte)27);
            stack.save(expected);
            if (!expected.equals(saved) || !ItemStack.matches(stack, StoredItems.read(access, saved))
                    || !saved.equals(expected)) throw new AssertionError("native stack NBT changed");
        }

        CompoundTag missing = new CompoundTag();
        missing.putString("id", "removed:tool");
        missing.putByte("Count", (byte)1);
        missing.put("tag", pick.getTag().copy());
        CompoundTag charged = pick.save(new CompoundTag());
        CompoundTag caps = new CompoundTag();
        charged.put("ForgeCaps", caps);
        if (!ItemStack.matches(pick, StoredItems.read(access, charged))) {
            throw new AssertionError("an empty legacy capability container blocked an ordinary item");
        }
        caps.putInt("other:charge", 137);
        charged.putString("other:material", "copper");
        CompoundTag original = charged.copy();
        if (!StoredItems.read(access, charged).isEmpty() || !charged.equals(original)) {
            throw new AssertionError("Fabric accepted or mutated an unreadable root payload");
        }
        int[] writes = {0};
        if (!StoredItems.retainsExtras(original, () -> { writes[0]++; return charged; }) || writes[0] != 1) {
            throw new AssertionError("native preservation rejected or encoded more than once");
        }
        CompoundTag partial = charged.copy();
        partial.getCompound("ForgeCaps").putInt("other:charge", 136);
        if (StoredItems.retainsExtras(original, () -> partial)) throw new AssertionError("altered payload accepted");
        CompoundTag order = new CompoundTag();
        UUID owner = UUID.randomUUID();
        order.putUUID("Owner", owner);
        order.putString("Item", "minecraft:stick");
        ListTag supplies = new ListTag();
        supplies.add(missing.copy());
        supplies.add(charged.copy());
        supplies.add(StoredItems.save(access, new ItemStack(Items.DIRT, 64)));
        order.put("Supplies", supplies);
        UUID requester = UUID.randomUUID();
        CompoundTag refund = new CompoundTag();
        refund.putUUID("Requester", requester);
        ListTag returned = new ListTag();
        returned.add(missing.copy());
        refund.put("Stacks", returned);
        ListTag refunds = new ListTag();
        refunds.add(refund);
        order.put("Refunds", refunds);
        CompoundTag entity = new CompoundTag();
        entity.put("CraftingOrder", order);
        for (int attempt = 0; attempt < 2; attempt++) {
            var job = new CraftingOrder();
            job.load(entity, access);
            entity = new CompoundTag();
            job.save(entity, access);
            ListTag recovery = entity.getList("CraftingOrderRecovery", 10);
            if (recovery.size() != 3 || !requester.equals(recovery.getCompound(0).getUUID("Requester"))
                    || !missing.equals(recovery.getCompound(0).getCompound("Stacks"))) {
                throw new AssertionError("lost unknown refund or requester");
            }
            if (!owner.equals(recovery.getCompound(1).getUUID("Owner"))
                    || !"minecraft:stick".equals(recovery.getCompound(1).getString("Item"))
                    || !missing.equals(recovery.getCompound(1).getCompound("Supplies"))) {
                throw new AssertionError("lost unknown ingredient or owner");
            }
            if (!original.equals(recovery.getCompound(2).getCompound("Supplies"))) {
                throw new AssertionError("lost unknown root data on a registered item");
            }
            ListTag active = entity.getCompound("CraftingOrder").getList("Supplies", 10);
            if (active.size() != 1 || active.getCompound(0).getByte("Count") != 64) {
                throw new AssertionError("lost valid ingredient");
            }
        }
    }
}
