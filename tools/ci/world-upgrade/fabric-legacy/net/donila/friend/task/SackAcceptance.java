package net.donila.friend.task;

import net.donila.friend.entity.BoryaSack;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

public final class SackAcceptance {
    public static void check(ServerWorld world) {
        // The migrated fixture already owns Bag II. Restore it before testing the H window.
        boolean upgraded = BoryaSkills.learned(BoryaSkills.BAG_II);
        if (upgraded) OpenSkills.againKey(OpenSkills.BORYA, BoryaSkills.BAG_II);
        try {
            checkStarter(world);
        } finally {
            if (upgraded) OpenSkills.opens2(OpenSkills.BORYA, BoryaSkills.BAG_II);
        }
    }

    private static void checkStarter(ServerWorld world) {
        if (BoryaSkills.bagSlots() != 9) throw new IllegalStateException("expected starter sack");
        var who = ModEntities.BORYA.create(world);
        who.setPosition(5.5, 180, 5.5);
        var sack = (BoryaSack) who.bag();
        sack.clear();
        var original = new ItemStack(Items.DIAMOND, 61);
        original.getOrCreateTag().putString("ci-sack", "first");
        sack.setStack(0, original);
        for (int i = 1; i < 9; i++) sack.setStack(i, new ItemStack(Items.APPLE, 64));
        var different = new ItemStack(Items.DIAMOND, 4);
        different.getOrCreateTag().putString("ci-sack", "other");
        if (sack.canInsert(different) || sack.addStack(different).getCount() != 4 ||
                sack.getStack(0).getCount() != 61 || sack.hasOverflow()) {
            throw new IllegalStateException("hidden slot or merged different tags");
        }
        var same = original.copy();
        same.setCount(2);
        if (!sack.addStack(same).isEmpty() || sack.getStack(0).getCount() != 63) {
            throw new IllegalStateException("stack count affected equality");
        }
        HouseholdChests.placedThing(who, same);
        var drops = world.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(3),
            item -> BoryaSack.canMerge(item.getStack(), same));
        if (sack.hasOverflow() || sack.getStack(0).getCount() != 64 ||
                !BoryaSack.canMerge(sack.getStack(0), same) ||
                drops.size() != 1 || drops.get(0).getStack().getCount() != 1) {
            throw new IllegalStateException("expected 64 tagged diamonds in sack and one on ground");
        }
        drops.get(0).remove();
        System.out.println("CI_LEGACY_SACK_OK");
    }
}
