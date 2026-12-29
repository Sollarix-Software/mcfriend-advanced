package net.donila.friend.task;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.EnchantmentAccess;
import net.donila.friend.item.Enchantments;
import net.donila.friend.talk.Lines;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;

public final class Gear extends CombatLoadout<ItemStack, Entity, EquipmentSlot, Player> {
    public Gear() { super(ItemStack.EMPTY); }

    public static int tierSword(ItemStack than) {
        if (than.isEmpty() || !(than.getItem() instanceof SwordItem) || !(than.getItem() instanceof TieredItem t)) return 0;
        return bladeTier(t.getTier() == Tiers.WOOD, t.getTier() == Tiers.STONE,
                t.getTier() == Tiers.IRON || t.getTier() == Tiers.GOLD, t.getTier() == Tiers.DIAMOND);
    }

    public static int tierArmor(ItemStack than) {
        if (than.isEmpty() || !(than.getItem() instanceof ArmorItem armor)) return 0;
        var material = armor.getMaterial();
        return protectionTier(material.equals(ArmorMaterials.LEATHER) || material.equals(ArmorMaterials.CHAIN)
                        || material.equals(ArmorMaterials.TURTLE),
                !material.equals(ArmorMaterials.IRON) && !material.equals(ArmorMaterials.GOLD),
                material.equals(ArmorMaterials.DIAMOND));
    }

    static boolean canSword2(ItemStack sword) { return canSword(tierSword(sword)); }
    static boolean existsArrow(BoryaEntity who) { return who.gear().carriesArrows(who); }
    static void minusArrow(BoryaEntity who, ItemStack bow) { who.gear().shoot(who, bow); }

    static boolean endless(ItemStack BOW) {
        return Enchantments.infinity(BOW) > 0;
    }

    static ItemStack bestBow(BoryaEntity who) { return who.gear().chooseBow(who); }

    static float damageWithoutEnchant(ItemStack sword) {
        return sword.getItem() instanceof TieredItem t ? t.getTier().getAttackDamageBonus() + 4.0F : 2.0F;
    }

    public static float damage(ItemStack sword, Entity goals2) {
        return enchanted(damageWithoutEnchant(sword),
                EnchantmentAccess.levelN(sword, EnchantmentAccess.SHARPNESS),
                CombatItems.smite(goals2) ? EnchantmentAccess.levelN(sword, EnchantmentAccess.SMITE) : 0,
                CombatItems.bane(goals2) ? EnchantmentAccess.levelN(sword, net.minecraft.world.item.enchantment.Enchantments.BANE_OF_ARTHROPODS) : 0);
    }

    public static float strengthSword(ItemStack sword) { return damage(sword, null); }
    static double pointsSword(ItemStack sword, Entity target) {
        return tierSword(sword) > 0 ? swordScore(damage(sword, target)) : 0.0;
    }
    static ItemStack bestSword(BoryaEntity who, Entity target) { return who.gear().chooseSword(who, target); }
    static ItemStack bestSword(BoryaEntity who) { return bestSword(who, null); }
    static boolean netheriteAll(BoryaEntity who) { return who.gear().fullNetherite(who); }

    static double pointsArmor(ItemStack parts2) {
        return parts2.getItem() instanceof ArmorItem armor
                ? armorScore(armor.getDefense(), armor.getToughness(), Enchantments.protection(parts2)) : 0;
    }

    static double bonus(BoryaEntity who, boolean arrows, Entity target) {
        return who.gear().rating(who, arrows, target);
    }

    public void forNowSo(BoryaEntity who, Player you) {
        ErrandWorld.Recipient owner = new ErrandWorld.Recipient();
        owner.player = you;
        cancelRequest(who, owner);
    }

    public boolean show2(BoryaEntity who, ItemStack what, Player offFrom, ResourceLocation kind, Set<String> mark2) {
        return show(who, new ReceivedStack(what, offFrom, kind, mark2, ErrandWorld.time(who)));
    }

    static ResourceLocation notCan(ItemStack what) {
        return what.is(ItemTags.SHOVELS) ? Lines.SHOVEL_NOT_CAN : (what.is(ItemTags.AXES) ? Lines.FIREWOOD_NOT_CAN : Lines.FIGHT_NOT_CAN);
    }

    public void gift2(BoryaEntity who, ItemStack what, Player offFrom) {
        receive(who, new Offer(what, offFrom));
    }

    final class Offer {
        final ItemStack what;
        final Player player;
        final boolean bow, arrow, shield;
        final int sword, armor;

        Offer(ItemStack what, Player player) {
            this.what = what;
            this.player = player;
            bow = what.is(Items.BOW);
            arrow = what.is(Items.ARROW);
            shield = what.is(Items.SHIELD);
            sword = tierSword(what);
            armor = tierArmor(what);
        }

        boolean show(BoryaEntity who, Set<String> tags) { return show2(who, what, player, Lines.FIGHT_TAKE, tags); }

