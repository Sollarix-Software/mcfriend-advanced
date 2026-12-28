/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.nodes;
import net.donila.friend.shim.Stacks;

import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;

import net.donila.friend.nodes.Question;
import net.donila.friend.nodes.Rules;
import net.donila.friend.nodes.Run;

import net.donila.friend.task.Spots;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Words extends ItemActions {
    private Words() {}

    static long time(Run run) { return run.who.getEntityWorld().getTime(); }
    static int random(Run run, int bound) { return run.who.getEntityWorld().random.nextInt(bound); }

    public static Question bagHas(String rule) {
        Predicate<ItemStack> fits = Rules.of(rule);
        return run -> Words.yes(Box.has(run.who.bag(), fits));
    }

    public static Question giftMatches(String rule) {
        Predicate<ItemStack> fits = Rules.of(rule);
        return run -> Words.yes(!run.gift().isEmpty() && fits.test(run.gift()));
    }

    public static Question chance(double share) {
        return run -> Words.yes(run.who.getEntityWorld().random.nextDouble() < share);
    }

    static PlayerEntity nearest(BoryaEntity who, double within) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), within, entity -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
    }

    static Predicate<Diary.Entry> byRule(Predicate<ItemStack> fits) {
        return entry -> {
            ItemStack thing = Words.thing(entry.thing());
            return !thing.isEmpty() && fits.test(thing);
        };
    }

    static ItemStack thing(String name) {
        if (name == null || name.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Identifier id = Identifier.tryParse((String)name);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = (Item)Registry.ITEM.get(id);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack((ItemConvertible)item);
    }

    static int age(BoryaEntity who) { return who.age; }
    static String name(ItemStack stack) { return stack.getName().getString(); }
    static boolean same(ItemStack a, ItemStack b) { return net.donila.friend.box.HomeStorage.same(a, b); }
    static int size(Run run) { return run.who.bag().size(); }
    static ItemStack get(Run run, int slot) { return run.who.bag().getStack(slot); }
    static ItemStack empty() { return ItemStack.EMPTY; }
    static ItemStack single(ItemStack stack) { return Stacks.copyWithCount(stack, 1); }
    static ItemStack hand(Run run) { return run.who.getMainHandStack(); }
    static void clear(Run run, int slot) {
        run.who.bag().setStack(slot, ItemStack.EMPTY);
        run.who.bag().markDirty();
    }
    static void dress(Run run, ItemStack stack, float chance) {
        run.who.setStackInHand(Hand.MAIN_HAND, stack);
        run.who.setEquipmentDropChance(EquipmentSlot.MAINHAND, chance);
    }
    static void begin(Run run) { run.who.setCurrentHand(Hand.MAIN_HAND); }
    static void end(Run run) { run.who.clearActiveItem(); }
    static void burp(Run run) {
        run.who.getEntityWorld().playSound(null, run.who.getX(), run.who.getY(), run.who.getZ(), SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.NEUTRAL, 0.4F, 1.0F);
    }

    static final class Filter {
        final Predicate<ItemStack> fits;
        Filter(String rule) { fits = Rules.of(rule); }
    }
    static final class Meal {
        ItemStack food = ItemStack.EMPTY, costume = ItemStack.EMPTY, held = ItemStack.EMPTY;
    }
    static final class Handoff {
        PlayerEntity player;
        Vec3d aimedAt;
        BlockPos spot;
        ItemStack stack, selected = ItemStack.EMPTY, out;
        Vec3d eyes() { return new Vec3d(player.getX(), player.getEyeY(), player.getZ()); }
        Vec3d target() { return player.getPos().add(0.0, 0.5, 0.0); }
        int hunger() { return player.getHungerManager().getFoodLevel(); }
        boolean removed() { return player.removed; }
        double movement() { return player.getPos().squaredDistanceTo(aimedAt); }
        void track() { aimedAt = player.getPos(); }
        boolean find(BoryaEntity who, int inner, int outer) {
            spot = Spots.near(who.getEntityWorld(), Spots.of(who.getEntityWorld()), player.getBlockPos(), inner, outer, 4, 3,
                who.getBlockPos(), who.getHeight());
            return spot != null;
        }
        void send(BoryaEntity who) { who.WalkTo(spot); }
    }
}
