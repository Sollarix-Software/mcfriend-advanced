package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.task.OtherWorld;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

public abstract class CompanionBindings extends CompanionState {
    CompanionBindings(WalkerEntity.Spawn spawn) { super(spawn); }

    // Keep the original data accessor order for this wire protocol.
    static final EntityDataAccessor<CompoundTag> FACE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.COMPOUND_TAG);
    static final EntityDataAccessor<CompoundTag> SAYS = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.COMPOUND_TAG);
    static final EntityDataAccessor<Integer> VEIN = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> VEIN_HOLD = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.FLOAT);
    static final EntityDataAccessor<Integer> LIE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Boolean> SHOWS = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Boolean> LOOKS = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Boolean> TIGHT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Float> HUNT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.FLOAT);
    static final EntityDataAccessor<ItemStack> HAND_LIGHT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.ITEM_STACK);
    static final EntityDataAccessor<java.util.Optional<UUID>> OWNER =
        SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.OPTIONAL_UUID);
    static final EntityDataAccessor<Integer> COAT =
        SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> BASE_SKIN =
        SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> SCARF = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> EAR_STYLE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> EAR_POSE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);

    static final ResourceLocation SHIELD_SLOW = CompanionDefaults.SHIELD_SLOW;
    static final AttributeModifier SHIELD_MODIFIER =
        new AttributeModifier(SHIELD_SLOW, SHIELD_SPEED_PENALTY, Operation.ADD_MULTIPLIED_TOTAL);

    boolean perished;

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        CompanionDefaults.apply(builder::define, null);
    }

    public boolean perished() {
        return this.perished;
    }

    void restoreDeath(boolean dead) {
        this.perished = dead;
    }

    @Override
    public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
        return CompanionWorld.boat(vehicle) != null ? Player.DEFAULT_VEHICLE_ATTACHMENT : super.getVehicleAttachmentPoint(vehicle);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        snapIfDistant(x, y, z);
        super.lerpTo(x, y, z, yaw, pitch, interpolationSteps);
    }

    abstract void snapIfDistant(double x, double y, double z);

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return OtherWorld.top(to);
    }

    @Override
    public Entity changeDimension(DimensionTransition teleportTarget) {
        return CompanionWorld.permits(teleportTarget.newLevel())
            ? super.changeDimension(teleportTarget) : null;
    }

    final void transferHome(ServerLevel top, double x, double y, double z) {
        this.changeDimension(new DimensionTransition(top, new Vec3(x, y, z), Vec3.ZERO,
            getYRot(), getXRot(), DimensionTransition.DO_NOTHING));
    }

    void wearShield(InteractionHand hand, int wear) {
        this.useItem.hurtAndBreak(wear, this, getSlotForHand(hand));
    }

    void wearArmor(DamageSource source, float amount, EquipmentSlot[] slots) {
        doHurtEquipment(source, amount, slots);
    }

    abstract void brokenSlot(Item item, EquipmentSlot slot, boolean armor);

    public void onEquippedItemBroken(Item item, EquipmentSlot slot) {
        super.onEquippedItemBroken(item, slot);
        brokenSlot(item, slot, slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR);
    }

    static final boolean WATCH_EXTERNAL_WEAR = false;
}
