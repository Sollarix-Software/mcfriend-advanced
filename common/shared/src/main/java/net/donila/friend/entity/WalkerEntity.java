package net.donila.friend.entity;

import net.donila.friend.skills.StoredItems;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.PathfinderMob;
import net.donila.friend.platform.NbtCompat;
import net.donila.friend.module.AdAstraConditions;
import net.donila.friend.module.CreateTerrain;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.donila.friend.platform.Platform;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Flood;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.move.Tools;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WalkerEntity extends WalkingState {
    public static AttributeSupplier.Builder createAttributes() {
        return extraAttributes(PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27738461538461534), STEP_HEIGHT);
    }

    /** 0 — хвост качается, 1 — прижат к телу. tailTuckO — значение на прошлом тике, для кадра. */

    private float tailTuckO;
    private static final float TAIL_TUCK_STEP = 0.2F;

    BlockPos goal;
    BlockPos exitUp;

    BlockPos opened;

    BlockPos toPress;

    BlockPos digging;

    final List<BlockPos> breaking = new ArrayList<>(4);

    private final SimpleContainer bag = this instanceof BoryaEntity ? new BoryaSack() : new SimpleContainer(BAG_SLOTS);

    public static volatile boolean AFTER_TRANSFER_GO = true;

    BlockPos thinkingGoal;

    BlockPos closesFrom;

    Vec3 leavingWhereTo;

    BlockPos exit;

    public static final Map<UUID, Predicate<Move>> standAWhileOnPrepWall = new ConcurrentHashMap<>();

    BlockPos resumeGoal;

    BlockPos heatReplanCell;

    public static volatile int WAY_ANGRY = 6;

    BlockPos bubble;

    public WalkerEntity(EntityType<? extends WalkerEntity> type, Level level) {
        super(new WalkerEntity.Spawn(type, level));
        this.moveControl = new Steering(this);
        this.jumpControl = new Hop(this);
    }

    protected void registerGoals() {
        this.getNavigation().setCanFloat(true);
    }

    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        this.applyDefaultSpeed();
        this.readBag(nbt);
        String key = MODE_KEY;
        if (nbt.contains(key)) readMode(nbt.getBoolean(key));
    }

    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        this.writeBag(nbt);
        nbt.putBoolean(MODE_KEY, directionMode());
    }

    public Container bag() {
        return this.bag;
    }

    public int howMany(Item what) {
        return equipmentRules.howMany(what);
    }

    public ItemStack stow(ItemStack stack) {
        return this.bag.addItem(stack);
    }

    private void writeBag(CompoundTag tag) {
        ListTag list = new ListTag();

        equipmentRules.save((slot, stack) -> {
            CompoundTag one = new CompoundTag();
            one.putByte(SavedBag.SLOT, slot.byteValue());
            list.add(StoredItems.save(level().registryAccess(), stack, one));
        });
        tag.put(SavedBag.ITEMS, list);
        if (!unreadBag.isEmpty()) tag.put(SavedBag.RECOVERY, unreadBag.copy());
    }

    private ListTag unreadBag = new ListTag();

    private void readBag(CompoundTag tag) {
        this.bag.clearContent();
        ListTag list = NbtCompat.list(tag, SavedBag.ITEMS, 10);

        unreadBag = NbtCompat.list(tag, SavedBag.RECOVERY, 10).copy();
        String key = SavedBag.SLOT;
        SavedBag.restore(this.bag.getContainerSize(), list.size(), i -> list.getCompound(i),
            one -> NbtCompat.contains(one, SavedBag.SLOT, 1) ? one.getByte(key) & 255 : -1,
            one -> StoredItems.read(level().registryAccess(), one),
            equipmentRules::fits,
            this.bag::setItem, one -> unreadBag.add(one.copy()));
    }

    private void openBag(Player player) {
        if (player instanceof ServerPlayer) {
            player.openMenu(new MenuProvider() {
                public Component getDisplayName() {
                    return Component.literal(PlayerLanguage.tr(player, "Мешок Ходока"));
                }

                public AbstractContainerMenu createMenu(int id, Inventory theirs, Player who) {
                    return new ChestMenu(MenuType.GENERIC_9x3, id, theirs, WalkerEntity.this.bag, 3) {
                        public void removed(Player player) {
                            super.removed(player);
                            WalkerEntity.this.equipmentRules.changed();
                        }
                    };
                }
            });
        }
    }

    boolean slippery(BlockPos feet) {
        return Terrain.slippery(this.level(), feet);
    }

    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    public boolean sendTo(BlockPos destination) {
        return this.sendTo(destination, null);
    }

    public boolean sendTo(BlockPos destination, Player owner) {
        return pathOrders.sendTo(destination, owner);
    }

    public boolean choiceUp() {
        return pathOrders.choiceUp();
    }

    public boolean choiceUp(BlockPos edge) {
        return pathOrders.choiceUp(edge);
    }

    public boolean reaim(BlockPos destination, boolean exactly) {
        return pathOrders.reaim(destination, exactly);
    }

    public boolean sendToExact(BlockPos destination) {
        return pathOrders.sendToExact(destination);
    }

    public void move(float AHEAD, float aside, double speed) {
        if (this.moveControl instanceof Steering rudder) {
            rudder.move(AHEAD, aside, speed);
        }
    }

    public BlockPos goalsMove() {
        return this.goal;
    }

    protected void roadNo(BlockPos whereTo) {
    }

    public static Moves.Body defaultBody(boolean run) {
        EntityDimensions size = ModEntities.WALKER.getDimensions();
        return dimensions(run, heightOf(size), widthOf(size));
    }

    Moves.Body body(double attribute, boolean run) {
        return movementBody(attribute, run, stepHeightValue(), getBbHeight());
    }

    Moves.Laying bricks() {
        return equipmentRules.bricks();
    }

    protected boolean brick(ItemStack stack) {
        return Moves.canLayWith(stack);
    }

    protected int brick2(ItemStack found) {
        return this.howMany(found.getItem());
    }

    protected void placed(BlockPos cell) {
    }

    public void toolFor(BlockState state) {
        this.takeBestFor(state);
    }

    public void underBack(BlockPos cell) {
        this.pickUp(cell);
    }

    ItemStack brick() {
        return equipmentRules.brick();
    }

    Moves.Digging digs() {
        double efficiency = Breaking.mining(this);
        ItemStack hand = this.getMainHandItem();
        return new Moves.Digging(true, hand, efficiency, Breaking.haste(this), Tools.of(hand, this.bag, efficiency, s -> !this.notAlongStrength(s)));
    }

    private boolean notAlongStrength(ItemStack s) {
        return equipmentRules.notAlongStrength(s);
    }

    void takeBestFor(BlockState state) {
        equipmentRules.takeBestFor(state);
    }

    @Override
    void dropWalkerBag() {
        equipmentRules.dropContents();
    }

    void pickUp(BlockPos cell) {
        if (!canGatherDrops()) return;
        Drops.gather(this, new AABB(cell).inflate(0.5), this::stow, lying -> !(lying.getOwner() instanceof Player));
    }

    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return equipmentRules.interact(player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    protected void given(Player who, ItemStack what) {
    }

    public Moves.Body body() {
        return this.body(this.getAttributeValue(Attributes.MOVEMENT_SPEED), this.isSprinting());
    }

    void begin(boolean run, String why, boolean trial, boolean keep) {
        pathOrders.begin(run, why, trial, keep);
    }

    private BlockPos cellSupport() {
        return walkerSurface.support(walkWorld(), this, body().height());
    }

    private BlockPos standingCell() {
        return pathOrders.standingCell();
    }

    public BlockPos whereStands() {
        return walkerSurface.standing(walkWorld(), this, walkCell());
    }

    void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from) {
        pathOrders.begin(run, why, trial, keep, from);
    }

    protected boolean upWithoutPickaxe(BlockPos from) {
        return false;
    }

    private boolean underGround(BlockPos feet) {
        return underGround(this.level(), feet);
    }

    public static boolean choice(Level level, BlockPos feet) {
        return walkerSurface.choice(level, feet);
    }

    static boolean inWell(Level level, BlockPos feet) {
        return walkerSurface.inWell(level, feet);
    }

    public static boolean underGround(Level level, BlockPos feet) {
        return walkerSurface.underGround(level, feet);
    }

    private BlockPos standIn(BlockPos goal) {
        return walkerSurface.standIn(walkWorld(), this, goal);
    }

    void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from, BlockPos where) {
        pathOrders.begin(run, why, trial, keep, from, where);
    }

    boolean rejoin() {
        BlockPos here = blockPosition();
        return RouteRecovery.rejoin(this, i -> route.target(i).distSqr(here));
    }

    int withCellUnderFeet(Route road) {
        return pathOrders.withCellUnderFeet(road);
    }

    void tell(String text, Object... args) {
        if (this.orderedBy != null && this.level() instanceof ServerLevel server) {
            Player player = server.getPlayerByUUID(this.orderedBy);
            if (player != null) {
                player.displayClientMessage(Component.literal(PlayerLanguage.tr(player, "[ходок] ") + String.format(Locale.ROOT, PlayerLanguage.tr(player, text), args)), true);
            }
        }
    }

    protected boolean shortFirst(BlockPos from, BlockPos where) {
        return false;
    }

    double away() {
        return pathOrders.away();
    }

    String whoNearby() {
        List<Mob> mobs = this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(3.0), mX -> mX != this && mX.isAlive());
        if (mobs.isEmpty()) {
            return "никого";
        }

        StringBuilder with = new StringBuilder();

        for (Mob m : mobs) {
            LivingEntity onPrep = m.getTarget();
            with.append(with.length() == 0 ? "" : "; ")
                .append(m.getType().getDescription().getString())
                .append(String.format(Locale.ROOT, " %.1f %.1f %.1f (%.1f бл)", m.getX(), m.getY(), m.getZ(), m.distanceTo(this)))
                .append(onPrep == null ? ", ни на кого" : ", идёт на " + onPrep.getName().getString());
        }

        return with.toString();
    }

    public void tick() {
        WalkerActions.beforeTick(this);
        super.tick();
        WalkerActions.swimLook(this);
        if (this.swinging) {
            this.swingTime++;
            if (this.swingTime >= 6) {
                this.swingTime = 0;
                this.swinging = false;
            }
        } else {
            this.swingTime = 0;
        }

        this.attackAnim = this.swingTime / 6.0F;
        this.tickTail();
    }

    /** Сон и плавание прижимают хвост примерно за 0.25 с, обратно так же. Считается и на клиенте, и на сервере. */
    public float tailTuckAmount(float partialTick) {
        return Mth.lerp(partialTick, this.tailTuckO, this.tailTuck);
    }

    private void tickTail() {
        this.tailTuckO = this.tailTuck;
        float target = this.getPose() == Pose.SLEEPING || this.getPose() == Pose.SWIMMING ? 1.0F : 0.0F;
        this.tailTuck = WalkerActions.tuck(this.tailTuck, target);
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        WalkerActions.serverStep(this);
    }

    boolean wetBelow(int amount) { return Terrain.wet(walkWorld(), walkCell().below(amount)); }
    boolean ridingForRoute() { return isPassenger(); }
    void applyWalkerPose(boolean afloat, boolean bent) {
        Pose pose = afloat ? Pose.SWIMMING : (bent ? Pose.CROUCHING : Pose.STANDING);
        if (getPose() != pose) setPose(pose);
    }
    void motionPitch(float pitch) { this.setXRot(pitch); }
    void motionYaw(float yaw) { this.setYRot(yaw); this.setYBodyRot(yaw); }
    float motionYaw() { return this.getYRot(); }
    void motionHead(float yaw) { this.yHeadRot = yaw; }
    double motionAngle(double y, double x) { return Mth.atan2(y, x) * (180.0 / Math.PI); }
    float wrapped(float degrees) { return Mth.wrapDegrees(degrees); }
    double motionEyeHeight() { return this.getEyeHeight(); }
    double motionDx() { return this.getDeltaMovement().x; }
    double motionDz() { return this.getDeltaMovement().z; }
    double motionForwardX() { return Vec3.directionFromRotation(0.0F, motionYaw()).x; }
    double motionForwardZ() { return Vec3.directionFromRotation(0.0F, motionYaw()).z; }
    boolean motionGaze(double x, double y, double z, boolean work) { return this.lookEye(new Vec3(x, y, z), work); }
    void motionLook(double x, double y, double z) { this.getLookControl().setLookAt(x, y, z); }
    void motionTarget(double x, double y, double z, double speed) { this.getMoveControl().setWantedPosition(x, y, z, speed); }
    boolean lookForward(float yaw, double distance) {
        return this.lookEye(this.getEyePosition().add(Vec3.directionFromRotation(0.0F, yaw).scale(distance)), false);
    }
    void impulse(double x, double y, double z) {
        this.setDeltaMovement(x, y, z);
        this.hasImpulse = true;
    }
    double doorGapSquared() { return this.position().distanceToSqr(Vec3.atCenterOf(this.opened)); }
    void clearMotionCracks() { this.level().destroyBlockProgress(this.getId(), this.digging, -1); }

    int walkAge() { return this.tickCount; }
    Level walkWorld() { return this.level(); }
    boolean grounded() { return this.onGround(); }
    boolean inWater() { return this.isInWater(); }
    boolean climbing() { return this.onClimbable(); }
    double stepWidth() { return this.getBbWidth(); }
    void rememberDoor(Move move) { this.closesFrom = move.to().immutable(); }
    double flatSpeed() { return this.getDeltaMovement().horizontalDistance(); }
    void steerAir(double x, double z) { this.setDeltaMovement(x, this.getDeltaMovement().y, z); }

    void approachEdge(double aimX, double baseY, double aimZ, double ux, double uz) {
        WalkerActions.approachEdge(this, aimX, baseY, aimZ, ux, uz);
    }

    void launch(double dx, double dz, double flat, double speed, boolean sliding) {
        WalkerActions.launch(this, dx, dz, flat, speed, sliding);
    }

    boolean routeAllows(Move move) { return WalkerActions.routeAllows(this, move); }
    boolean blockedRoute(BoryaEntity companion, Move move) { return CreateTerrain.blockedNow(companion, move.to()); }
    boolean breathableRoute(Move move) {
        return AdAstraConditions.breathableStep(this.level(), this.position(), move.to(), this.getEyeHeight());
    }
    void warnBlocked(BoryaEntity companion) { CreateTerrain.warn(companion); }
    void warnOxygen(BoryaEntity companion) { AdAstraConditions.warnAboutOxygen(companion); }

    void open(Move move) {
        WalkerActions.open(this, move);
    }

    void openBoth(Move move, int dx, int dz) {
        Direction side = dx != 0 ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        open(move.from(), side);
        open(move.to(), side);
    }

    void open(BlockPos at, Direction side) {
        RouteDoors.open(this, new Door(at, side));
    }

    boolean pressUp() { return WalkerActions.pressUp(this); }

    String operateControl() {
        BlockState state = this.level().getBlockState(this.toPress);
        this.swing(InteractionHand.MAIN_HAND);
        if (state.getBlock() instanceof ButtonBlock button) {
            pressButton(button, state, this.toPress);
            return "нажал кнопку";
        } else if (state.getBlock() instanceof LeverBlock lever) {
            pullLever(lever, state, this.toPress);
            return "дёрнул рычаг";
        }

        return null;
    }

    boolean turnTo(BlockPos cell) {
        return WalkerActions.turn(this, cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5);
    }

    void forgetsFarDoor() {
        WalkerActions.forgetsFarDoor(this);
    }

    void stepAwayOffFromDoor() { WalkerActions.stepAwayOffFromDoor(this); }

    void projectExit() {
        Vec3 door = Vec3.atBottomCenterOf(this.opened);
        Vec3 nearby = Vec3.atBottomCenterOf(this.closesFrom);
        this.leavingWhereTo = nearby.add(nearby.subtract(door));
    }

    public void closesDoor2(BlockPos door, BlockPos nearby) {
        this.opened = door.immutable();
        this.closesFrom = nearby.immutable();
        WalkerActions.prepareClose(this);
    }

    public void notCloses(BlockPos door) {
        if (door != null && door.equals(opened)) RouteDoors.forget(this);
    }

    boolean leaving() {
        return RouteDoors.leaving(this);
    }

    boolean closeUp() {
        return RouteDoors.close(this);
    }

    private static final WalkerDoorPlan<Level, BlockPos, Direction, BlockState> DOORS = new WalkerDoorPlan<Level, BlockPos, Direction, BlockState>() {
        Direction[] directions() { return Direction.values(); }
        Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
        Direction clockwise(Direction side) { return side.getClockWise(); }
        Direction counterClockwise(Direction side) { return side.getCounterClockWise(); }
        BlockPos below(BlockPos p) { return p.below(); }
        BlockPos next(BlockPos p, Direction side) { return p.relative(side); }
        BlockPos freeze(BlockPos p) { return p.immutable(); }
        boolean sameColumn(BlockPos a, BlockPos b) { return a.getX() == b.getX() && a.getZ() == b.getZ(); }
        BlockState state(Level world, BlockPos p) { return world.getBlockState(p); }
        boolean door(BlockState state) { return state.getBlock() instanceof DoorBlock; }
        Direction facing(BlockState s) { return s.getValue(DoorBlock.FACING); }
        boolean upper(BlockState s) { return s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER; }
        boolean openable(BlockState s) { return Terrain.openableDoor(s); }
        boolean shut(BlockState s) { return Terrain.shut(s); }
        boolean occupied(Level world, BlockPos p) {
            AABB opening = new AABB(p).expandTowards(0.0, 1.0, 0.0);
            return !world.getEntitiesOfClass(Mob.class, opening, m -> m.isAlive() && m instanceof Enemy).isEmpty();
        }
    };

    private static BlockPos second(Level world3, BlockPos door, BlockState thisName) {
        return DOORS.second(world3, door, thisName);
    }

    boolean rungDone(Move move) {
        return RouteDoors.rungDone(this, move);
    }

    void rungDrive(Move move) {
        RouteDoors.rungDrive(this, move);
    }

    boolean reached(BlockPos cell) {
        return WalkerActions.reached(this, cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
    }

    private final WalkerFooting<BlockPos, BlockState, AABB, CollisionContext, ItemStack> footing = new WalkerFooting<BlockPos, BlockState, AABB, CollisionContext, ItemStack>(this) {
        BlockPos feet() { return walkCell(); }
        int y(BlockPos p) { return p.getY(); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        BlockPos column(BlockPos p, int y) { return new BlockPos(p.getX(), y, p.getZ()); }
        BlockPos freeze(BlockPos p) { return p.immutable(); }
        boolean stands(BlockPos p, double height) { return Terrain.standable(walkWorld(), p, height); }
        boolean wet(BlockPos p) { return Terrain.wet(walkWorld(), p); }
        boolean thorns(BlockPos p) { return Terrain.byThorns(walkWorld(), p); }
        boolean supported() { return cellSupport() != null; }
        double squared(BlockPos p) { return Vec3.atBottomCenterOf(p).distanceToSqr(who.position()); }
        BlockState state(BlockPos p) { return walkWorld().getBlockState(p); }
        double top(BlockPos p) {
            VoxelShape form = state(p).getCollisionShape(walkWorld(), p);
            return form.isEmpty() ? Double.NaN : form.max(Direction.Axis.Y);
        }
        CollisionContext context() { return CollisionContext.of(who); }
        AABB bounds() { return who.getBoundingBox(); }
        AABB trim(AABB b, double by) { return b.deflate(by); }
        Iterable<BlockPos> between(BlockPos min, BlockPos max) { return BlockPos.betweenClosed(min, max); }
        Iterable<BlockPos> cells(AABB b) {
            return BlockPos.betweenClosed(Mth.floor(b.minX), Mth.floor(b.minY), Mth.floor(b.minZ),
                Mth.floor(b.maxX), Mth.floor(b.maxY), Mth.floor(b.maxZ));
        }
        Iterable<AABB> parts(BlockPos p, CollisionContext context) { return state(p).getCollisionShape(walkWorld(), p, context).toAabbs(); }
        Iterable<AABB> shape(BlockPos p) { return state(p).getCollisionShape(walkWorld(), p).toAabbs(); }
        boolean intersects(AABB piece, BlockPos p, AABB box) { return piece.move(p).intersects(box); }
        double bottom(AABB box) { return box.minY; }
        boolean overlaps(AABB b, double edge, double end) {
            return b.maxX > edge && b.minX < end && b.maxZ > edge && b.minZ < end;
        }
        boolean stickyBlock(BlockPos p) {
            Block block = state(p).getBlock();
            return block instanceof WebBlock || block instanceof PowderSnowBlock || block instanceof SweetBerryBushBlock;
        }
        boolean server() { return walkWorld() instanceof ServerLevel; }
        boolean fallingNearby(double width, double height) {
            return !((ServerLevel)walkWorld()).getEntitiesOfClass(FallingBlockEntity.class, bounds().inflate(width, height, width)).isEmpty();
        }
        boolean scheduledFluid(BlockPos cell, BlockState state) {
            FluidState fluid = state.getFluidState();
            return !fluid.isEmpty() && ((ServerLevel)walkWorld()).getFluidTicks().hasScheduledTick(cell, fluid.getType());
        }
        boolean scheduledBlock(BlockPos cell, BlockState state) {
            return !state.isAir() && ((ServerLevel)walkWorld()).getBlockTicks().hasScheduledTick(cell, state.getBlock());
        }
        int slots() { return bag.getContainerSize(); }
        ItemStack stack(int i) { return bag.getItem(i); }
        ItemStack held() { return who.getMainHandItem(); }
        double miningSpeed(ItemStack stack, BlockState state) { return stack.getDestroySpeed(state); }
        double hardness(BlockPos cell, BlockState state) { return state.getDestroySpeed(walkWorld(), cell); }
        void exchange(int slot, ItemStack hand, ItemStack want) {
            bag.setItem(slot, hand);
            who.setItemInHand(InteractionHand.MAIN_HAND, want);
            who.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
        }
        double duration(BlockPos cell, BlockState state) { return Breaking.ticks(walkWorld(), cell, state, who); }
        void dig(BlockPos cell, BlockState state) { diggingOut(cell, state); }
        double bodyHeight() { return who.getBbHeight(); }
        void lowerMotion(double y) { who.setDeltaMovement(motionDx(), y, motionDz()); }
    };

    BlockPos standsOnPrepCannot() {
        return footing.standsOnPrepCannot();
    }

    private void diggingOut(BlockPos cell, BlockState state) {
        Site site = new Site(cell);
        site.state = state;
        RouteBlocks.dig(this, site, true);
    }

    List<BlockPos> inBlock() {
        return footing.inBlock();
    }

    List<BlockPos> sticky() {
        return footing.sticky();
    }

    BlockPos whereToExit() {
        return footing.whereToExit();
    }

    boolean notSettled() {
        return footing.notSettled();
    }

    boolean fastBreaks(List<BlockPos> cell2) {
        return footing.fastBreaks(cell2);
    }

    void trace(String what, double gap) {
        WalkerActions.trace(this, what, gap);
    }

    boolean lay(Move move) { return RouteBlocks.lay(this, move); }

    void takeBrick(ItemStack want) {
        footing.takeBrick(want);
    }

    static Direction towards(BlockPos from, BlockPos to) {
        return DOORS.towards(from, to);
    }

    static Direction beside(BlockPos from, BlockPos to) {
        return DOORS.beside(from, to);
    }

    private boolean place(ItemStack stack, BlockPos against, Direction side) {
        if (stack.getItem() instanceof BlockItem block) {
            Vec3 var8 = new Vec3(
                against.getX() + 0.5 + side.getStepX() * 0.5, against.getY() + 0.5 + side.getStepY() * 0.5, against.getZ() + 0.5 + side.getStepZ() * 0.5
            );
            BlockHitResult hit = new BlockHitResult(var8, side, against, false);
            UseOnContext use = new UseOnContext(this.level(), null, InteractionHand.MAIN_HAND, stack, hit) {};
            return block.place(new BlockPlaceContext(use)).consumesAction();
        } else {
            return false;
        }
    }

    boolean mine(Move move) { return RouteBlocks.mine(this, move); }

    void stopDigging() {
        WalkerActions.stopDigging(this);
    }

    private void chips(BlockPos cell, BlockState state) {
        if (this.level() instanceof ServerLevel level) {
            Vec3 var7 = Vec3.atCenterOf(cell);
            Vec3 toMe = this.getEyePosition().subtract(var7);
            Direction face = Direction.getNearest(toMe.x, toMe.y, toMe.z);
            level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, state),
                var7.x + face.getStepX() * 0.55,
                var7.y + face.getStepY() * 0.55,
                var7.z + face.getStepZ() * 0.55,
                6,
                0.12,
                0.12,
                0.12,
                0.02
            );
        }
    }

    public void travel(Vec3 movementInput) {
        double forward = WalkerActions.travelForward(this, movementInput.z);
        super.travel(forward == movementInput.z ? movementInput : new Vec3(movementInput.x, movementInput.y, forward));
    }

    private final WalkerWater<MutableBlockPos, FluidState, Vec3> waterMotion = new WalkerWater<MutableBlockPos, FluidState, Vec3>() {
        MutableBlockPos cursor() { return new MutableBlockPos(); }
        FluidState sample(MutableBlockPos at, int x, int y, int z) {
            at.set(x, y, z);
            return walkWorld().getFluidState(at);
        }
        boolean water(FluidState fluid) { return fluid.is(FluidTags.WATER); }
        float height(FluidState fluid, MutableBlockPos at) { return fluid.getHeight(walkWorld(), at); }
        Vec3 current(FluidState fluid, MutableBlockPos at) { return fluid.getFlow(walkWorld(), at); }
        Vec3 zero() { return Vec3.ZERO; }
        Vec3 add(Vec3 a, Vec3 b) { return a.add(b); }
        Vec3 scale(Vec3 v, double k) { return v.scale(k); }
        Vec3 normalize(Vec3 v) { return v.normalize(); }
        double length(Vec3 v) { return v.length(); }
        double squared(Vec3 v) { return v.lengthSqr(); }
        double dot(Vec3 a, Vec3 b) { return a.dot(b); }
        Vec3 vector(double x, double y, double z) { return new Vec3(x, y, z); }
        void push(Vec3 v) { WalkerEntity.this.setDeltaMovement(WalkerEntity.this.getDeltaMovement().add(v)); }
        Vec3 measuredFlow() { return WalkerEntity.this.pushedFlow(); }
        double measuredDepth() { return WalkerEntity.this.waterAtFeet(); }
    };

    public boolean updateFluidHeightAndDoFluidPushing(TagKey<Fluid> tag, double speed) {
        if (tag != FluidTags.WATER) return super.updateFluidHeightAndDoFluidPushing(tag, speed);
        return waterMotion.update(this, speed, amount -> super.updateFluidHeightAndDoFluidPushing(tag, amount), () -> {
            this.fluidHeight.put(FluidTags.WATER, 0.0);
            this.resetFallDistance();
            this.clearFire();
        });
    }

    double waterAtFeet() {
        AABB box = this.getBoundingBox();
        return waterMotion.depth(Mth.floor(this.getX()), Mth.floor(this.getZ()), Mth.floor(box.minY), Mth.floor(box.maxY));
    }

    Vec3 pushedFlow() {
        AABB box = this.getBoundingBox().deflate(0.001);
        return waterMotion.flow(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
            Mth.ceil(box.maxX), Mth.ceil(box.maxY), Mth.ceil(box.maxZ), box.minY);
    }

    private Vec3 alongMove() {
        return waterMotion.alongMove(this);
    }

    double pastMove(Move move2) {
        return WalkerActions.pastMove(this, move2);
    }

    protected float getWaterSlowDown() {
        return 0.825F;
    }

    boolean ledgeAhead(Move move) {
        return footing.ledgeAhead(move.to());
    }

    boolean duck(Move move) {
        return footing.duck(move.to());
    }

    protected boolean standAWhile(Move move) {
        Predicate<Move> trial = standAWhileOnPrepWall.get(this.getUUID());
        return trial != null && trial.test(move);
    }

    void stands2(Move move) {
        WalkerActions.stands2(this, move);
    }

    protected boolean lookEye(Vec3 whereTo, boolean work) {
        return false;
    }

    void lookUnderFeet(BlockPos cell) {
        WalkerActions.lookBelow(this, cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5, yBodyRot);
    }
    void motionLookDown(double x, double y, double z) {
        this.getLookControl().setLookAt(x, y, z, this.getHeadRotSpeed(), 90.0F);
    }

    boolean descentSits(Move move) {
        return WalkerActions.descentSits(this, move, false);
    }

    static final class Obstacle {
        List<BlockPos> hinder;
        BlockPos forbidden;
        BlockPos hot;
        boolean sticks;

        double heatDistance(BlockPos pos) { return hot.distSqr(pos); }
        BlockPos remember() { return hot.immutable(); }
        String describe(WalkerEntity who) { return WalkerActions.describe(who, this); }
    }

    Obstacle obstacle() { return WalkerActions.obstacle(this); }
    double stickyMotion() { return this.stuckSpeedMultiplier.lengthSqr(); }
    String obstacleName(BlockPos p) {
        return walkWorld().getBlockState(p).getBlock().getName().getString();
    }

    boolean breakFree(BlockPos pos) {
        return footing.breakFree(pos);
    }

    long motionTime() { return this.level().getGameTime(); }
    BlockPos motionBlock() { return this.blockPosition(); }
    boolean bubbleDoor() { return this.level().getBlockState(this.bubble).getBlock() instanceof DoorBlock; }
    boolean headWet() { return this.isEyeInFluid(FluidTags.WATER); }
    int airLeft() { return getAirSupply(); }
    int airLimit() { return getMaxAirSupply(); }
    void sinkStep() { this.goDownInWater(); }
    void jumpStep() { this.getJumpControl().jump(); }
    void stopNavigation() { this.getNavigation().stop(); }

    void cancelRise() {
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x, Math.min(v.y, 0.0), v.z);
    }

    void walkToExit() {
        WalkerActions.walkToExit(this);
    }

    void steerToward(Move move, double dx, double dz) {
        WalkerActions.steer(this, move, approach(move, dx, dz));
    }

    void jammed(Move move) {
        escapeRoute.jammed(move);
    }

    void detour(int entrance, int exit, long now2) {
        pathOrders.detour(entrance, exit, now2);
    }

    boolean onPrepDanger() {
        return escapeRoute.onPrepDanger();
    }

    BlockPos aheadHot() {
        int i = firstHotStep();
        return i < 0 ? null : route.target(i);
    }

    boolean avoidWater() {
        return RouteWater.avoid(this);
    }

    boolean flee(Hazard hazard, int enough, String why) {
        return this.flee(Escape.find(this.level(), this.blockPosition(), this.body(), hazard, enough), why);
    }

    private BlockPos cooler(BlockPos destination) {
        return escapeRoute.cooler(destination);
    }

    void calm() {
        escapeRoute.calm();
    }

    void crash(Move move) {
        escapeRoute.crash(move);
    }

    void afloat(Move move) {
        RouteWater.afloat(this, move);
    }

    public boolean hurt(DamageSource source, float amount) {
        logDamage(source.getMsgId(), amount);
        boolean painful = super.hurt(source, amount);
        afterDamage(painful, damageOffFromBlock(source), afterEffect(source), source.getMsgId());
        return painful;
    }

    private static boolean damageOffFromBlock(DamageSource source) {
        return source.is(DamageTypes.CACTUS)
            || source.is(DamageTypes.SWEET_BERRY_BUSH)
            || source.is(DamageTypes.HOT_FLOOR)
            || source.is(DamageTypes.IN_FIRE)
            || campfire(source)
            || source.is(DamageTypes.LAVA)
            || source.is(DamageTypes.STALAGMITE)
            || source.is(DamageTypes.FREEZE)
            || source.is(DamageTypes.WITHER) && source.getEntity() == null && source.getDirectEntity() == null;
    }

    private static boolean afterEffect(DamageSource source) {
        return source.is(DamageTypes.WITHER) || source.is(DamageTypes.FREEZE);
    }

    int moveToBreather() {
        return RouteWater.moveToBreather(this);
    }

    boolean routeDeeper(BlockPos at) {
        return RouteWater.deeper(this, at.getY());
    }

    boolean breather(Move move) {
        return shaft.breather(move);
    }

    boolean bubbleThere(BlockPos at, int air) {
        return shaft.bubbleThere(at, air);
    }

    boolean springyUp() {
        return RouteWater.springyUp(this);
    }

    int toBottom(BlockPos at) {
        return RouteWater.bottom(at::below, shaft::supported,
            cell -> walkWorld().getFluidState(cell).isEmpty() && !walkWorld().getBlockState(cell).canBeReplaced());
    }

    int toSurface(BlockPos at) {
        return RouteWater.surface(at::above, cell -> walkWorld().getFluidState(cell).isEmpty(),
            cell -> walkWorld().getBlockState(cell).getCollisionShape(walkWorld(), cell).isEmpty());
    }

    void towardMiddle() {
        shaft.towardMiddle();
    }

    void hold() {
        shaft.hold();
    }

    void shutterWithRoad(Move move) { shaft.shutterWithRoad(move); }

    void report() {
        if (sendReport(level() instanceof ServerLevel)) {
            ServerLevel server = (ServerLevel)level();
            RouteReport var5 = new RouteReport(
                this.getId(), this.route.positions(), kinds(this.route), this.step, this.goal, 0, this.searchMillis, this.searchCells
            );

            for (ServerPlayer player : server.players()) {
                if (reportVisible(player.distanceToSqr(this))) {
                    Platform.get().sendToPlayer(player, var5);
                }
            }
        }
    }

    public enum Mode {
        FULL("полный"),
        DIRECTION("по направлению");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        public String label() {
            return this.name;
        }
    }

    public static final class Tally {
        public int jump;
        public int descents;
        public int miss;
        public int crashed;
        public int stuck;
        public final Map<String, Integer> recount = new TreeMap<>();
    }

    double floorFriction() {
        return this.level().getBlockState(this.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
    }

    BlockPos returnOrigin(boolean moving) {
        return pathOrders.origin(moving);
    }

    double returnDistance(boolean moving, Move candidate) {
        return Math.sqrt(candidate.to().distSqr(returnOrigin(moving)));
    }

    private final WalkerEquipment<ItemStack, Item, BlockState, Player, InteractionHand> equipmentRules = new WalkerEquipment<ItemStack, Item, BlockState, Player, InteractionHand>(this) {
        @Override int amount(ItemStack t, Item item) { return t.is(item) ? t.getCount() : 0; }
        @Override ItemStack hand() { return getMainHandItem(); }
        @Override ItemStack nothing() { return ItemStack.EMPTY; }
        @Override boolean empty(ItemStack t) { return t.isEmpty(); }
        @Override int count(ItemStack t) { return t.getCount(); }
        @Override int limit(ItemStack t) { return net.donila.friend.box.Box.capacity(bag, t); }
        @Override int size() { return bag.getContainerSize(); }
        @Override ItemStack slot(int i) { return bag.getItem(i); }
        @Override void store(int i, ItemStack t) { bag.setItem(i, t); }
        @Override void drop(ItemStack t) {
            WalkerEntity who = WalkerEntity.this;
            who.spawnAtLocation(t);
        }
        @Override void clearSlots() { bag.clearContent(); }
        @Override BoryaSack sack() { return bag instanceof BoryaSack ? (BoryaSack)bag : null; }
        @Override boolean fitsSlot(int i, ItemStack t) { return BoryaSack.fit(i, t); }
        @Override boolean usable(ItemStack t) { return WalkerEntity.this.brick(t); }
        @Override Moves.Laying laying(ItemStack t) { return new Moves.Laying(true, t, ((BlockItem)t.getItem()).getBlock().defaultBlockState(), brick2(t)); }
        @Override boolean weakShovel(ItemStack t) { return BoryaSack.shovelNotAlongStrength(t); }
        @Override boolean hidden(ItemStack t) { return FormerOwnerPickaxe.hid(t); }
        @Override boolean pick(ItemStack t) { return t.is(ItemTags.PICKAXES); }
        @Override boolean strongEnough(ItemStack t) { return BoryaSack.alongStrength(t); }
        @Override boolean formerOwner(ItemStack t) { return FormerOwnerPickaxe.she(t); }
        @Override boolean harvests(BlockState s, ItemStack t) { return Breaking.withMines(s, t); }
        @Override double cost(BlockState s, ItemStack t, double speed) { return Breaking.perHardness(s, t, speed, 1.0, true); }
        @Override void equip(ItemStack t) { setItemInHand(InteractionHand.MAIN_HAND, t); }
        @Override void dropChance(float chance) { setDropChance(EquipmentSlot.MAINHAND, chance); }
        @Override ItemStack stash(ItemStack t) { return WalkerEntity.this.stow(t); }
        @Override String name(ItemStack t) { return t.getHoverName().getString(); }
        @Override String blockName(BlockState state) { return state.getBlock().getName().getString(); }
        @Override boolean sneaks(Player p) { return p.isShiftKeyDown(); }
        @Override void open(Player p) { openBag(p); }
        @Override ItemStack offered(Player p, InteractionHand h) { return p.getItemInHand(h); }
        @Override ItemStack split(ItemStack t, int n) { return t.split(n); }
        @Override void giveBack(Player p, ItemStack held) { p.getInventory().placeItemBackInInventory(held); }
        @Override void received(Player p, ItemStack t) { given(p, t); }
        @Override void announce(Player player, String item) { player.displayClientMessage(Component.literal(String.format(Locale.ROOT, PlayerLanguage.tr(player, "[Ходок взял: %s]"), item == null ? PlayerLanguage.tr(player, "ничего") : item)), true); }
    };

    private static final WalkerSurface<Level, BlockPos, Direction, BlockState> walkerSurface = new WalkerSurface<Level, BlockPos, Direction, BlockState>() {
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z); }
        @Override BlockPos above(BlockPos p) { return p.above(); }
        @Override BlockPos copy(BlockPos p) { return p.immutable(); }
        @Override BlockPos relative(BlockPos p, Direction side) { return p.relative(side); }
        @Override Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
        @Override Iterable<BlockPos> between(BlockPos a, BlockPos b) { return BlockPos.betweenClosed(a, b); }
        @Override double square(BlockPos a, BlockPos b) { return a.distSqr(b); }
        @Override int surface(Level w, BlockPos p) { return w.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()); }
        @Override int terrain(Level w, BlockPos p) { return w instanceof ServerLevel ? Where.terrain((ServerLevel)w, p.getX(), p.getZ(), Types.OCEAN_FLOOR_WG) : Integer.MAX_VALUE; }
        @Override boolean loaded(Level w, BlockPos p) { return w.isLoaded(p); }
        @Override BlockState state(Level w, BlockPos p) { return w.getBlockState(p); }
        @Override boolean natural(BlockState state) { return Terrain.natural(state); }
        @Override boolean solid(BlockState state) { return state.blocksMotion(); }
        @Override boolean fluid(BlockState state) { return !state.getFluidState().isEmpty(); }
        @Override boolean leaves(BlockState state) { return state.is(BlockTags.LEAVES); }
        @Override boolean collision(Level w, BlockPos p, BlockState state) { return !state.getCollisionShape(w, p).isEmpty(); }
        @Override boolean breakable(Level w, BlockPos p, BlockState state) { return Breaking.breakable(w, p, state); }
        @Override boolean lets(Moves.Digging digs, BlockPos p, BlockState state) { return digs.lets(p, state); }
        @Override boolean standable(Level w, BlockPos p, double height) { return Terrain.standable(w, p, height); }
        @Override double floor(Level w, BlockPos p) { return Terrain.footHeight(w, p); }
        @Override boolean wet(Level w, BlockPos p) { return Terrain.wet(w, p); }
        @Override boolean thorns(Level w, BlockPos p) { return Terrain.byThorns(w, p); }
    };

    private final WalkerPath<BlockPos, Player> pathOrders = new WalkerPath<BlockPos, Player>(this) {
        @Override BlockPos cell() { return walkCell(); }
        @Override BlockPos destination() { return goal; }
        @Override void assign(BlockPos p) { goal = p; }
        @Override BlockPos exit() { return exitUp; }
        @Override BlockPos footing(BlockPos p) { return Terrain.footing(walkWorld(), p, body().height()); }
        @Override BlockPos coolerTarget(BlockPos p) { return cooler(p); }
        @Override UUID playerId(Player p) { return p.getUUID(); }
        @Override boolean order(BlockPos p, Player u) { return WalkerEntity.this.sendTo(p, u); }
        @Override boolean underground(BlockPos p) { return WalkerEntity.this.underGround(p); }
        @Override boolean inWellAt(BlockPos p) { return WalkerEntity.inWell(walkWorld(), p); }
        @Override BlockPos surface(BlockPos p, boolean edge) { return walkerSurface.surfaceTarget(walkWorld(), p, edge); }
        @Override boolean distant(BlockPos a, BlockPos b) { return walkerSurface.distant(a, b); }
        @Override BlockPos standing() { return whereStands(); }
        @Override BlockPos target(Route road, int index) { return road.target(index); }
        @Override BlockPos standInTarget(BlockPos p) { return standIn(p); }
        @Override String text(BlockPos p) { return p.toShortString(); }
        @Override boolean server() { return walkWorld() instanceof ServerLevel; }
        @Override boolean withoutPick(BlockPos p) { return upWithoutPickaxe(p); }
        @Override Surface.Exit near(BlockPos p) { return Surface.near((ServerLevel)walkWorld(), p); }
        @Override void far(BlockPos p, java.util.function.Consumer<Surface.Exit> accept) { Surface.farLater((ServerLevel)walkWorld(), p).thenAcceptAsync(accept, walkWorld().getServer()); }
        @Override boolean shortStart(BlockPos a, BlockPos b) { return shortFirst(a, b); }
        @Override double square(BlockPos a, BlockPos b) { return walkerSurface.square(a, b); }
        @Override Thinker search(BlockPos from, BlockPos where, double cap, boolean aiming, Set<BlockPos> sticky, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) { return Thinker.start(walkWorld(), from, where, body(), cap, aiming, sticky, banned(), gone, put, dry); }
        @Override List<BlockPos> breaksOf(Move m) { return m.breaks(); }
        @Override List<BlockPos> shaftWalls(Move m) { return Moves.shaftWalls(walkWorld(), m.from()); }
        @Override BlockPos origin(Move m) { return m.from(); }
        @Override BlockPos above(BlockPos p) { return walkerSurface.above(p); }
        @Override void broken(Move move, List<BlockPos> out) { Moves.broken(walkWorld(), move.from(), move.to(), getBbHeight(), getBbWidth(), move.kind(), out); }
        @Override BlockPos placed(Move move) { return Moves.placed(move); }
        @Override BlockPos copy(BlockPos p) { return walkerSurface.copy(p); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
    };

    final WalkerShelter<BlockPos, Direction, BlockState, AABB> shaft = new WalkerShelter<BlockPos, Direction, BlockState, AABB>(this) {
        @Override int capacity() { return getMaxAirSupply(); }
        @Override void rememberBubble(BlockPos p) { bubble = p; }
        @Override void sink() { Vec3 v = getDeltaMovement(); setDeltaMovement(v.x, Math.min(v.y, 0.0), v.z); goDownInWater(); }
        @Override void velocity(double x, double y, double z) { setDeltaMovement(x, y, z); }
        @Override BlockPos cell() { return walkCell(); }
        @Override BlockPos end(Move m) { return m.to(); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override BlockPos above(BlockPos p) { return walkerSurface.above(p); }
        @Override BlockPos below(BlockPos p) { return p.below(); }
        @Override BlockPos copy(BlockPos p) { return walkerSurface.copy(p); }
        @Override boolean fluid(BlockPos p) { return !walkWorld().getFluidState(p).isEmpty(); }
        @Override boolean isAir(BlockPos p) { return state(p).isAir(); }
        @Override boolean emptyShape(BlockPos p) { return state(p).getCollisionShape(walkWorld(), p).isEmpty(); }
        @Override boolean replaceable(BlockPos p) { return state(p).canBeReplaced(); }
        @Override boolean sturdy(BlockPos p) { return state(p).isFaceSturdy(walkWorld(), p, Direction.UP); }
        @Override double width() { return getBbWidth(); }
        @Override AABB bounds(double d) { return getBoundingBox().deflate(d); }
        @Override AABB box(double x, double y, double z, double u, double v, double w) { return new AABB(x, y, z, u, v, w); }
        @Override Iterable<AABB> shapes(BlockState s, BlockPos p) { return s.getCollisionShape(walkWorld(), p).move(p.getX(), p.getY(), p.getZ()).toAabbs(); }
        @Override AABB lift(AABB b) { return b.move(0.0, 1.0, 0.0); }
        @Override boolean intersects(AABB a, AABB b) { return a.intersects(b); }
        @Override Iterable<Direction> sides() { return walkerSurface.horizontal(); }
        @Override BlockState state(BlockPos p) { return walkWorld().getBlockState(p); }
        @Override boolean oak(BlockState s) { return s.is(Blocks.OAK_DOOR); }
        @Override boolean doorBlock(BlockState s) { return s.getBlock() instanceof DoorBlock; }
        @Override boolean upper(BlockState s) { return s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER; }
        @Override BlockState facing(BlockState s, Direction d) { return s.setValue(DoorBlock.FACING, d); }
        @Override BlockState lowerDoor(Direction d) { return Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d).setValue(DoorBlock.OPEN, true).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER); }
        @Override BlockState upperHalf(BlockState s) { return s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER); }
        @Override void set(BlockPos p, BlockState s) { walkWorld().setBlock(p, s, 3); }
        @Override void remove(BlockPos p) { walkWorld().removeBlock(p, false); }
        @Override BlockState dirt() { return Blocks.DIRT.defaultBlockState(); }
        @Override List<BlockPos> shaftWalls(BlockPos p) { return Moves.shaftWalls(walkWorld(), p); }
        @Override void sound(BlockPos p, BlockState s, float pitch) { walkWorld().playSound(null, p, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, pitch); }
        @Override void lookAt(BlockPos p) { Vec3 center = Vec3.atCenterOf(p); if (!lookEye(center, true)) getLookControl().setLookAt(center); }
    };

    boolean updateSpeed(double base) {
        AttributeInstance attribute = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute == null || Math.abs(attribute.getBaseValue() - base) < 1.0E-6) return false;
        attribute.setBaseValue(base);
        return true;
    }

    boolean serverWorldForFlood() { return walkWorld() instanceof ServerLevel; }
    Flood nearbyFlood() { return Flood.around((ServerLevel)walkWorld(), walkCell()); }
    void approachFloor(double x, double y, double z) { getMoveControl().setWantedPosition(x, y, z, 1.0); }
    double waterDepth() { return getFluidHeight(FluidTags.WATER); }
    double waterJumpDepth() { return getFluidJumpThreshold(); }

    private final WalkerEscape<BlockPos, AABB> escapeRoute = new WalkerEscape<BlockPos, AABB>(this) {
        @Override BlockPos cell() { return walkCell(); }
        @Override BlockPos resume() { return resumeGoal; }
        @Override BlockPos end(Move m) { return m.to(); }
        @Override BlockPos copy(BlockPos p) { return walkerSurface.copy(p); }
        @Override String text(BlockPos p) { return p.toShortString(); }
        @Override void send(BlockPos p, UUID id) { WalkerEntity.this.sendTo(p, id == null ? null : walkWorld().getPlayerByUUID(id)); }
        @Override boolean pain(BlockPos p) { return Terrain.painIn(walkWorld(), p); }
        @Override boolean dangerousFloor() { return Terrain.painUnder(walkWorld(), getOnPos()); }
        @Override boolean dangerous(BlockPos p) { return Terrain.painStands(walkWorld(), p); }
        @Override int temperature(Heat heat, BlockPos p) { return heat.body(p); }
        @Override Route outOfHeat(BlockPos p, Heat heat) { return Escape.find(walkWorld(), p, body(), heat); }
        @Override Route outOfDanger(BlockPos p, int range) { return Escape.find(walkWorld(), p, body(), Escape.danger(walkWorld()), range); }
        @Override AABB contract(double d) { return getBoundingBox().deflate(d); }
        @Override AABB expand(double d) { return getBoundingBox().inflate(d, 0.0, d); }
        @Override Iterable<BlockPos> cells(AABB b) { return BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY, b.minZ), BlockPos.containing(b.maxX, b.maxY, b.maxZ)); }
        @Override Iterable<AABB> boxes(BlockPos p) { return walkWorld().getBlockState(p).getCollisionShape(walkWorld(), p).toAabbs(); }
        @Override boolean intersects(AABB part, BlockPos p, AABB box) { return part.move(p).intersects(box); }
        @Override boolean againstWall() { return horizontalCollision; }
        @Override double floor(BlockPos p) { return Terrain.footHeight(walkWorld(), p); }
        @Override double stepHeight() { return stepHeightValue(); }
        @Override double distance(Move m) { return Math.sqrt(walkerSurface.square(m.from(), m.to())); }
        @Override String blockName(BlockPos p) { return equipmentRules.blockName(walkWorld().getBlockState(p)); }
        @Override void plannedBreaks(Move m, List<BlockPos> paid) { pathOrders.broken(m, paid); }
    };

    static final class Spawn {
        final EntityType<? extends WalkerEntity> type;
        final Level world;
        Spawn(EntityType<? extends WalkerEntity> type, Level world) {
            this.type = type;
            this.world = world;
        }
    }

    BlockPos walkCell() { return blockPosition(); }
    boolean clientWorld() { return level().isClientSide; }
    boolean ridingVehicle() { return isPassenger(); }
    boolean shortFall() { return fallDistance < 2.0F; }
    boolean justHurt() { return hurtTime > 0; }
    void sendGesture(byte status) { level().broadcastEntityEvent(this, status); }

    static final class Site {
        final BlockPos cell;
        BlockPos against;
        Direction side;
        ItemStack stack;
        BlockState state;

        Site(BlockPos cell) { this.cell = cell; }
        void support(Move move, boolean pillar) {
            against = move.from().below();
            side = pillar ? Direction.UP : beside(move.from(), move.to());
        }
    }

    boolean canReplace(Site site) { return level().getBlockState(site.cell).canBeReplaced(); }
    boolean occupies(Site site) { return getBoundingBox().intersects(new AABB(site.cell)); }
    void slowApproach(double factor) { setDeltaMovement(getDeltaMovement().multiply(factor, 1.0, factor)); }
    void approachPlacement(double x, double z, double speed) { getMoveControl().setWantedPosition(x, getY(), z, speed); }
    double verticalSpeed() { return getDeltaMovement().y; }
    double siteDistance(Site site) { return getEyePosition().distanceToSqr(Vec3.atCenterOf(site.cell)); }
    boolean placeAt(Site site) { return place(getMainHandItem(), site.against, site.side); }
    void lookAtSite(Site site) {
        Vec3 centre = Vec3.atCenterOf(site.cell);
        if (!lookEye(centre, true)) getLookControl().setLookAt(centre.x, centre.y, centre.z);
    }
    void swingTool() { this.swing(InteractionHand.MAIN_HAND); }
    boolean holdingTool() { return !getMainHandItem().isEmpty(); }
    void wearTool() { net.donila.friend.platform.GameCompat.wearMainHand(this.getMainHandItem(), this); }
    float hardnessAt(Site site) { return site.state.getDestroySpeed(level(), site.cell); }
    void breakAt(Site site) { level().destroyBlock(site.cell, true, this); }
    void cracksAt(Site site, int stage) { level().destroyBlockProgress(getId(), site.cell, stage); }
    void findObstacles(Move move) {
        Moves.broken(level(), move.from(), move.to(), getBbHeight(), getBbWidth(), move.kind(), breaking);
    }
    void playStrike(Site site) {
        SoundType sound = site.state.getSoundType();
        this.level().playSound(null, site.cell, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
        this.chips(site.cell, site.state);
    }

    Hazard safeShore(Hazard water, Danger danger) {
        return new Hazard() {
            @Override public int body(BlockPos feet) {
                return RouteWater.shoreBody(water.body(feet), danger.far(feet));
            }

            @Override public double toll(BlockPos feet, double cost) {
                return water.toll(feet, cost) + danger.toll(feet, cost);
            }
        };
    }

    final class Door {
        final BlockPos at;
        final Direction side;
        final BlockState state;
        BlockPos control;
        BlockPos other;

        Door(BlockPos at, Direction side) {
            this.at = at;
            this.side = side;
            this.state = walkWorld().getBlockState(at);
        }

        void findOther() { other = second(walkWorld(), at, state); }
        boolean bars(boolean entering) { return Terrain.doorBars(walkWorld(), at, side, entering, getBbWidth()); }
        BlockPos immutable() { return at.immutable(); }
        double distanceSquared() { return distanceToSqr(Vec3.atCenterOf(at)); }

        void toggle(boolean open) {
            WalkerEntity.this.swing(InteractionHand.MAIN_HAND);
            ((DoorBlock)state.getBlock()).setOpen(WalkerEntity.this, walkWorld(), state, at, open);
        }

        void gate(boolean open) {
            WalkerEntity.this.swing(InteractionHand.MAIN_HAND);
            walkWorld().setBlock(at, state.setValue(FenceGateBlock.OPEN, open), 10);
            walkWorld().playSound(null, at, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    double doorDistance() { return position().subtract(Vec3.atBottomCenterOf(opened)).horizontalDistance(); }
    void leaveDoor() { getMoveControl().setWantedPosition(leavingWhereTo.x, leavingWhereTo.y, leavingWhereTo.z, 1.0); }

    void faceColumn(double x, double z) {
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 1.0);
        double y = getY() + getEyeHeight();
        if (!lookEye(new Vec3(x, y, z), true)) getLookControl().setLookAt(x, y, z);
    }
}
