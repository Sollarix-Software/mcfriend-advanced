package net.donila.friend.entity;

import net.donila.friend.face.Eyes;
import net.donila.friend.face.Faced;
import net.donila.friend.module.impostor.ImpostorModule;
import net.donila.friend.module.impostor.ImpostorStory.Scene;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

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

    public ImpostorActor(EntityType<? extends WalkerEntity> type, Level level) {
        super(type, level);
        gaze.doll(mask);
        setCanPickUpLoot(false);
    }

    @Override public Eyes eyes() { return gaze; }
    @Override boolean canGatherDrops() { return false; }
    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override void applyWalkerPose(boolean afloat, boolean bent) {
        // The bed scene only uses the pose. Never occupy the player's bed or change its blocks.
        if (getPose() != net.minecraft.world.entity.Pose.SLEEPING) super.applyWalkerPose(afloat, bent || isShiftKeyDown());
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        ImpostorModule.View view = ImpostorModule.view();
        if (view == null) return;
        frames++;
        int period = view.companion ? 83 : 240;
        mask.blink = Math.max(0, 1 - Math.abs(frames % period - 2) * 0.5F);
        mask.pupil[0][0] = mask.pupil[1][0] = (float) Math.sin(frames * 0.06) * 0.12F;
        if (view.companion || copied == view.copy) return;
        // Purely visual copies. No server equipment, drops or access to a bag.
        if (level().getEntity(view.boryaId) instanceof BoryaEntity) {
            BoryaEntity who = (BoryaEntity) level().getEntity(view.boryaId);
            for (EquipmentSlot slot : APPEARANCE) {
                setItemSlot(slot, who.getItemBySlot(slot).copy());
            }
            if (view.scene == Scene.GIFT) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DANDELION));
            if (view.scene == Scene.TUNNEL) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
            copied = view.copy;
        }
    }
}
