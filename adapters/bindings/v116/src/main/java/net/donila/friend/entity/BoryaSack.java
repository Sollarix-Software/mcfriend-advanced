package net.donila.friend.entity;
import net.minecraft.item.SwordItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.PickaxeItem;
import net.donila.friend.item.Enchantments;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.tag.ItemTags;
import net.minecraft.util.Identifier;

public final class BoryaSack extends SackRules<ItemStack> {
    public static Identifier outline(int slot) {
        return icon(slot, "item/empty_slot_", "item/empty_armor_slot_",
                Identifier::new, Identifier::new);
    }

    public static int own2(ItemStack s) {
        return equipmentSlot(new Rated(s));
    }

    public static boolean block(ItemStack s) {
        return s.getItem() == Items.COBBLESTONE || s.getItem() == Items.DIRT;
    }

    public static boolean shovelNotAlongStrength(ItemStack s) {
        return unsuitableShovel(new Rated(s));
    }

    public static boolean alongStrength(ItemStack s) {
        return usable(new Rated(s));
    }

    static final class Rated {
        final ItemStack stack;
        Rated(ItemStack stack) { this.stack = stack; }
        boolean pickaxe() { return stack.getItem() instanceof PickaxeItem; }
        boolean axe() { return stack.getItem() instanceof AxeItem; }
        boolean hoe() { return stack.getItem() instanceof HoeItem; }
        boolean shovel() { return stack.getItem() instanceof ShovelItem; }
        boolean sword() { return stack.getItem() instanceof SwordItem; }
        boolean arrows() { return stack.getItem().isIn(ItemTags.ARROWS); }
        boolean bow() { return stack.getItem() == Items.BOW; }
        boolean shield() { return stack.getItem() == Items.SHIELD; }
        boolean empty() { return stack.isEmpty(); }
        boolean blocks() { return block(stack); }
        int power() { return Enchantments.levelN(stack, net.minecraft.enchantment.Enchantments.POWER); }
        int durability() { return stack.getMaxDamage() - stack.getDamage(); }
        int stoneSpeed() { return fast(stack, Blocks.STONE.getDefaultState()); }
    }

    public static int weightTool(ItemStack s) {
        return toolWeight(new Rated(s));
    }

    public static boolean fit(int slot, ItemStack stack) {
        return fits(slot, new Rated(stack));
    }

    public boolean isValid(int slot, ItemStack stack) {
        return mayPlace(slot, stack);
    }

    public void setStack(int slot, ItemStack stack) {
        if (!redirected(slot, stack)) super.setStack(slot, stack);
    }

    public ItemStack addStack(ItemStack stack) {
        return addCopy(stack);
    }

    public boolean canInsert(ItemStack stack) { return roomFor(stack); }

    @Override ItemStack readSlot(int slot) { return getStack(slot); }
    @Override public void markDirty() {
        if (!writingSlot()) super.markDirty();
    }
    @Override void storeSlot(int slot, ItemStack value) { super.setStack(slot, value); }
    @Override ItemStack emptyStack() { return ItemStack.EMPTY; }
    @Override boolean empty(ItemStack value) { return value.isEmpty(); }
    @Override boolean compatible(ItemStack first, ItemStack second) { return canMerge(first, second); }
    @Override int amount(ItemStack value) { return value.getCount(); }
    @Override int capacity(ItemStack value) { return net.donila.friend.box.Box.capacity(this, value); }
    @Override void move(ItemStack from, ItemStack to, int amount) {
        to.increment(amount);
        from.decrement(amount);
    }
    @Override ItemStack split(ItemStack value, int amount) { return value.split(amount); }
    @Override int kind(ItemStack value) { return own2(value); }
    @Override int score(int kind, ItemStack value) { return weight(kind, new Rated(value)); }
    @Override boolean buildingBlock(ItemStack value) { return block(value); }
    @Override boolean matchesBlock(ItemStack value, boolean dirt) {
        return value.getItem() == (dirt ? Items.DIRT : Items.COBBLESTONE);
    }
    @Override void changedBag() { markDirty(); }

    public static boolean canMerge(ItemStack a, ItemStack b) {
        return ItemStack.areItemsEqual(a, b) && ItemStack.areTagsEqual(a, b);
    }

    static int rank(ItemStack s, int cellN) {
        ToolItem t;
        BlockState along = (cellN == SHOVEL ? Blocks.DIRT : Blocks.HAY_BLOCK).getDefaultState();
        Item item = s.getItem();
        boolean golden = item instanceof ToolItem && (t = (ToolItem)item).getMaterial() == ToolMaterials.GOLD;
        return toolRank(golden, fast(s, along));
    }

    static int fast(ItemStack s, BlockState along) {
        double speed = s.getMiningSpeedMultiplier(along);
        return speed(speed, speed > 1.0 ? Enchantments.efficiency(s) : 0.0);
    }

    static int tier(ItemStack s) {
        Item item = s.getItem();
        if (!(item instanceof ToolItem)) {
            return 0;
        }
        ToolItem t = (ToolItem)item;
        return materialTier(t.getMaterial() == ToolMaterials.WOOD,
                t.getMaterial() == ToolMaterials.STONE || t.getMaterial() == ToolMaterials.GOLD,
                t.getMaterial() == ToolMaterials.IRON, t.getMaterial() == ToolMaterials.DIAMOND);
    }

    @Override ItemStack copyStack(ItemStack value) { return value.copy(); }
}
