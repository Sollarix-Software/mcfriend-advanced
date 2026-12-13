package net.donila.friend.module.handlight;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class HandLightModule implements FriendModule {
    private static final String TAG = "mcfriend.handlight.equipped";

    @Override public String id() { return "handlight"; }

    @Override
    public void tick(BoryaEntity borya) {
        if (borya.tickCount % 10 != 0) return;
        ItemStack held = borya.getOffHandStack();
        int light = borya.getEntityWorld().getLightLevel(borya.getBlockPos());
        boolean needsHand = !borya.isAlive() || borya.perished() || borya.isSleeping()
                || borya.inFaint() || borya.fightHimNow() || borya.getTarget() != null
                || borya.runsAwayNow() || borya.isTouchingWater() || borya.isPassenger();
        if (borya.getScoreboardTags().contains(TAG)) {
            if (!lightItem(held)) {
                borya.removeScoreboardTag(TAG);
            } else if (needsHand || light >= 8) {
                ItemStack left = borya.stow(held.copy());
                borya.equipStack(EquipmentSlot.OFFHAND, left);
                if (left.isEmpty()) borya.removeScoreboardTag(TAG);
            }
            return;
        }
        if (needsHand || light > 5 || !held.isEmpty() || lightItem(borya.getMainHandStack())) return;

        for (int slot = 0; slot < borya.bag().size(); slot++) {
            ItemStack stack = borya.bag().getStack(slot);
            if (!lightItem(stack)) continue;
            borya.equipStack(EquipmentSlot.OFFHAND, stack.split(1));
            borya.bag().markDirty();
            borya.addScoreboardTag(TAG);
            if (FriendModules.option("handlight.remarks", true) && !borya.bubble().say()) {
                Remark.say2(borya, McFriend.id("handlight_torch"), null);
            }
            if (FriendModules.option("handlight.diary", true)) {
                borya.diary().write(borya.getEntityWorld().getTime(), "осветил дорогу", "Нёс свет в темноте", "", 1, "Дорога");
            }
            break;
        }
    }

    private static boolean lightItem(ItemStack stack) {
        return stack.getItem() == Items.TORCH || stack.getItem() == Items.SOUL_TORCH || stack.getItem() == Items.LANTERN || stack.getItem() == Items.SOUL_LANTERN;
    }
}
