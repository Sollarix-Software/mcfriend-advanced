/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.drop;
import net.donila.friend.shim.Stacks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class Toss extends ItemFlight {
    private Toss() {
    }

    public static ItemEntity toss(LivingEntity who, ItemStack what, Vec3d where) {
        return Toss.throwName2(who, what, where, 0.3f, 40);
    }

    public static ItemEntity underFeet(LivingEntity who, ItemStack what, Vec3d where) {
        return throwName2(who, what, where, speed(where.x - who.getX(), where.z - who.getZ()), UNDER_FEET_WAIT);
    }

    public static ItemEntity up(LivingEntity who, ItemStack what, Vec3d where) {
        if (what == null || what.isEmpty()) {
            return null;
        }
        Vec3d hand = new Vec3d(who.getX(), who.getEyeY() - 0.3, who.getZ());
        Vec3d arc = Toss.arcUp(who, hand, where);
        if (arc == null) {
            return null;
        }
        ItemEntity thrown = new ItemEntity(who.getEntityWorld(), hand.x, hand.y, hand.z, what.copy());
        thrown.setVelocity(arc);
        thrown.setThrower(who.getUuid());
        thrown.setPickupDelay(0);
        who.getEntityWorld().spawnEntity((Entity)thrown);
        who.swingHand(Hand.MAIN_HAND);
        return thrown;
    }

    public static boolean mayUp(LivingEntity who, Vec3d where) {
        return Toss.arcUp(who, new Vec3d(who.getX(), who.getEyeY() - 0.3, who.getZ()), where) != null;
    }

    private static Vec3d arcUp(LivingEntity who, Vec3d hand, Vec3d where) {
        return arc(new Sweep<Vec3d>() {
            public Vec3d vector(double x, double y, double z) { return new Vec3d(x, y, z); }
            public Vec3d plus(Vec3d start, double x, double y, double z) { return start.add(x, y, z); }
            public boolean clear(Vec3d p) {
                return who.getEntityWorld().isSpaceEmpty(new Box(p.x - 0.25, p.y - 0.25, p.z - 0.25, p.x + 0.25, p.y + 0.25, p.z + 0.25));
            }
            public boolean free(Vec3d from, Vec3d to) {
                return who.getEntityWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who)).getType() == HitResult.Type.MISS;
            }
        }, hand, where.x - hand.x, where.y - hand.y, where.z - hand.z);
    }

    private static ItemEntity throwName2(LivingEntity who, ItemStack what, Vec3d where, float speed, int wait2) {
        if (what == null || what.isEmpty()) {
            return null;
        }
        ItemEntity thrown = new ItemEntity(who.getEntityWorld(), who.getX(), who.getEyeY() - 0.3, who.getZ(), what.copy());
        Vec3d aim = where == null ? who.getRotationVector() : where.subtract(who.getX(), who.getEyeY() - 0.3, who.getZ());
        Vec3d flat = new Vec3d(aim.x, 0.0, aim.z);
        Vec3d push = flat.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, (double)0.1f, 0.0) : flat.normalize().multiply((double)speed).add(0.0, (double)0.1f, 0.0);
        thrown.setVelocity(push);
        thrown.setThrower(who.getUuid());
        thrown.setPickupDelay(wait2);
        who.getEntityWorld().spawnEntity((Entity)thrown);
        who.swingHand(Hand.MAIN_HAND);
        return thrown;
    }

    public static ItemStack take(Inventory bag, ItemStack like, int howMany) {
        if (bag == null || like == null || like.isEmpty() || howMany <= 0) return ItemStack.EMPTY;
        return take(bag.size(), ItemStack.EMPTY, howMany, bag::getStack,
            stack -> net.donila.friend.box.HomeStorage.same(stack, like), ItemStack::getCount,
            (stack, count) -> Stacks.copyWithCount(stack, count), ItemStack::increment,
            slot -> bag.setStack(slot, ItemStack.EMPTY), bag::markDirty);
    }

    public static String name(ItemStack what) {
        return what == null || what.isEmpty() ? "ничего" : label(what.getName().getString(), what.getCount());
    }
}
