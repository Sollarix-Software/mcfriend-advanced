package net.donila.friend.task;
import net.minecraft.entity.EntityGroup;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.AxeItem;
import net.minecraft.text.TranslatableText;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.Enchantments;
import net.donila.friend.talk.Lines;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class Gear extends CombatLoadout<ItemStack, Entity, EquipmentSlot, PlayerEntity> {
    public Gear() { super(ItemStack.EMPTY); }

    public static int tierSword(ItemStack than) {
        if (than.isEmpty() || !(than.getItem() instanceof SwordItem) || !(than.getItem() instanceof ToolItem)) return 0;
        ToolItem t = (ToolItem)than.getItem();
        return bladeTier(t.getMaterial() == ToolMaterials.WOOD, t.getMaterial() == ToolMaterials.STONE,
                t.getMaterial() == ToolMaterials.IRON || t.getMaterial() == ToolMaterials.GOLD, t.getMaterial() == ToolMaterials.DIAMOND);
    }

    public static int tierArmor(ItemStack than) {
        if (than.isEmpty() || !(than.getItem() instanceof ArmorItem)) return 0;
        ArmorMaterial material = ((ArmorItem)than.getItem()).getMaterial();
        return protectionTier(material.equals(ArmorMaterials.LEATHER) || material.equals(ArmorMaterials.CHAIN)
                        || material.equals(ArmorMaterials.TURTLE),
                !material.equals(ArmorMaterials.IRON) && !material.equals(ArmorMaterials.GOLD),
                material.equals(ArmorMaterials.DIAMOND));
    }

    static boolean canSword2(ItemStack sword) { return canSword(tierSword(sword)); }
    static boolean existsArrow(BoryaEntity who) { return who.gear().carriesArrows(who); }
    static void minusArrow(BoryaEntity who, ItemStack bow) { who.gear().shoot(who, bow); }

    static boolean endless(ItemStack BOW) {
        return Enchantments.levelN(BOW, net.minecraft.enchantment.Enchantments.INFINITY) > 0;
    }

    static ItemStack bestBow(BoryaEntity who) { return who.gear().chooseBow(who); }

    static float damageWithoutEnchant(ItemStack sword) {
        float f;
        Item item = sword.getItem();
        if (item instanceof ToolItem) {
            ToolItem t = (ToolItem)item;
            f = t.getMaterial().getAttackDamage() + 4.0f;
        } else {
            f = 2.0f;
        }
        return f;
    }

    public static float damage(ItemStack sword, Entity goals2) {
        return enchanted(damageWithoutEnchant(sword),
                Enchantments.levelN(sword, net.minecraft.enchantment.Enchantments.SHARPNESS),
                goals2 instanceof LivingEntity && ((LivingEntity)goals2).getGroup() == EntityGroup.UNDEAD ? Enchantments.levelN(sword, net.minecraft.enchantment.Enchantments.SMITE) : 0,
                goals2 instanceof LivingEntity && ((LivingEntity)goals2).getGroup() == EntityGroup.ARTHROPOD ? Enchantments.levelN(sword, net.minecraft.enchantment.Enchantments.BANE_OF_ARTHROPODS) : 0);
    }

    public static float strengthSword(ItemStack sword) { return damage(sword, null); }
    static double pointsSword(ItemStack sword, Entity target) {
        return tierSword(sword) > 0 ? swordScore(damage(sword, target)) : 0.0;
    }
    static ItemStack bestSword(BoryaEntity who, Entity target) { return who.gear().chooseSword(who, target); }
    static ItemStack bestSword(BoryaEntity who) { return bestSword(who, null); }
    static boolean netheriteAll(BoryaEntity who) { return who.gear().fullNetherite(who); }

    static double pointsArmor(ItemStack parts2) {
        if (!(parts2.getItem() instanceof ArmorItem)) return 0;
        ArmorItem armor = (ArmorItem)parts2.getItem();
        return armorScore(armor.getProtection(), armor.getMaterial().getToughness(),
                Enchantments.levelN(parts2, net.minecraft.enchantment.Enchantments.PROTECTION));
    }

    static double bonus(BoryaEntity who, boolean arrows, Entity target) {
        return who.gear().rating(who, arrows, target);
    }

    public void forNowSo(BoryaEntity who, PlayerEntity you) {
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = you;
        cancelRequest(who, owner);
    }

    public boolean show2(BoryaEntity who, ItemStack what, PlayerEntity offFrom, Identifier kind, Set<String> mark2) {
        return show(who, new ReceivedStack(what, offFrom, kind, mark2, ErrandWorld.time(who)));
    }

    static Identifier notCan(ItemStack what) {
        return what.getItem() instanceof ShovelItem ? Lines.SHOVEL_NOT_CAN : (what.getItem() instanceof AxeItem ? Lines.FIREWOOD_NOT_CAN : Lines.FIGHT_NOT_CAN);
    }

    public void gift2(BoryaEntity who, ItemStack what, PlayerEntity offFrom) {
        receive(who, new Offer(what, offFrom));
    }

    final class Offer {
        final ItemStack what;
        final PlayerEntity player;
        final boolean bow, arrow, shield;
        final int sword, armor;

        Offer(ItemStack what, PlayerEntity player) {
            this.what = what;
            this.player = player;
            bow = what.getItem() == Items.BOW;
            arrow = what.getItem() == Items.ARROW;
            shield = what.getItem() == Items.SHIELD;
            sword = tierSword(what);
            armor = tierArmor(what);
        }

        boolean show(BoryaEntity who, Set<String> tags) { return show2(who, what, player, Lines.FIGHT_TAKE, tags); }

        void reject(BoryaEntity who, Set<String> tags, String key) {
            fromGiveBack(who, what, player, tags);
            player.sendMessage(new TranslatableText(key).formatted(Formatting.GRAY), false);
            McFriend.LOGGER.info("Боря: снаряжение — {}, таким не умею, вернул", what.getItem());
        }
    }

    @Override
    void receivedGift(BoryaEntity who, BoryaEntity.PickedUp gift) {
        gift2(who, gift.what(), gift.offFrom());
    }

    static boolean serverPlayer(PlayerEntity player) { return player instanceof ServerPlayerEntity; }
    static boolean hasBow(BoryaEntity who) { return who.gear().carriesBow(who); }
    static boolean hasShield(BoryaEntity who) { return who.gear().carriesShield(who); }

    static String kindSword(ItemStack than) {
        Item item = than.getItem();
        if (!(item instanceof ToolItem)) {
            return "";
        }
        ToolItem t = (ToolItem)item;
        return t.getMaterial() == ToolMaterials.WOOD ? "деревянный" : (t.getMaterial() == ToolMaterials.STONE ? "каменный" : (t.getMaterial() == ToolMaterials.IRON ? "железный" : (t.getMaterial() == ToolMaterials.GOLD ? "золотой" : (t.getMaterial() == ToolMaterials.DIAMOND ? "алмазный" : "незеритовый"))));
    }

    static String kindArmor(ItemStack than) {
        Item item = than.getItem();
        if (!(item instanceof ArmorItem)) {
            return "";
        }
        ArmorItem armor = (ArmorItem)item;
        ArmorMaterial material = armor.getMaterial();
        return material.equals(ArmorMaterials.LEATHER) ? "кожаная" : (material.equals(ArmorMaterials.CHAIN) ? "кольчужная" : (material.equals(ArmorMaterials.IRON) ? "железная" : (material.equals(ArmorMaterials.GOLD) ? "золотая" : (material.equals(ArmorMaterials.DIAMOND) ? "алмазная" : (material.equals(ArmorMaterials.NETHERITE) ? "незеритовая" : "")))));
    }

    private void fromGiveBack(BoryaEntity who, ItemStack what, PlayerEntity player, Set<String> tags) {
        queueReturn(who, new Back(what, player, tags, ErrandWorld.time(who)), false);
    }

    boolean alongHoldAndReturn(BoryaEntity who, ItemStack what, PlayerEntity player) {
        return queueReturn(who, new Back(what, player, Set.of(), ErrandWorld.time(who)), true);
    }

    public static void wearIt(BoryaEntity who) { who.gear().upgrade(who); }
    static boolean existsArmor(BoryaEntity who) { return who.gear().wearingArmor(who); }

    @Override ItemStack main(BoryaEntity who) { return who.getMainHandStack(); }
    @Override ItemStack off(BoryaEntity who) { return who.getOffHandStack(); }
    @Override void hand(BoryaEntity who, boolean secondary, ItemStack stack) {
        who.setStackInHand(secondary ? Hand.OFF_HAND : Hand.MAIN_HAND, stack);
    }
    @Override ItemStack bag(BoryaEntity who, int i) { return HouseholdAccess.stack(who, i); }
    @Override void set(BoryaEntity who, int i, ItemStack stack) { who.bag().setStack(i, stack); }
    @Override boolean vacant(ItemStack stack) { return stack.isEmpty(); }
    @Override boolean stow(BoryaEntity who, ItemStack stack) { return who.stow(stack).isEmpty(); }
    @Override boolean bow(ItemStack stack) { return stack.getItem() == Items.BOW; }
    @Override boolean shield(ItemStack stack) { return stack.getItem() == Items.SHIELD; }
    @Override boolean arrow(ItemStack stack) { return stack.getItem() == Items.ARROW; }
    @Override boolean infinite(ItemStack stack) { return endless(stack); }
    @Override void consume(ItemStack stack) { stack.decrement(1); }
    @Override int power(ItemStack stack) { return Enchantments.levelN(stack, net.minecraft.enchantment.Enchantments.POWER); }
    @Override int swordTier(ItemStack stack) { return tierSword(stack); }
    @Override float attack(ItemStack stack, Entity target) { return damage(stack, target); }
    @Override EquipmentSlot[] slots() { return EquipmentSlot.values(); }
    @Override boolean armor(EquipmentSlot slot) { return slot.getType() == EquipmentSlot.Type.ARMOR; }
    @Override int armorTier(ItemStack stack) { return tierArmor(stack); }
    @Override EquipmentSlot armorSlot(ItemStack stack) {
        return ((ArmorItem)stack.getItem()).getSlotType();
    }
    @Override ItemStack equipped(BoryaEntity who, EquipmentSlot slot) { return who.getEquippedStack(slot); }
    @Override double defense(ItemStack stack) { return pointsArmor(stack); }
    @Override void wear(BoryaEntity who, EquipmentSlot slot, ItemStack stack, float dropChance) {
        who.equipStack(slot, stack);
        who.setEquipmentDropChance(slot, dropChance);
    }
    @Override boolean sameItem(ItemStack a, ItemStack b) { return ItemStack.areItemsEqual(a, b); }
    @Override void toss(BoryaEntity who, ItemStack stack, PlayerEntity player) {
        Toss.underFeet(who, stack, player.getPos());
    }

    public void saved(NbtCompound TAG) {
        TAG.putInt("ПросилМеч", this.askedSword);
        TAG.putInt("ПросилБроню", this.askedArmor);
        this.tool.saved(TAG);
    }

    public void readIt(NbtCompound TAG) {
        this.askedSword = TAG.getInt("ПросилМеч");
        this.askedArmor = TAG.getInt("ПросилБроню");
        this.tool.readIt(TAG);
    }

    record ReceivedStack(ItemStack what, PlayerEntity offFrom, Identifier kind, Set<String> mark2, long whenName) {
    }

    record Back(ItemStack what, PlayerEntity offFrom, Set<String> mark2, long whenName) {
    }
}
