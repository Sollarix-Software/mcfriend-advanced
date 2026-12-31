package net.donila.friend.entity;

import net.donila.friend.platform.Platform;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.McFriend;
import net.donila.friend.okno.BoryaWindow;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BoryaBag extends AbstractContainerMenu {
    public static final MenuType<BoryaBag> TYPE = (MenuType<BoryaBag>)Platform.get().registry().register(
        BuiltInRegistries.MENU, McFriend.id("borya_bag"), new MenuType(BoryaBag::new, FeatureFlags.VANILLA_SET)
    );
    static final int SACK = 27;
    public static final int HAND = BagLayout.HAND;
    public static final int ARMOR = BagLayout.ARMOR;
    public static final int CELL_N = BagLayout.TOOLS;
    public static final int BORYA = BagLayout.PLAYER;
    public static final int HAND_X = -30;
    public static final int HAND_Y = 18;
    public static final int ARMOR_Y = 48;
    public static final int ROW = 5;
    private final Container sack;
    private final BoryaEntity whose;
    private static final ResourceLocation[] STRENGTH_ARMOR = new ResourceLocation[]{
        InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
        InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
        InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
        InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
    };

    public static void register() {
        Platform.get().events().attackEntity((player, world3, hand, who2, landed) -> {
            if (who2 instanceof BoryaEntity borya && borya.allowsControl(player) && may(player)) {
                if (!world3.isClientSide) {
                    opens2(player, borya);
                }

                return InteractionResult.SUCCESS;
            } else {
                return InteractionResult.PASS;
            }
        });
    }

    public static boolean may(Player player) {
        return BagLayout.mayOpen(player.isShiftKeyDown(), player.getAbilities().instabuild, player.isSpectator());
    }

    public static boolean canEdit(Player player, BoryaEntity borya) {
        return BagLayout.mayEdit(player.getAbilities().instabuild, player.isSpectator(), player.isAlive(), borya.isAlive(),
                player.level() == borya.level(), player.distanceToSqr(borya), SharedAccess.manager(borya, player.getUUID()));
    }

    public static void opens2(Player player, BoryaEntity borya) {
        if (!canEdit(player, borya)) return;
        try (var scope = net.donila.friend.skills.WorldSkills.activate(borya)) {
            player.openMenu(new SimpleMenuProvider((id, your, who2) -> new BoryaBag(id, your, borya), Component.translatable("mcfriend.bag.capacity", net.donila.friend.skills.BoryaSkills.bagSlots())));
        }
    }

    public BoryaBag(int id, Inventory your) {
        this(id, your, new BoryaSack(), new SimpleContainer(1), new BoryaWindow.Armor(null), null);
    }

    public BoryaBag(int id, Inventory your, BoryaEntity borya) {
        this(id, your, borya.bag(), new BoryaBag.Hand(borya), new BoryaWindow.Armor(borya), borya);
    }

    private BoryaBag(int id, Inventory your, Container sack, Container hand, Container armor, BoryaEntity borya) {
        super(TYPE, id);
        this.sack = sack;
        this.whose = borya;
        sack.startOpen(your.player);

        BagLayout.install(
            (slot, x, y) -> addSlot(new Slot(sack, slot, x, y) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return slot < BoryaBag.this.visibleSlots();
                }
            }),
            (slot, x, y) -> addSlot(new Slot(hand, slot, x, y)),
            (slot, x, y) -> addSlot(new OwnThing(armor, slot, x, y, STRENGTH_ARMOR[slot])),
            (slot, x, y) -> addSlot(new OwnThing(sack, slot, x, y, BoryaSack.outline(slot))),
            (index, x, y) -> addSlot(new Slot(your, index, x, y)),
            (hotbar, x, y) -> addSlot(new Slot(your, hotbar, x, y))
        );
    }

    private int visibleSlots() {
        return BagLayout.visible(whose);
    }

    public ItemStack quickMoveStack(Player player, int slot) {
        if (slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        Slot source = (Slot)slots.get(slot);
        if (source == null || !source.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack was = stack.copy();
        if (!BagLayout.transfer(slot, slots.size(), whose,
                (start, end, reverse) -> moveItemStackTo(stack, start, end, reverse))) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        return was;
    }

    public boolean stillValid(Player player) {
        return this.whose == null || canEdit(player, this.whose);
    }

    public void removed(Player player) {
        super.removed(player);
        this.sack.stopOpen(player);
    }

    private static final class Hand implements Container {
        private final BoryaEntity borya;

        Hand(BoryaEntity borya) {
            this.borya = borya;
        }

        public int getContainerSize() {
            return 1;
        }

        public boolean isEmpty() {
            return this.borya.getMainHandItem().isEmpty();
        }

        public ItemStack getItem(int slot) {
            return this.borya.getMainHandItem();
        }

        public ItemStack removeItem(int slot, int amount) {
            ItemStack inHand = this.borya.getMainHandItem();
            if (!inHand.isEmpty() && amount > 0) {
                ItemStack take = inHand.split(amount);
                if (inHand.isEmpty()) {
                    this.borya.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                }

                return take;
            } else {
                return ItemStack.EMPTY;
            }
        }

        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack inHand = this.borya.getMainHandItem();
            this.borya.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return inHand;
        }

        public void setItem(int slot, ItemStack stack) {
            this.borya.setItemInHand(InteractionHand.MAIN_HAND, stack);
            this.borya.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
        }

        public void setChanged() {
        }

        public boolean stillValid(Player player) {
            return true;
        }

        public void clearContent() {
            this.borya.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private static final class OwnThing extends Slot {
        private final ResourceLocation outline;

        OwnThing(Container boxN, int place3, int x, int y, ResourceLocation outline) {
            super(boxN, place3, x, y);
            this.outline = outline;
        }

        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.getContainerSlot(), stack);
        }

        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return this.outline == null ? null : Pair.of(InventoryMenu.BLOCK_ATLAS, this.outline);
        }
    }
}
