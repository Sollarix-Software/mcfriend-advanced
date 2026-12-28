package net.donila.friend.entity;

import net.donila.friend.platform.EntityCompat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.debug.PathReport;
import net.donila.friend.mind.Settings;
import net.donila.friend.perception.Eyes;
import net.donila.friend.talk.PlayerLanguage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class FriendEntity extends PathfinderMob {
    final FriendWork work = new FriendWork();
    final Set<Block> known = new HashSet<>();
    private final SimpleContainer bag = new SimpleContainer(27);
    BlockPos miningTarget;
    final Set<BlockPos> spotted = new HashSet<>();
    final Set<BlockPos> shelved = new HashSet<>();
    private static final int SWING_DURATION = 6;
    private Vec3 lastSpot;
    private static final int REPORT_INTERVAL = 10;
    private static final double REPORT_RANGE = 64.0;

    public FriendEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setCanPickUpLoot(true);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        this.goalSelector.addGoal(2, new PickUpGoal(this));
        this.goalSelector.addGoal(3, new MineGoal(this));
        this.goalSelector.addGoal(4, new SearchGoal(this) {
            @Override
            public boolean canUse() {
                return FriendEntity.this.work.searches() && super.canUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            public boolean canUse() {
                return FriendEntity.this.work.wanders(FriendEntity.this.isWorking()) && super.canUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide()) {
            ItemStack offered = player.getItemInHand(hand);
            boolean pickaxe = MineGoal.isPickaxe(offered);
            String message = work.interaction(this, pickaxe, () -> {
                ItemStack had = this.getItemBySlot(EquipmentSlot.MAINHAND);
                this.setItemSlot(EquipmentSlot.MAINHAND, offered.copyWithCount(1));
                offered.shrink(1);
                if (!had.isEmpty()) this.spawnAtLocation(had);
            });
            player.sendSystemMessage(Component.literal(PlayerLanguage.tr(player, message)));
            if (pickaxe) return InteractionResult.SUCCESS;
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }

    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    public void tick() {
        super.tick();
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
    }

    private void watchForFreeze() {
        Vec3 here = position();
        boolean still = lastSpot != null && here.distanceToSqr(lastSpot) < 0.01;
        lastSpot = here;
        if (!work.reportFreeze(still)) return;
        StringBuilder running = new StringBuilder();

        for (WrappedGoal w : this.goalSelector.getAvailableGoals()) {
            if (w.isRunning()) {
                running.append(w.getGoal().getClass().getSimpleName()).append('(').append(w.getPriority()).append(") ");
            }
        }

        String mine = this.miningTarget == null
            ? "нет"
            : this.miningTarget.toShortString()
                + " дист="
                + String.format("%.1f", this.getEyePosition().distanceTo(Vec3.atCenterOf(this.miningTarget)))
                + " путь="
                + this.canWalkTo(this.miningTarget);
        McFriend.LOGGER
            .info(
                "ЗАЛИП {}с | цели: {}| руда: {} | навигация: done={} stuck={} цель={} | отложено={}",
                new Object[]{
                    work.stillSeconds(),
                    running,
                    mine,
                    this.getNavigation().isDone(),
                    this.getNavigation().isStuck(),
                    this.getNavigation().getTargetPos(),
                    this.shelved.size()
                }
            );
    }

    private void reportPaths() {
        if (!work.reportPaths()) return;
        if (!(this.level() instanceof ServerLevel server)) return;
        BlockPos nearest = FriendWork.nearest(shelved, this::oreDistance);
        Path deadEnd = nearest == null ? null : getNavigation().createPath(nearest, 0);
        Path walking = getNavigation().getPath();
        PathReport report = new PathReport(getId(), PathReport.pointsOf(walking),
            walking == null ? 0 : walking.getNextNodeIndex(), PathReport.pointsOf(deadEnd),
            miningTarget, new ArrayList<>(shelved), FriendWork.queued(spotted, shelved, miningTarget));
        for (ServerPlayer player : server.players()) {
            if (FriendWork.showTo(player.distanceToSqr(this))) Platform.get().sendToPlayer(player, report);
        }
    }

    protected void customServerAiStep() {
        super.customServerAiStep();
        this.watchForFreeze();
        this.reportPaths();
        work.update(this, this.level().getServer(), this.tickCount);
    }

    public boolean wantsToPickUp(ItemStack stack) {
        return this.bag.canAddItem(stack);
    }

    public void collect(ItemEntity item) {
        this.pickUpItem(item);
    }

    protected void pickUpItem(ItemEntity item) {
        ItemStack stack = item.getItem();
        ItemStack left = bag.addItem(stack.copy());
        FriendWork.received(stack.getCount(), left.getCount(), amount -> {
            this.onItemPickup(item);
            this.take(item, amount);
            this.playSound(SoundEvents.ITEM_PICKUP, 0.2F, 1.6F);
        }, () -> item.discard(), () -> item.setItem(left));
    }

    public SimpleContainer getBag() {
        return this.bag;
    }

    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        EntityCompat.writeBag(this, this.bag, nbt);
    }

    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        EntityCompat.readBag(this, this.bag, nbt);
    }

    public void requestLook() {
        this.work.lookRequested = true;
    }

    public boolean isWorking() {
        return this.hasPickaxe();
    }

    public boolean hasPickaxe() {
        return MineGoal.isPickaxe(this.getItemBySlot(EquipmentSlot.MAINHAND));
    }

    public BlockPos getMiningTarget() {
        return this.miningTarget;
    }

    boolean isOreAt(BlockPos pos) { return Eyes.isOre(this.level().getBlockState(pos)); }

    double oreDistance(BlockPos pos) {
        return distanceToSqr(Vec3.atCenterOf(pos));
    }

    int lightAtFeet() {
        return level().getMaxLocalRawBrightness(blockPosition());
    }

    java.util.Optional<Player> listener(java.util.UUID id) {
        return java.util.Optional.ofNullable(id == null
            ? this.level().getNearestPlayer(this, Settings.get().hearingRange)
            : this.level().getPlayerByUUID(id));
    }

    public Set<BlockPos> getSpotted() {
        return this.spotted;
    }

    public boolean isShelved(BlockPos pos) {
        return this.shelved.contains(pos);
    }

    public void forgetMiningTarget(BlockPos pos) {
        if (pos != null) {
            this.shelved.add(pos.immutable());
        }

        this.miningTarget = null;
    }

    public void onMined(BlockPos pos) {
        this.shelved.remove(pos);
        this.spotted.remove(pos);
        this.miningTarget = null;
    }

    public boolean canWalkTo(BlockPos pos) {
        if (this.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= 3.2) {
            return true;
        }

        Path path = this.getNavigation().createPath(pos, 1);
        return path != null && path.canReach();
    }

    String oreName(Eyes.Sighting sighting) {
        return BuiltInRegistries.BLOCK.getKey(sighting.block()).getPath();
    }

    void speak(Player listener, String line) {
        listener.sendSystemMessage(Component.literal(PlayerLanguage.tr(listener, "<Друг>") + " " + line));
    }

    public static Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }
}
