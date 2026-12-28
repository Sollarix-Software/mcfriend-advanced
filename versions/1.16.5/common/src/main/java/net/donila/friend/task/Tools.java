package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.shim.ItemOwner;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.PickaxeItem;
import net.donila.friend.shim.Stacks;
import net.minecraft.text.TranslatableText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.mind.Settings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class Tools extends ToolGifts {
    private NbtList raw;

    static final class Pending {
        final Map<ItemStack, UUID> temporaryGifts = new IdentityHashMap<>();

        boolean orphan(BoryaEntity who, ItemStack stack) {
            ItemEntity returned = new ItemEntity(who.getEntityWorld(), who.getX(), who.getY(), who.getZ(), stack.copy());
            returned.setThrower(who.getUuid());
            returned.setPickupDelay(10);
            return who.getEntityWorld().spawnEntity(returned);
        }
        PlayerEntity find(BoryaEntity who, UUID giver) { return who.getEntityWorld().getPlayerByUuid(giver); }
        double distanceSquared(BoryaEntity who, PlayerEntity player) { return who.squaredDistanceTo(player); }
        int free(PlayerEntity player) { return player.inventory.getEmptySlot(); }
        void insert(PlayerEntity player, int slot, ItemStack stack) {
            player.inventory.setStack(slot, stack);
            player.inventory.markDirty();
        }
    }

    static final class Group {
        final Map<Genus, List<ItemStack>> was = new EnumMap<>(Genus.class);
        final Map<Gift, ItemStack> whose = new IdentityHashMap<>();
        final Set<ItemStack> lifted = Collections.newSetFromMap(new IdentityHashMap<>());
        final List<ItemStack> rejected = new ArrayList<>();
        ItemStack selected;
        List<ItemStack> own;
    }

    @Override void withoutHand(BoryaEntity who, Mode mode) { super.withoutHand(who, mode); }
    static ItemStack single(ItemStack item) { return Stacks.copyWithCount(item, 1); }
    static void hint(Choice choice, String key) {
        choice.offFrom().sendMessage(new TranslatableText(key).formatted(Formatting.GRAY), false);
    }

    public static Genus genus(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        }
        if (s.getItem() instanceof PickaxeItem) {
            return Genus.PICKAXE;
        }
        if (s.getItem() instanceof AxeItem) {
            return Genus.AXE;
        }
        if (s.getItem() instanceof ShovelItem) {
            return Genus.SHOVEL;
        }
        if (s.getItem() instanceof HoeItem) {
            return Genus.HOE;
        }
        return s.getItem() == Items.FISHING_ROD ? Genus.ROD_N : null;
    }

    public static boolean judgment2(BoryaEntity who, ItemStack s) {
        return accepts(who, genus(s));
    }

    @Override void loadStacks(BoryaEntity who) {
        if (this.raw != null) {
            for (int i = 0; i < this.raw.size(); i++) {
                NbtCompound entry = this.raw.getCompound(i);
                NbtCompound stored = entry.contains("Предмет", 10) ? entry.getCompound("Предмет") : entry;
                ItemStack stack = ItemStack.fromNbt(stored);
                if (!stack.isEmpty()) {
                    UUID giver = entry.containsUuid("Даритель") ? entry.getUuid("Даритель") : null;
                    pending.temporaryGifts.put(stack, giver);
                }
            }
            this.raw = null;
        }
    }

    @Override void searchNearby(BoryaEntity who, long now2) {
        double hand = Settings.get().pickupReach();
        for (ItemEntity e : who.getEntityWorld().getEntitiesByClass(ItemEntity.class,
                who.getBoundingBox().expand(hand, 0.5, hand), in -> offered(who, new OnGround(in)))) {
            consider(who, now2, new OnGround(e));
        }
    }

    static final class OnGround {
        final ItemEntity item;
        final PlayerEntity player;

        OnGround(ItemEntity item) {
            this.item = item;
            Entity owner = ItemOwner.of(item);
            player = owner instanceof PlayerEntity ? (PlayerEntity)owner : null;
        }

        UUID owner() { return player.getUuid(); }
        ItemStack stack() { return item.getStack(); }
        boolean fits(BoryaEntity who) {
            Inventory bag = who.bag();
            return !(bag instanceof SimpleInventory) || ((SimpleInventory)bag).canInsert(stack());
        }

        Gift pickUp(BoryaEntity who, Genus genus, long now) {
            ItemStack take = stack().copy();
            who.sendPickup(item, take.getCount());
            item.remove();
            return new Gift(take, genus, player, now - ServerValues.age(item), now, true);
        }
    }

    static List<ItemStack> exists(BoryaEntity who, Genus genus) {
        return existing(who, who.getMainHandStack(), who.bag()::getStack, stack -> genus(stack) == genus);
    }

    static int weight(ItemStack s) {
        return BoryaSack.weightTool(s);
    }

    static boolean almost(ItemStack s) {
        return worn(s.isDamageable(), s.getMaxDamage(), s.getDamage());
    }

    static Set<String> mark2(Genus genus, Result result, ItemStack what) {
        return materialTags(genus, result, he -> material(what, he));
    }

    private static String material(ItemStack what, boolean he) {
        if (!(what.getItem() instanceof ToolItem)) return null;
        ToolItem t = (ToolItem)what.getItem();
        return t.getMaterial() == ToolMaterials.WOOD ? (he ? "деревянный" : "деревянная")
                : (t.getMaterial() == ToolMaterials.STONE ? (he ? "каменный" : "каменная")
                : (t.getMaterial() == ToolMaterials.IRON ? (he ? "железный" : "железная")
                : (t.getMaterial() == ToolMaterials.GOLD ? (he ? "золотой" : "золотая")
                : (t.getMaterial() == ToolMaterials.DIAMOND ? (he ? "алмазный" : "алмазная")
                : (he ? "незеритовый" : "незеритовая")))));
    }

    static ItemStack takeOut(BoryaEntity who, ItemStack stack, boolean identity) {
        return extract(who, stack, identity, ItemStack.EMPTY, who.getMainHandStack(), who.bag()::getStack,
                ItemStack::isEmpty, ItemStack::areEqual, () -> who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY));
    }

    public void saved(NbtCompound TAG) {
        NbtCompound i2 = new NbtCompound();
        NbtCompound whenName = new NbtCompound();
        writePhrases(whenName::putLong);
        i2.put("Фраза", (NbtElement)whenName);
        NbtList thing = this.raw != null ? this.raw.copy() : new NbtList();
        for (Map.Entry<ItemStack, UUID> entry : pending.temporaryGifts.entrySet()) {
            NbtCompound stored = new NbtCompound();
            if (entry.getValue() != null) {
                stored.putUuid("Даритель", entry.getValue());
            }
            stored.put("Предмет", entry.getKey().writeNbt(new NbtCompound()));
            thing.add(stored);
        }
        if (!thing.isEmpty()) {
            i2.put("Некуда", (NbtElement)thing);
        }
        TAG.put("Инструменты", (NbtElement)i2);
    }

    public void readIt(NbtCompound TAG) {
        NbtCompound i2 = TAG.getCompound("Инструменты");
        NbtCompound whenName = i2.getCompound("Фраза");
        reset(whenName::contains, r2 -> whenName.getLong(r2.name));
        this.raw = i2.contains("Некуда") ? i2.getList("Некуда", 10).copy() : null;
    }

    record GiveBack(ItemStack what, boolean nowhere) {
    }

    record Choice(
        Identifier kind,
        Set<String> mark2,
        ItemStack inHand,
        boolean lookOnPrepThing,
        boolean hold,
        List<Tools.GiveBack> back,
        List<Tools.Gift> batch,
        Set<Tools.Genus> sort,
        PlayerEntity offFrom,
        List<ItemStack> notAlongStrength,
        String word
    ) {
    }

    record Gift(ItemStack what, Tools.Genus genus, PlayerEntity offFrom, long throwName, long take, boolean nowhere) {
    }

    enum Mode {
        HAND,
        OCCUPIED,
        ON_PREP_MOVE,
        WITHOUT_HAND,
        SILENT;
    }

}
