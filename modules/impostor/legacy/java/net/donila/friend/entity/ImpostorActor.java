package net.donila.friend.entity;

import net.donila.friend.face.Eyes;
import net.donila.friend.face.Faced;
import net.donila.friend.module.impostor.ImpostorModule;
import net.donila.friend.module.impostor.ImpostorStory.Scene;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/** Transient body. Its identity and progress belong to the story, never to the companion registry. */
public final class ImpostorActor extends WalkerEntity implements Faced {
    private final Eyes gaze = new Eyes(this, null);
    private final Eyes.Doll mask = new Eyes.Doll();
    private static final EquipmentSlot[] APPEARANCE = {
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private int frames;
    private long copied = -1;

    public ImpostorActor(EntityType<? extends WalkerEntity> type, World level) {
        super(type, level);
        gaze.doll(mask);
        setCanPickUpLoot(false);
    }

    @Override public Eyes eyes() { return gaze; }
    @Override boolean canGatherDrops() { return false; }
    @Override protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        return ActionResult.PASS;
    }

    @Override void applyWalkerPose(boolean afloat, boolean bent) {
        // The bed scene only uses the pose. Never occupy the player's bed or change its blocks.
        if (getPose() != net.minecraft.entity.EntityPose.SLEEPING) super.applyWalkerPose(afloat, bent || isSneaking());
    }

    @Override public void tick() {
        super.tick();
        if (!getEntityWorld().isClient) return;
        ImpostorModule.View view = ImpostorModule.view();
        if (view == null) return;
        frames++;
        int period = view.companion ? 83 : 240;
        mask.blink = Math.max(0, 1 - Math.abs(frames % period - 2) * 0.5F);
        mask.pupil[0][0] = mask.pupil[1][0] = (float) Math.sin(frames * 0.06) * 0.12F;
        if (view.companion || copied == view.copy) return;
        // Purely visual copies. No server equipment, drops or access to a bag.
        if (getEntityWorld().getEntityById(view.boryaId) instanceof BoryaEntity) {
            BoryaEntity who = (BoryaEntity) getEntityWorld().getEntityById(view.boryaId);
            for (EquipmentSlot slot : APPEARANCE) {
                equipStack(slot, who.getEquippedStack(slot).copy());
            }
            if (view.scene == Scene.GIFT) equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.DANDELION));
            if (view.scene == Scene.TUNNEL) equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
            copied = view.copy;
        }
    }
}
