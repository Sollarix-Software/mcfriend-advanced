package net.donila.friend.task;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.platform.NbtCompat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.mind.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;

public final class Tools extends ToolGifts {
    private ListTag raw;
    private final ListTag unavailable = new ListTag();
    private Provider registries;

    static final class Pending {
        final Map<ItemStack, UUID> temporaryGifts = new IdentityHashMap<>();

        boolean orphan(BoryaEntity who, ItemStack stack) {
            ItemEntity returned = new ItemEntity(who.level(), who.getX(), who.getY(), who.getZ(), stack.copy());
            GameCompat.thrower(returned, who);
            returned.setPickUpDelay(10);
            return who.level().addFreshEntity(returned);
        }
        Player find(BoryaEntity who, UUID giver) { return who.level().getPlayerByUUID(giver); }
        double distanceSquared(BoryaEntity who, Player player) { return who.distanceToSqr(player); }
        int free(Player player) { return player.getInventory().getFreeSlot(); }
        void insert(Player player, int slot, ItemStack stack) {
            player.getInventory().setItem(slot, stack);
            player.getInventory().setChanged();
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
    static ItemStack single(ItemStack item) { return item.copyWithCount(1); }
    static void hint(Choice choice, String key) {
        choice.offFrom().displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), false);
    }

    public static Tools.Genus genus(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        } else if (s.is(ItemTags.PICKAXES)) {
            return Tools.Genus.PICKAXE;
        } else if (s.is(ItemTags.AXES)) {
            return Tools.Genus.AXE;
        } else if (s.is(ItemTags.SHOVELS)) {
            return Tools.Genus.SHOVEL;
        } else if (s.is(ItemTags.HOES)) {
            return Tools.Genus.HOE;
        } else {
            return s.is(Items.FISHING_ROD) ? Tools.Genus.ROD_N : null;
        }
    }

    public static boolean judgment2(BoryaEntity who, ItemStack s) {
        return accepts(who, genus(s));
    }

    @Override void loadStacks(BoryaEntity who) {
        this.registries = who.level().registryAccess();
        if (this.raw != null) {
            for (int i = 0; i < this.raw.size(); i++) {
                CompoundTag entry = this.raw.getCompound(i);
                CompoundTag stored = NbtCompat.contains(entry, "Предмет", 10) ? entry.getCompound("Предмет") : entry;
                ItemStack stack = net.donila.friend.skills.StoredItems.read(this.registries, stored);
                if (!stack.isEmpty()) {
                    UUID giver = entry.hasUUID("Даритель") ? entry.getUUID("Даритель") : null;
                    pending.temporaryGifts.put(stack, giver);
                } else {
                    unavailable.add(entry.copy());
                }
            }
            this.raw = null;
        }
    }

    @Override void searchNearby(BoryaEntity who, long now2) {
        double hand = Settings.get().pickupReach();

        for (ItemEntity e : who.level().getEntitiesOfClass(ItemEntity.class,
                who.getBoundingBox().inflate(hand, 0.5, hand), in -> offered(who, new OnGround(in)))) {
            consider(who, now2, new OnGround(e));
        }
    }

    static final class OnGround {
        final ItemEntity item;
        final Player player;

        OnGround(ItemEntity item) {
            this.item = item;
            player = item.getOwner() instanceof Player owner ? owner : null;
        }

        UUID owner() { return player.getUUID(); }
        ItemStack stack() { return item.getItem(); }
        boolean fits(BoryaEntity who) {
            return !(who.bag() instanceof SimpleContainer sack) || sack.canAddItem(stack());
        }

        Gift pickUp(BoryaEntity who, Genus genus, long now) {
            ItemStack take = stack().copy();
            who.take(item, take.getCount());
            item.discard();
            return new Gift(take, genus, player, now - item.getAge(), now, true);
        }
    }

    static List<ItemStack> exists(BoryaEntity who, Genus genus) {
        return existing(who, who.getMainHandItem(), who.bag()::getItem, stack -> genus(stack) == genus);
    }

    static int weight(ItemStack s) {
        return BoryaSack.weightTool(s);
    }

    static boolean almost(ItemStack s) {
        return worn(s.isDamageableItem(), s.getMaxDamage(), s.getDamageValue());
    }

    static Set<String> mark2(Genus genus, Result result, ItemStack what) {
        return materialTags(genus, result, he -> material(what, he));
    }

    private static String material(ItemStack what, boolean he) {
        if (!(what.getItem() instanceof TieredItem t)) return null;
        return t.getTier() == Tiers.WOOD
                ? (he ? "деревянный" : "деревянная")
                : (
                    t.getTier() == Tiers.STONE
                        ? (he ? "каменный" : "каменная")
                        : (
                            t.getTier() == Tiers.IRON
                                ? (he ? "железный" : "железная")
                                : (
                                    t.getTier() == Tiers.GOLD
                                        ? (he ? "золотой" : "золотая")
                                        : (t.getTier() == Tiers.DIAMOND ? (he ? "алмазный" : "алмазная") : (he ? "незеритовый" : "незеритовая"))
                                )
                        )
                );
    }

    static ItemStack takeOut(BoryaEntity who, ItemStack stack, boolean identity) {
        return extract(who, stack, identity, ItemStack.EMPTY, who.getMainHandItem(), who.bag()::getItem,
                ItemStack::isEmpty, GameCompat::same, () -> who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
    }

    public void saved(CompoundTag TAG) {
        CompoundTag i2 = new CompoundTag();
        CompoundTag whenName = new CompoundTag();

        writePhrases(whenName::putLong);
        i2.put("Фраза", whenName);
        ListTag thing = this.raw != null ? this.raw.copy() : unavailable.copy();
        if (this.registries != null) {
            for (Map.Entry<ItemStack, UUID> entry : pending.temporaryGifts.entrySet()) {
                CompoundTag stored = new CompoundTag();
                if (entry.getValue() != null) {
                    stored.putUUID("Даритель", entry.getValue());
                }
                stored.put("Предмет", net.donila.friend.skills.StoredItems.save(this.registries, entry.getKey()));
                thing.add(stored);
            }
        }
        if (!thing.isEmpty()) {
            i2.put("Некуда", thing);
        }

        TAG.put("Инструменты", i2);
    }

    public void readIt(CompoundTag TAG) {
        CompoundTag i2 = TAG.getCompound("Инструменты");
        CompoundTag whenName = i2.getCompound("Фраза");
        reset(whenName::contains, r2 -> whenName.getLong(r2.name));
        unavailable.clear();
        this.raw = i2.contains("Некуда") ? NbtCompat.list(i2, "Некуда", 10).copy() : null;
    }

    record GiveBack(ItemStack what, boolean nowhere) {
    }

    record Choice(
        ResourceLocation kind,
        Set<String> mark2,
        ItemStack inHand,
        boolean lookOnPrepThing,
        boolean hold,
        List<Tools.GiveBack> back,
        List<Tools.Gift> batch,
        Set<Tools.Genus> sort,
        Player offFrom,
        List<ItemStack> notAlongStrength,
        String word
    ) {
    }

    record Gift(ItemStack what, Tools.Genus genus, Player offFrom, long throwName, long take, boolean nowhere) {
    }

    enum Mode {
        HAND,
        OCCUPIED,
        ON_PREP_MOVE,
        WITHOUT_HAND,
        SILENT;
    }

}
