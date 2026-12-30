/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.platform.CompanionTag;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.module.emotecraft.EmotecraftModule;
import net.minecraft.util.Util;
import net.minecraft.network.MessageType;
import net.donila.friend.shim.ItemOwner;
import net.donila.friend.shim.RemovalReason;
import net.donila.friend.shim.Angles;
import net.minecraft.text.TranslatableText;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.FromWhere;
import net.donila.friend.diary.Diary;
import net.donila.friend.diary.When;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Faced;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.donila.friend.skills.SkillClock;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Speaks;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Tasks;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Wood;
import net.donila.friend.task.OtherWorld;
import net.donila.friend.task.Building;
import net.donila.friend.task.Cramped;
import net.minecraft.block.BlockState;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.BodyControl;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandler;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.minecraft.world.event.listener.EntityGameEventHandler;
import net.minecraft.world.event.listener.GameEventListener;

public class BoryaEntity
extends CompanionState
implements Faced,
Speaks, net.donila.friend.module.CompanionOwnership {
    public boolean allowsControl(PlayerEntity player) {
        return player != null && permitsControl(player.getUuid());
    }

    private static final TrackedData<java.util.Optional<UUID>> OWNER =
        DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);

    @Override public java.util.Optional<UUID> ownerId() { return this.dataTracker.get(OWNER); }
    public void setOwnerId(UUID owner) { this.dataTracker.set(OWNER, java.util.Optional.of(owner)); }

    @Override
    public boolean sharedCompanion() {
        return CompanionInteraction.shared(this, () -> Companions.personal(((ServerWorld)getEntityWorld()).getServer()));
    }

    public PlayerEntity nearbyOwner(double radius) {
        return CompanionInteraction.nearby(this, radius, () -> getEntityWorld().getClosestPlayer(this, radius),
                getEntityWorld()::getPlayerByUuid, PlayerEntity::isSpectator, PlayerEntity::isAlive, p -> p.squaredDistanceTo(this));
    }

    private static final TrackedData<NbtCompound> FACE = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.TAG_COMPOUND);
    final Eyes eyes = new Eyes((MobEntity)this, FACE).headOwn(false);
    private static final TrackedData<NbtCompound> SAYS = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.TAG_COMPOUND);
    private static final TrackedData<Integer> VEIN = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> VEIN_HOLD = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> LIE = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SHOWS = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> LOOKS = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> TIGHT = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.BOOLEAN);

    private int faultTick = -1000;

    private static final TrackedData<Float> HUNT = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<ItemStack> HAND_LIGHT = DataTracker.registerData(BoryaEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);
    private static final TrackedData<Integer> SCARF = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> COAT = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> BASE_SKIN = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> EAR_STYLE = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> EAR_POSE = DataTracker.registerData(BoryaEntity.class, (TrackedDataHandler)TrackedDataHandlerRegistry.INTEGER);

    public int coat() {
        return this.dataTracker.get(COAT);
    }

    public int earStyle() { return dataTracker.get(EAR_STYLE); }
    public int scarfIndex() { return dataTracker.get(SCARF); }
    public int earPose() { return dataTracker.get(EAR_POSE); }
    void earPose(int pose) { dataTracker.set(EAR_POSE, pose); }
    void earStyle(int style) { dataTracker.set(EAR_STYLE, EarStyle.valid(style) ? style : EarStyle.NONE); }
    void scarfIndex(int scarf) { dataTracker.set(SCARF, scarf); }
    float earYaw() { return getHeadYaw(); }
    public boolean helmetHidesEars() { return !getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isEmpty(); }

    public void previewCoat(int coat, int skin) {
        CompanionBody.preview(this, () -> {
            dataTracker.set(COAT, coat);
            dataTracker.set(BASE_SKIN, skin);
        });
    }

    public int baseSkin() {
        return this.dataTracker.get(BASE_SKIN);
    }

    void setPersonalStyle(String name, int skin) {
        CompanionBody.style(this, name, size -> getRandom().nextInt(size), value -> dataTracker.set(COAT, value),
                value -> setCustomName(value == null ? null : new net.minecraft.text.LiteralText(value)),
                () -> dataTracker.set(BASE_SKIN, skin));
    }

    public float dyeSpin(float partialTick) {
        return looks.spin(this.age, partialTick);
    }

    public String scarf() {
        return CompanionBody.scarf(dataTracker.get(SCARF));
    }

    final Bubble bubble = new Bubble((MobEntity)this, SAYS);

    private Identifier ordered2;

    private Vec3d whereCrouch;

    ChunkPos ticketWhere;

    private static final java.util.UUID SHIELD_SLOW = java.util.UUID.fromString("6f9a2c10-3b4d-4e5f-8a9b-0c1d2e3f4a5b");
    final ArrayDeque<UUID> arrowInHim = new ArrayDeque();

    List<BlockPos> burrowOpens = List.of();
    List<BlockPos> burrowEntrance = List.of();

    private BlockPos waitNightsBy;

    PlayerEntity grumblingOnPrep;

    private final net.donila.friend.skills.FriendshipMind.State friendship = new net.donila.friend.skills.FriendshipMind.State();

    public net.donila.friend.skills.FriendshipMind.State friendshipState() { return friendship; }

    public void clearRefusal(PlayerEntity player) {
        CompanionInteraction.clearRefusal(this, player.getUuid());
    }

    public void shortenRefusal(PlayerEntity player, long now) {
        CompanionInteraction.shortenRefusal(this, player.getUuid(), now);
    }

    PlayerEntity changeDueWhomDat;

    Identifier youWillComeKind;
    PlayerEntity youWillComeWhomDat;

    Vec3d lookOnPrep;

    PlayerEntity answer4;

    PlayerEntity youDatWho;

    PlayerEntity afterBrawlWho;

    // 1.16.5: кастомный тип урона не регистрируется — сдачиУдар() использует DamageSource.mobAttack.

    BlockPos walled;

    boolean perished;

    private final EntityGameEventHandler<Ears> ears = new EntityGameEventHandler((GameEventListener)new Ears((Entity)this));

    final ArrayDeque<Vec3d> youWas = new ArrayDeque();

    final Map<String, Wants> wants;

    public static volatile boolean HIT_NOT_KNOCKS_OFF_HOME;

    final ArrayDeque<PickedUp> picksUp;

    final Map<String, Boolean> switches;
    BlockPos behindMePlace;

    final Tasks tasks;

    final java.util.ArrayDeque<BlockPos> pathCrumbs = new java.util.ArrayDeque<>();
    net.minecraft.util.registry.RegistryKey<net.minecraft.world.World> crumbWorld;

    public void leadHome(PlayerEntity player) {
        CompanionInteraction.lead(this, player == null ? null : player.getUuid());
    }

    public List<BlockPos> pathCrumbs() {
        return new java.util.ArrayList<>(this.pathCrumbs);
    }

    private BlockPos aimedIn;

    private BlockPos brokeWhere;

    final Building building2;

    public BoryaEntity(EntityType<? extends BoryaEntity> type, World level) {
        super(new WalkerEntity.Spawn(type, level));
        this.diary.situation(() -> {
            Diary.Situation situation;
            World patt0$temp = this.getEntityWorld();
            if (patt0$temp instanceof ServerWorld) {
                ServerWorld world3 = (ServerWorld)patt0$temp;
                situation = new Diary.Situation(Where.word(world3, this.getBlockPos()), When.word((World)world3, this.getBlockPos()));
            } else {
                situation = Diary.Situation.NOT_KNOW;
            }
            return situation;
        });
        this.wants = new HashMap<String, Wants>();
        this.picksUp = new ArrayDeque<>();
        this.switches = CompanionBody.defaults(this);
        this.tasks = Tasks.forBorya(this.homeBuilding, this.homeRepair);
        this.building2 = new Building();
    }

    @Override
    public Eyes eyes() {
        return this.eyes;
    }

    public int getMaxLookYawChange() {
        return CompanionBody.rotationSpeed(this, super::getMaxLookYawChange);
    }

    @Override
    protected boolean lookEye(Vec3d whereTo, boolean work) {
        this.eyes.feet(whereTo, work);
        return true;
    }

    public boolean show3() {
        return (Boolean)this.dataTracker.get(SHOWS);
    }

    public void show2(boolean yes) {
        this.dataTracker.set(SHOWS, yes);
    }

    public boolean cramped() {
        return (Boolean)this.dataTracker.get(TIGHT);
    }

    public boolean isPushable() {
        return CompanionBody.collision(this, super::isPushable);
    }

    public boolean canHit() {
        return CompanionBody.collision(this, super::canHit);
    }

    protected void pushAway(Entity entity) {
        CompanionBody.push(this, () -> super.pushAway(entity));
    }

    public boolean inspects() {
        return (Boolean)this.dataTracker.get(LOOKS);
    }

    public void inspects2() {
        CompanionBody.inspect(this, () -> dataTracker.set(LOOKS, true));
    }

    protected BodyControl createBodyControl() {
        return new BodyControl((MobEntity)this){
            private final CompanionBody.Head control = new CompanionBody.Head();

            public void tick() {
                BoryaEntity who = BoryaEntity.this;
                control.tick(who.getX() - who.prevX, who.getZ() - who.prevZ,
                        who.getYaw(0.0F), who.bodyYaw, who.headYaw, who.getMaxHeadRotation(),
                        !who.getPassengerList().isEmpty() && who.getPassengerList().get(0) instanceof MobEntity,
                        who.inspects(), Angles::clampAngle);
                who.bodyYaw = control.body;
                who.headYaw = control.head;
            }
        };
    }

    public float huntStrength() {
        return ((Float)this.dataTracker.get(HUNT)).floatValue();
    }

    public void huntStrength(float STRENGTH) {
        CompanionBody.hunt(huntStrength(), STRENGTH, value -> dataTracker.set(HUNT, value));
    }

    @Override
    public Bubble bubble() {
        return this.bubble;
    }

    public void crouch(boolean must) {
        CompanionBody.crouch(this, must, () -> whereCrouch = getPos());
    }

    @Override
    protected boolean crouch() {
        return CompanionBody.crouching(this, whereCrouch != null, () -> getPos().squaredDistanceTo(whereCrouch));
    }

    public void ordered2(Identifier kind) {
        this.ordered2 = kind;
        this.orderedWhen = this.getEntityWorld().getTime();
    }

    public Identifier ordered2() {
        return CompanionInteraction.ordered(this, ordered2, () -> ordered2 = null);
    }

    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(OWNER, java.util.Optional.empty());
        this.dataTracker.startTracking(FACE, Eyes.began());
        this.dataTracker.startTracking(SAYS, Bubble.began());
        this.dataTracker.startTracking(VEIN, 0);
        this.dataTracker.startTracking(SCARF, -1);
        this.dataTracker.startTracking(COAT, -1);
        this.dataTracker.startTracking(BASE_SKIN, -1);
        this.dataTracker.startTracking(EAR_STYLE, EarStyle.AUTO);
        this.dataTracker.startTracking(EAR_POSE, EarStyle.IDLE);
        this.dataTracker.startTracking(VEIN_HOLD, Float.valueOf(0.0f));
        this.dataTracker.startTracking(LIE, -1);
        this.dataTracker.startTracking(SHOWS, false);
        this.dataTracker.startTracking(HUNT, Float.valueOf(0.0f));
        this.dataTracker.startTracking(LOOKS, false);
        this.dataTracker.startTracking(TIGHT, false);
        this.dataTracker.startTracking(HAND_LIGHT, ItemStack.EMPTY);
    }

    /** Synchronizes the appearance of an item held from the bag. */
    public boolean setHandLight(ItemStack light) {
        return CompanionBody.handLight(dataTracker.get(HAND_LIGHT), light, ItemStack::getItem,
                ItemStack::isEmpty, value -> dataTracker.set(HAND_LIGHT, value));
    }

    @Override
    public ItemStack getEquippedStack(EquipmentSlot slot) {
        ItemStack equipped = super.getEquippedStack(slot);
        return CompanionBody.held(slot == EquipmentSlot.OFFHAND, equipped, equipped.isEmpty(), this,
                () -> dataTracker.get(HAND_LIGHT));
    }

    @Override
    public Iterable<ItemStack> getItemsHand() {
        if (CompanionBody.showLight(this, () -> dataTracker.get(HAND_LIGHT).isEmpty())) {
            return java.util.Arrays.asList(this.getEquippedStack(EquipmentSlot.MAINHAND), this.getEquippedStack(EquipmentSlot.OFFHAND));
        }
        return super.getItemsHand();
    }

    @Override
    public void move(MovementType type, Vec3d motion) {
        super.move(type, CompanionBody.movement(motion, type == MovementType.SELF,
                motion.x, motion.y, motion.z, this::staysDry, this::entersRain, (x, z) -> {
                    Vec3d velocity = getVelocity();
                    setVelocity(x ? velocity.x : 0, velocity.y, z ? velocity.z : 0);
                }, Vec3d::new));
    }

    private boolean staysDry() {
        return CompanionBody.shelter(this, getEntityWorld().isRaining(), hasVehicle(), false,
                () -> inRain(getBlockPos(), Weather.head(this)));
    }

    private boolean entersRain(double dx, double dy, double dz) {
        return CompanionBody.crossesRain(getX(), getY(), getZ(), dx, dy, dz, (x, y, z) ->
                inRain(new BlockPos(x, y, z), new BlockPos(x, y + getHeight(), z)));
    }

    private boolean inRain(BlockPos feet, BlockPos head) {
        return this.getEntityWorld().hasRain(feet) || this.getEntityWorld().hasRain(head);
    }

    @Override
    public double getHeightOffset() {
        return CompanionBody.ridingOffset(getVehicle() instanceof BoatEntity, super::getHeightOffset);
    }

    // Vanilla repositions the rider after tick() and aligns the head with the hull.
    @Override
    public void tickRiding() {
        super.tickRiding();
        Entity vehicle = this.getVehicle();
        if (vehicle instanceof BoatEntity) {
            float yaw = vehicle.getYaw(0.0F);
            float limit = this.getMaxHeadRotation();
            this.setHeadYaw(CompanionBody.boatHead(headBeforeBoatPosition, yaw, limit));
        }
    }

    @Override
    public void tick() {
        CompanionBody.tick(this, () -> SkillClock.tick(((ServerWorld)getEntityWorld()).getServer().getOverworld()),
                this::notInOwnWorld, () -> this.removed, super::tick,
                () -> {}, () -> OtherWorld.top(getEntityWorld()),
                () -> {}, this::faultInTick, this::getHeadYaw);
    }

    boolean nearCrampedPlayer() {
        return CompanionBody.cramped(() -> Cramped.narrow(getEntityWorld(), getBlockPos()),
                () -> Cramped.underGround(getEntityWorld(), getBlockPos()),
                distance -> getEntityWorld().getClosestPlayer(getX(), getY(), getZ(), distance,
                        who2 -> allowsControl((PlayerEntity)who2) && EntityPredicates.EXCEPT_SPECTATOR.test(who2)) != null);
    }

    void syncExpressions(boolean clearLook, boolean cramped) {
        CompanionBody.expressions(this, clearLook, cramped,
                value -> dataTracker.set(LOOKS, value), value -> dataTracker.set(TIGHT, value));
    }

    void updatePoseAndLeash() {
        if (this.isLeashed()) this.detachLeash(true, true);
        if (this.getPose() == EntityPose.SLEEPING) {
            this.setHeadYaw(this.bodyYaw);
            this.prevHeadYaw = this.headYaw;
            this.pitch = 0.0F;
            this.prevPitch = 0.0F;
        }
    }

    // The legacy revive interaction completes synchronously.
    void tickRevival() {}

    private void faultInTick(RuntimeException fault) {
        if (this.age - this.faultTick > 200) {
            this.faultTick = this.age;
            McFriend.LOGGER.error("Боря: сбой в тике — пропустил тик, чтобы не уронить мир", (Throwable)fault);
        }
        if (!this.getEntityWorld().isClient) {
            this.getNavigation().stop();
        }
    }

    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_CAT_HURT;
    }

    public void takeKnockback(double strength, double x, double z) {
        CompanionVitality.unblocked(this, () -> super.takeKnockback((float)strength, x, z));
    }

    protected void playHurtSound(DamageSource damageSource) {
        CompanionVitality.unblocked(this, () -> super.playHurtSound(damageSource));
    }

    public boolean shouldSpawnSprintingParticles() {
        return CompanionVitality.dust(super.shouldSpawnSprintingParticles(), getVelocity().multiply(1.0, 0.0, 1.0).length());
    }

    public boolean canBeLeashed() {
        return false;
    }

    public boolean shieldLifts() {
        return this.isUsingItem() && this.getActiveItem().getItem() == Items.SHIELD;
    }

    @Override boolean offHandShield() { return getOffHandStack().getItem() == Items.SHIELD; }
    @Override void startOffHand() { setCurrentHand(Hand.OFF_HAND); }
    @Override void stopShieldUse() { clearActiveItem(); }

    public void setCurrentHand(Hand hand) {
        if (CompanionVitality.begin(this, () -> super.setCurrentHand(hand))) shieldWhere = FromWhere.where(BoryaEntity.class);
    }

    public void clearActiveItem() {
        if (CompanionVitality.releasing(this)) shieldWhere = FromWhere.where(BoryaEntity.class);
        super.clearActiveItem();
    }

    @Override
    protected void roadNo(BlockPos whereTo) {
        ActionLog.roadNo(this, whereTo);
    }

    public void damageShield(float amount) {
        CompanionVitality.damageShield(this, amount, activeItemStack.getItem() == Items.SHIELD, this::getActiveHand,
                (hand, wear) -> this.activeItemStack.damage(wear, this, e -> e.sendEquipmentBreakStatus((hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND))),
                () -> activeItemStack.isEmpty(), hand -> {
                    this.equipStack(hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    this.activeItemStack = ItemStack.EMPTY;
                }, () -> getEntityWorld().random.nextFloat(),
                (volume, pitch) -> playSound(SoundEvents.ITEM_SHIELD_BREAK, volume, pitch));
    }

    protected void takeShieldHit(LivingEntity attacker) {
        super.takeShieldHit(attacker);
        CompanionVitality.block(this, (attacker.getMainHandStack().getItem() instanceof net.minecraft.item.AxeItem),
                () -> this.getEntityWorld().sendEntityStatus((Entity)this, (byte)30));
    }

    void shieldSlows() {
        EntityAttributeInstance speed = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) CompanionVitality.syncPenalty(shieldLifts(), speed.getModifier(SHIELD_SLOW) != null,
                () -> speed.addTemporaryModifier(new EntityAttributeModifier(SHIELD_SLOW, "shield_slow", SHIELD_SPEED_PENALTY, EntityAttributeModifier.Operation.MULTIPLY_TOTAL)),
                () -> speed.removeModifier(SHIELD_SLOW));
    }

    public void reactToPotion(StatusEffect effect) {
        CompanionVitality.potion(this, () -> net.minecraft.util.registry.Registry.STATUS_EFFECT.getId(effect).getPath(),
                () -> ServerValues.beneficial(effect));
    }

    public boolean addStatusEffect(StatusEffectInstance effect, Entity source) {
        return super.addStatusEffect(BoryaEntity.weaker(effect));
    }

    private static StatusEffectInstance weaker(StatusEffectInstance effect) {
        StatusEffect what = effect.getEffectType();
        return CompanionVitality.weaken(effect, ServerValues.category(what) == StatusEffectType.HARMFUL,
                what.isInstant(), false, effect.getDuration(),
                ticks -> new StatusEffectInstance(what, ticks, effect.getAmplifier(), effect.isAmbient(),
                        effect.shouldShowParticles(), effect.shouldShowIcon()));
    }

    /** Реплика под вид урона; null, если на этот урон у Бори нет отдельных слов (#72). В 1.16.5 нет снежного порошка, поэтому нет и реплики про замерзание. */
    private static Identifier hurtLine(DamageSource source) {
        if (source == DamageSource.CACTUS) {
            return Lines.HURT_CACTUS;
        }
        if (source == DamageSource.HOT_FLOOR) {
            return Lines.HURT_MAGMA;
        }
        if (source == DamageSource.FALL) {
            return Lines.HURT_FALL;
        }
        if (source == DamageSource.DROWN) {
            return Lines.HURT_DROWN;
        }
        if (source == DamageSource.SWEET_BERRY_BUSH) {
            return Lines.HURT_BERRY_BUSH;
        }
        if (source == DamageSource.IN_WALL) {
            return Lines.HURT_SUFFOCATE;
        }
        return source == DamageSource.STARVE ? Lines.HURT_STARVE : null;
    }

    void sayAboutDamage(DamageSource source) {
        CompanionVitality.injury(this, hurtLine(source), kind -> Remark.say2(this, kind, null),
                source::getName, kind -> kind.getPath());
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(this)) {
            return hurtCompanion(source, amount);
        }
    }

    private boolean hurtCompanion(DamageSource source, float amount) {
        Impact hit = new Impact(source);
        amount = CompanionBehavior.beforeHit(this, hit, amount);
        boolean shield = this.shieldLifts();
        int shieldTick2 = shield ? getItemUseTime() : -1;
        boolean hold2 = this.isBlocking();
        boolean inShield = !clientWorld() && isBlocking() && !source.isUnblockable();
        float was = getHealth();
        Vec3d move2To = getVelocity();
        this.inShieldNow = inShield && amount > 0.0F;
        boolean painful;
        try {
            painful = super.damage(source, amount);
        } finally {
            this.inShieldNow = false;
        }
        CompanionBehavior.afterHit(this, hit, painful, inShield, amount, was, shield, shieldTick2, hold2,
            getVelocity().subtract(move2To).multiply(1.0, 0.0, 1.0).length());
        return painful;
    }

    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (this.eyes == null) {
            return;
        }
        this.eyes.numbers2(data);
        this.bubble.numbers2(data);
    }

    // Only undo blocks this companion actually placed. Unknown legacy positions are left alone.
    final java.util.LinkedHashMap<BlockPos, String> burrowBlocks = new java.util.LinkedHashMap<>();

    public void rememberBurrowBlock(BlockPos pos, BlockState placed) {
        CompanionInteraction.remember(burrowBlocks, pos.toImmutable(), getEntityWorld().getRegistryKey().getValue(), placed);
    }

    public boolean ownsBurrowBlock(BlockPos pos) {
        return CompanionInteraction.owns(burrowBlocks.get(pos), () -> getEntityWorld().isChunkLoaded(pos),
                () -> getEntityWorld().getRegistryKey().getValue(), () -> getEntityWorld().getBlockState(pos));
    }

    public List<BlockPos> burrowOpens() {
        return this.burrowOpens;
    }

    public void burrowOpens(List<BlockPos> what) {
        this.burrowOpens = CompanionInteraction.openings(this, what);
    }

    public List<BlockPos> burrowEntrance() {
        return this.burrowEntrance;
    }

    public void burrowEntrance(List<BlockPos> what) {
        this.burrowEntrance = List.copyOf(what);
    }

    public BlockPos waitNightsBy() {
        return this.waitNightsBy;
    }

    public void waitNightsBy(BlockPos bed) {
        this.waitNightsBy = bed;
    }

    public boolean grumbling2(Identifier kind, Set<String> exists, PlayerEntity whomDat) {
        return CompanionInteraction.grumble(() -> Remark.say2(this, kind, grumbling, exists), () -> grumblingOnPrep = whomDat);
    }

    public boolean grumblingNotLook(Identifier kind) {
        this.grumblingOnPrep = null;
        return Remark.say2(this, kind, this.grumbling, Set.of());
    }

    public PlayerEntity grumblingOnPrep() {
        return this.grumblingOnPrep;
    }

    void grumbling3() {
        CompanionInteraction.grumbling(this);
    }

    public boolean refusesHelp(PlayerEntity player) {
        return CompanionInteraction.refuses(this, player.getUuid());
    }

    public void pouts(PlayerEntity onPrep, long to) {
        CompanionInteraction.pout(this, onPrep.getUuid(), to);
    }

    public boolean poutsOnPrep(Entity who2) {
        return who2 != null && who2.getUuid().equals(CompanionInteraction.pouting(this));
    }

    public PlayerEntity poutsOnPrepWhomGen() {
        UUID id = CompanionInteraction.pouting(this);
        return id == null ? null : getEntityWorld().getPlayerByUuid(id);
    }

    public PlayerEntity pushed(long tick2) {
        return CompanionInteraction.pushed(this, tick2, getEntityWorld()::getPlayerByUuid);
    }

    void pushed2(PlayerEntity who2) {
        CompanionInteraction.push(this, who2.getUuid());
    }

    public void pushAwayFrom(Entity entity) {
        if (entity instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) entity;
            CompanionInteraction.noticePush(this, player.isSpectator(), () -> pushed2(player));
        }
        super.pushAwayFrom(entity);
    }

    public void willSayWhenYouWillCome(Identifier kind, PlayerEntity whomDat, long remembersTick2) {
        this.youWillComeKind = kind;
        this.youWillComeWhomDat = whomDat;
        this.youWillComeTo = this.getEntityWorld().getTime() + remembersTick2;
    }

    public Identifier willSayWhenYouWillCome() {
        return this.youWillComeKind;
    }

    void whenYouWillCome() {
        CompanionBehavior.whenYouWillCome(this);
    }

    public void lookForNowSay(Vec3d whereTo, Object whose) {
        this.lookOnPrep = whereTo;
        CompanionInteraction.look(this, whose);
    }

    public Vec3d lookUnderLineSpoken() {
        return CompanionInteraction.speaking(this, lookOnPrep);
    }

    public boolean answer2(Identifier kind, PlayerEntity whomDat) {
        return this.answer2(kind, whomDat, Set.of());
    }

    public boolean answer2(Identifier kind, PlayerEntity whomDat, Set<String> exists) {
        return CompanionInteraction.answer(this, sign -> Remark.say2(this, kind, sign, exists), () -> answer4 = whomDat);
    }

    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        if (CompanionBody.snap(this, () -> squaredDistanceTo(x, y, z))) {
            this.setPosition(x, y, z);
            this.prevX = this.lastRenderX = x;
            this.prevY = this.lastRenderY = y;
            this.prevZ = this.lastRenderZ = z;
        }
        super.updateTrackedPositionAndAngles(x, y, z, yaw, pitch, interpolationSteps, false);
    }

    public void youDatSounded(Lines.Phrase phrase, Object whose) {
        CompanionInteraction.sounded(this, phrase, whose, this::nearbyOwner, PlayerEntity::isSpectator, you -> youDatWho = you);
    }

    public boolean youDatNotSaw(Object whose) {
        return CompanionInteraction.notSeen(this, whose, this::nearbyOwner, PlayerEntity::isSpectator, you -> Sights.sawYouDat(this, you));
    }

    public void afterBrawl(PlayerEntity you) {
        CompanionInteraction.afterBrawl(this, you != null, () -> afterBrawlWho = you);
    }

    public boolean flowerTrash(ItemEntity e) {
        return this.throwName2.trash(e);
    }

    public Boolean judgmentGift(ItemEntity e) {
        return this.throwName2.judgment(e);
    }

    public ItemEntity throwMe() {
        return this.throwName2.nearestGift(this, s -> true);
    }

    public ItemEntity throwMe(Predicate<ItemStack> which2) {
        return this.throwName2.nearestGift(this, which2);
    }

    void lookOnPrepThrow() {
        CompanionInteraction.watchThrow(this, throwName2.look(behaviorTime()),
                (item, height, ticks) -> eyes().lookedAround2(item.getPos().add(0.0, height, 0.0), ticks));
    }

    public void giveChangeDue(PlayerEntity whomDat) {
        this.changeDueWhomDat = whomDat;
        this.changeDueIn = this.getEntityWorld().getTime();
    }

    public PlayerEntity changeDueWhomDat() {
        return this.changeDueWhomDat;
    }

    public BlockPos walled() {
        return this.walled;
    }

    public void walled(BlockPos block, UUID who2) {
        this.walled = block;
        this.walledWho = who2;
    }

    public void vein(float seconds) {
        CompanionBody.vein(this, seconds, value -> dataTracker.set(VEIN_HOLD, value), value -> dataTracker.set(VEIN, value));
    }

    public int veinNumber() {
        return (Integer)this.dataTracker.get(VEIN);
    }

    public void sleep(BlockPos pos) {
        this.inBed = true;
        try {
            super.sleep(pos);
        }
        finally {
            this.inBed = false;
        }
    }

    public void setPose(EntityPose pose) {
        super.setPose(pose);
        CompanionRest.pose(this, pose == EntityPose.SLEEPING, getSleepingPosition().isPresent(), () -> dataTracker.get(LIE),
            () -> lieDownWhereTo().getHorizontal(), value -> dataTracker.set(LIE, value));
    }

    public Direction getSleepingDirection() {
        return CompanionRest.orientation(super.getSleepingDirection(), sleepingPose(), getSleepingPosition().isPresent(),
            () -> dataTracker.get(LIE), Direction::fromHorizontal);
    }

    private Direction lieDownWhereTo() {
        Direction face = Direction.fromRotation(bodyYaw);
        return new CompanionRest<Direction, Box, VoxelShape>() {
            Box box(double x, double y, double z, double x2, double y2, double z2) {
                return new Box(x, y, z, x2, y2, z2);
            }
            int dx(Direction dir) { return dir.getOffsetX(); }
            int dz(Direction dir) { return dir.getOffsetZ(); }
            boolean free(Box body) { return getEntityWorld().isSpaceEmpty(BoryaEntity.this, body); }
            Iterable<VoxelShape> collisions(Box body) { return net.donila.friend.shim.Collisions.blockShapes(getEntityWorld(), BoryaEntity.this, body); }
            boolean empty(VoxelShape shape) { return shape.isEmpty(); }
            String name(Direction dir) { return dir.getName(); }
            void move(double x, double y, double z) { setPosition(x, y, z); }
        }.choose(getEyeHeight(EntityPose.STANDING, getDimensions(EntityPose.STANDING)), getX(), getY(), getZ(), face, face.getOpposite(), face.rotateYClockwise(), face.rotateYCounterclockwise());
    }

    static final class Impact {
        final DamageSource source;
        final boolean directed;
        final PlayerEntity player;
        final CreeperEntity creeper;

        final UUID arrow;
        final boolean explosion;
        final boolean directMagic;
        final boolean thrownMagic;

        Impact(DamageSource source) {
            arrow = source.getSource() instanceof PersistentProjectileEntity ? source.getSource().getUuid() : null;
            explosion = source.isExplosive();
            directMagic = source == DamageSource.MAGIC && source.getAttacker() == null;
            thrownMagic = source.isMagic() && (source.getSource() instanceof PotionEntity || source.getSource() instanceof AreaEffectCloudEntity);
            this.source = source;
            directed = source.getAttacker() != null || source.getSource() != null;
            player = source.getAttacker() instanceof PlayerEntity ? (PlayerEntity)source.getAttacker() : null;
            creeper = source.isExplosive() && source.getAttacker() instanceof CreeperEntity
                    ? (CreeperEntity)source.getAttacker() : null;
        }
    }

    long behaviorTime() { return this.getEntityWorld().getTime(); }
    boolean sameWorldAs(Entity other) { return this.getEntityWorld() == other.getEntityWorld(); }
    Vec3d eyePoint(Entity other) { return new Vec3d(other.getX(), other.getEyeY(), other.getZ()); }
    boolean undergroundForPath() {
        return this.getEntityWorld() instanceof ServerWorld && Where.underGround((ServerWorld)this.getEntityWorld(), this.getBlockPos());
    }
    boolean spectatorPresent() { return this.getEntityWorld().getPlayers().stream().anyMatch(PlayerEntity::isSpectator); }
    boolean deadPlayerPresent() { return this.getEntityWorld().getPlayers().stream().anyMatch(p -> !p.isAlive() && !p.isSpectator()); }
    double distanceToCompanionPlayer() {
        PlayerEntity you = this.getEntityWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), -1.0, who2 -> this.allowsControl((PlayerEntity)who2) && EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
        return you == null ? Double.MAX_VALUE : this.distanceTo(you);
    }

    void returnHit(PlayerEntity whomDat, boolean canDamage) {
        CompanionHooks.retaliate(this, canDamage, () -> {
            Gaze.eye3(this, (Entity)whomDat);
            this.swingHand(Hand.MAIN_HAND);
        }, () -> whomDat.damage(this.changeDueHit(), 1.0f), () -> {
            whomDat.takeKnockback(0.4f, this.getX() - whomDat.getX(), this.getZ() - whomDat.getZ());
            whomDat.velocityModified = true;
        });
    }

    private DamageSource changeDueHit() {
        return DamageSource.mob(this);
    }

    public boolean perished() {
        return this.perished;
    }

    public void lookFar(Vec3d whereTo, Object whose) {
        CompanionHooks.gaze(this, whose, () -> lookOnPrep = whereTo);
    }

    public boolean occludeVibrationSignals() {
        return true;
    }

    public boolean canUsePortals(boolean allowVehicles) {
        return false;
    }

    public boolean canTeleportBetween(World from, World to) {
        return OtherWorld.top(to);
    }

    @Override
    protected TeleportTarget getTeleportTarget(ServerWorld destination) {
        return CompanionTransfer.permitted(OtherWorld.top(destination), () -> destination.getRegistryKey().getValue().getPath())
            ? super.getTeleportTarget(destination) : null;
    }

    private boolean notInOwnWorld() {
        if (!serverSide() || OtherWorld.top(getEntityWorld())) return false;
        ServerWorld world3 = (ServerWorld)getEntityWorld();
        return new CompanionTransfer<BlockPos>() {
            ServerWorld top() { return world3.getServer().getOverworld(); }
            String dimension() { return world3.getRegistryKey().getValue().getPath(); }
            BlockPos spawn() { return top().getSpawnPos(); }
            BlockPos block(HomeMemory.Home home) { return new BlockPos(home.x(), home.lower(), home.z()); }
            int x(BlockPos pos) { return pos.getX(); }
            int y(BlockPos pos) { return pos.getY(); }
            int z(BlockPos pos) { return pos.getZ(); }
            boolean loaded(int x, int z) { return top().getChunkManager().getWorldChunk(x, z) != null; }
            int surface(int x, int z) { return top().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z); }
            String describe(BlockPos pos) { return net.donila.friend.platform.PositionText.format(pos); }
            void move(double x, double y, double z) { transferHome(top(), x, y, z); }
        }.recover(this);
    }

    private void transferHome(ServerWorld top, double x, double y, double z) {
        Entity moved = this.moveToWorld(top);
        if (moved != null) moved.refreshPositionAndAngles(x, y, z, getYaw(0.0F), getPitch(0.0F));
    }

    public void damageArmor(DamageSource source, float amount) {
        super.damageArmor(source, amount); // 1.16.5: damageArmor(DamageSource,float) без массива слотов
    }

    public void sendEquipmentBreakStatus(Item item, EquipmentSlot slot) {
        super.sendEquipmentBreakStatus(slot);
        CompanionHooks.broken(this, item, slot.getType() == EquipmentSlot.Type.ARMOR, slot == EquipmentSlot.MAINHAND, () -> {
            this.pickaxe.broke(this, item);
        });
    }

    private final CompanionRewards rewards = new CompanionRewards();

    void waitAnswer() { rewards.waitAnswer(this, true); }
    void pointsBorya() { CompanionRewards.points(this, true); }
    int rewardRandom(int bound) { return getRandom().nextInt(bound); }
    boolean pointsAvailable() { return FightProgress.existsOnPrepWhatSpend() || BoryaProgress.existsOnPrepWhatSpend(); }
    void recordSkillTime() { SkillClock.boryaExists((ServerWorld)getEntityWorld()); }
    java.util.List<? extends PlayerEntity> rewardPlayers() { return ((ServerWorld)getEntityWorld()).getPlayers(); }

    PlayerEntity hintPlayer(double radius) {
        return getEntityWorld().getClosestPlayer(getX(), getY(), getZ(), radius,
            entity -> entity instanceof PlayerEntity && allowsControl((PlayerEntity)entity) && EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
    }

    void hint(boolean wait2, double radius) {
        PlayerEntity recipient = hintPlayer(radius);
        if (!(recipient instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity)recipient;
        player.sendMessage((Text)(wait2 ? new TranslatableText((String)"mcfriend.wheel.waiting", (Object[])new Object[]{new TranslatableText((String)"key.mcfriend.wheel")}) : new TranslatableText((String)"mcfriend.fight.points")), true);
    }

    void rewardParticles() {
        ServerWorld world3 = (ServerWorld)getEntityWorld();
        world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
    }

    void rewardPlayer(PlayerEntity player2) {
        player2.sendMessage((Text)new TranslatableText((String)"mcfriend.borya.point"), true);
        player2.playSound(SoundEvents.BLOCK_GLASS_STEP, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player2.playSound((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 0.8f, 1.0f);
        player2.sendMessage((Text)new TranslatableText((String)"mcfriend.borya.point_chat", (Object[])new Object[]{new TranslatableText((String)"key.mcfriend.skills")}).formatted(Formatting.GREEN), false);
    }

    protected void applyDamage(DamageSource source, float amount) {
        CompanionHooks.hurt(this, source.getAttacker() instanceof PlayerEntity, () -> super.applyDamage(source, amount));
    }

    public void onDeath(DamageSource damageSource) {
        CompanionHooks.death(this, damageSource.isOutOfWorld(), () -> super.onDeath(damageSource), this::perished2);
    }

    private void perished2() {
        Text reason = this.getDamageTracker().getDeathMessage();
        BlockPos where = this.getBlockPos();
        CompanionRecovery.collapse(this, reason.getString());
        World world = this.getEntityWorld();
        if (world instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)world;
            world3.getServer().getPlayerManager().broadcastChatMessage((Text)new TranslatableText((String)"mcfriend.fell", (Object[])new Object[]{reason, where.getX(), where.getY(), where.getZ()}), MessageType.CHAT, Util.NIL_UUID);
        }
        McFriend.LOGGER.info("Боря: ЗДОРОВЬЕ КОНЧИЛОСЬ — без сознания, {} ({})", PositionText.format(where), reason.getString());
    }

    public boolean revive(PlayerEntity player) {
        boolean revived = CompanionRecovery.immediate(this, allowsControl(player), isAlive() && player.isAlive(),
            sameWorldAs(player), player.isSpectator(), player.squaredDistanceTo(this),
            player.isCreative(), player.getHealth(), player::setHealth);
        if (revived) LivingSocial.record(this, player.getUuid(), "rescue", "");
        return revived;
    }

    public void wakeUp() {
        CompanionRecovery.wake(this, () -> {}, () -> {
            super.wakeUp();
            EmotecraftModule.play(this, BoryaGesture.STRETCH);
        });
    }

    public boolean isInvulnerableTo(DamageSource damageSource) {
        return CompanionHooks.protectedFrom(this, damageSource.isOutOfWorld(), () -> super.isInvulnerableTo(damageSource));
    }

    public boolean canTakeDamage() {
        return !this.perished && super.isAlive();
    }

    public Ears ears() {
        return (Ears)this.ears.getEventListener();
    }

    public boolean isLeftHanded() {
        return false;
    }

    public void updateEventHandler(BiConsumer<EntityGameEventHandler<?>, ServerWorld> callback) {
        World world = this.getEntityWorld();
        if (world instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)world;
            callback.accept(this.ears, world3);
        }
    }

    @Override
    protected void given(PlayerEntity who, ItemStack what) {
        super.given(who, what);
        this.noteGift(what, who);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!allowsControl(player)) return ActionResult.PASS;
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(this)) {
            return interactCompanion(player, hand);
        }
    }

    private ActionResult interactCompanion(PlayerEntity player, Hand hand) {
        CompanionClick.Result result = CompanionClick.apply(this, new Click(player, hand));
        return result == CompanionClick.Result.PASS ? ActionResult.PASS : ActionResult.SUCCESS;
    }

    void gather() {
        CompanionBehavior.gather(this);
    }

    static final class Drop {
        final ItemEntity item;
        Drop(ItemEntity item) { this.item = item; }
    }

    public boolean pull(ItemEntity lying) { return CompanionHooks.pull(this, new Drop(lying)); }
    boolean wantsLifts(ItemEntity lying) { return CompanionHooks.wants(this, new Drop(lying)); }

    static boolean throwByYou(ItemEntity lying) {
        return ItemOwner.of(lying) instanceof PlayerEntity;
    }

    boolean askedTask(ItemEntity lying) { return CompanionHooks.returning(this, new Drop(lying)); }

    public void wanted(String why, Predicate<ItemEntity> what, long to) {
        this.wants.put(why, new Wants(what, to));
    }

    boolean hitNotKnocksOffRoadHome(DamageSource fromWhere) {
        return CompanionOrders.stayOnRoute(this, fromWhere.getAttacker() instanceof PlayerEntity);
    }

    @Override
    protected boolean shortFirst(BlockPos from, BlockPos where) {
        return CompanionOrders.shortcut(this, from.getX(), from.getZ(), from.getSquaredDistance(where), () -> underGround(getEntityWorld(), from));
    }

    void firewoodRefusalCheck() {
        CompanionBehavior.reconsider(this);
    }

    static final class Traveler {
        final PlayerEntity player;

        Traveler(PlayerEntity player) { this.player = player; }
        java.util.UUID id() { return player.getUuid(); }
        Vec3d position() { return player.getPos(); }

        int deaths() {
            if (!(this.player instanceof ServerPlayerEntity)) return -1;
            ServerPlayerEntity player = (ServerPlayerEntity)this.player;
            return player.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.DEATHS));
        }
    }

    Traveler traveler() {
        PlayerEntity player = nearbyOwner(-1);
        return player == null ? null : new Traveler(player);
    }

    boolean serverSide() { return this.getEntityWorld() instanceof ServerWorld; }
    BlockPos crumb() { return this.getBlockPos().toImmutable(); }
    double crumbDistance() { return this.pathCrumbs.getLast().getSquaredDistance(this.getBlockPos()); }
    net.minecraft.util.registry.RegistryKey<net.minecraft.world.World> travelDimension() { return this.getEntityWorld().getRegistryKey(); }

    static final class Gift {
        final PlayerEntity player;
        final ItemStack stack;
        Gift(PlayerEntity player, ItemStack stack) { this.player = player; this.stack = stack; }
        String name() { return stack.getName().getString(); }
        String id() { return Registry.ITEM.getId(stack.getItem()).toString(); }
    }

    void noteGift(ItemStack what, PlayerEntity from) {
        CompanionHooks.gift(this, new Gift(from, what));
    }

    @Override
    public void handleStatus(byte event) {
        if (!CompanionHooks.gesture(this, event)) super.handleStatus(event);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!OtherWorld.top(this.getEntityWorld())) {
            return;
        }
        CompanionTick.run(this);
    }

    int panelId() { return this.getEntityId(); }
    boolean dayForTasks() { return this.getEntityWorld().isDay(); }
    void endCompanionSleep() { this.wakeUp(); }

    void stayInBed() {
        this.getSleepingPosition().ifPresent(toward -> {
            this.setPosition(toward.getX() + 0.5, toward.getY() + 0.6875, toward.getZ() + 0.5);
            this.setVelocity(Vec3d.ZERO);
        });
    }

    public BlockPos behindMePlace() {
        return this.behindMePlace;
    }

    public void behindMeFromHere(BlockPos place3, long with) {
        this.behindMePlace = place3;
        this.behindMeWith = with;
    }

    @Override
    public boolean sendTo(BlockPos destination, PlayerEntity owner) {
        return CompanionOrders.begin(this, new Destination(destination, owner)) && super.sendTo(destination, owner);
    }

    static final class Destination {
        final BlockPos cell;
        final PlayerEntity owner;
        Destination(BlockPos cell, PlayerEntity owner) { this.cell = cell; this.owner = owner; }
        boolean stayDry(BoryaEntity who) { return who.staysDry(); }
        boolean raining(BoryaEntity who) {
            return who.inRain(cell, cell.add(0, Weather.head(who).getY() - who.getBlockPos().getY(), 0));
        }
    }

    public void requestTeleport(double destX, double destY, double destZ) {
        super.requestTeleport(destX, destY, destZ);
        this.holdAfterTransfer();
    }

    private void holdAfterTransfer() {
        CompanionHooks.hold(this, () -> removed, () ->
            ((ServerWorld)getEntityWorld()).getChunk(new ChunkPos(getBlockPos()).x, new ChunkPos(getBlockPos()).z));
    }

    public void aimedIn(BlockPos cell) {
        this.aimedIn = cell.toImmutable();
        this.aimedWhen = this.getEntityWorld().getTime();
    }

    public BlockPos aimedIn() {
        return this.aimedIn;
    }

    public void brokeNearby(BlockPos block) {
        this.brokeWhere = block.toImmutable();
        this.brokeWhen = this.getEntityWorld().getTime();
    }

    public BlockPos brokeWhere() {
        return this.brokeWhere;
    }

    @Override
    protected Danger angryNearby() {
        return CompanionOrders.<MobEntity, Vec3d>danger(this,
            radius -> getEntityWorld().getEntitiesByClass(MobEntity.class, getBoundingBox().expand(radius), m -> m instanceof Monster && m.isAlive()),
            getAttacker(), walkAge() - getLastAttackedTime(), m -> enemy.know(m) || m.getTarget() == this, MobEntity::getPos, Danger::new);
    }

    Set<BlockPos> yourNearby() {
        if (!serverSide()) return java.util.Collections.emptySet();
        return CompanionOrders.protectedBlocks(radius -> Placed.of((ServerWorld)getEntityWorld()).nearby(getBlockPos(), radius),
            BoryaEntity::unpackPosition, () -> ownMine().notDig());
    }

    int cobblestoneCount() { return howMany(Items.COBBLESTONE); }
    int dirtCount() { return howMany(Items.DIRT); }

    public boolean existsThanBuilding() { return CompanionOrders.available(this) > 0; }

    @Override
    protected boolean brick(ItemStack stack) {
        return CompanionOrders.brick(this, super.brick(stack), stack.getItem() == Items.COBBLESTONE, stack.getItem() == Items.DIRT);
    }

    @Override
    protected int brick2(ItemStack found) {
        return CompanionOrders.available(this, () -> super.brick2(found));
    }

    @Override
    protected void placed(BlockPos cell) {
        CompanionOrders.placed(this, () -> building2.placed(cell));
    }

    boolean inMineDig() { return !onFoot && undergroundForPath(); }

    boolean underGroundDigExists() { return CompanionOrders.undergroundTask(this); }

    boolean playerAtGoal(BlockPos goal, double radius) {
        return getEntityWorld().getClosestPlayer(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, radius,
            player -> !player.isSpectator() && player.isAlive()) != null;
    }

    @Override
    protected boolean upWithoutPickaxe(BlockPos from) {
        return CompanionBehavior.climbWithoutPick(this, from.getX(), from.getZ());
    }

    public boolean existsPickaxe() {
        return CompanionOrders.pickaxe(() -> pickaxe(getMainHandStack()), () -> pickaxe(getOffHandStack()),
            bag().size(), index -> pickaxe(bag().getStack(index)));
    }

    static boolean pickaxe(ItemStack s) {
        return CompanionOrders.usablePick(s.getItem() instanceof PickaxeItem, () -> FormerOwnerPickaxe.hid(s), () -> BoryaSack.alongStrength(s));
    }

    boolean stuck() {
        World world = this.getEntityWorld();
        Spots.Columns columns = Spots.of(world);
        double height = this.getHeight();
        return TravelState.trapped(this.getBlockPos(), new TravelState.Space<BlockPos>() {
            public boolean loaded(BlockPos pos, int x, int z) {
                return columns.loaded(pos.getX() + x, pos.getZ() + z);
            }

            public BlockPos footing(BlockPos pos, int x, int y, int z) {
                BlockPos next = new BlockPos(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
                BlockState state = world.getBlockState(next);
                return !Terrain.wet(state) && Terrain.standable(world, next, height, state) ? next : null;
            }
        });
    }

    @Override
    public void remove() {
        this.removeWithReason(RemovalReason.DISCARDED);
    }

    public void removeWithReason(RemovalReason reason) {
        CompanionHooks.cleanup(this, () -> OwnLoading.release2(this, reason), reason::shouldDestroy);
        super.remove();
        Panel.forget(panelId());
    }

    static BlockPos unpackPosition(long packed) { return BlockPos.fromLong(packed); }

    void restoreAppearance(String scarf, Integer coat, Integer skin) {
        this.dataTracker.set(SCARF, java.util.Arrays.asList(SCARVES).indexOf(scarf));
        if (coat != null) this.dataTracker.set(COAT, coat);
        if (skin != null) this.dataTracker.set(BASE_SKIN, skin);
    }

    void restoreDeath(boolean dead) {
        this.perished = dead;
    }

    void readOrders(NbtCompound nbt) {
        this.tasks.craftingOrder().load(nbt);
    }

    void writeOrders(NbtCompound nbt) {
        this.tasks.craftingOrder().save(nbt);
    }

    void readSavedLoot(NbtCompound nbt) {
        this.friendship.read(nbt);
        this.friendship.apologyUntil = nbt.getLong("FriendshipApologyUntil");
        this.friendship.forgiveHitUntil = nbt.getLong("FriendshipForgiveUntil");
    }

    void writeSavedLoot(NbtCompound nbt) {
        this.friendship.write(nbt);
        nbt.putLong("FriendshipApologyUntil", this.friendship.apologyUntil);
        nbt.putLong("FriendshipForgiveUntil", this.friendship.forgiveHitUntil);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        CompanionSave.read(this, new CompanionTag(nbt));
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        CompanionSave.write(this, new CompanionTag(nbt));
    }

    static {
        CompanionHooks.diary(false);
        HIT_NOT_KNOCKS_OFF_HOME = true;
    }

    public static enum SeeOff {
        NO,
        ASKED,
        CONDUCT;

    }

    public record PickedUp(ItemStack what, PlayerEntity offFrom, long whenName, long throwName3) {
    }

    public record Wants(Predicate<ItemEntity> what, long to) {
    }

    @Override
    public boolean isGlowing() {
        return CompanionHooks.glowing(this, super.isGlowing());
    }

    @Override
    public int getTeamColorValue() {
        return CompanionHooks.glowColor(this, 0, this::isGlowing, super::getTeamColorValue);
    }

    float veinDuration() { return this.dataTracker.get(VEIN_HOLD); }

    final class Arrival {
        final Identifier kind = youWillComeKind;
        final PlayerEntity player = youWillComeWhomDat;
    }
    Arrival arrivalMessage() { return new Arrival(); }
    void speakOnArrival() { CompanionHooks.arrival(this); }

    boolean inServerLevel() { return this.getEntityWorld() instanceof ServerWorld; }
    boolean woodRain() { return Wood.rain((ServerWorld) this.getEntityWorld(), this); }

    boolean toSurface(int x, int z) {
        ServerWorld world3 = (ServerWorld) this.getEntityWorld();
        world3.getChunk(x >> 4, z >> 4);
        BlockPos above = new BlockPos(x, world3.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return Teleport.up(this, above);
    }

    void playBlockSound() {
        this.playSound(SoundEvents.ITEM_SHIELD_BLOCK, 1.0f, 0.8f + this.getEntityWorld().random.nextFloat() * 0.4f);
    }

    static final class NearbyDrops {
        final Box box;
        Predicate<ItemEntity> filter;

        NearbyDrops(BoryaEntity who, double reach) {
            box = who.getBoundingBox().expand(reach, 0.5, reach);
        }
    }

    boolean reservedDrop(ItemEntity item) { return false; }
    boolean sleepingPose() { return getPose() == EntityPose.SLEEPING; }

    void notifyOverflow() { CompanionHooks.notifyOverflow(this); }

    final class Click {
        final PlayerEntity player;
        final ItemStack held;
        final boolean main;
        final boolean immediate = true;

        Click(PlayerEntity player, Hand hand) {
            this.player = player;
            this.held = player.getStackInHand(hand);
            this.main = hand == Hand.MAIN_HAND;
        }

        boolean sneaking() { return player.isSneaking(); }
        int scarf() { return dataTracker.get(SCARF); }
        void scarf(int value) { dataTracker.set(SCARF, value); }

        boolean recover() { return revive(player); }

        boolean gift() {
            return friendship.loot.returnTo(BoryaEntity.this, player)
                    || net.donila.friend.skills.FriendshipMind.acceptGift(BoryaEntity.this, player);
        }

        int dye() {
            return held.getItem() instanceof net.minecraft.item.DyeItem
                ? ((net.minecraft.item.DyeItem)held.getItem()).getColor().getId() : -1;
        }

        void color(int color) { CompanionHooks.dye(this, color); }
        void coat(int color) { dataTracker.set(COAT, color); }
        boolean creative() { return player.abilities.creativeMode; }
        void spendDye() { held.decrement(1); }
        void dyed() {
            ServerWorld level = (ServerWorld)getEntityWorld();
            level.sendEntityStatus(BoryaEntity.this, DYED);
            level.spawnParticles(net.minecraft.particle.ParticleTypes.POOF, getX(), getY() + 0.6, getZ(), 16, 0.35, 0.3, 0.35, 0.02);
            if (player instanceof ServerPlayerEntity) CompanionStyle.send((ServerPlayerEntity)player);
        }
    }
}
