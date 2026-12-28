/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import java.util.Map;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.WoodenThings;
import net.donila.friend.task.Gear;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.server.world.ServerWorld;

public final class IronThings extends IronOrders {
    private IronThings() {
    }

    public static boolean ingot(ItemStack s) {
        return s.getItem() == Items.IRON_INGOT;
    }

    public static boolean raw(ItemStack s) {
        return (s.getItem() == Items.IRON_ORE);
    }

    public static boolean iron(ItemStack s) {
        return IronThings.ingot(s) || IronThings.raw(s);
    }

    public static boolean coal(ItemStack s) {
        return s.getItem() == Items.COAL || s.getItem() == Items.CHARCOAL;
    }

    public static int ingotByHim(BoryaEntity who) {
        return Box.count(who.bag(), IronThings::ingot);
    }

    public static int rawByHim(BoryaEntity who) {
        return Box.count(who.bag(), IronThings::raw);
    }

    public static int cornerByHim(BoryaEntity who) {
        return Box.count(who.bag(), IronThings::coal);
    }

    public static int inChest(BoryaEntity who, ServerWorld world3) {
        return storedIron(WoodenThings.chestHome(who, world3), pos -> {
            Inventory box = Box.at(world3, who.home().home(), pos);
            return box == null ? 0 : Box.count(box, IronThings::iron);
        });
    }

    public static boolean own(BoryaEntity who, ItemStack s) {
        return owns(who, s.getItem() == Items.FURNACE, iron(s) || coal(s));
    }

    static boolean hasShield(BoryaEntity who) {
        return who.getOffHandStack().getItem() instanceof ShieldItem || Box.has(who.bag(), s -> s.getItem() instanceof ShieldItem);
    }
    static int equippedTier(BoryaEntity who, ArmorPiece piece) {
        return Gear.tierArmor(who.getEquippedStack(piece.place3));
    }
    static boolean matches(ItemStack s, ArmorPiece piece) {
        return s.getItem() instanceof ArmorItem && ((ArmorItem)s.getItem()).getSlotType() == piece.place3;
    }
    static Spread countUp(BoryaEntity who, ServerWorld world3) {
        return resources(who, () -> inChest(who, world3));
    }

    public static boolean now2(BoryaEntity who, ServerWorld world3, WoodenThings.Thing in) {
        return who.stockIron().spread((BoryaEntity)who, (ServerWorld)world3).now2.contains(in);
    }

    public static int leftBehindOneself(BoryaEntity who, Map<Item, Integer> gifts) {
        if (!makes() || gifts.isEmpty() || !ErrandWorld.server(who)) return 0;
        return retain(who.stockIron().spread(who, HouseholdAccess.world(who)), gifts,
            item -> raw(new ItemStack(item)), item -> coal(new ItemStack(item)));
    }

    static boolean takeOutIngot(BoryaEntity who, int howMany) {
        return WoodenThings.takeOut(who, IronThings::ingot, howMany);
    }

    public static ItemStack withDoes(BoryaEntity who, ServerWorld world3, ArmorPiece piece) {
        return spendForArmor(who, new HouseholdAccess.Area(world3), piece) ? new ItemStack(piece.thing2) : ItemStack.EMPTY;
    }

    public static enum ArmorPiece implements WoodenThings.Product
    {
        CHESTPLATE(Items.IRON_CHESTPLATE, EquipmentSlot.CHEST, 8, 0, "железный нагрудник", "делает нагрудник"),
        LEGGINGS(Items.IRON_LEGGINGS, EquipmentSlot.LEGS, 7, 0, "железные поножи", "делает поножи"),
        BOOTS(Items.IRON_BOOTS, EquipmentSlot.FEET, 4, 0, "железные ботинки", "делает ботинки"),
        HELMET(Items.IRON_HELMET, EquipmentSlot.HEAD, 5, 0, "железный шлем", "делает шлем"),
        SHIELD(Items.SHIELD, EquipmentSlot.OFFHAND, 1, 6, "щит", "делает щит");

        public final Item thing2;
        public final EquipmentSlot place3;
        public final int iron;
        public final int plank2;
        public final String name;
        public final String task2;

        private ArmorPiece(Item thing2, EquipmentSlot place3, int iron, int plank2, String name, String task2) {
            this.thing2 = thing2;
            this.place3 = place3;
            this.iron = iron;
            this.plank2 = plank2;
            this.name = name;
            this.task2 = task2;
        }

        @Override
        public Item object() {
            return this.thing2;
        }

        @Override
        public String displayName() {
            return this.name;
        }

        @Override
        public String task2() {
            return this.task2;
        }

        @Override
        public WoodenThings.Tier tier() {
            return WoodenThings.Tier.IRON;
        }

        @Override
        public int iron() {
            return this.iron;
        }

        @Override
        public int plankWithTop() {
            return this.plank2;
        }

        public int bit() {
            return 1 << 15 + this.ordinal();
        }
    }

}
