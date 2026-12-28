package net.donila.friend.entity;
import net.donila.friend.McFriend;
import net.donila.friend.item.Enchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BoryaSack extends SackRules<ItemStack> {
    public static ResourceLocation outline(int slot) {
        return icon(slot, "item/empty_slot_", "item/empty_armor_slot_",
                path -> new ResourceLocation("minecraft", path), McFriend::id);
    }

    public static int own2(ItemStack s) {
        return equipmentSlot(new Rated(s));
    }

    public static boolean block(ItemStack s) {
        return s.is(Items.COBBLESTONE) || s.is(Items.DIRT);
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
        boolean pickaxe() { return stack.is(ItemTags.PICKAXES); }
        boolean axe() { return stack.is(ItemTags.AXES); }
        boolean hoe() { return stack.is(ItemTags.HOES); }
        boolean shovel() { return stack.is(ItemTags.SHOVELS); }
        boolean sword() { return stack.is(ItemTags.SWORDS); }
        boolean arrows() { return stack.is(ItemTags.ARROWS); }
        boolean bow() { return stack.is(Items.BOW); }
        boolean shield() { return stack.is(Items.SHIELD); }
        boolean empty() { return stack.isEmpty(); }
        boolean blocks() { return block(stack); }
        int power() { return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS); }
        int durability() { return stack.getMaxDamage() - stack.getDamageValue(); }
        int stoneSpeed() { return fast(stack, Blocks.STONE.defaultBlockState()); }
    }

    public static int weightTool(ItemStack s) {
        return toolWeight(new Rated(s));
    }

    public static boolean fit(int slot, ItemStack stack) {
        return fits(slot, new Rated(stack));
    }

    public boolean canPlaceItem(int slot, ItemStack stack) {
        return mayPlace(slot, stack);
    }

    public void setItem(int slot, ItemStack stack) {
        if (!redirected(slot, stack)) super.setItem(slot, stack);
    }

    public ItemStack addItem(ItemStack stack) {
        return addCopy(stack);
    }

    public boolean canAddItem(ItemStack stack) { return roomFor(stack); }

    @Override ItemStack readSlot(int slot) { return getItem(slot); }
    @Override void writeSlot(int slot, ItemStack value) { super.setItem(slot, value); }
    @Override ItemStack emptyStack() { return ItemStack.EMPTY; }
    @Override boolean empty(ItemStack value) { return value.isEmpty(); }
    @Override boolean compatible(ItemStack first, ItemStack second) { return ItemStack.isSameItemSameTags(first, second); }
    @Override int amount(ItemStack value) { return value.getCount(); }
    @Override int maximum(ItemStack value) { return value.getMaxStackSize(); }
    @Override int limitPerSlot() { return getMaxStackSize(); }
    @Override void move(ItemStack from, ItemStack to, int amount) {
        to.grow(amount);
        from.shrink(amount);
    }
    @Override ItemStack split(ItemStack value, int amount) { return value.split(amount); }
    @Override int kind(ItemStack value) { return own2(value); }
    @Override int score(int kind, ItemStack value) { return weight(kind, new Rated(value)); }
    @Override boolean buildingBlock(ItemStack value) { return block(value); }
    @Override boolean matchesBlock(ItemStack value, boolean dirt) {
        return value.is(dirt ? Items.DIRT : Items.COBBLESTONE);
    }
    @Override void changedBag() { setChanged(); }

    static int rank(ItemStack s, int cellN) {
        BlockState along = (cellN == SHOVEL ? Blocks.DIRT : Blocks.HAY_BLOCK).defaultBlockState();
        boolean golden = s.getItem() instanceof TieredItem t && t.getTier() == Tiers.GOLD;
        return toolRank(golden, fast(s, along));
    }

    static int fast(ItemStack s, BlockState along) {
        double speed = s.getDestroySpeed(along);
        return speed(speed, speed > 1.0 ? Enchantments.efficiency(s) : 0.0);
    }

    static int tier(ItemStack s) {
        if (s.getItem() instanceof TieredItem t) {
            return materialTier(t.getTier() == Tiers.WOOD,
                    t.getTier() == Tiers.STONE || t.getTier() == Tiers.GOLD,
                    t.getTier() == Tiers.IRON, t.getTier() == Tiers.DIAMOND);
        }
        return 0;
    }

    @Override ItemStack copyStack(ItemStack value) { return value.copy(); }
}
