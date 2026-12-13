package net.donila.friend.module.handlight;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HandLightModule implements FriendModule {
    private static final String TAG = "mcfriend.handlight.equipped";

    @Override public String id() { return "handlight"; }

    @Override
    public void tick(BoryaEntity borya) {
        if (borya.tickCount % 10 != 0) return;
        ItemStack held = borya.getOffhandItem();
        int light = borya.level().getMaxLocalRawBrightness(borya.blockPosition());
        boolean needsHand = !borya.isAlive() || borya.perished() || borya.isSleeping()
                || borya.inFaint() || borya.fightHimNow() || borya.getTarget() != null
                || borya.runsAwayNow() || borya.isInWater() || borya.isPassenger();
        if (borya.getTags().contains(TAG)) {
            if (!lightItem(held)) {
                borya.removeTag(TAG);
            } else if (needsHand || light >= 8) {
                ItemStack left = borya.stow(held.copy());
                borya.setItemSlot(EquipmentSlot.OFFHAND, left);
                if (left.isEmpty()) borya.removeTag(TAG);
            }
            return;
        }
        if (needsHand || light > 5 || !held.isEmpty() || lightItem(borya.getMainHandItem())) return;

        for (int slot = 0; slot < borya.bag().getContainerSize(); slot++) {
            ItemStack stack = borya.bag().getItem(slot);
            if (!lightItem(stack)) continue;
            borya.setItemSlot(EquipmentSlot.OFFHAND, stack.split(1));
            borya.bag().setChanged();
            borya.addTag(TAG);
            if (FriendModules.option("handlight.remarks", true) && !borya.bubble().say()) {
                Remark.say2(borya, McFriend.id("handlight_torch"), null);
            }
            if (FriendModules.option("handlight.diary", true)) {
                borya.diary().write(borya.level().getGameTime(), "осветил дорогу", "Нёс свет в темноте", "", 1, "Дорога");
            }
            break;
        }
    }

    private static boolean lightItem(ItemStack stack) {
        return stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN);
    }
}
