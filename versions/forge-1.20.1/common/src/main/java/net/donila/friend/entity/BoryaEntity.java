package net.donila.friend.entity;
import net.donila.friend.platform.CompanionTag;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.module.emotecraft.EmotecraftModule;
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
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.FromWhere;
import net.donila.friend.diary.Diary;
import net.donila.friend.diary.When;
import net.donila.friend.diary.Where;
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
import net.donila.friend.skills.BranchPoints;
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
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BoryaEntity extends CompanionState implements Faced, Speaks, net.donila.friend.module.CompanionOwnership {
    public boolean allowsControl(Player player) {
        return player != null && permitsControl(player.getUUID());
    }

    private static final EntityDataAccessor<java.util.Optional<UUID>> OWNER =
        SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    @Override public java.util.Optional<UUID> ownerId() { return this.entityData.get(OWNER); }
    public void setOwnerId(UUID owner) { this.entityData.set(OWNER, java.util.Optional.of(owner)); }

    @Override
    public boolean sharedCompanion() {
        return CompanionInteraction.shared(this, () -> Companions.personal(((ServerLevel)level()).getServer()));
    }

    public Player nearbyOwner(double radius) {
        return CompanionInteraction.nearby(this, radius, () -> level().getNearestPlayer(this, radius),
                level()::getPlayerByUUID, Player::isSpectator, Player::isAlive, p -> p.distanceToSqr(this));
    }

    private static final EntityDataAccessor<CompoundTag> FACE = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.COMPOUND_TAG);
    final Eyes eyes = new Eyes(this, FACE).headOwn(false);
    private static final EntityDataAccessor<CompoundTag> SAYS = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> VEIN = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VEIN_HOLD = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIE = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHOWS = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LOOKS = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> TIGHT = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FALLEN_STATE = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Float> HUNT = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> HAND_LIGHT = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> SCARF = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BASE_SKIN = SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);

    public int coat() {
        return this.entityData.get(COAT);
    }

    public void previewCoat(int coat, int skin) {
        CompanionBody.preview(this, () -> {
            entityData.set(COAT, coat);
            entityData.set(BASE_SKIN, skin);
        });
    }

    public int baseSkin() {
        return this.entityData.get(BASE_SKIN);
    }

    void setPersonalStyle(String name, int skin) {
        CompanionBody.style(this, name, size -> getRandom().nextInt(size), value -> entityData.set(COAT, value),
                value -> setCustomName(value == null ? null : net.minecraft.network.chat.Component.literal(value)),
                () -> entityData.set(BASE_SKIN, skin));
    }

    public float dyeSpin(float partialTick) {
        return looks.spin(this.tickCount, partialTick);
    }

    public String scarf() {
        return CompanionBody.scarf(entityData.get(SCARF));
    }

    final Bubble bubble = new Bubble(this, SAYS);

    private ResourceLocation ordered2;

    private Vec3 whereCrouch;

    ChunkPos ticketWhere;

    private static final String SLOW_SHIELD_NAME = "mcfriend:shield_slow";
    private static final UUID SHIELD_SLOW = UUID.nameUUIDFromBytes(SLOW_SHIELD_NAME.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    final ArrayDeque<UUID> arrowInHim = new ArrayDeque<>();

    List<BlockPos> burrowOpens = List.of();
    List<BlockPos> burrowEntrance = List.of();

    private BlockPos waitNightsBy;

    Player grumblingOnPrep;

    private final net.donila.friend.skills.FriendshipLoot.State friendshipState = new net.donila.friend.skills.FriendshipLoot.State();

    Player changeDueWhomDat;

    ResourceLocation youWillComeKind;
    Player youWillComeWhomDat;

    Vec3 lookOnPrep;

    Player answer4;

    Player youDatWho;

    Player afterBrawlWho;

    private static final ResourceKey<DamageType> CHANGE_DUE_KIND = ResourceKey.create(Registries.DAMAGE_TYPE, McFriend.id("borya_hit"));

    BlockPos walled;

    private UUID reviving;
    private int revivalTick = -1;
    private final DynamicGameEventListener<Ears> ears = new DynamicGameEventListener(new Ears(this));

    final ArrayDeque<Vec3> youWas = new ArrayDeque<>();

    final Map<String, BoryaEntity.Wants> wants;

    public static volatile boolean HIT_NOT_KNOCKS_OFF_HOME = true;

    final ArrayDeque<BoryaEntity.PickedUp> picksUp;

    final Map<String, Boolean> switches;
    BlockPos behindMePlace;

    final Tasks tasks;

    private BlockPos aimedIn;

    private BlockPos brokeWhere;

    final Building building2;

    final ArrayDeque<BlockPos> pathCrumbs = new ArrayDeque<>();
    net.minecraft.resources.ResourceKey<Level> crumbWorld;

    public BoryaEntity(EntityType<? extends BoryaEntity> type, Level level) {
        super(new WalkerEntity.Spawn(type, level));
        this.diary
            .situation(
                () -> this.level() instanceof ServerLevel world3
                    ? new Diary.Situation(Where.word(world3, this.blockPosition()), When.word(world3, this.blockPosition()))
                    : Diary.Situation.NOT_KNOW
            );
        this.wants = new HashMap<>();
        this.picksUp = new ArrayDeque<>();
        this.switches = CompanionBody.defaults(this);
        this.tasks = Tasks.forBorya(this.homeBuilding, this.homeRepair);
        this.building2 = new Building();
    }

    @Override
    public Eyes eyes() {
        return this.eyes;
    }

    public int getHeadRotSpeed() {
        return CompanionBody.rotationSpeed(this, super::getHeadRotSpeed);
    }

    @Override
    protected boolean lookEye(Vec3 whereTo, boolean work) {
        this.eyes.feet(whereTo, work);
        return true;
    }

    public boolean show3() {
        return (Boolean)this.entityData.get(SHOWS);
    }

    public void show2(boolean yes) {
        this.entityData.set(SHOWS, yes);
    }

    public boolean cramped() {
        return (Boolean)this.entityData.get(TIGHT);
    }

    public boolean isPushable() {
        return CompanionBody.collision(this, super::isPushable);
    }

    public boolean isPickable() {
        return CompanionBody.collision(this, super::isPickable);
    }

    protected void doPush(Entity entity) {
        CompanionBody.push(this, () -> super.doPush(entity));
    }

    public boolean inspects() {
        return (Boolean)this.entityData.get(LOOKS);
    }

    public void inspects2() {
        CompanionBody.inspect(this, () -> entityData.set(LOOKS, true));
    }

    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            private final CompanionBody.Head control = new CompanionBody.Head();

            public void clientTick() {
                BoryaEntity who = BoryaEntity.this;
                control.tick(who.getX() - who.xo, who.getZ() - who.zo,
                        who.getYRot(), who.yBodyRot, who.yHeadRot, who.getMaxHeadYRot(),
                        who.getFirstPassenger() instanceof Mob,
                        who.inspects(), Mth::rotateIfNecessary);
                who.yBodyRot = control.body;
                who.yHeadRot = control.head;
            }
        };
    }

    public float huntStrength() {
        return (Float)this.entityData.get(HUNT);
    }

    public void huntStrength(float STRENGTH) {
        CompanionBody.hunt(huntStrength(), STRENGTH, value -> entityData.set(HUNT, value));
    }

    @Override
    public Bubble bubble() {
        return this.bubble;
    }

    public void crouch(boolean must) {
        CompanionBody.crouch(this, must, () -> whereCrouch = position());
    }

    @Override
    protected boolean crouch() {
        return CompanionBody.crouching(this, whereCrouch != null, () -> position().distanceToSqr(whereCrouch));
    }

    public void ordered2(ResourceLocation kind) {
        this.ordered2 = kind;
        this.orderedWhen = this.level().getGameTime();
    }

    public ResourceLocation ordered2() {
        return CompanionInteraction.ordered(this, ordered2, () -> ordered2 = null);
    }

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

    /** Synchronizes the appearance of an item held from the bag. */
    public boolean setHandLight(ItemStack light) {
        return CompanionBody.handLight(entityData.get(HAND_LIGHT), light, ItemStack::getItem,
                ItemStack::isEmpty, value -> entityData.set(HAND_LIGHT, value));
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        ItemStack equipped = super.getItemBySlot(slot);
        return CompanionBody.held(slot == EquipmentSlot.OFFHAND, equipped, equipped.isEmpty(), this,
                () -> entityData.get(HAND_LIGHT));
    }

    @Override
    public Iterable<ItemStack> getHandSlots() {
        if (CompanionBody.showLight(this, () -> entityData.get(HAND_LIGHT).isEmpty())) {
            return java.util.Arrays.asList(this.getItemBySlot(EquipmentSlot.MAINHAND), this.getItemBySlot(EquipmentSlot.OFFHAND));
        }
        return super.getHandSlots();
    }

    @Override
    public void move(MoverType type, Vec3 motion) {
        super.move(type, CompanionBody.movement(motion, type == MoverType.SELF,
                motion.x, motion.y, motion.z, this::staysDry, this::entersRain, (x, z) -> {
                    Vec3 velocity = getDeltaMovement();
                    setDeltaMovement(x ? velocity.x : 0, velocity.y, z ? velocity.z : 0);
                }, Vec3::new));
    }

    // Ведя игрока домой, он идёт и под дождь: игрок шагает следом, а дождь кончится нескоро.
    private boolean staysDry() {
        return CompanionBody.shelter(this, level().isRaining(), isPassenger(), true,
                () -> inRain(blockPosition(), Weather.head(this)));
    }

    private boolean entersRain(double dx, double dy, double dz) {
        return CompanionBody.crossesRain(getX(), getY(), getZ(), dx, dy, dz, (x, y, z) ->
                inRain(BlockPos.containing(x, y, z), BlockPos.containing(x, y + getBbHeight(), z)));
    }

    private boolean inRain(BlockPos feet, BlockPos head) {
        return this.level().isRainingAt(feet) || this.level().isRainingAt(head);
    }

    @Override
    public double getMyRidingOffset() {
        return this.getVehicle() instanceof Boat ? -0.35 : super.getMyRidingOffset();
    }

    // Vanilla repositions the rider after tick() and aligns the head with the hull.
    @Override
    public void rideTick() {
        super.rideTick();
        if (this.getVehicle() instanceof Boat boat) {
            float yaw = boat.getYRot();
            float limit = this.getMaxHeadYRot();
            this.setYHeadRot(CompanionBody.boatHead(headBeforeBoatPosition, yaw, limit));
        }
    }

    @Override
    public void tick() {
        CompanionBody.tick(this, () -> SkillClock.tick(((ServerLevel)level()).getServer().overworld()),
                this::notInOwnWorld, this::isRemoved, super::tick,
                this::noticeBreakage, () -> OtherWorld.top(level()),
                () -> net.donila.friend.skills.FriendshipMind.tick(this), null, this::getYHeadRot);
    }

    boolean nearCrampedPlayer() {
        return CompanionBody.cramped(() -> Cramped.narrow(level(), blockPosition()),
                () -> Cramped.underGround(level(), blockPosition()),
                distance -> level().getNearestPlayer(getX(), getY(), getZ(), distance,
                        who2 -> allowsControl((Player)who2) && EntitySelector.NO_SPECTATORS.test(who2)) != null);
    }

    void syncExpressions(boolean clearLook, boolean cramped) {
        CompanionBody.expressions(this, clearLook, cramped,
                value -> entityData.set(LOOKS, value), value -> entityData.set(TIGHT, value));
    }

    void updatePoseAndLeash() {
        if (this.isLeashed()) this.dropLeash(true, true);
        if (this.hasPose(Pose.SLEEPING)) {
            this.setYHeadRot(this.yBodyRot);
            this.yHeadRotO = this.yHeadRot;
            this.setXRot(0.0F);
            this.xRotO = 0.0F;
        }
    }

    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAT_HURT;
    }

    public void knockback(double strength, double x, double z) {
        CompanionVitality.unblocked(this, () -> super.knockback(strength, x, z));
    }

    protected void playHurtSound(DamageSource damageSource) {
        CompanionVitality.unblocked(this, () -> super.playHurtSound(damageSource));
    }

    public boolean canSpawnSprintParticle() {
        return CompanionVitality.dust(super.canSpawnSprintParticle(), getDeltaMovement().horizontalDistance());
    }

    public boolean canBeLeashed() {
        return false;
    }

    public boolean shieldLifts() {
        return this.isUsingItem() && this.getUseItem().is(Items.SHIELD);
    }

    @Override boolean offHandShield() { return getOffhandItem().is(Items.SHIELD); }
    @Override void startOffHand() { startUsingItem(InteractionHand.OFF_HAND); }
    @Override void stopShieldUse() { stopUsingItem(); }

    public void startUsingItem(InteractionHand hand) {
        if (CompanionVitality.begin(this, () -> super.startUsingItem(hand))) shieldWhere = FromWhere.where(BoryaEntity.class);
    }

    public void stopUsingItem() {
        if (CompanionVitality.releasing(this)) shieldWhere = FromWhere.where(BoryaEntity.class);
        super.stopUsingItem();
    }

    @Override
    protected void roadNo(BlockPos whereTo) {
        ActionLog.roadNo(this, whereTo);
    }

    public void hurtCurrentlyUsedShield(float amount) {
        CompanionVitality.damageShield(this, amount, useItem.is(Items.SHIELD), this::getUsedItemHand,
                (hand, wear) -> this.useItem.hurtAndBreak(wear, this, e -> {}),
                () -> useItem.isEmpty(), hand -> {
                    this.setItemSlot(hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    this.useItem = ItemStack.EMPTY;
                }, () -> level().random.nextFloat(),
                (volume, pitch) -> playSound(SoundEvents.SHIELD_BREAK, volume, pitch));
    }

    protected void blockUsingShield(LivingEntity attacker) {
        super.blockUsingShield(attacker);
        CompanionVitality.block(this, attacker.canDisableShield(),
                () -> this.level().broadcastEntityEvent(this, (byte)30));
    }

    void shieldSlows() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier slowly = new AttributeModifier(SHIELD_SLOW, SLOW_SHIELD_NAME, SHIELD_SPEED_PENALTY, Operation.MULTIPLY_TOTAL);
        if (speed != null) CompanionVitality.syncPenalty(shieldLifts(), speed.hasModifier(slowly),
                () -> speed.addTransientModifier(slowly),
                () -> speed.removeModifier(SHIELD_SLOW));
    }

    public void reactToPotion(MobEffect effect) {
        CompanionVitality.potion(this, () -> net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effect).getPath(),
                () -> effect.isBeneficial());
    }

    public boolean addEffect(MobEffectInstance effect, Entity source) {
        return super.addEffect(weaker(effect), source);
    }

    private static MobEffectInstance weaker(MobEffectInstance effect) {
        MobEffect what = effect.getEffect();
        return CompanionVitality.weaken(effect, what.getCategory() == MobEffectCategory.HARMFUL,
                what.isInstantenous(), effect.isInfiniteDuration(), effect.getDuration(),
                ticks -> new MobEffectInstance(what, ticks, effect.getAmplifier(), effect.isAmbient(),
                        effect.isVisible(), effect.showIcon()));
    }

    /** Реплика под вид урона; null, если на этот урон у Бори нет отдельных слов (#72). */
    private static ResourceLocation hurtLine(DamageSource source) {
        if (source.is(DamageTypes.CACTUS)) {
            return Lines.HURT_CACTUS;
        }

        if (source.is(DamageTypes.HOT_FLOOR)) {
            return Lines.HURT_MAGMA;
        }

        if (source.is(DamageTypes.FALL)) {
            return Lines.HURT_FALL;
        }

        if (source.is(DamageTypes.DROWN)) {
            return Lines.HURT_DROWN;
        }

        if (source.is(DamageTypes.FREEZE)) {
            return Lines.HURT_FREEZE;
        }

        if (source.is(DamageTypes.SWEET_BERRY_BUSH)) {
            return Lines.HURT_BERRY_BUSH;
        }

        if (source.is(DamageTypes.IN_WALL)) {
            return Lines.HURT_SUFFOCATE;
        }

        return source.is(DamageTypes.STARVE) ? Lines.HURT_STARVE : null;
    }

    void sayAboutDamage(DamageSource source) {
        CompanionVitality.injury(this, hurtLine(source), kind -> Remark.say2(this, kind, null),
                source::getMsgId, kind -> kind.getPath());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(this)) {
            return hurtCompanion(source, amount);
        }
    }

    private boolean hurtCompanion(DamageSource source, float amount) {
        Impact hit = new Impact(source);
        amount = CompanionBehavior.beforeHit(this, hit, amount);
        boolean shield = this.shieldLifts();
        int shieldTick2 = shield ? getTicksUsingItem() : -1;
        boolean hold2 = this.isBlocking();
        boolean inShield = !this.level().isClientSide && this.isDamageSourceBlocked(source);
        float was = getHealth();
        Vec3 move2To = this.getDeltaMovement();
        this.inShieldNow = inShield && amount > 0.0F;
        boolean painful;
        try {
            painful = super.hurt(source, amount);
        } finally {
            this.inShieldNow = false;
        }
        CompanionBehavior.afterHit(this, hit, painful, inShield, amount, was, shield, shieldTick2, hold2,
            getDeltaMovement().subtract(move2To).horizontalDistance());
        return painful;
    }

    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (this.eyes != null) {
            this.eyes.numbers2(data);
            this.bubble.numbers2(data);
        }
    }

    public void onSyncedDataUpdated(List<DataValue<?>> entries) {
        super.onSyncedDataUpdated(entries);
        if (this.eyes != null) {
            this.eyes.numbers(entries);
            this.bubble.numbers(entries);
        }
    }

    // Only undo blocks this companion actually placed. Unknown legacy positions are left alone.
    final java.util.LinkedHashMap<BlockPos, String> burrowBlocks = new java.util.LinkedHashMap<>();

    public void rememberBurrowBlock(BlockPos pos, BlockState placed) {
        CompanionInteraction.remember(burrowBlocks, pos.immutable(), level().dimension().location(), placed);
    }

    public boolean ownsBurrowBlock(BlockPos pos) {
        return CompanionInteraction.owns(burrowBlocks.get(pos), () -> level().hasChunkAt(pos),
                () -> level().dimension().location(), () -> level().getBlockState(pos));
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

    public boolean grumbling2(ResourceLocation kind, Set<String> exists, Player whomDat) {
        return CompanionInteraction.grumble(() -> Remark.say2(this, kind, grumbling, exists), () -> grumblingOnPrep = whomDat);
    }

    public boolean grumblingNotLook(ResourceLocation kind) {
        this.grumblingOnPrep = null;
        return Remark.say2(this, kind, this.grumbling, Set.of());
    }

    public Player grumblingOnPrep() {
        return this.grumblingOnPrep;
    }

    void grumbling3() {
        CompanionInteraction.grumbling(this);
    }

    public net.donila.friend.skills.FriendshipLoot.State friendshipState() {
        return this.friendshipState;
    }

    public net.donila.friend.module.PlayerHits playerHits() {
        return this.playerHits;
    }

    public boolean refusesHelp(Player player) {
        return CompanionInteraction.refuses(this, player.getUUID());
    }

    public void pouts(Player onPrep, long to) {
        CompanionInteraction.pout(this, onPrep.getUUID(), to);
    }

    public boolean poutsOnPrep(Entity who2) {
        return who2 != null && who2.getUUID().equals(CompanionInteraction.pouting(this));
    }

    public Player poutsOnPrepWhomGen() {
        UUID id = CompanionInteraction.pouting(this);
        return id == null ? null : level().getPlayerByUUID(id);
    }

    public Player pushed(long tick2) {
        return CompanionInteraction.pushed(this, tick2, level()::getPlayerByUUID);
    }

    void pushed2(Player who2) {
        CompanionInteraction.push(this, who2.getUUID());
    }

    public void push(Entity entity) {
        if (entity instanceof Player) {
            Player player = (Player) entity;
            CompanionInteraction.noticePush(this, player.isSpectator(), () -> pushed2(player));
        }
        super.push(entity);
    }

    public void willSayWhenYouWillCome(ResourceLocation kind, Player whomDat, long remembersTick2) {
        this.youWillComeKind = kind;
        this.youWillComeWhomDat = whomDat;
        this.youWillComeTo = this.level().getGameTime() + remembersTick2;
    }

    public ResourceLocation willSayWhenYouWillCome() {
        return this.youWillComeKind;
    }

    void whenYouWillCome() {
        CompanionBehavior.whenYouWillCome(this);
    }

    public void lookForNowSay(Vec3 whereTo, Object whose) {
        this.lookOnPrep = whereTo;
        CompanionInteraction.look(this, whose);
    }

    public Vec3 lookUnderLineSpoken() {
        return CompanionInteraction.speaking(this, lookOnPrep);
    }

    public boolean answer2(ResourceLocation kind, Player whomDat) {
        return this.answer2(kind, whomDat, Set.of());
    }

    public boolean answer2(ResourceLocation kind, Player whomDat, Set<String> exists) {
        return CompanionInteraction.answer(this, sign -> Remark.say2(this, kind, sign, exists), () -> answer4 = whomDat);
    }

    public void lerpTo(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        if (CompanionBody.snap(this, () -> distanceToSqr(x, y, z))) {
            this.setPos(x, y, z);
            this.xo = this.xOld = x;
            this.yo = this.yOld = y;
            this.zo = this.zOld = z;
        }

        super.lerpTo(x, y, z, yaw, pitch, interpolationSteps, false);
    }

    public void youDatSounded(Lines.Phrase phrase, Object whose) {
        CompanionInteraction.sounded(this, phrase, whose, this::nearbyOwner, Player::isSpectator, you -> youDatWho = you);
    }

    public boolean youDatNotSaw(Object whose) {
        return CompanionInteraction.notSeen(this, whose, this::nearbyOwner, Player::isSpectator, you -> Sights.sawYouDat(this, you));
    }

    public void afterBrawl(Player you) {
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
                (item, height, ticks) -> eyes().lookedAround2(item.position().add(0.0, height, 0.0), ticks));
    }

    public void giveChangeDue(Player whomDat) {
        this.changeDueWhomDat = whomDat;
        this.changeDueIn = this.level().getGameTime();
    }

    public Player changeDueWhomDat() {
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
        CompanionBody.vein(this, seconds, value -> entityData.set(VEIN_HOLD, value), value -> entityData.set(VEIN, value));
    }

    public int veinNumber() {
        return (Integer)this.entityData.get(VEIN);
    }

    public void startSleeping(BlockPos pos) {
        this.inBed = true;

        try {
            super.startSleeping(pos);
        } finally {
            this.inBed = false;
        }
    }

    public void setPose(Pose pose) {
        super.setPose(pose);
        CompanionRest.pose(this, pose == Pose.SLEEPING, getSleepingPos().isPresent(), () -> entityData.get(LIE),
            () -> lieDownWhereTo().get2DDataValue(), value -> entityData.set(LIE, value));
    }

    public Direction getBedOrientation() {
        return CompanionRest.orientation(super.getBedOrientation(), sleepingPose(), getSleepingPos().isPresent(),
            () -> entityData.get(LIE), Direction::from2DDataValue);
    }

    private Direction lieDownWhereTo() {
        Direction face = Direction.fromYRot(yBodyRot);
        return new CompanionRest<Direction, AABB, VoxelShape>() {
            AABB box(double x, double y, double z, double x2, double y2, double z2) {
                return new AABB(x, y, z, x2, y2, z2);
            }
            int dx(Direction dir) { return dir.getStepX(); }
            int dz(Direction dir) { return dir.getStepZ(); }
            boolean free(AABB body) { return level().noCollision(BoryaEntity.this, body); }
            Iterable<VoxelShape> collisions(AABB body) { return level().getBlockCollisions(BoryaEntity.this, body); }
            boolean empty(VoxelShape shape) { return shape.isEmpty(); }
            String name(Direction dir) { return dir.getName(); }
            void move(double x, double y, double z) { setPos(x, y, z); }
        }.choose(getEyeHeight(Pose.STANDING), getX(), getY(), getZ(), face, face.getOpposite(), face.getClockWise(), face.getCounterClockWise());
    }

    static final class Impact {
        final DamageSource source;
        final boolean directed;
        final Player player;
        final Creeper creeper;

        final UUID arrow;
        final boolean explosion;
        final boolean directMagic;
        final boolean thrownMagic;

        Impact(DamageSource source) {
            arrow = source.getDirectEntity() instanceof AbstractArrow ? source.getDirectEntity().getUUID() : null;
            explosion = source.is(DamageTypeTags.IS_EXPLOSION);
            directMagic = source.is(DamageTypes.MAGIC) && source.getEntity() == null;
            thrownMagic = source.is(DamageTypes.INDIRECT_MAGIC) && (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud);
            this.source = source;
            directed = source.getEntity() != null || source.getDirectEntity() != null;
            player = source.getEntity() instanceof Player ? (Player)source.getEntity() : null;
            creeper = source.is(DamageTypeTags.IS_EXPLOSION) && source.getEntity() instanceof Creeper
                    ? (Creeper)source.getEntity() : null;
        }
    }

    long behaviorTime() { return this.level().getGameTime(); }
    boolean sameWorldAs(Entity other) { return this.level() == other.level(); }
    Vec3 eyePoint(Entity other) { return other.getEyePosition(); }
    boolean undergroundForPath() {
        return this.level() instanceof ServerLevel && Where.underGround((ServerLevel)this.level(), this.blockPosition());
    }
    boolean spectatorPresent() { return this.level().players().stream().anyMatch(Player::isSpectator); }
    boolean deadPlayerPresent() { return this.level().players().stream().anyMatch(p -> !p.isAlive() && !p.isSpectator()); }
    double distanceToCompanionPlayer() {
        Player you = this.level()
            .getNearestPlayer(this.getX(), this.getY(), this.getZ(), -1.0, who2 -> this.allowsControl((Player)who2) && EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive());
        return you == null ? Double.MAX_VALUE : this.distanceTo(you);
    }

    void returnHit(Player whomDat, boolean canDamage) {
        CompanionHooks.retaliate(this, canDamage, () -> {
            Gaze.eye3(this, whomDat);
            this.swing(InteractionHand.MAIN_HAND);
        }, () -> whomDat.hurt(this.changeDueHit(), 1.0F), () -> {
            whomDat.knockback(0.4, this.getX() - whomDat.getX(), this.getZ() - whomDat.getZ());
            whomDat.hurtMarked = true;
        });
    }

    private DamageSource changeDueHit() {
        return this.level()
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolder(CHANGE_DUE_KIND)
            .map(kind -> new DamageSource(kind, this))
            .orElseGet(() -> this.damageSources().mobAttack(this));
    }

    public boolean perished() {
        return this.entityData.get(FALLEN_STATE);
    }

    public void lookFar(Vec3 whereTo, Object whose) {
        CompanionHooks.gaze(this, whose, () -> lookOnPrep = whereTo);
    }

    public boolean dampensVibrations() {
        return true;
    }

    public boolean canUsePortal(boolean allowVehicles) {
        return false;
    }

    public boolean canChangeDimensions() {
        return true;
    }

    public Entity changeDimension(ServerLevel newName) {
        return CompanionTransfer.permitted(OtherWorld.top(newName), () -> newName.dimension().location().getPath())
            ? super.changeDimension(newName) : null;
    }

    private boolean notInOwnWorld() {
        if (!serverSide() || OtherWorld.top(level())) return false;
        ServerLevel world3 = (ServerLevel)level();
        return new CompanionTransfer<BlockPos>() {
            ServerLevel top() { return world3.getServer().overworld(); }
            String dimension() { return world3.dimension().location().getPath(); }
            BlockPos spawn() { return top().getSharedSpawnPos(); }
            BlockPos block(HomeMemory.Home home) { return BlockPos.containing(home.x(), home.lower(), home.z()); }
            int x(BlockPos pos) { return pos.getX(); }
            int y(BlockPos pos) { return pos.getY(); }
            int z(BlockPos pos) { return pos.getZ(); }
            boolean loaded(int x, int z) { return top().getChunkSource().getChunkNow(x, z) != null; }
            int surface(int x, int z) { return top().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z); }
            String describe(BlockPos pos) { return net.donila.friend.platform.PositionText.format(pos); }
            void move(double x, double y, double z) { transferHome(top(), x, y, z); }
        }.recover(this);
    }

    private void transferHome(ServerLevel top, double x, double y, double z) {
        Platform.get().moveToDimension(this, top, new Vec3(x, y, z), getYRot(), getXRot());
    }

    public void hurtArmor(DamageSource source, float amount) {
        super.hurtArmor(source, amount);
    }

    /**
     * Reaction to a piece of equipment that just broke.
     *
     * <p>1.21 tells the entity about a broken equipped item; 1.20.1 has no such hook, so the
     * break is noticed by comparing the equipment between two ticks (see {@link #noticeBreakage}).
     */
    public void broken(Item item, EquipmentSlot slot) {
        CompanionHooks.broken(this, item, slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR, slot == EquipmentSlot.MAINHAND, () -> {
            this.pickaxe.broke(this, item);
        });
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
    private void noticeBreakage() {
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

    private final CompanionRewards rewards = new CompanionRewards();

    void waitAnswer() { rewards.waitAnswer(this, false); }
    void pointsBorya() { CompanionRewards.points(this, false); }
    int rewardRandom(int bound) { return this.random.nextInt(bound); }
    boolean pointsAvailable() { return BranchPoints.spendableTotal() != 0; }
    void recordSkillTime() { SkillClock.boryaExists((ServerLevel)level()); }
    java.util.List<? extends Player> rewardPlayers() { return ((ServerLevel)level()).players(); }

    Player hintPlayer(double radius) {
        return level().getNearestPlayer(getX(), getY(), getZ(), radius,
            entity -> entity instanceof Player && allowsControl((Player)entity) && EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
    }

    void hint(boolean wait2, double radius) {
        Player recipient = hintPlayer(radius);
        if (!(recipient instanceof ServerPlayer)) return;
        ServerPlayer player = (ServerPlayer)recipient;
        player.displayClientMessage(
            Component.translatable("mcfriend.wheel.waiting", new Object[]{Component.keybind("key.mcfriend.wheel")}),
            true
        );
    }

    void rewardParticles() {
        ServerLevel world3 = (ServerLevel)level();
        world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
    }

    void rewardPlayer(Player player) {
        player.displayClientMessage(Component.translatable("mcfriend.borya.point"), true);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(
            Component.translatable("mcfriend.borya.point_chat", new Object[]{Component.keybind("key.mcfriend.skills")})
                .withStyle(ChatFormatting.GREEN),
            false
        );
    }

    protected void actuallyHurt(DamageSource source, float amount) {
        CompanionHooks.hurt(this, source.getEntity() instanceof Player, () -> super.actuallyHurt(source, amount));
    }

    public void die(DamageSource damageSource) {
        CompanionHooks.death(this, damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY), () -> super.die(damageSource), this::perished2);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.tasks.craftingOrder().dropOnDeath(this);
    }

    private void perished2() {
        Component reason = this.getCombatTracker().getDeathMessage();
        BlockPos where = this.blockPosition();
        CompanionRecovery.collapse(this, reason.getString());
        if (this.level() instanceof ServerLevel world3) {
            world3.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("mcfriend.fell", new Object[]{reason, where.getX(), where.getY(), where.getZ()}), false);
        }

        McFriend.LOGGER.info("Боря: ЗДОРОВЬЕ КОНЧИЛОСЬ — без сознания, {} ({})", where.toShortString(), reason.getString());
    }

    public void wakeUp() {
        CompanionRecovery.wake(this, () -> rescueProgress(null, -1), () -> {});
    }

    public String revivalUnavailable(Player player) {
        return TimedRescue.unavailable(this, player, "Подойди к нему", "Нужно больше 1 сердца");
    }

    public boolean startRevival(Player player) { return TimedRescue.begin(this, player, revivalTick); }

    void tickRevival() { TimedRescue.tick(this, reviving, revivalTick); }

    void rescueProgress(UUID player, int tick) {
        reviving = player;
        revivalTick = tick;
    }

    DustParticleOptions rescueDust() {
        return new DustParticleOptions(new Vector3f(0.95F, 0.1F, 0.15F), 1.35F);
    }

    void rescueDamage(ServerLevel world3, Player who2) {
        who2.hurt(world3.damageSources().magic(), 0.01F);
    }

    public boolean isInvulnerableTo(DamageSource damageSource) {
        return CompanionHooks.protectedFrom(this, damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY), () -> super.isInvulnerableTo(damageSource));
    }

    public boolean canBeSeenAsEnemy() {
        return !this.perished() && super.canBeSeenAsEnemy();
    }

    public Ears ears() {
        return (Ears)this.ears.getListener();
    }

    public boolean isLeftHanded() {
        return false;
    }

    public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> callback) {
        if (this.level() instanceof ServerLevel world3) {
            callback.accept(this.ears, world3);
        }
    }

    @Override
    protected void given(Player who, ItemStack what) {
        super.given(who, what);
        this.noteGift(what, who);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!allowsControl(player)) return InteractionResult.PASS;
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(this)) {
            return interactCompanion(player, hand);
        }
    }

    private InteractionResult interactCompanion(Player player, InteractionHand hand) {
        CompanionClick.Result result = CompanionClick.apply(this, new Click(player, hand));
        if (result == CompanionClick.Result.CONSUME) return InteractionResult.CONSUME;
        if (result == CompanionClick.Result.PASS) return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(this.level().isClientSide);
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
        return lying.getOwner() instanceof Player;
    }

    boolean askedTask(ItemEntity lying) { return CompanionHooks.returning(this, new Drop(lying)); }

    public void wanted(String why, Predicate<ItemEntity> what, long to) {
        this.wants.put(why, new BoryaEntity.Wants(what, to));
    }

    boolean hitNotKnocksOffRoadHome(DamageSource fromWhere) {
        return CompanionOrders.stayOnRoute(this, fromWhere.getEntity() instanceof Player);
    }

    @Override
    protected boolean shortFirst(BlockPos from, BlockPos where) {
        return CompanionOrders.shortcut(this, from.getX(), from.getZ(), from.distSqr(where), () -> underGround(level(), from));
    }

    void firewoodRefusalCheck() {
        CompanionBehavior.reconsider(this);
    }

    static final class Traveler {
        final Player player;

        Traveler(Player player) { this.player = player; }
        java.util.UUID id() { return player.getUUID(); }
        Vec3 position() { return player.position(); }

        int deaths() {
            if (!(this.player instanceof ServerPlayer)) return -1;
            ServerPlayer player = (ServerPlayer)this.player;
            return player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
        }
    }

    Traveler traveler() {
        Player player = nearbyOwner(-1);
        return player == null ? null : new Traveler(player);
    }

    boolean serverSide() { return this.level() instanceof ServerLevel; }
    BlockPos crumb() { return this.blockPosition().immutable(); }
    double crumbDistance() { return this.pathCrumbs.getLast().distSqr(this.blockPosition()); }
    net.minecraft.resources.ResourceKey<Level> travelDimension() { return this.level().dimension(); }

    static final class Gift {
        final Player player;
        final ItemStack stack;
        Gift(Player player, ItemStack stack) { this.player = player; this.stack = stack; }
        String name() { return stack.getHoverName().getString(); }
        String id() { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }
    }

    void noteGift(ItemStack what, Player from) {
        CompanionHooks.gift(this, new Gift(from, what));
    }

    @Override
    public void stopSleeping() {
        boolean wasSleeping = this.isSleeping();
        super.stopSleeping();
        if (wasSleeping && !this.isSleeping()) EmotecraftModule.play(this, BoryaGesture.STRETCH);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (!CompanionHooks.gesture(this, event)) super.handleEntityEvent(event);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!OtherWorld.top(this.level())) {
            return;
        }

        CompanionTick.run(this);
    }

    int panelId() { return this.getId(); }
    boolean dayForTasks() { return this.level().isDay(); }
    void endCompanionSleep() { this.stopSleeping(); }

    void stayInBed() {
        this.getSleepingPos().ifPresent(toward -> {
            this.setPos(toward.getX() + 0.5, toward.getY() + 0.6875, toward.getZ() + 0.5);
            this.setDeltaMovement(Vec3.ZERO);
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
    public boolean sendTo(BlockPos destination, Player owner) {
        return CompanionOrders.begin(this, new Destination(destination, owner)) && super.sendTo(destination, owner);
    }

    static final class Destination {
        final BlockPos cell;
        final Player owner;
        Destination(BlockPos cell, Player owner) { this.cell = cell; this.owner = owner; }
        boolean stayDry(BoryaEntity who) { return who.staysDry(); }
        boolean raining(BoryaEntity who) {
            return who.inRain(cell, cell.offset(0, Weather.head(who).getY() - who.blockPosition().getY(), 0));
        }
    }

    public void teleportTo(double destX, double destY, double destZ) {
        super.teleportTo(destX, destY, destZ);
        this.holdAfterTransfer();
    }

    public boolean teleportTo(ServerLevel world, double destX, double destY, double destZ, Set<RelativeMovement> flags, float yaw, float pitch) {
        boolean cameOut = super.teleportTo(world, destX, destY, destZ, flags, yaw, pitch);
        this.holdAfterTransfer();
        return cameOut;
    }

    private void holdAfterTransfer() {
        CompanionHooks.hold(this, () -> isRemoved(), () ->
            ((ServerLevel)level()).getChunk(chunkPosition().x, chunkPosition().z));
    }

    public void aimedIn(BlockPos cell) {
        this.aimedIn = cell.immutable();
        this.aimedWhen = this.level().getGameTime();
    }

    public BlockPos aimedIn() {
        return this.aimedIn;
    }

    public void brokeNearby(BlockPos block) {
        this.brokeWhere = block.immutable();
        this.brokeWhen = this.level().getGameTime();
    }

    public BlockPos brokeWhere() {
        return this.brokeWhere;
    }

    @Override
    protected Danger angryNearby() {
        return CompanionOrders.<Mob, Vec3>danger(this,
            radius -> level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(radius), m -> m instanceof Enemy && m.isAlive()),
            getLastHurtByMob(), walkAge() - getLastHurtByMobTimestamp(), m -> enemy.know(m) || m.getTarget() == this, Mob::position, Danger::new);
    }

    Set<BlockPos> yourNearby() {
        if (!serverSide()) return java.util.Collections.emptySet();
        return CompanionOrders.protectedBlocks(radius -> Placed.of((ServerLevel)level()).nearby(blockPosition(), radius),
            BoryaEntity::unpackPosition, () -> ownMine().notDig());
    }

    int cobblestoneCount() { return howMany(Items.COBBLESTONE); }
    int dirtCount() { return howMany(Items.DIRT); }

    public boolean existsThanBuilding() { return CompanionOrders.available(this) > 0; }

    @Override
    protected boolean brick(ItemStack stack) {
        return CompanionOrders.brick(this, super.brick(stack), stack.is(Items.COBBLESTONE), stack.is(Items.DIRT));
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
        return level().getNearestPlayer(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, radius,
            player -> !player.isSpectator() && player.isAlive()) != null;
    }

    public void leadHome(Player player) {
        CompanionInteraction.lead(this, player == null ? null : player.getUUID());
    }

    public List<BlockPos> pathCrumbs() {
        return new ArrayList<>(this.pathCrumbs);
    }

    @Override
    protected boolean upWithoutPickaxe(BlockPos from) {
        return CompanionBehavior.climbWithoutPick(this, from.getX(), from.getZ());
    }

    public boolean existsPickaxe() {
        return CompanionOrders.pickaxe(() -> pickaxe(getMainHandItem()), () -> pickaxe(getOffhandItem()),
            bag().getContainerSize(), index -> pickaxe(bag().getItem(index)));
    }

    static boolean pickaxe(ItemStack s) {
        return CompanionOrders.usablePick(s.getItem() instanceof PickaxeItem, () -> FormerOwnerPickaxe.hid(s), () -> BoryaSack.alongStrength(s));
    }

    boolean stuck() {
        Level world = this.level();
        Spots.Columns columns = Spots.of(world);
        double height = this.getBbHeight();
        return TravelState.trapped(this.blockPosition(), new TravelState.Space<BlockPos>() {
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

    public void remove(RemovalReason reason) {
        CompanionHooks.cleanup(this, () -> OwnLoading.release2(this, reason), reason::shouldDestroy);
        super.remove(reason);
        Panel.forget(panelId());
    }

    static BlockPos unpackPosition(long packed) { return BlockPos.of(packed); }

    void restoreAppearance(String scarf, Integer coat, Integer skin) {
        this.entityData.set(SCARF, java.util.Arrays.asList(SCARVES).indexOf(scarf));
        if (coat != null) this.entityData.set(COAT, coat);
        if (skin != null) this.entityData.set(BASE_SKIN, skin);
    }

    void restoreDeath(boolean dead) {
        this.entityData.set(FALLEN_STATE, dead);
    }

    void readOrders(CompoundTag nbt) {
        this.tasks.craftingOrder().load(nbt, this.level().registryAccess());
        this.tasks.loadCarcasses(nbt);
    }

    void writeOrders(CompoundTag nbt) {
        this.tasks.craftingOrder().save(nbt, this.level().registryAccess());
        this.tasks.saveCarcasses(nbt);
    }

    void readSavedLoot(CompoundTag nbt) {
        net.donila.friend.skills.FriendshipLoot.load(this, nbt);
    }

    void writeSavedLoot(CompoundTag nbt) {
        net.donila.friend.skills.FriendshipLoot.save(this, nbt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        CompanionSave.read(this, new CompanionTag(nbt));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        CompanionSave.write(this, new CompanionTag(nbt));
    }

    // Vanilla syncs this flag. Search must never replace or remove a potion effect.
    @Override
    public boolean isCurrentlyGlowing() {
        return CompanionHooks.glowing(this, super.isCurrentlyGlowing());
    }

    @Override
    public int getTeamColor() {
        return CompanionHooks.glowColor(this, 0xFF000000, this::isCurrentlyGlowing, super::getTeamColor);
    }

    static {
        CompanionHooks.diary(false);
    }

    public record PickedUp(ItemStack what, Player offFrom, long whenName, long throwName3) {
    }

    public enum SeeOff {
        NO,
        ASKED,
        CONDUCT;
    }

    public record Wants(Predicate<ItemEntity> what, long to) {
    }

    float veinDuration() { return this.entityData.get(VEIN_HOLD); }

    final class Arrival {
        final ResourceLocation kind = youWillComeKind;
        final Player player = youWillComeWhomDat;
    }
    Arrival arrivalMessage() { return new Arrival(); }
    void speakOnArrival() { CompanionHooks.arrival(this); }

    boolean inServerLevel() { return this.level() instanceof ServerLevel; }
    boolean woodRain() { return Wood.rain((ServerLevel) this.level(), this); }

    boolean toSurface(int x, int z) {
        ServerLevel world3 = (ServerLevel) this.level();
        world3.getChunk(x >> 4, z >> 4);
        BlockPos above = new BlockPos(x, world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return Teleport.up(this, above);
    }

    void playBlockSound() {
        this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F + this.level().random.nextFloat() * 0.4F);
    }

    static final class NearbyDrops {
        final AABB box;
        Predicate<ItemEntity> filter;

        NearbyDrops(BoryaEntity who, double reach) {
            box = who.getBoundingBox().inflate(reach, 0.5, reach);
        }
    }

    boolean reservedDrop(ItemEntity item) { return tasks.reservesCarcass(item.getItem()); }
    boolean sleepingPose() { return hasPose(Pose.SLEEPING); }

    void notifyOverflow() { CompanionHooks.notifyOverflow(this); }

    final class Click {
        final Player player;
        final ItemStack held;
        final boolean main;
        final boolean immediate = false;

        Click(Player player, InteractionHand hand) {
            this.player = player;
            this.held = player.getItemInHand(hand);
            this.main = hand == InteractionHand.MAIN_HAND;
        }

        boolean sneaking() { return player.isShiftKeyDown(); }
        int scarf() { return entityData.get(SCARF); }
        void scarf(int value) { entityData.set(SCARF, value); }

        boolean recover() {
            startRevival(player);
            return true;
        }

        // FriendshipMind handles the use-entity event before vanilla dispatches this interaction.
        boolean gift() { return false; }

        int dye() {
            return held.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor().getId() : -1;
        }

        void color(int color) { CompanionHooks.dye(this, color); }
        void coat(int color) { entityData.set(COAT, color); }
        boolean creative() { return player.getAbilities().instabuild; }
        void spendDye() { held.shrink(1); }
        void dyed() {
            ServerLevel level = (ServerLevel)level();
            level.broadcastEntityEvent(BoryaEntity.this, DYED);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, getX(), getY() + 0.6, getZ(), 16, 0.35, 0.3, 0.35, 0.02);
            if (player instanceof ServerPlayer owner) CompanionStyle.send(owner);
        }
    }
}
