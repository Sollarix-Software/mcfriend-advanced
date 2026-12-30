/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;
import net.donila.friend.platform.Platform;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.okno.BoryaWindow;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

public final class BoryaBag
extends ScreenHandler {
    public static final ScreenHandlerType<BoryaBag> TYPE = net.donila.friend.platform.Platform.get().registry().screenHandler(McFriend.id("borya_bag"), BoryaBag::new);
    static final int SACK = 27;
    public static final int HAND = BagLayout.HAND;
    public static final int ARMOR = BagLayout.ARMOR;
    public static final int CELL_N = BagLayout.TOOLS;
    public static final int BORYA = BagLayout.PLAYER;
    public static final int HAND_X = -30;
    public static final int HAND_Y = 18;
    public static final int ARMOR_Y = 48;
    public static final int ROW = 5;
    private final Inventory sack;
    private final BoryaEntity whose;
    private static final Identifier[] STRENGTH_ARMOR = new Identifier[]{PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE};

    public static void register() {
        Platform.get().events().attackEntity((player, world3, hand, who2, landed) -> {
            if (!(who2 instanceof BoryaEntity)) return ActionResult.PASS;
            BoryaEntity borya = (BoryaEntity)who2;
            if (!borya.allowsControl(player) || !may(player)) return ActionResult.PASS;
            if (!world3.isClient) {
                BoryaBag.opens2(player, borya);
            }
            return ActionResult.SUCCESS;
        });
    }

    public static boolean may(PlayerEntity player) {
        return BagLayout.mayOpen(player.isSneaking(), player.abilities.creativeMode, player.isSpectator());
    }

    public static boolean canEdit(PlayerEntity player, BoryaEntity borya) {
        return BagLayout.mayEdit(player.abilities.creativeMode, player.isSpectator(), player.isAlive(), borya.isAlive(),
                player.getEntityWorld() == borya.getEntityWorld(), player.squaredDistanceTo(borya), SharedAccess.manager(borya, player.getUuid()));
    }

    public static void opens2(PlayerEntity player, BoryaEntity borya) {
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(borya)) {
            if (!canEdit(player, borya)) return;
            player.openHandledScreen((NamedScreenHandlerFactory)new SimpleNamedScreenHandlerFactory((id, your, who2) -> new BoryaBag(id, your, borya), (Text)new net.minecraft.text.TranslatableText("mcfriend.bag.capacity", net.donila.friend.skills.BoryaSkills.bagSlots())));
        }
    }

    public BoryaBag(int id, PlayerInventory your) {
        this(id, your, (Inventory)new BoryaSack(), (Inventory)new SimpleInventory(1), new BoryaWindow.Armor(null), null);
    }

    public BoryaBag(int id, PlayerInventory your, BoryaEntity borya) {
        this(id, your, borya.bag(), new Hand(borya), new BoryaWindow.Armor(borya), borya);
    }

    private int visibleSlots() {
        return BagLayout.visible(whose);
    }

    private BoryaBag(int id, PlayerInventory your, Inventory sack, Inventory hand, Inventory armor, BoryaEntity borya) {
        super(TYPE, id);
        this.sack = sack;
        this.whose = borya;
        sack.onOpen(your.player);
        BagLayout.install(
            (slot, x, y) -> addSlot(new Slot(sack, slot, x, y) {
                @Override public boolean canInsert(ItemStack stack) {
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

    public ItemStack quickMove(PlayerEntity player, int slot) {
        if (slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
        Slot source = (Slot)slots.get(slot);
        if (source == null || !source.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = source.getStack();
        ItemStack was = stack.copy();
        if (!BagLayout.transfer(slot, slots.size(), whose,
                (start, end, reverse) -> insertItem(stack, start, end, reverse))) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setStack(ItemStack.EMPTY);
        else source.markDirty();
        return was;
    }

    public boolean canUse(PlayerEntity player) {
        return this.whose == null || canEdit(player, this.whose);
    }

    public void close(PlayerEntity player) {
        super.close(player);
        this.sack.onClose(player);
    }

    private static final class Hand
    implements Inventory {
        private final BoryaEntity borya;

        Hand(BoryaEntity borya) {
            this.borya = borya;
        }

        public int size() {
            return 1;
        }

        public boolean isEmpty() {
            return this.borya.getMainHandStack().isEmpty();
        }

        public ItemStack getStack(int slot) {
            return this.borya.getMainHandStack();
        }

        public ItemStack removeStack(int slot, int amount) {
            ItemStack inHand = this.borya.getMainHandStack();
            if (inHand.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack take = inHand.split(amount);
            if (inHand.isEmpty()) {
                this.borya.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
            }
            return take;
        }

        public ItemStack removeStack(int slot) {
            ItemStack inHand = this.borya.getMainHandStack();
            this.borya.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
            return inHand;
        }

        public void setStack(int slot, ItemStack stack) {
            this.borya.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stack);
            this.borya.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
        }

        public void markDirty() {
        }

        public boolean canPlayerUse(PlayerEntity player) {
            return true;
        }

        public void clear() {
            this.borya.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private static final class OwnThing
    extends Slot {
        private final Identifier outline;
        private final int containerIndex;

        OwnThing(Inventory boxN, int place3, int x, int y, Identifier outline) {
            super(boxN, place3, x, y);
            this.outline = outline;
            this.containerIndex = place3;
        }

        public boolean canInsert(ItemStack stack) {
            return this.inventory.isValid(this.containerIndex, stack);
        }

        public Pair<Identifier, Identifier> getBackgroundSprite() {
            return this.outline == null ? null : Pair.of(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, this.outline);
        }
    }
}

