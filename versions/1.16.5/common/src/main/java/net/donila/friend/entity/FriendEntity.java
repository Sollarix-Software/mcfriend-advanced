/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;
import net.donila.friend.platform.Platform;
import net.donila.friend.shim.Stacks;
import net.minecraft.text.LiteralText;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.debug.PathReport;
import net.donila.friend.entity.MineGoal;
import net.donila.friend.entity.PickUpGoal;
import net.donila.friend.entity.SearchGoal;
import net.donila.friend.mind.Settings;
import net.donila.friend.perception.Eyes;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public class FriendEntity
extends PathAwareEntity {
    final FriendWork work = new FriendWork();
    final Set<Block> known = new HashSet<Block>();
    private final SimpleInventory bag = new SimpleInventory(27);
    BlockPos miningTarget;
    final Set<BlockPos> spotted = new HashSet<BlockPos>();
    final Set<BlockPos> shelved = new HashSet<BlockPos>();
    private static final int SWING_DURATION = 6;
    private Vec3d lastSpot;
    private static final int REPORT_INTERVAL = 10;
    private static final double REPORT_RANGE = 64.0;

    public FriendEntity(EntityType<? extends PathAwareEntity> type, World level) {
        super(type, level);
        this.setCanPickUpLoot(true);
    }

    protected void initGoals() {
        this.goalSelector.add(0, (Goal)new SwimGoal((MobEntity)this));
        this.goalSelector.add(1, (Goal)new EscapeDangerGoal((PathAwareEntity)this, 1.5));
        this.goalSelector.add(2, (Goal)new PickUpGoal(this));
        this.goalSelector.add(3, (Goal)new MineGoal(this));
        this.goalSelector.add(4, (Goal)new SearchGoal(this){
            @Override
            public boolean canStart() {
                return FriendEntity.this.work.searches() && super.canStart();
            }
        });
        this.goalSelector.add(5, (Goal)new WanderAroundFarGoal(this, 1.0){
            public boolean canStart() {
                return FriendEntity.this.work.wanders(FriendEntity.this.isWorking()) && super.canStart();
            }
        });
        this.goalSelector.add(6, (Goal)new LookAtEntityGoal((MobEntity)this, PlayerEntity.class, 8.0f));
        this.goalSelector.add(7, (Goal)new LookAroundGoal((MobEntity)this));
    }

    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!this.getEntityWorld().isClient()) {
            ItemStack offered = player.getStackInHand(hand);
            boolean pickaxe = MineGoal.isPickaxe(offered);
            String message = work.interaction(this, pickaxe, () -> {
                ItemStack had = getEquippedStack(EquipmentSlot.MAINHAND);
                equipStack(EquipmentSlot.MAINHAND, Stacks.copyWithCount(offered, 1));
                offered.decrement(1);
                if (!had.isEmpty()) dropStack(had);
            });
            player.sendMessage(new LiteralText(PlayerLanguage.tr(player, message)), false);
            if (pickaxe) return ActionResult.SUCCESS;
        }
        return ActionResult.success((boolean)this.getEntityWorld().isClient());
    }

    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    public void tick() {
        super.tick();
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
    }

    private void watchForFreeze() {
        Vec3d here = getPos();
        boolean still = lastSpot != null && here.squaredDistanceTo(lastSpot) < 0.01;
        lastSpot = here;
        if (!work.reportFreeze(still)) return;
        StringBuilder running = new StringBuilder();
        this.goalSelector.getRunningGoals().forEach(w -> running.append(w.getGoal().getClass().getSimpleName()).append('(').append(w.getPriority()).append(") "));
        String mine = this.miningTarget == null ? "нет" : PositionText.format(this.miningTarget) + " дист=" + String.format("%.1f", new Vec3d(this.getX(), this.getEyeY(), this.getZ()).distanceTo(Vec3d.ofCenter((Vec3i)this.miningTarget))) + " путь=" + this.canWalkTo(this.miningTarget);
        McFriend.LOGGER.info("ЗАЛИП {}с | цели: {}| руда: {} | навигация: done={} stuck={} цель={} | отложено={}", new Object[]{work.stillSeconds(), running, mine, this.getNavigation().isIdle(), this.getNavigation().isNearPathStartPos(), this.getNavigation().getTargetPos(), this.shelved.size()});
    }

    private void reportPaths() {
        if (!work.reportPaths()) return;
        if (!(getEntityWorld() instanceof ServerWorld)) return;
        ServerWorld server = (ServerWorld)getEntityWorld();
        BlockPos nearest = FriendWork.nearest(shelved, this::oreDistance);
        Path deadEnd = nearest == null ? null : getNavigation().findPathTo(nearest, 0);
        Path walking = getNavigation().getCurrentPath();
        PathReport report = new PathReport(getEntityId(), PathReport.pointsOf(walking),
            walking == null ? 0 : walking.getCurrentNodeIndex(), PathReport.pointsOf(deadEnd),
            miningTarget, new ArrayList<>(shelved), FriendWork.queued(spotted, shelved, miningTarget));
        for (ServerPlayerEntity player : server.getPlayers()) {
            if (FriendWork.showTo(player.squaredDistanceTo(this))) Platform.get().sendToPlayer(player, report);
        }
    }

    protected void mobTick() {
        super.mobTick();
        this.watchForFreeze();
        this.reportPaths();
        work.update(this, this.getEntityWorld().getServer(), this.age);
    }

    public boolean canGather(ItemStack stack) {
        return this.bag.canInsert(stack);
    }

    public void collect(ItemEntity item) {
        this.loot(item);
    }

    protected void loot(ItemEntity item) {
        ItemStack stack = item.getStack();
        ItemStack left = bag.addStack(stack.copy());
        FriendWork.received(stack.getCount(), left.getCount(), amount -> {
            sendPickup(item, amount);
            playSound(SoundEvents.ENTITY_ITEM_PICKUP, 0.2F, 1.6F);
        }, () -> item.remove(), () -> item.setStack(left));
    }

    public SimpleInventory getBag() {
        return this.bag;
    }

    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.put("Bag", (NbtElement)this.bag.toNbtList());
    }

    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.bag.readNbtList(nbt.getList("Bag", 10));
    }

    public void requestLook() {
        this.work.lookRequested = true;
    }

    public boolean isWorking() {
        return this.hasPickaxe();
    }

    public boolean hasPickaxe() {
        return MineGoal.isPickaxe(this.getEquippedStack(EquipmentSlot.MAINHAND));
    }

    public BlockPos getMiningTarget() {
        return this.miningTarget;
    }

    boolean isOreAt(BlockPos pos) { return Eyes.isOre(this.getEntityWorld().getBlockState(pos)); }

    double oreDistance(BlockPos pos) {
        return squaredDistanceTo(Vec3d.ofCenter(pos));
    }

    int lightAtFeet() {
        return getEntityWorld().getLightLevel(getBlockPos());
    }

    java.util.Optional<PlayerEntity> listener(java.util.UUID id) {
        return java.util.Optional.ofNullable(id == null
            ? this.getEntityWorld().getClosestPlayer(this, Settings.get().hearingRange)
            : this.getEntityWorld().getPlayerByUuid(id));
    }

    public Set<BlockPos> getSpotted() {
        return this.spotted;
    }

    public boolean isShelved(BlockPos pos) {
        return this.shelved.contains(pos);
    }

    public void forgetMiningTarget(BlockPos pos) {
        if (pos != null) {
            this.shelved.add(pos.toImmutable());
        }
        this.miningTarget = null;
    }

    public void onMined(BlockPos pos) {
        this.shelved.remove(pos);
        this.spotted.remove(pos);
        this.miningTarget = null;
    }

    public boolean canWalkTo(BlockPos pos) {
        if (new Vec3d(this.getX(), this.getEyeY(), this.getZ()).distanceTo(Vec3d.ofCenter((Vec3i)pos)) <= 3.2) {
            return true;
        }
        Path path = this.getNavigation().findPathTo(pos, 1);
        return path != null && path.reachesTarget();
    }

    String oreName(Eyes.Sighting sighting) {
        return Registry.BLOCK.getId(sighting.block()).getPath();
    }

    void speak(PlayerEntity listener, String line) {
        listener.sendMessage((Text)new LiteralText(PlayerLanguage.tr(listener, "<Друг>") + " " + line), false);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25);
    }
}

