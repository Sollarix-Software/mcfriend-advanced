package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.McFriend;
import net.donila.friend.face.Eyes;
import net.donila.friend.talk.Bubble;
import net.donila.friend.task.OtherWorld;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

    private static final ResourceLocation SHIELD_SLOW = McFriend.id("shield_slow");
    boolean perished;

    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, java.util.Optional.empty());
        builder.define(COAT, -1);
        builder.define(BASE_SKIN, -1);
        builder.define(FACE, Eyes.began());
        builder.define(SAYS, Bubble.began());
        builder.define(VEIN, 0);
        builder.define(SCARF, -1);
        builder.define(VEIN_HOLD, 0.0F);
        builder.define(LIE, -1);
        builder.define(SHOWS, false);
        builder.define(HUNT, 0.0F);
        builder.define(LOOKS, false);
        builder.define(TIGHT, false);
        builder.define(HAND_LIGHT, ItemStack.EMPTY);
    }

    public boolean perished() {
        return this.perished;
    }

    void restoreDeath(boolean dead) {
        this.perished = dead;
    }

    @Override
    public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
        return vehicle instanceof Boat ? Player.DEFAULT_VEHICLE_ATTACHMENT : super.getVehicleAttachmentPoint(vehicle);
    }

    public boolean canChangeDimensions(Level from, Level to) {
        return OtherWorld.top(to);
    }

    public Entity changeDimension(DimensionTransition teleportTarget) {
        return CompanionTransfer.permitted(OtherWorld.top(teleportTarget.newLevel()), () -> teleportTarget.newLevel().dimension().location().getPath())
            ? super.changeDimension(teleportTarget) : null;
    }

    final void transferHome(ServerLevel top, double x, double y, double z) {
        this.changeDimension(new DimensionTransition(top, new Vec3(x, y, z), Vec3.ZERO,
            getYRot(), getXRot(), DimensionTransition.DO_NOTHING));
    }

    public abstract boolean shieldLifts();

    void shieldSlows() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) CompanionVitality.syncPenalty(shieldLifts(), speed.hasModifier(SHIELD_SLOW),
                () -> speed.addTransientModifier(new AttributeModifier(SHIELD_SLOW, SHIELD_SPEED_PENALTY, Operation.ADD_MULTIPLIED_TOTAL)),
                () -> speed.removeModifier(SHIELD_SLOW));
    }

    void wearShield(InteractionHand hand, int wear) {
        this.useItem.hurtAndBreak(wear, this, getSlotForHand(hand));
    }

    public void hurtArmor(DamageSource source, float amount) {
        this.doHurtEquipment(source, amount, new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD});
    }

    abstract void brokenSlot(Item item, EquipmentSlot slot, boolean armor);

    public void onEquippedItemBroken(Item item, EquipmentSlot slot) {
        super.onEquippedItemBroken(item, slot);
        brokenSlot(item, slot, slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR);
    }

    void noticeBreakage() {}

    abstract void dropOrder();

    @Override
    protected void dropCustomDeathLoot(ServerLevel world, DamageSource source, boolean causedByPlayer) {
        super.dropCustomDeathLoot(world, source, causedByPlayer);
        dropOrder();
    }

    static void tickFriendship(BoryaEntity who) {}

    static net.donila.friend.skills.WorldSkills.Scope interactionSkills(BoryaEntity who) {
        return null;
    }

    Component waitingHint(Component hint) { return this.getName().copy().append(" · ").append(hint); }
    static final boolean DIARY_EVENTS = true;
    static final String REVIVE_CLOSE = "Подойди ближе к Боре";
    static final String REVIVE_HEALTH = "Слишком мало здоровья, чтобы поднять Борю";
}
