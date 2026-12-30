package net.donila.friend.entity;

import net.donila.friend.drop.Drops;
import net.donila.friend.food.Food;
import net.donila.friend.task.Eat;
import net.donila.friend.platform.GameCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Version-specific access to already loaded blocks, nearby attackers and the original bag stack. */
final class VisitWorld {
    private VisitWorld() {}

    static boolean campfire(SocialWorld world, long packed) {
        BlockState state = world.level.getBlockState(BlockPos.of(packed));
        return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
    }

    static boolean freeBed(SocialWorld world, long packed) {
        BlockState state = world.level.getBlockState(BlockPos.of(packed));
        return state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED);
    }

    static boolean night(SocialWorld world) {
        return world.level.dimensionType().bedWorks() && world.level.isNight();
    }

    static void walk(BoryaEntity who, long packed) { who.sendTo(BlockPos.of(packed)); }

    static void sleep(BoryaEntity who, long packed) { who.startSleeping(BlockPos.of(packed)); }

    /** Divert an ordinary, visible attacker. The regular combat AI still decides how to fight. */
    static boolean distract(BoryaEntity helper, BoryaEntity friend) {
        for (Mob mob : friend.level().getEntitiesOfClass(Mob.class, friend.getBoundingBox().inflate(4))) {
            if ((mob.getType() == EntityType.ZOMBIE || mob.getType() == EntityType.SKELETON)
                    && mob.getTarget() == friend && mob.isAlive() && !mob.isPassenger()
                    && mob.distanceToSqr(helper) <= 36 && mob.hasLineOfSight(helper) && helper.hasLineOfSight(mob)
                    && !mob.isAlliedTo(helper)) {
                mob.setTarget(helper);
                return mob.getTarget() == helper;
            }
        }
        return false;
    }

    private static boolean plain(ItemStack stack) {
        return !stack.isEmpty() && GameCompat.same(stack, new ItemStack(stack.getItem()));
    }

    static boolean flower(ItemStack stack) {
        return stack.getItem() == Items.DANDELION || stack.getItem() == Items.POPPY
            || stack.getItem() == Items.OXEYE_DAISY || stack.getItem() == Items.CORNFLOWER;
    }

    /** Existing stacks, mixed piles, named items and gifts from players are never eligible. */
    static ItemStack find(BoryaEntity who, Drops.Taken pickup) {
        ItemStack item = pickup.what();
        if (pickup.gift() || pickup.from() != null || !plain(item) || !flower(item) && !Eat.maySelf(item)) return null;
        ItemStack found = null;
        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack slot = who.bag().getItem(i);
            if (slot.getItem() != item.getItem()) continue;
            if (found != null || slot.getCount() != item.getCount() || !plain(slot)) return null;
            found = slot;
        }
        return found;
    }

    static boolean give(BoryaEntity who, BoryaEntity friend, Object original, int count) {
        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack slot = who.bag().getItem(i);
            if (slot != original) continue;
            if (slot.getCount() != count || !plain(slot)) return false;
            if (!flower(slot) && (!Eat.maySelf(slot) || Food.stock(who.bag(), Eat::maySelf) < Food.restores(slot) + 6)) return false;
            ItemStack one = slot.copy();
            one.setCount(1);
            if (!friend.stow(one).isEmpty()) return false;
            slot.shrink(1);
            who.bag().setChanged();
            return true;
        }
        return false;
    }
}
