/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Vecs;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.shim.ItemOwner;
import net.minecraft.item.PickaxeItem;
import net.donila.friend.platform.Platform;
import net.minecraft.text.LiteralText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Hop;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Steering;
import net.donila.friend.entity.BoryaSack;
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
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.move.Tools;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.AbstractButtonBlock;
import net.minecraft.block.CobwebBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.donila.friend.net.CustomPayload;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.tag.Tag;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public class WalkerEntity
extends WalkingState {
    BlockPos goal;
    BlockPos exitUp;

    BlockPos opened;

    BlockPos toPress;

    /** Вес позы «хвост прижат» на прошлом тике. В сохранения не пишется. */
    private float prevTailTuck;

    BlockPos digging;

    final List<BlockPos> breaking = new ArrayList<BlockPos>(4);

    private final SimpleInventory bag = this instanceof BoryaEntity ? new BoryaSack() : new SimpleInventory(BAG_SLOTS);

    public static volatile boolean AFTER_TRANSFER_GO = true;

    BlockPos thinkingGoal;

    BlockPos closesFrom;

    Vec3d leavingWhereTo;

    BlockPos exit;

    public static final Map<UUID, Predicate<Move>> standAWhileOnPrepWall = new ConcurrentHashMap<>();

    BlockPos resumeGoal;

    BlockPos heatReplanCell;

    public static volatile int WAY_ANGRY = 6;

    BlockPos bubble;

    public WalkerEntity(EntityType<? extends WalkerEntity> type, World level) {
        super(new WalkerEntity.Spawn(type, level));
        this.moveControl = new Steering((MobEntity)this);
        this.jumpControl = new Hop((MobEntity)this);
        this.stepHeight = (float)STEP_HEIGHT;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, DEFAULT_SPEED);
    }

    // 1.16.5: MobEntity.getMaxHeadRotation() нет — свой лимит поворота головы.
    public int getMaxHeadRotation() {
        return 75;
    }

    // 1.16.5: MobEntity.getMaxLookYawChange()/canHit() нет — свои.
    public int getMaxLookYawChange() {
        return 75;
    }

    public boolean canHit() {
        return this.isAlive();
    }

    protected void initGoals() {
        this.getNavigation().setCanSwim(true);
    }

    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.applyDefaultSpeed();
        this.readBag(nbt);
        String key = MODE_KEY;
        if (nbt.contains(key)) readMode(nbt.getBoolean(key));
    }

    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        this.writeBag(nbt);
        nbt.putBoolean(MODE_KEY, directionMode());
    }

    public Inventory bag() {
        return this.bag;
    }

    public int howMany(Item what) {
        return equipmentRules.howMany(what);
    }

    public ItemStack stow(ItemStack stack) {
        return this.bag.addStack(stack);
    }

    private void writeBag(NbtCompound tag) {
        NbtList list = new NbtList();
        equipmentRules.save((slot, stack) -> {
            NbtCompound one = new NbtCompound();
            one.putByte(SavedBag.SLOT, slot.byteValue());
            list.add(stack.writeNbt(one));
        });
        tag.put(SavedBag.ITEMS, (NbtElement)list);
        if (!unreadBag.isEmpty()) tag.put(SavedBag.RECOVERY, unreadBag.copy());
    }

    private NbtList unreadBag = new NbtList();

    private void readBag(NbtCompound tag) {
        this.bag.clear();
        NbtList list = tag.getList(SavedBag.ITEMS, 10);
        unreadBag = tag.getList(SavedBag.RECOVERY, 10).copy();
        SavedBag.restore(this.bag.size(), list.size(), list::getCompound,
            one -> one.contains(SavedBag.SLOT, 1) ? one.getByte(SavedBag.SLOT) & 255 : -1,
            ItemStack::fromNbt,
            equipmentRules::fits,
            this.bag::setStack, one -> unreadBag.add(one.copy()));
    }

    private void openBag(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        player.openHandledScreen(new NamedScreenHandlerFactory(){
            public Text getDisplayName() {
                return new LiteralText(PlayerLanguage.tr(player, "Мешок Ходока"));
            }

            public ScreenHandler createMenu(int id, PlayerInventory theirs, PlayerEntity who) {
                return new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3, id, theirs, (Inventory)WalkerEntity.this.bag, 3){
                    public void close(PlayerEntity player) {
                        super.close(player);
                        WalkerEntity.this.equipmentRules.changed();
                    }
                };
            }
        });
    }

    boolean slippery(BlockPos feet) {
        return Terrain.slippery((BlockView)this.getEntityWorld(), feet);
    }

    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    public boolean sendTo(BlockPos destination) {
        return this.sendTo(destination, null);
    }

    public boolean sendTo(BlockPos destination, PlayerEntity owner) {
        return pathOrders.sendTo(destination, owner);
    }

    /**
     * Надёжный «иди туда»: проверяет цель и состояние перед тем, как считать путь.
     * Возвращает false вместо вылета, если идти сейчас нельзя.
     */
    public boolean WalkTo(BlockPos where) {
        return this.WalkTo(where, null);
    }

    public boolean WalkTo(BlockPos where, PlayerEntity who2) {
        return guardedOrder(where, () -> walkWorld() != null && !clientWorld(),
            () -> walkWorld().isChunkLoaded(where.getX() >> 4, where.getZ() >> 4) && sendTo(where, who2));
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
        MoveControl moveControl = this.moveControl;
        if (moveControl instanceof Steering) {
            Steering rudder = (Steering)moveControl;
            rudder.move(AHEAD, aside, speed);
        }
    }

    public BlockPos goalsMove() {
        return this.goal;
    }

    protected void roadNo(BlockPos whereTo) {
    }

    public static Moves.Body defaultBody(boolean run) {
        return dimensions(run, ModEntities.WALKER.getDimensions().height, ModEntities.WALKER.getDimensions().width);
    }

    Moves.Body body(double attribute, boolean run) {
        return movementBody(attribute, run, stepHeight, getHeight());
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
        double efficiency = Breaking.mining((LivingEntity)this);
        ItemStack hand = this.getMainHandStack();
        return new Moves.Digging(true, hand, efficiency, Breaking.haste((LivingEntity)this), Tools.of(hand, (Inventory)this.bag, efficiency, s -> !this.notAlongStrength((ItemStack)s)));
    }

    private boolean notAlongStrength(ItemStack s) {
        return equipmentRules.notAlongStrength(s);
    }

    void takeBestFor(BlockState state) {
        equipmentRules.takeBestFor(state);
    }

    protected void dropEquipment(DamageSource source, int lootingMultiplier, boolean causedByPlayer) {
        super.dropEquipment(source, lootingMultiplier, causedByPlayer);
        releaseLegacyDrops(borya -> borya.friendshipState().loot.release(borya));
        equipmentRules.dropContents();
    }

    void pickUp(BlockPos cell) {
        if (!canGatherDrops()) return;
        Drops.gather((LivingEntity)this, new Box(cell).expand(0.5), this::stow, lying -> !(ItemOwner.of(lying) instanceof PlayerEntity));
    }

    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        return equipmentRules.interact(player, hand) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    protected void given(PlayerEntity who, ItemStack what) {
    }

    public Moves.Body body() {
        return this.body(this.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED), this.isSprinting());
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
        return WalkerEntity.underGround(this.getEntityWorld(), feet);
    }

    public static boolean choice(World level, BlockPos feet) {
        return walkerSurface.choice(level, feet);
    }

    static boolean inWell(World level, BlockPos feet) {
        return walkerSurface.inWell(level, feet);
    }

    public static boolean underGround(World level, BlockPos feet) {
        return walkerSurface.underGround(level, feet);
    }

    private BlockPos standIn(BlockPos goal) {
        return walkerSurface.standIn(walkWorld(), this, goal);
    }

    void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from, BlockPos where) {
        pathOrders.begin(run, why, trial, keep, from, where);
    }

    boolean rejoin() {
        BlockPos here = getBlockPos();
        return RouteRecovery.rejoin(this, i -> route.target(i).getSquaredDistance(here));
    }

    int withCellUnderFeet(Route road) {
        return pathOrders.withCellUnderFeet(road);
    }

    void tell(String text, Object... args) {
        World world;
        if (this.orderedBy == null || !((world = this.getEntityWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld server = (ServerWorld)world;
        PlayerEntity player = server.getPlayerByUuid(this.orderedBy);
        if (player != null) {
            player.sendMessage((Text)new LiteralText(PlayerLanguage.tr(player, "[ходок] ") + String.format(Locale.ROOT, PlayerLanguage.tr(player, text), args)), true);
        }
    }

    protected boolean shortFirst(BlockPos from, BlockPos where) {
        return false;
    }

    double away() {
        return pathOrders.away();
    }

    String whoNearby() {
        List<MobEntity> mobs = this.getEntityWorld().getEntitiesByClass(MobEntity.class, this.getBoundingBox().expand(3.0), m -> m != this && m.isAlive());
        if (mobs.isEmpty()) {
            return "никого";
        }
        StringBuilder with = new StringBuilder();
        for (MobEntity m2 : mobs) {
            LivingEntity onPrep = m2.getTarget();
            with.append(with.length() == 0 ? "" : "; ").append(m2.getType().getName().getString()).append(String.format(Locale.ROOT, " %.1f %.1f %.1f (%.1f бл)", m2.getX(), m2.getY(), m2.getZ(), Float.valueOf(m2.distanceTo((Entity)this)))).append((String)(onPrep == null ? ", ни на кого" : ", идёт на " + onPrep.getName().getString()));
        }
        return with.toString();
    }

    public void tick() {
        WalkerActions.beforeTick(this);
        super.tick();
        WalkerActions.swimLook(this);
        if (this.handSwinging) {
            ++this.handSwingTicks;
            if (this.handSwingTicks >= 6) {
                this.handSwingTicks = 0;
                this.handSwinging = false;
            }
        } else {
            this.handSwingTicks = 0;
        }
        this.handSwingProgress = (float)this.handSwingTicks / 6.0f;
        this.advanceTailTuck();
    }

    public float tailTuck() {
        return this.tailTuck;
    }

    public float prevTailTuck() {
        return this.prevTailTuck;
    }

    /** Кукла окна не тикает: сразу поставить вес по снимку позы. */
    public void snapTailTuck() {
        float target = this.tailTuckTarget();
        this.prevTailTuck = target;
        this.tailTuck = target;
    }

    public void advanceTailTuck() {
        this.prevTailTuck = this.tailTuck;
        this.tailTuck = WalkerActions.tuck(this.tailTuck, tailTuckTarget());
    }

    private float tailTuckTarget() {
        EntityPose pose = this.getPose();
        return pose == EntityPose.SLEEPING || pose == EntityPose.SWIMMING ? 1.0f : 0.0f;
    }

    protected void mobTick() {
        try {
            this.mobTickSafe();
        }
        catch (RuntimeException fault) {
            this.faultInMotion(fault);
        }
    }

    private void mobTickSafe() {
        super.mobTick();
        WalkerActions.serverStep(this);
    }

    private void faultInMotion(RuntimeException fault) {
        if (mayReportFault()) {
            McFriend.LOGGER.error("Ходок: сбой в движении — сбросил дорогу, чтобы не уронить мир", (Throwable)fault);
        }
        this.stop();
    }

    boolean wetBelow(int amount) { return Terrain.wet(walkWorld(), walkCell().down(amount)); }
    boolean ridingForRoute() { return hasVehicle(); }
    void applyWalkerPose(boolean afloat, boolean bent) {
        EntityPose pose = afloat ? EntityPose.SWIMMING : (bent ? EntityPose.CROUCHING : EntityPose.STANDING);
        if (getPose() != pose) setPose(pose);
    }
    void motionPitch(float pitch) { this.pitch = pitch; }
    void motionYaw(float yaw) { this.yaw = yaw; this.setBodyYaw(yaw); }
    float motionYaw() { return this.getYaw(0.0f); }
    void motionHead(float yaw) { this.headYaw = yaw; }
    double motionAngle(double y, double x) { return MathHelper.atan2(y, x) * (180.0 / Math.PI); }
    float wrapped(float degrees) { return MathHelper.wrapDegrees(degrees); }
    double motionEyeHeight() { return this.getStandingEyeHeight(); }
    double motionDx() { return this.getVelocity().x; }
    double motionDz() { return this.getVelocity().z; }
    double motionForwardX() { return Vecs.fromPolar(0.0F, motionYaw()).x; }
    double motionForwardZ() { return Vecs.fromPolar(0.0F, motionYaw()).z; }
    boolean motionGaze(double x, double y, double z, boolean work) { return this.lookEye(new Vec3d(x, y, z), work); }
    void motionLook(double x, double y, double z) { this.getLookControl().lookAt(x, y, z); }
    void motionTarget(double x, double y, double z, double speed) { this.getMoveControl().moveTo(x, y, z, speed); }
    boolean lookForward(float yaw, double distance) {
        return this.lookEye(new Vec3d(this.getX(), this.getEyeY(), this.getZ()).add(Vecs.fromPolar(0.0F, yaw).multiply(distance)), false);
    }
    void impulse(double x, double y, double z) {
        this.setVelocity(x, y, z);
        this.velocityDirty = true;
    }
    double doorGapSquared() { return this.getPos().squaredDistanceTo(Vec3d.ofCenter(this.opened)); }
    void clearMotionCracks() { this.getEntityWorld().setBlockBreakingInfo(this.getEntityId(), this.digging, -1); }

    int walkAge() { return this.age; }
    World walkWorld() { return this.getEntityWorld(); }
    boolean grounded() { return this.isOnGround(); }
    boolean inWater() { return this.isTouchingWater(); }
    boolean climbing() { return this.isClimbing(); }
    double stepWidth() { return this.getWidth(); }
    void rememberDoor(Move move) { this.closesFrom = move.to().toImmutable(); }
    double flatSpeed() { return this.getVelocity().multiply(1.0, 0.0, 1.0).length(); }
    void steerAir(double x, double z) { this.setVelocity(x, this.getVelocity().y, z); }
    boolean routeAllows(Move move) { return WalkerActions.routeAllows(this, move); }
    boolean blockedRoute(BoryaEntity companion, Move move) { return false; }
    boolean breathableRoute(Move move) { return true; }
    void warnBlocked(BoryaEntity companion) {}
    void warnOxygen(BoryaEntity companion) {}

    void approachEdge(double aimX, double baseY, double aimZ, double ux, double uz) {
        WalkerActions.approachEdge(this, aimX, baseY, aimZ, ux, uz);
    }

    void launch(double dx, double dz, double flat, double speed, boolean sliding) {
        WalkerActions.launch(this, dx, dz, flat, speed, sliding);
    }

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
        BlockState state = this.getEntityWorld().getBlockState(this.toPress);
        this.swingHand(Hand.MAIN_HAND);
        Block block = state.getBlock();
        if (block instanceof AbstractButtonBlock) {
            AbstractButtonBlock button = (AbstractButtonBlock)block;
            button.powerOn(state, this.getEntityWorld(), this.toPress);
            return "нажал кнопку";
        } else {
            block = state.getBlock();
            if (block instanceof LeverBlock) {
                LeverBlock lever = (LeverBlock)block;
                this.getEntityWorld().setBlockState(this.toPress, (BlockState)state.cycle(LeverBlock.POWERED), 3);
                return "дёрнул рычаг";
            }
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
        Vec3d door = Vec3d.ofBottomCenter((Vec3i)this.opened);
        Vec3d nearby = Vec3d.ofBottomCenter((Vec3i)this.closesFrom);
        this.leavingWhereTo = nearby.add(nearby.subtract(door));
    }

    public void closesDoor2(BlockPos door, BlockPos nearby) {
        this.opened = door.toImmutable();
        this.closesFrom = nearby.toImmutable();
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

    private static final WalkerDoorPlan<World, BlockPos, Direction, BlockState> DOORS = new WalkerDoorPlan<World, BlockPos, Direction, BlockState>() {
        Direction[] directions() { return Direction.values(); }
        Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        Direction clockwise(Direction side) { return side.rotateYClockwise(); }
        Direction counterClockwise(Direction side) { return side.rotateYCounterclockwise(); }
        BlockPos below(BlockPos p) { return p.down(); }
        BlockPos next(BlockPos p, Direction side) { return p.offset(side); }
        BlockPos freeze(BlockPos p) { return p.toImmutable(); }
        boolean sameColumn(BlockPos a, BlockPos b) { return a.getX() == b.getX() && a.getZ() == b.getZ(); }
        BlockState state(World world, BlockPos p) { return world.getBlockState(p); }
        boolean door(BlockState state) { return state.getBlock() instanceof DoorBlock; }
        Direction facing(BlockState s) { return s.get(DoorBlock.FACING); }
        boolean upper(BlockState s) { return s.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER; }
        boolean openable(BlockState s) { return Terrain.openableDoor(s); }
        boolean shut(BlockState s) { return Terrain.shut(s); }
        boolean occupied(World world, BlockPos p) {
            Box opening = new Box(p).stretch(0.0, 1.0, 0.0);
            return !world.getEntitiesByClass(MobEntity.class, opening, m -> m.isAlive() && m instanceof Monster).isEmpty();
        }
    };

    private static BlockPos second(World world3, BlockPos door, BlockState thisName) {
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

    private final WalkerFooting<BlockPos, BlockState, Box, ShapeContext, ItemStack> footing = new WalkerFooting<BlockPos, BlockState, Box, ShapeContext, ItemStack>(this) {
        BlockPos feet() { return walkCell(); }
        int y(BlockPos p) { return p.getY(); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        BlockPos column(BlockPos p, int y) { return new BlockPos(p.getX(), y, p.getZ()); }
        BlockPos freeze(BlockPos p) { return p.toImmutable(); }
        boolean stands(BlockPos p, double height) { return Terrain.standable(walkWorld(), p, height); }
        boolean wet(BlockPos p) { return Terrain.wet(walkWorld(), p); }
        boolean thorns(BlockPos p) { return Terrain.byThorns(walkWorld(), p); }
        boolean supported() { return cellSupport() != null; }
        double squared(BlockPos p) { return Vec3d.ofBottomCenter(p).squaredDistanceTo(who.getPos()); }
        BlockState state(BlockPos p) { return walkWorld().getBlockState(p); }
        double top(BlockPos p) {
            VoxelShape form = state(p).getCollisionShape(walkWorld(), p);
            return form.isEmpty() ? Double.NaN : form.getMax(Direction.Axis.Y);
        }
        ShapeContext context() { return ShapeContext.of(who); }
        Box bounds() { return who.getBoundingBox(); }
        Box trim(Box b, double by) { return b.contract(by); }
        Iterable<BlockPos> between(BlockPos min, BlockPos max) { return BlockPos.iterate(min, max); }
        Iterable<BlockPos> cells(Box b) {
            return BlockPos.iterate(MathHelper.floor(b.minX), MathHelper.floor(b.minY), MathHelper.floor(b.minZ),
                MathHelper.floor(b.maxX), MathHelper.floor(b.maxY), MathHelper.floor(b.maxZ));
        }
        Iterable<Box> parts(BlockPos p, ShapeContext context) { return state(p).getCollisionShape(walkWorld(), p, context).getBoundingBoxes(); }
        Iterable<Box> shape(BlockPos p) { return state(p).getCollisionShape(walkWorld(), p).getBoundingBoxes(); }
        boolean intersects(Box piece, BlockPos p, Box box) { return piece.offset(p).intersects(box); }
        double bottom(Box box) { return box.minY; }
        boolean overlaps(Box b, double edge, double end) {
            return b.maxX > edge && b.minX < end && b.maxZ > edge && b.minZ < end;
        }
        boolean stickyBlock(BlockPos p) {
            Block block = state(p).getBlock();
            return block instanceof CobwebBlock || block instanceof SweetBerryBushBlock;
        }
        boolean server() { return walkWorld() instanceof ServerWorld; }
        boolean fallingNearby(double width, double height) {
            return !((ServerWorld)walkWorld()).getNonSpectatingEntities(FallingBlockEntity.class, bounds().expand(width, height, width)).isEmpty();
        }
        boolean scheduledFluid(BlockPos cell, BlockState state) {
            FluidState fluid = state.getFluidState();
            return !fluid.isEmpty() && ((ServerWorld)walkWorld()).getFluidTickScheduler().isScheduled(cell, fluid.getFluid());
        }
        boolean scheduledBlock(BlockPos cell, BlockState state) {
            return !state.isAir() && ((ServerWorld)walkWorld()).getBlockTickScheduler().isScheduled(cell, state.getBlock());
        }
        int slots() { return bag.size(); }
        ItemStack stack(int i) { return bag.getStack(i); }
        ItemStack held() { return who.getMainHandStack(); }
        double miningSpeed(ItemStack stack, BlockState state) { return stack.getMiningSpeedMultiplier(state); }
        double hardness(BlockPos cell, BlockState state) { return state.getHardness(walkWorld(), cell); }
        void exchange(int slot, ItemStack hand, ItemStack want) {
            bag.setStack(slot, hand);
            who.setStackInHand(Hand.MAIN_HAND, want);
            WalkerEntity.this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0F);
        }
        double duration(BlockPos cell, BlockState state) { return Breaking.ticks(walkWorld(), cell, state, who); }
        void dig(BlockPos cell, BlockState state) { diggingOut(cell, state); }
        double bodyHeight() { return who.getHeight(); }
        void lowerMotion(double y) { who.setVelocity(motionDx(), y, motionDz()); }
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
        Item item = stack.getItem();
        if (!(item instanceof BlockItem)) {
            return false;
        }
        BlockItem block = (BlockItem)item;
        Vec3d spot = new Vec3d((double)against.getX() + 0.5 + (double)side.getOffsetX() * 0.5, (double)against.getY() + 0.5 + (double)side.getOffsetY() * 0.5, (double)against.getZ() + 0.5 + (double)side.getOffsetZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(spot, side, against, false);
        PlayerEntity player = this.getEntityWorld().getClosestPlayer((Entity)this, 8.0);
        ItemPlacementContext use = new ItemPlacementContext(this.getEntityWorld(), player, Hand.MAIN_HAND, stack, hit){};
        return block.place(use).isAccepted();
    }

    boolean mine(Move move) { return RouteBlocks.mine(this, move); }

    void stopDigging() {
        WalkerActions.stopDigging(this);
    }

    private void chips(BlockPos cell, BlockState state) {
        World world = this.getEntityWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld level = (ServerWorld)world;
        Vec3d centre = Vec3d.ofCenter((Vec3i)cell);
        Vec3d toMe = new Vec3d(this.getX(), this.getEyeY(), this.getZ()).subtract(centre);
        Direction face = Direction.getFacing((double)toMe.x, (double)toMe.y, (double)toMe.z);
        level.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, state), centre.x + (double)face.getOffsetX() * 0.55, centre.y + (double)face.getOffsetY() * 0.55, centre.z + (double)face.getOffsetZ() * 0.55, 6, 0.12, 0.12, 0.12, 0.02);
    }

    public void travel(Vec3d movementInput) {
        double forward = WalkerActions.travelForward(this, movementInput.z);
        super.travel(forward == movementInput.z ? movementInput : new Vec3d(movementInput.x, movementInput.y, forward));
    }

    private final WalkerWater<BlockPos.Mutable, FluidState, Vec3d> waterMotion = new WalkerWater<BlockPos.Mutable, FluidState, Vec3d>() {
        BlockPos.Mutable cursor() { return new BlockPos.Mutable(); }
        FluidState sample(BlockPos.Mutable at, int x, int y, int z) {
            at.set(x, y, z);
            return walkWorld().getFluidState(at);
        }
        boolean water(FluidState fluid) { return fluid.isIn(FluidTags.WATER); }
        float height(FluidState fluid, BlockPos.Mutable at) { return fluid.getHeight(walkWorld(), at); }
        Vec3d current(FluidState fluid, BlockPos.Mutable at) { return fluid.getVelocity(walkWorld(), at); }
        Vec3d zero() { return Vec3d.ZERO; }
        Vec3d add(Vec3d a, Vec3d b) { return a.add(b); }
        Vec3d scale(Vec3d v, double k) { return v.multiply(k); }
        Vec3d normalize(Vec3d v) { return v.normalize(); }
        double length(Vec3d v) { return v.length(); }
        double squared(Vec3d v) { return v.lengthSquared(); }
        double dot(Vec3d a, Vec3d b) { return a.dotProduct(b); }
        Vec3d vector(double x, double y, double z) { return new Vec3d(x, y, z); }
        void push(Vec3d v) { WalkerEntity.this.setVelocity(WalkerEntity.this.getVelocity().add(v)); }
        Vec3d measuredFlow() { return WalkerEntity.this.pushedFlow(); }
        double measuredDepth() { return WalkerEntity.this.waterAtFeet(); }
    };

    public boolean updateMovementInFluid(Tag<Fluid> tag, double speed) {
        if (tag != FluidTags.WATER) return super.updateMovementInFluid(tag, speed);
        return waterMotion.update(this, speed, amount -> super.updateMovementInFluid(tag, amount), () -> {
            this.fluidHeight.put(FluidTags.WATER, 0.0);
            this.fallDistance = 0.0f;
            this.extinguish();
        });
    }

    double waterAtFeet() {
        Box box = this.getBoundingBox();
        return waterMotion.depth(MathHelper.floor(this.getX()), MathHelper.floor(this.getZ()), MathHelper.floor(box.minY), MathHelper.floor(box.maxY));
    }

    Vec3d pushedFlow() {
        Box box = this.getBoundingBox().contract(0.001);
        return waterMotion.flow(MathHelper.floor(box.minX), MathHelper.floor(box.minY), MathHelper.floor(box.minZ),
            MathHelper.ceil(box.maxX), MathHelper.ceil(box.maxY), MathHelper.ceil(box.maxZ), box.minY);
    }

    private Vec3d alongMove() {
        return waterMotion.alongMove(this);
    }

    double pastMove(Move move2) {
        return WalkerActions.pastMove(this, move2);
    }

    protected float getBaseMovementSpeedMultiplier() {
        return 0.825f;
    }

    boolean ledgeAhead(Move move) {
        return footing.ledgeAhead(move.to());
    }

    boolean duck(Move move) {
        return footing.duck(move.to());
    }

    protected boolean standAWhile(Move move) {
        Predicate<Move> trial = standAWhileOnPrepWall.get(this.getUuid());
        return trial != null && trial.test(move);
    }

    void stands2(Move move) {
        WalkerActions.stands2(this, move);
    }

    protected boolean lookEye(Vec3d whereTo, boolean work) {
        return false;
    }

    void lookUnderFeet(BlockPos cell) {
        WalkerActions.lookBelow(this, cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5, bodyYaw);
    }
    void motionLookDown(double x, double y, double z) {
        this.getLookControl().lookAt(x, y, z, (float)this.getMaxLookYawChange(), 90.0F);
    }

    boolean descentSits(Move move) {
        return WalkerActions.descentSits(this, move, true);
    }

    static final class Obstacle {
        List<BlockPos> hinder;
        BlockPos forbidden;
        BlockPos hot;
        boolean sticks;

        double heatDistance(BlockPos pos) { return hot.getSquaredDistance(pos); }
        BlockPos remember() { return hot.toImmutable(); }
        String describe(WalkerEntity who) { return WalkerActions.describe(who, this); }
    }

    Obstacle obstacle() { return WalkerActions.obstacle(this); }
    double stickyMotion() { return this.movementMultiplier.lengthSquared(); }
    String obstacleName(BlockPos p) {
        return ServerValues.blockName(walkWorld().getBlockState(p).getBlock()).getString();
    }

    boolean breakFree(BlockPos pos) {
        return footing.breakFree(pos);
    }

    long motionTime() { return this.getEntityWorld().getTime(); }
    BlockPos motionBlock() { return this.getBlockPos(); }
    boolean bubbleDoor() { return this.getEntityWorld().getBlockState(this.bubble).getBlock() instanceof DoorBlock; }
    boolean headWet() { return this.isSubmergedIn(FluidTags.WATER); }
    int airLeft() { return getAir(); }
    int airLimit() { return getMaxAir(); }
    void sinkStep() { this.setVelocity(this.getVelocity().add(0.0, -0.04F, 0.0)); }
    void jumpStep() { this.getJumpControl().setActive(); }
    void stopNavigation() { this.getNavigation().stop(); }

    void cancelRise() {
        Vec3d v = this.getVelocity();
        this.setVelocity(v.x, Math.min(v.y, 0.0), v.z);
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
        return this.flee(Escape.find((BlockView)this.getEntityWorld(), this.getBlockPos(), this.body(), hazard, enough), why);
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

    public boolean damage(DamageSource source, float amount) {
        logDamage(source.getName(), amount);
        boolean painful = super.damage(source, amount);
        afterDamage(painful, damageOffFromBlock(source), source == DamageSource.WITHER, source.getName());
        return painful;
    }

    private static boolean damageOffFromBlock(DamageSource source) {
        return source == DamageSource.CACTUS
            || source == DamageSource.SWEET_BERRY_BUSH
            || source == DamageSource.HOT_FLOOR
            || source == DamageSource.IN_FIRE
            || source == DamageSource.LAVA
            || source == DamageSource.WITHER && source.getAttacker() == null && source.getSource() == null;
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
        return RouteWater.bottom(at::down, shaft::supported,
            cell -> walkWorld().getFluidState(cell).isEmpty() && !walkWorld().getBlockState(cell).getMaterial().isReplaceable());
    }

    int toSurface(BlockPos at) {
        return RouteWater.surface(at::up, cell -> walkWorld().getFluidState(cell).isEmpty(),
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
        if (!sendReport(walkWorld() instanceof ServerWorld)) return;
        ServerWorld server = (ServerWorld)walkWorld();
        RouteReport report = new RouteReport(this.getEntityId(), this.route.positions(), WalkerEntity.kinds(this.route), this.step, this.goal, 0, this.searchMillis, this.searchCells);
        for (ServerPlayerEntity player : server.getPlayers()) {
            if (!reportVisible(player.squaredDistanceTo(this))) continue;
            Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)report);
        }
    }

    public static enum Mode {
        FULL("полный"),
        DIRECTION("по направлению");

        private final String name;

        private Mode(String name) {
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
        public final Map<String, Integer> recount = new TreeMap<String, Integer>();
    }

    double floorFriction() {
        return getEntityWorld().getBlockState(getVelocityAffectingPos()).getBlock().getSlipperiness();
    }

    BlockPos returnOrigin(boolean moving) {
        return pathOrders.origin(moving);
    }

    double returnDistance(boolean moving, Move candidate) {
        return Math.sqrt(candidate.to().getSquaredDistance(returnOrigin(moving)));
    }

    private final WalkerEquipment<ItemStack, Item, BlockState, PlayerEntity, Hand> equipmentRules = new WalkerEquipment<ItemStack, Item, BlockState, PlayerEntity, Hand>(this) {
        @Override int amount(ItemStack t, Item item) { return t.getItem() == item ? t.getCount() : 0; }
        @Override ItemStack hand() { return getMainHandStack(); }
        @Override ItemStack nothing() { return ItemStack.EMPTY; }
        @Override boolean empty(ItemStack t) { return t.isEmpty(); }
        @Override int count(ItemStack t) { return t.getCount(); }
        @Override int limit(ItemStack t) { return Math.min(bag.getMaxCountPerStack(), t.getMaxCount()); }
        @Override int size() { return bag.size(); }
        @Override ItemStack slot(int i) { return bag.getStack(i); }
        @Override void store(int i, ItemStack t) { bag.setStack(i, t); }
        @Override void drop(ItemStack t) { WalkerEntity.this.dropStack(t); }
        @Override void clearSlots() { bag.clear(); }
        @Override BoryaSack sack() { return bag instanceof BoryaSack ? (BoryaSack)bag : null; }
        @Override boolean fitsSlot(int i, ItemStack t) { return BoryaSack.fit(i, t); }
        @Override boolean usable(ItemStack t) { return WalkerEntity.this.brick(t); }
        @Override Moves.Laying laying(ItemStack t) { return new Moves.Laying(true, t, ((BlockItem)t.getItem()).getBlock().getDefaultState(), brick2(t)); }
        @Override boolean weakShovel(ItemStack t) { return BoryaSack.shovelNotAlongStrength(t); }
        @Override boolean hidden(ItemStack t) { return FormerOwnerPickaxe.hid(t); }
        @Override boolean pick(ItemStack t) { return t.getItem() instanceof PickaxeItem; }
        @Override boolean strongEnough(ItemStack t) { return BoryaSack.alongStrength(t); }
        @Override boolean formerOwner(ItemStack t) { return FormerOwnerPickaxe.she(t); }
        @Override boolean harvests(BlockState s, ItemStack t) { return Breaking.withMines(s, t); }
        @Override double cost(BlockState s, ItemStack t, double speed) { return Breaking.perHardness(s, t, speed, 1.0, true); }
        @Override void equip(ItemStack t) { setStackInHand(Hand.MAIN_HAND, t); }
        @Override void dropChance(float chance) { setEquipmentDropChance(EquipmentSlot.MAINHAND, chance); }
        @Override ItemStack stash(ItemStack t) { return WalkerEntity.this.stow(t); }
        @Override String name(ItemStack t) { return t.getName().getString(); }
        @Override String blockName(BlockState state) { return ServerValues.blockName(state.getBlock()).getString(); }
        @Override boolean sneaks(PlayerEntity p) { return p.isSneaking(); }
        @Override void open(PlayerEntity p) { openBag(p); }
        @Override ItemStack offered(PlayerEntity p, Hand h) { return p.getStackInHand(h); }
        @Override ItemStack split(ItemStack t, int n) { return t.split(n); }
        @Override void giveBack(PlayerEntity p, ItemStack held) { p.inventory.offerOrDrop(p.getEntityWorld(), held); }
        @Override void received(PlayerEntity p, ItemStack t) { given(p, t); }
        @Override void announce(PlayerEntity player, String item) { player.sendMessage(new LiteralText(String.format(Locale.ROOT, PlayerLanguage.tr(player, "[Ходок взял: %s]"), item == null ? PlayerLanguage.tr(player, "ничего") : item)), true); }
    };

    private static final WalkerSurface<World, BlockPos, Direction, BlockState> walkerSurface = new WalkerSurface<World, BlockPos, Direction, BlockState>() {
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z); }
        @Override BlockPos above(BlockPos p) { return p.up(); }
        @Override BlockPos copy(BlockPos p) { return p.toImmutable(); }
        @Override BlockPos relative(BlockPos p, Direction side) { return p.offset(side); }
        @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        @Override Iterable<BlockPos> between(BlockPos a, BlockPos b) { return BlockPos.iterate(a, b); }
        @Override double square(BlockPos a, BlockPos b) { return a.getSquaredDistance(b); }
        @Override int surface(World w, BlockPos p) { return w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()); }
        @Override int terrain(World w, BlockPos p) { return w instanceof ServerWorld ? Where.terrain((ServerWorld)w, p.getX(), p.getZ(), Heightmap.Type.OCEAN_FLOOR_WG) : Integer.MAX_VALUE; }
        @Override boolean loaded(World w, BlockPos p) { return w.canSetBlock(p); }
        @Override BlockState state(World w, BlockPos p) { return w.getBlockState(p); }
        @Override boolean natural(BlockState state) { return Terrain.natural(state); }
        @Override boolean solid(BlockState state) { return state.getMaterial().blocksMovement(); }
        @Override boolean fluid(BlockState state) { return !state.getFluidState().isEmpty(); }
        @Override boolean leaves(BlockState state) { return state.getBlock().isIn(BlockTags.LEAVES); }
        @Override boolean collision(World w, BlockPos p, BlockState state) { return !state.getCollisionShape(w, p).isEmpty(); }
        @Override boolean breakable(World w, BlockPos p, BlockState state) { return Breaking.breakable(w, p, state); }
        @Override boolean lets(Moves.Digging digs, BlockPos p, BlockState state) { return digs.lets(p, state); }
        @Override boolean standable(World w, BlockPos p, double height) { return Terrain.standable(w, p, height); }
        @Override double floor(World w, BlockPos p) { return Terrain.footHeight(w, p); }
        @Override boolean wet(World w, BlockPos p) { return Terrain.wet(w, p); }
        @Override boolean thorns(World w, BlockPos p) { return Terrain.byThorns(w, p); }
    };

    private final WalkerPath<BlockPos, PlayerEntity> pathOrders = new WalkerPath<BlockPos, PlayerEntity>(this) {
        @Override BlockPos cell() { return walkCell(); }
        @Override BlockPos destination() { return goal; }
        @Override void assign(BlockPos p) { goal = p; }
        @Override BlockPos exit() { return exitUp; }
        @Override BlockPos footing(BlockPos p) { return Terrain.footing(walkWorld(), p, body().height()); }
        @Override BlockPos coolerTarget(BlockPos p) { return cooler(p); }
        @Override UUID playerId(PlayerEntity p) { return p.getUuid(); }
        @Override boolean order(BlockPos p, PlayerEntity u) { return WalkerEntity.this.sendTo(p, u); }
        @Override boolean underground(BlockPos p) { return WalkerEntity.this.underGround(p); }
        @Override boolean inWellAt(BlockPos p) { return WalkerEntity.inWell(walkWorld(), p); }
        @Override BlockPos surface(BlockPos p, boolean edge) { return walkerSurface.surfaceTarget(walkWorld(), p, edge); }
        @Override boolean distant(BlockPos a, BlockPos b) { return walkerSurface.distant(a, b); }
        @Override BlockPos standing() { return whereStands(); }
        @Override BlockPos target(Route road, int index) { return road.target(index); }
        @Override BlockPos standInTarget(BlockPos p) { return standIn(p); }
        @Override String text(BlockPos p) { return PositionText.format(p); }
        @Override boolean server() { return walkWorld() instanceof ServerWorld; }
        @Override boolean withoutPick(BlockPos p) { return upWithoutPickaxe(p); }
        @Override Surface.Exit near(BlockPos p) { return Surface.near((ServerWorld)walkWorld(), p); }
        @Override void far(BlockPos p, java.util.function.Consumer<Surface.Exit> accept) { Surface.farLater((ServerWorld)walkWorld(), p).thenAcceptAsync(accept, walkWorld().getServer()); }
        @Override boolean shortStart(BlockPos a, BlockPos b) { return shortFirst(a, b); }
        @Override double square(BlockPos a, BlockPos b) { return walkerSurface.square(a, b); }
        @Override Thinker search(BlockPos from, BlockPos where, double cap, boolean aiming, Set<BlockPos> sticky, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) { return Thinker.start(walkWorld(), from, where, body(), cap, aiming, sticky, banned(), gone, put, dry); }
        @Override List<BlockPos> breaksOf(Move m) { return m.breaks(); }
        @Override List<BlockPos> shaftWalls(Move m) { return Moves.shaftWalls(walkWorld(), m.from()); }
        @Override BlockPos origin(Move m) { return m.from(); }
        @Override BlockPos above(BlockPos p) { return walkerSurface.above(p); }
        @Override void broken(Move move, List<BlockPos> out) { Moves.broken(walkWorld(), move.from(), move.to(), getHeight(), getWidth(), move.kind(), out); }
        @Override BlockPos placed(Move move) { return Moves.placed(move); }
        @Override BlockPos copy(BlockPos p) { return walkerSurface.copy(p); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
    };

    final WalkerShelter<BlockPos, Direction, BlockState, Box> shaft = new WalkerShelter<BlockPos, Direction, BlockState, Box>(this) {
        @Override int capacity() { return getMaxAir(); }
        @Override void rememberBubble(BlockPos p) { bubble = p; }
        @Override void sink() { Vec3d v = getVelocity(); setVelocity(v.x, Math.min(v.y, 0.0), v.z); setVelocity(getVelocity().add(0.0, -0.04F, 0.0)); }
        @Override void velocity(double x, double y, double z) { setVelocity(x, y, z); }
        @Override BlockPos cell() { return walkCell(); }
        @Override BlockPos end(Move m) { return m.to(); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override BlockPos above(BlockPos p) { return walkerSurface.above(p); }
        @Override BlockPos below(BlockPos p) { return p.down(); }
        @Override BlockPos copy(BlockPos p) { return walkerSurface.copy(p); }
        @Override boolean fluid(BlockPos p) { return !walkWorld().getFluidState(p).isEmpty(); }
        @Override boolean isAir(BlockPos p) { return state(p).isAir(); }
        @Override boolean emptyShape(BlockPos p) { return state(p).getCollisionShape(walkWorld(), p).isEmpty(); }
        @Override boolean replaceable(BlockPos p) { return state(p).getMaterial().isReplaceable(); }
        @Override boolean sturdy(BlockPos p) { return state(p).isSideSolidFullSquare(walkWorld(), p, Direction.UP); }
        @Override double width() { return getWidth(); }
        @Override Box bounds(double d) { return getBoundingBox().contract(d); }
        @Override Box box(double x, double y, double z, double u, double v, double w) { return new Box(x, y, z, u, v, w); }
        @Override Iterable<Box> shapes(BlockState s, BlockPos p) { return s.getCollisionShape(walkWorld(), p).offset(p.getX(), p.getY(), p.getZ()).getBoundingBoxes(); }
        @Override Box lift(Box b) { return b.offset(0.0, 1.0, 0.0); }
        @Override boolean intersects(Box a, Box b) { return a.intersects(b); }
        @Override Iterable<Direction> sides() { return walkerSurface.horizontal(); }
        @Override BlockState state(BlockPos p) { return walkWorld().getBlockState(p); }
        @Override boolean oak(BlockState s) { return s.isOf(Blocks.OAK_DOOR); }
        @Override boolean doorBlock(BlockState s) { return s.getBlock() instanceof DoorBlock; }
        @Override boolean upper(BlockState s) { return s.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER; }
        @Override BlockState facing(BlockState s, Direction d) { return s.with(DoorBlock.FACING, d); }
        @Override BlockState lowerDoor(Direction d) { return Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, d).with(DoorBlock.OPEN, true).with(DoorBlock.HALF, DoubleBlockHalf.LOWER); }
        @Override BlockState upperHalf(BlockState s) { return s.with(DoorBlock.HALF, DoubleBlockHalf.UPPER); }
        @Override void set(BlockPos p, BlockState s) { walkWorld().setBlockState(p, s, 3); }
        @Override void remove(BlockPos p) { walkWorld().removeBlock(p, false); }
        @Override BlockState dirt() { return Blocks.DIRT.getDefaultState(); }
        @Override List<BlockPos> shaftWalls(BlockPos p) { return Moves.shaftWalls(walkWorld(), p); }
        @Override void sound(BlockPos p, BlockState s, float pitch) { walkWorld().playSound(null, p, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, pitch); }
        @Override void lookAt(BlockPos p) { Vec3d center = Vec3d.ofCenter(p); if (!lookEye(center, true)) getLookControl().lookAt(center); }
    };

    boolean updateSpeed(double base) {
        EntityAttributeInstance attribute = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute == null || Math.abs(attribute.getBaseValue() - base) < 1.0E-6) return false;
        attribute.setBaseValue(base);
        return true;
    }

    boolean serverWorldForFlood() { return walkWorld() instanceof ServerWorld; }
    Flood nearbyFlood() { return Flood.around((ServerWorld)walkWorld(), walkCell()); }
    void approachFloor(double x, double y, double z) { getMoveControl().moveTo(x, y, z, 1.0); }
    double waterDepth() { return getFluidHeight(FluidTags.WATER); }
    double waterJumpDepth() { return 0.4; }

    private final WalkerEscape<BlockPos, Box> escapeRoute = new WalkerEscape<BlockPos, Box>(this) {
        @Override BlockPos cell() { return walkCell(); }
        @Override BlockPos resume() { return resumeGoal; }
        @Override BlockPos end(Move m) { return m.to(); }
        @Override BlockPos copy(BlockPos p) { return walkerSurface.copy(p); }
        @Override String text(BlockPos p) { return PositionText.format(p); }
        @Override void send(BlockPos p, UUID id) { WalkerEntity.this.sendTo(p, id == null ? null : walkWorld().getPlayerByUuid(id)); }
        @Override boolean pain(BlockPos p) { return Terrain.painIn(walkWorld(), p); }
        @Override boolean dangerousFloor() { return Terrain.painUnder(walkWorld(), new BlockPos(getX(), getBoundingBox().minY - 0.2, getZ())); }
        @Override boolean dangerous(BlockPos p) { return Terrain.painStands(walkWorld(), p); }
        @Override int temperature(Heat heat, BlockPos p) { return heat.body(p); }
        @Override Route outOfHeat(BlockPos p, Heat heat) { return Escape.find(walkWorld(), p, body(), heat); }
        @Override Route outOfDanger(BlockPos p, int range) { return Escape.find(walkWorld(), p, body(), Escape.danger(walkWorld()), range); }
        @Override Box contract(double d) { return getBoundingBox().contract(d); }
        @Override Box expand(double d) { return getBoundingBox().expand(d, 0.0, d); }
        @Override Iterable<BlockPos> cells(Box b) { return BlockPos.iterate(new BlockPos(b.minX, b.minY, b.minZ), new BlockPos(b.maxX, b.maxY, b.maxZ)); }
        @Override Iterable<Box> boxes(BlockPos p) { return walkWorld().getBlockState(p).getCollisionShape(walkWorld(), p).getBoundingBoxes(); }
        @Override boolean intersects(Box part, BlockPos p, Box box) { return part.offset(p).intersects(box); }
        @Override boolean againstWall() { return horizontalCollision; }
        @Override double floor(BlockPos p) { return Terrain.footHeight(walkWorld(), p); }
        @Override double stepHeight() { return WalkerEntity.this.stepHeight; }
        @Override double distance(Move m) { return Math.sqrt(walkerSurface.square(m.from(), m.to())); }
        @Override String blockName(BlockPos p) { return equipmentRules.blockName(walkWorld().getBlockState(p)); }
        @Override void plannedBreaks(Move m, List<BlockPos> paid) { pathOrders.broken(m, paid); }
    };

    static final class Spawn {
        final EntityType<? extends WalkerEntity> type;
        final World world;
        Spawn(EntityType<? extends WalkerEntity> type, World world) {
            this.type = type;
            this.world = world;
        }
    }

    BlockPos walkCell() { return getBlockPos(); }
    boolean clientWorld() { return getEntityWorld().isClient; }
    boolean ridingVehicle() { return hasVehicle(); }
    boolean shortFall() { return fallDistance < 2.0F; }
    boolean justHurt() { return hurtTime > 0; }
    void sendGesture(byte status) { getEntityWorld().sendEntityStatus(this, status); }

    static final class Site {
        final BlockPos cell;
        BlockPos against;
        Direction side;
        ItemStack stack;
        BlockState state;

        Site(BlockPos cell) { this.cell = cell; }
        void support(Move move, boolean pillar) {
            against = move.from().down();
            side = pillar ? Direction.UP : beside(move.from(), move.to());
        }
    }

    boolean canReplace(Site site) { return getEntityWorld().getBlockState(site.cell).getMaterial().isReplaceable(); }
    boolean occupies(Site site) { return getBoundingBox().intersects(new Box(site.cell)); }
    void slowApproach(double factor) { setVelocity(getVelocity().multiply(factor, 1.0, factor)); }
    void approachPlacement(double x, double z, double speed) { getMoveControl().moveTo(x, getY(), z, speed); }
    double verticalSpeed() { return getVelocity().y; }
    double siteDistance(Site site) { return new Vec3d(getX(), getEyeY(), getZ()).squaredDistanceTo(Vec3d.ofCenter(site.cell)); }
    boolean placeAt(Site site) { return place(getMainHandStack(), site.against, site.side); }
    void lookAtSite(Site site) {
        Vec3d centre = Vec3d.ofCenter(site.cell);
        if (!lookEye(centre, true)) getLookControl().lookAt(centre.x, centre.y, centre.z);
    }
    void swingTool() { this.swingHand(Hand.MAIN_HAND); }
    boolean holdingTool() { return !getMainHandStack().isEmpty(); }
    void wearTool() { getMainHandStack().damage(1, getRandom(), null); }
    float hardnessAt(Site site) { return site.state.getHardness(getEntityWorld(), site.cell); }
    void breakAt(Site site) { getEntityWorld().breakBlock(site.cell, true, this); }
    void cracksAt(Site site, int stage) { getEntityWorld().setBlockBreakingInfo(getEntityId(), site.cell, stage); }
    void findObstacles(Move move) {
        Moves.broken(getEntityWorld(), move.from(), move.to(), getHeight(), getWidth(), move.kind(), breaking);
    }
    void playStrike(Site site) {
        BlockSoundGroup sound = site.state.getSoundGroup();
        this.getEntityWorld().playSound(null, site.cell, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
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
        boolean bars(boolean entering) { return Terrain.doorBars(walkWorld(), at, side, entering, getWidth()); }
        BlockPos immutable() { return at.toImmutable(); }
        double distanceSquared() { return squaredDistanceTo(Vec3d.ofCenter(at)); }

        void toggle(boolean open) {
            swingHand(Hand.MAIN_HAND);
            ((DoorBlock)state.getBlock()).setOpen(walkWorld(), state, at, open);
        }

        void gate(boolean open) {
            swingHand(Hand.MAIN_HAND);
            walkWorld().setBlockState(at, state.with(FenceGateBlock.OPEN, open), 10);
            walkWorld().playSound(null, at, open ? SoundEvents.BLOCK_FENCE_GATE_OPEN : SoundEvents.BLOCK_FENCE_GATE_CLOSE,
                SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }

    double doorDistance() { return getPos().subtract(Vec3d.ofBottomCenter(opened)).multiply(1.0, 0.0, 1.0).length(); }
    void leaveDoor() { getMoveControl().moveTo(leavingWhereTo.x, leavingWhereTo.y, leavingWhereTo.z, 1.0); }

    void faceColumn(double x, double z) {
        getMoveControl().moveTo(getX(), getY(), getZ(), 1.0);
        double y = getY() + getStandingEyeHeight();
        if (!lookEye(new Vec3d(x, y, z), true)) getLookControl().lookAt(x, y, z);
    }
}
