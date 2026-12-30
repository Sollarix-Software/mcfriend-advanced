/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.drop;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.shim.ItemOwner;
import net.donila.friend.shim.Stacks;
import net.donila.friend.entity.BoryaEntity;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;

public final class Drops {
    public static final Predicate<ItemEntity> ANY = dropped -> true;
    public static final Predicate<ItemEntity> AGED = dropped -> !dropped.cannotPickup();

    private Drops() {
    }

    public static List<Taken> gather(LivingEntity who, Box where, UnaryOperator<ItemStack> into, Predicate<ItemEntity> wanted) {
        return new ItemGathering<ItemEntity, ItemStack>() {
            boolean alive(ItemEntity dropped) { return dropped.isAlive(); }
            boolean reserved(ItemEntity dropped) {
                return who instanceof BoryaEntity && net.donila.friend.skills.FriendshipLoot.origin(dropped) != null;
            }
            boolean foodGift(Taken item) { return item.what().getItem().getFoodComponent() != null; }
            void fed(Taken item) { net.donila.friend.skills.FriendshipMind.fed((BoryaEntity)who, item.from()); }
            ItemStack stack(ItemEntity dropped) { return dropped.getStack(); }
            int count(ItemStack stack) { return stack.getCount(); }
            void pickup(ItemEntity dropped, int taken) { who.sendPickup(dropped, taken); }
            void discard(ItemEntity dropped) { dropped.remove(); }
            void replace(ItemEntity dropped, ItemStack left) { dropped.setStack(left); }

            Taken received(ItemEntity dropped, ItemStack lying, int taken) {
                pop(who);
                Entity owner = ItemOwner.of(dropped);
                BoryaEntity borya = who instanceof BoryaEntity ? (BoryaEntity)who : null;
                Taken pickup = new Taken(Stacks.copyWithCount(lying, taken), owner instanceof PlayerEntity ? (PlayerEntity)owner : null,
                    ServerValues.age(dropped), borya != null && borya.throwName2().isGift(dropped));
                if (borya != null) borya.throwName2().receivedRequest(borya, dropped.getUuid(), pickup);
                return pickup;
            }
        }.collect(who.getEntityWorld().getNonSpectatingEntities(ItemEntity.class, where), into, wanted);
    }

    private static void pop(LivingEntity who) {
        float pitch = ItemGathering.pitch(who.getEntityWorld().random.nextFloat(), who.getEntityWorld().random.nextFloat());
        who.getEntityWorld().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.2f, pitch);
    }

    public static Predicate<ItemEntity> notFrom(Entity who) {
        return dropped -> ItemOwner.of(dropped) != who;
    }

    public record Taken(ItemStack what, PlayerEntity from, int age, boolean gift) {
    }
}
