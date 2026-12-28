package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.donila.friend.face.Eyes;
import net.donila.friend.talk.Bubble;
import net.donila.friend.task.OtherWorld;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public abstract class CompanionBindings extends CompanionState {
    CompanionBindings(WalkerEntity.Spawn spawn) { super(spawn); }

    // Keep the original data accessor order for this wire protocol.
    static final EntityDataAccessor<java.util.Optional<UUID>> OWNER =
        SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.OPTIONAL_UUID);
    static final EntityDataAccessor<CompoundTag> FACE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.COMPOUND_TAG);
    static final EntityDataAccessor<CompoundTag> SAYS = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.COMPOUND_TAG);
    static final EntityDataAccessor<Integer> VEIN = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> VEIN_HOLD = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.FLOAT);
    static final EntityDataAccessor<Integer> LIE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Boolean> SHOWS = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Boolean> LOOKS = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Boolean> TIGHT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Boolean> FALLEN_STATE = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Float> HUNT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.FLOAT);
    static final EntityDataAccessor<ItemStack> HAND_LIGHT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.ITEM_STACK);
    static final EntityDataAccessor<Integer> SCARF = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> BASE_SKIN = SynchedEntityData.defineId(CompanionBindings.class, EntityDataSerializers.INT);

    private static final String SLOW_SHIELD_NAME = "mcfriend:shield_slow";
    private static final UUID SHIELD_SLOW = UUID.nameUUIDFromBytes(SLOW_SHIELD_NAME.getBytes(java.nio.charset.StandardCharsets.UTF_8));

    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, java.util.Optional.empty());
        this.entityData.define(FALLEN_STATE, false);
        this.entityData.define(FACE, Eyes.began());
        this.entityData.define(SAYS, Bubble.began());
        this.entityData.define(VEIN, 0);
        this.entityData.define(SCARF, -1);
        this.entityData.define(COAT, -1);
        this.entityData.define(BASE_SKIN, -1);
        this.entityData.define(VEIN_HOLD, 0.0F);
        this.entityData.define(LIE, -1);
        this.entityData.define(SHOWS, false);
        this.entityData.define(HUNT, 0.0F);
        this.entityData.define(LOOKS, false);
        this.entityData.define(TIGHT, false);
        this.entityData.define(HAND_LIGHT, ItemStack.EMPTY);
    }

    public boolean perished() {
        return this.entityData.get(FALLEN_STATE);
    }

    void restoreDeath(boolean dead) {
        this.entityData.set(FALLEN_STATE, dead);
    }

    @Override
    public double getMyRidingOffset() {
        return this.getVehicle() instanceof Boat ? -0.35 : super.getMyRidingOffset();
    }

    public void lerpTo(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        super.lerpTo(x, y, z, yaw, pitch, interpolationSteps, false);
    }

    public boolean canChangeDimensions() {
        return true;
    }

    public Entity changeDimension(ServerLevel newName) {
        return CompanionTransfer.permitted(OtherWorld.top(newName), () -> newName.dimension().location().getPath())
            ? super.changeDimension(newName) : null;
    }

    final void transferHome(ServerLevel top, double x, double y, double z) {
        Platform.get().moveToDimension(this, top, new Vec3(x, y, z), getYRot(), getXRot());
    }

    public abstract boolean shieldLifts();

    void shieldSlows() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier slowly = new AttributeModifier(SHIELD_SLOW, SLOW_SHIELD_NAME, SHIELD_SPEED_PENALTY, Operation.MULTIPLY_TOTAL);
        if (speed != null) CompanionVitality.syncPenalty(shieldLifts(), speed.hasModifier(slowly),
                () -> speed.addTransientModifier(slowly),
                () -> speed.removeModifier(SHIELD_SLOW));
    }

    void wearShield(InteractionHand hand, int wear) {
        this.useItem.hurtAndBreak(wear, this, entity -> {});
    }

    public void hurtArmor(DamageSource source, float amount) {
        super.hurtArmor(source, amount);
    }

    abstract void brokenSlot(Item item, EquipmentSlot slot, boolean armor);

    public void broken(Item item, EquipmentSlot slot) {
        brokenSlot(item, slot, slot.getType() == EquipmentSlot.Type.ARMOR);
    }

    /** Slots whose contents are watched for a break: both hands and the four armour pieces. */
    private static final EquipmentSlot[] TRACKING = new EquipmentSlot[]{
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private ItemStack[] was = null;
    private Item[] wasItem = null;
    private int[] wasDamage = null;

    // hurtAndBreak ломает предмет на месте: тот же стек в слоте становится пустым, а его износ сбрасывается в 0.
    // Так поломка отличается от предмета, который просто убрали из руки в сумку (тот стек не пустеет).
    void noticeBreakage() {
        if (this.level().isClientSide) {
            return;
        }

        ItemStack[] now2 = new ItemStack[TRACKING.length];
        Item[] nowItem = new Item[TRACKING.length];
        int[] nowDamage = new int[TRACKING.length];
        for (int i = 0; i < TRACKING.length; i++) {
            now2[i] = this.getItemBySlot(TRACKING[i]);
            nowItem[i] = now2[i].isDamageableItem() ? now2[i].getItem() : null;
            nowDamage[i] = now2[i].getDamageValue();
        }

        if (this.was != null) {
            for (int i = 0; i < TRACKING.length; i++) {
                ItemStack previous = this.was[i];
                if (this.wasItem[i] != null && previous.isEmpty() && this.wasDamage[i] > 0 && previous.getDamageValue() == 0) {
                    this.broken(this.wasItem[i], TRACKING[i]);
                }
            }
        }

        this.was = now2;
        this.wasItem = nowItem;
        this.wasDamage = nowDamage;
    }

    abstract void dropOrder();

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        dropOrder();
    }

    static void tickFriendship(BoryaEntity who) { net.donila.friend.skills.FriendshipMind.tick(who); }

    static net.donila.friend.skills.WorldSkills.Scope interactionSkills(BoryaEntity who) {
        return net.donila.friend.skills.WorldSkills.activate(who);
    }

    Component waitingHint(Component hint) { return hint; }
    static final boolean DIARY_EVENTS = false;
    static final String REVIVE_CLOSE = "Подойди к нему";
    static final String REVIVE_HEALTH = "Нужно больше 1 сердца";
}
