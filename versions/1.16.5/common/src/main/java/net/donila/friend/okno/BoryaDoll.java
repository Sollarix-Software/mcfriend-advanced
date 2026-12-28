package net.donila.friend.okno;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import java.util.Map;
import java.util.Objects;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class BoryaDoll extends BoryaEntity {
    private float swim;
    private float swimAbout;
    private boolean inWater;
    private Direction bed;
    private boolean accepted;

    public BoryaDoll(World world3) {
        super(ModEntities.BORYA, world3);
    }

    public void freeze() {
        if (!this.accepted) return;
        this.prevX = this.getX();
        this.prevY = this.getY();
        this.prevZ = this.getZ();
        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;
        this.prevBodyYaw = this.bodyYaw;
        this.prevHeadYaw = this.headYaw;
        this.lastHandSwingProgress = this.handSwingProgress;
        this.swimAbout = this.swim;
        updateLimbs(this);
    }

    public static void sync(Entity entity, List<ItemStack> equipment, List<DataTracker.Entry<?>> numbers) {
        if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)entity;
            ReplicaUpdates.equipment(BoryaWindowFigure.PLACE, equipment, living::getEquippedStack, ItemStack::areEqual,
                (slot, item) -> living.equipStack(slot, item.copy()));
        }
        Map<Integer, DataTracker.Entry<?>> my = ((SynchedEntityDataAccess)entity.getDataTracker()).mcfriendAll();
        ReplicaUpdates.<DataTracker.Entry<?>, DataTracker.Entry<?>>tracked(numbers, ch -> ch.getData().getId(),
            id -> my.get(id), local -> local.getData().getType(), ch -> ch.getData().getType(),
            local -> local.get(), ch -> ch.get(), BoryaDoll::equal, changes -> entity.getDataTracker().writeUpdatedEntries(changes));
    }

    public void accepted2(BoryaWindowFigure f) {
        sync(this, f.thing(), f.numbers());
        if (this.accepted) {
            this.prevX = this.getX();
            this.prevY = this.getY();
            this.prevZ = this.getZ();
        } else {
            this.prevX = f.x();
            this.prevY = f.y();
            this.prevZ = f.z();
        }

        this.setPosition(f.x(), f.y(), f.z());
        this.prevYaw = this.accepted ? this.yaw : f.turns();
        this.prevPitch = this.accepted ? this.pitch : f.tilt();
        this.prevBodyYaw = this.accepted ? this.bodyYaw : f.body();
        this.prevHeadYaw = this.accepted ? this.headYaw : f.head();
        this.yaw = f.turns();
        this.pitch = f.tilt();
        this.bodyYaw = f.body();
        this.headYaw = f.head();
        updateLimbs(this);
        this.lastHandSwingProgress = this.accepted ? this.handSwingProgress : f.windup();
        this.handSwingProgress = f.windup();
        this.preferredHand = f.rightSide() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        this.hurtTime = f.pain();
        this.deathTime = f.deaths();
        this.swimAbout = this.accepted ? this.swim : f.swim();
        this.swim = f.swim();
        this.inWater = f.inWater();
        this.itemUseTimeLeft = f.pulls();
        this.bed = f.bed() >= 0 ? Direction.fromHorizontal(f.bed()) : null;
        this.age = f.tick();
        this.accepted = true;
        if (this.getEntityWorld().isClient) {
            this.eyes().tick();
        }
        this.snapTailTuck();
    }

    /* calculateEntityAnimation(false) 1.21 == LivingEntity.method_29242(this, false) 1.16.5 (байткод сверен). */
    public static void updateLimbs(LivingEntity entity) {
        entity.lastLimbDistance = entity.limbDistance;
        double dx = entity.getX() - entity.prevX;
        double dz = entity.getZ() - entity.prevZ;
        float g = MathHelper.sqrt(dx * dx + dz * dz) * 4.0F;
        if (g > 1.0F) {
            g = 1.0F;
        }
        entity.limbDistance += (g - entity.limbDistance) * 0.4F;
        entity.limbAngle += entity.limbDistance;
    }

    private static boolean equal(Object was, Object arrived) {
        return was instanceof ItemStack a && arrived instanceof ItemStack b ? ItemStack.areEqual(a, b) : Objects.equals(was, arrived);
    }

    /* 1.21 getSwimAmount(float); в 1.16.5 рендереры зовут getLeaningPitch. */
    @Override
    public float getLeaningPitch(float tickDelta) {
        return MathHelper.lerp(tickDelta, this.swimAbout, this.swim);
    }

    /* 1.21 isInWater(). */
    @Override
    public boolean isTouchingWater() {
        return this.inWater;
    }

    /* 1.21 getBedOrientation(). */
    @Override
    public Direction getSleepingDirection() {
        return this.bed;
    }
}