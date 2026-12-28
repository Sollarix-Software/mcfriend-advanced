package net.donila.friend.drop;
import net.donila.friend.platform.GameCompat;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Toss extends ItemFlight {
    private Toss() {
    }

    public static ItemEntity toss(LivingEntity who, ItemStack what, Vec3 where) {
        return throwName2(who, what, where, 0.3F, 40);
    }

    public static ItemEntity underFeet(LivingEntity who, ItemStack what, Vec3 where) {
        return throwName2(who, what, where, speed(where.x - who.getX(), where.z - who.getZ()), UNDER_FEET_WAIT);
    }

    public static ItemEntity up(LivingEntity who, ItemStack what, Vec3 where) {
        if (what != null && !what.isEmpty()) {
            Vec3 hand = new Vec3(who.getX(), who.getEyeY() - 0.3, who.getZ());
            Vec3 arc = arcUp(who, hand, where);
            if (arc == null) {
                return null;
            }

            ItemEntity thrown = new ItemEntity(who.level(), hand.x, hand.y, hand.z, what.copy());
            thrown.setDeltaMovement(arc);
            GameCompat.thrower(thrown, who);
            thrown.setPickUpDelay(0);
            who.level().addFreshEntity(thrown);
            who.swing(InteractionHand.MAIN_HAND);
            return thrown;
        } else {
            return null;
        }
    }

    public static boolean mayUp(LivingEntity who, Vec3 where) {
        return arcUp(who, new Vec3(who.getX(), who.getEyeY() - 0.3, who.getZ()), where) != null;
    }

    private static Vec3 arcUp(LivingEntity who, Vec3 hand, Vec3 where) {
        return arc(new Sweep<Vec3>() {
            public Vec3 vector(double x, double y, double z) { return new Vec3(x, y, z); }
            public Vec3 plus(Vec3 start, double x, double y, double z) { return start.add(x, y, z); }
            public boolean clear(Vec3 p) {
                return who.level().noCollision(AABB.ofSize(p, 0.25, 0.25, 0.25));
            }
            public boolean free(Vec3 from, Vec3 to) {
                return who.level().clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, who)).getType() == Type.MISS;
            }
        }, hand, where.x - hand.x, where.y - hand.y, where.z - hand.z);
    }

    private static ItemEntity throwName2(LivingEntity who, ItemStack what, Vec3 where, float speed, int wait2) {
        if (what != null && !what.isEmpty()) {
            ItemEntity thrown = new ItemEntity(who.level(), who.getX(), who.getEyeY() - 0.3, who.getZ(), what.copy());
            Vec3 aim = where == null ? who.getLookAngle() : where.subtract(who.getX(), who.getEyeY() - 0.3, who.getZ());
            Vec3 flat = new Vec3(aim.x, 0.0, aim.z);
            Vec3 push = flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.1F, 0.0) : flat.normalize().scale(speed).add(0.0, 0.1F, 0.0);
            thrown.setDeltaMovement(push);
            GameCompat.thrower(thrown, who);
            thrown.setPickUpDelay(wait2);
            who.level().addFreshEntity(thrown);
            who.swing(InteractionHand.MAIN_HAND);
            return thrown;
        } else {
            return null;
        }
    }

    public static ItemStack take(Container bag, ItemStack like, int howMany) {
        if (bag == null || like == null || like.isEmpty() || howMany <= 0) return ItemStack.EMPTY;
        return take(bag.getContainerSize(), ItemStack.EMPTY, howMany, bag::getItem,
            stack -> net.donila.friend.box.HomeStorage.same(stack, like), ItemStack::getCount,
            (stack, count) -> stack.copyWithCount(count), ItemStack::grow,
            slot -> bag.setItem(slot, ItemStack.EMPTY), bag::setChanged);
    }

    public static String name(ItemStack what) {
        return what == null || what.isEmpty() ? "ничего" : label(what.getHoverName().getString(), what.getCount());
    }
}
