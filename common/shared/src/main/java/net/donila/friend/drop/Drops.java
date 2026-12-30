package net.donila.friend.drop;
import net.donila.friend.entity.BoryaEntity;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class Drops {
    public static final Predicate<ItemEntity> ANY = dropped -> true;
    public static final Predicate<ItemEntity> AGED = dropped -> !dropped.hasPickUpDelay();

    private Drops() {
    }

    public static List<Drops.Taken> gather(LivingEntity who, AABB where, UnaryOperator<ItemStack> into, Predicate<ItemEntity> wanted) {
        return new ItemGathering<ItemEntity, ItemStack>() {
            boolean alive(ItemEntity dropped) { return dropped.isAlive(); }
            ItemStack stack(ItemEntity dropped) { return dropped.getItem(); }
            int count(ItemStack stack) { return stack.getCount(); }
            void pickup(ItemEntity dropped, int taken) { who.take(dropped, taken); }
            void discard(ItemEntity dropped) { dropped.discard(); }
            void replace(ItemEntity dropped, ItemStack left) { dropped.setItem(left); }

            Taken received(ItemEntity dropped, ItemStack lying, int taken) {
                pop(who);
                Taken pickup = new Taken(lying.copyWithCount(taken), dropped.getOwner() instanceof Player thrower ? thrower : null, dropped.getAge(),
                    who instanceof BoryaEntity && ((BoryaEntity)who).throwName2().isGift(dropped));
                if (who instanceof BoryaEntity borya) borya.throwName2().receivedRequest(borya, dropped.getUUID(), pickup);
                return pickup;
            }
        }.collect(who.level().getEntitiesOfClass(ItemEntity.class, where), into, wanted);
    }

    private static void pop(LivingEntity who) {
        float pitch = ItemGathering.pitch(who.getRandom().nextFloat(), who.getRandom().nextFloat());
        who.level().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.2F, pitch);
    }

    public static Predicate<ItemEntity> notFrom(Entity who) {
        return dropped -> dropped.getOwner() != who;
    }

    public record Taken(ItemStack what, Player from, int age, boolean gift) {
    }
}