        void reject(BoryaEntity who, Set<String> tags, String key) {
            fromGiveBack(who, what, player, tags);
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), false);
            McFriend.LOGGER.info("Боря: снаряжение — {}, таким не умею, вернул", what.getItem());
        }
    }

    @Override
    void receivedGift(BoryaEntity who, BoryaEntity.PickedUp gift) {
        gift2(who, gift.what(), gift.offFrom());
    }

    static boolean serverPlayer(Player player) { return player instanceof ServerPlayer; }
    static boolean hasBow(BoryaEntity who) { return who.gear().carriesBow(who); }
    static boolean hasShield(BoryaEntity who) { return who.gear().carriesShield(who); }

    static String kindSword(ItemStack than) {
        if (than.getItem() instanceof TieredItem t) {
            return t.getTier() == Tiers.WOOD
                ? "деревянный"
                : (
                    t.getTier() == Tiers.STONE
                        ? "каменный"
                        : (
                            t.getTier() == Tiers.IRON
                                ? "железный"
                                : (t.getTier() == Tiers.GOLD ? "золотой" : (t.getTier() == Tiers.DIAMOND ? "алмазный" : "незеритовый"))
                        )
                );
        } else {
            return "";
        }
    }

    static String kindArmor(ItemStack than) {
        if (than.getItem() instanceof ArmorItem armor) {
            var material = armor.getMaterial();
            return material.equals(ArmorMaterials.LEATHER)
                ? "кожаная"
                : (
                    material.equals(ArmorMaterials.CHAIN)
                        ? "кольчужная"
                        : (
                            material.equals(ArmorMaterials.IRON)
                                ? "железная"
                                : (
                                    material.equals(ArmorMaterials.GOLD)
                                        ? "золотая"
                                        : (
                                            material.equals(ArmorMaterials.DIAMOND)
                                                ? "алмазная"
                                                : (material.equals(ArmorMaterials.NETHERITE) ? "незеритовая" : "")
                                        )
                                )
                        )
                );
        } else {
            return "";
        }
    }

    private void fromGiveBack(BoryaEntity who, ItemStack what, Player player, Set<String> tags) {
        queueReturn(who, new Back(what, player, tags, ErrandWorld.time(who)), false);
    }

    boolean alongHoldAndReturn(BoryaEntity who, ItemStack what, Player player) {
        return queueReturn(who, new Back(what, player, Set.of(), ErrandWorld.time(who)), true);
    }

    public static void wearIt(BoryaEntity who) { who.gear().upgrade(who); }
    static boolean existsArmor(BoryaEntity who) { return who.gear().wearingArmor(who); }

    @Override ItemStack main(BoryaEntity who) { return who.getMainHandItem(); }
    @Override ItemStack off(BoryaEntity who) { return who.getOffhandItem(); }
    @Override void hand(BoryaEntity who, boolean secondary, ItemStack stack) {
        who.setItemInHand(secondary ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, stack);
    }
    @Override ItemStack bag(BoryaEntity who, int i) { return HouseholdAccess.stack(who, i); }
    @Override void set(BoryaEntity who, int i, ItemStack stack) { who.bag().setItem(i, stack); }
    @Override boolean vacant(ItemStack stack) { return stack.isEmpty(); }
    @Override boolean stow(BoryaEntity who, ItemStack stack) { return who.stow(stack).isEmpty(); }
    @Override boolean bow(ItemStack stack) { return stack.is(Items.BOW); }
    @Override boolean shield(ItemStack stack) { return stack.is(Items.SHIELD); }
    @Override boolean arrow(ItemStack stack) { return stack.is(Items.ARROW); }
    @Override boolean infinite(ItemStack stack) { return endless(stack); }
    @Override void consume(ItemStack stack) { stack.shrink(1); }
    @Override int power(ItemStack stack) { return Enchantments.power(stack); }
    @Override int swordTier(ItemStack stack) { return tierSword(stack); }
    @Override float attack(ItemStack stack, Entity target) { return damage(stack, target); }
    @Override EquipmentSlot[] slots() { return EquipmentSlot.values(); }
    @Override boolean armor(EquipmentSlot slot) { return CombatItems.armorSlot(slot); }
    @Override int armorTier(ItemStack stack) { return tierArmor(stack); }
    @Override EquipmentSlot armorSlot(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor ? armor.getEquipmentSlot() : null;
    }
    @Override ItemStack equipped(BoryaEntity who, EquipmentSlot slot) { return who.getItemBySlot(slot); }
    @Override double defense(ItemStack stack) { return pointsArmor(stack); }
    @Override void wear(BoryaEntity who, EquipmentSlot slot, ItemStack stack, float dropChance) {
        who.setItemSlot(slot, stack);
        who.setDropChance(slot, dropChance);
    }
    @Override boolean sameItem(ItemStack a, ItemStack b) { return ItemStack.isSameItem(a, b); }
    @Override void toss(BoryaEntity who, ItemStack stack, Player player) {
        Toss.underFeet(who, stack, player.position());
    }

    public void saved(CompoundTag TAG) {
        TAG.putInt("ПросилМеч", this.askedSword);
        TAG.putInt("ПросилБроню", this.askedArmor);
        this.tool.saved(TAG);
    }

    public void readIt(CompoundTag TAG) {
        this.askedSword = TAG.getInt("ПросилМеч");
        this.askedArmor = TAG.getInt("ПросилБроню");
        this.tool.readIt(TAG);
    }

    record Back(ItemStack what, Player offFrom, Set<String> mark2, long whenName) {
    }

    record ReceivedStack(ItemStack what, Player offFrom, ResourceLocation kind, Set<String> mark2, long whenName) {
    }
}
