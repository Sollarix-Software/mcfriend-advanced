package net.donila.friend.nodes;

import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;

import net.donila.friend.task.Spots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class Words extends ItemActions {
    private Words() {}

    static long time(Run run) { return run.who.level().getGameTime(); }
    static int random(Run run, int bound) { return run.who.getRandom().nextInt(bound); }

    public static Question bagHas(String rule) {
        Predicate<ItemStack> fits = Rules.of(rule);
        return run -> yes(Box.has(run.who.bag(), fits));
    }

    public static Question giftMatches(String rule) {
        Predicate<ItemStack> fits = Rules.of(rule);
        return run -> yes(!run.gift().isEmpty() && fits.test(run.gift()));
    }

    public static Question chance(double share) {
        return run -> yes(run.who.getRandom().nextDouble() < share);
    }

    static Player nearest(BoryaEntity who, double within) {
        return who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), within, entity -> EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
    }

    static Predicate<Diary.Entry> byRule(Predicate<ItemStack> fits) {
        return entry -> {
            ItemStack thing = thing(entry.thing());
            return !thing.isEmpty() && fits.test(thing);
        };
    }

    static ItemStack thing(String name) {
        if (name != null && !name.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id == null) {
                return ItemStack.EMPTY;
            }

            Item item = (Item)BuiltInRegistries.ITEM.get(id);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        } else {
            return ItemStack.EMPTY;
        }
    }

    static int age(BoryaEntity who) { return who.tickCount; }
    static String name(ItemStack stack) { return stack.getHoverName().getString(); }
    static boolean same(ItemStack a, ItemStack b) { return net.donila.friend.box.HomeStorage.same(a, b); }
    static int size(Run run) { return run.who.bag().getContainerSize(); }
    static ItemStack get(Run run, int slot) { return run.who.bag().getItem(slot); }
    static ItemStack empty() { return ItemStack.EMPTY; }
    static ItemStack single(ItemStack stack) { return stack.copyWithCount(1); }
    static ItemStack hand(Run run) { return run.who.getMainHandItem(); }
    static void clear(Run run, int slot) {
        run.who.bag().setItem(slot, ItemStack.EMPTY);
        run.who.bag().setChanged();
    }
    static void dress(Run run, ItemStack stack, float chance) {
        run.who.setItemInHand(InteractionHand.MAIN_HAND, stack);
        run.who.setDropChance(EquipmentSlot.MAINHAND, chance);
    }
    static void begin(Run run) { run.who.startUsingItem(InteractionHand.MAIN_HAND); }
    static void end(Run run) { run.who.stopUsingItem(); }
    static void burp(Run run) {
        run.who.level().playSound(null, run.who.getX(), run.who.getY(), run.who.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.4F, 1.0F);
    }

    static final class Filter {
        final Predicate<ItemStack> fits;
        Filter(String rule) { fits = Rules.of(rule); }
    }
    static final class Meal {
        ItemStack food = ItemStack.EMPTY, costume = ItemStack.EMPTY, held = ItemStack.EMPTY;
    }
    static final class Handoff {
        Player player;
        Vec3 aimedAt;
        BlockPos spot;
        ItemStack stack, selected = ItemStack.EMPTY, out;
        Vec3 eyes() { return player.getEyePosition(); }
        Vec3 target() { return player.position().add(0.0, 0.5, 0.0); }
        int hunger() { return player.getFoodData().getFoodLevel(); }
        boolean removed() { return player.isRemoved(); }
        double movement() { return player.position().distanceToSqr(aimedAt); }
        void track() { aimedAt = player.position(); }
        boolean find(BoryaEntity who, int inner, int outer) {
            spot = Spots.near(who.level(), Spots.of(who.level()), player.blockPosition(), inner, outer, 4, 3,
                who.blockPosition(), who.getBbHeight());
            return spot != null;
        }
        void send(BoryaEntity who) { who.sendTo(spot); }
    }
}
