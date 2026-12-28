package net.donila.friend.skills;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.recovery.RecoveryModule;
import net.donila.friend.platform.Platform;
import net.donila.friend.platform.GameCompat;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Фоновые сенсоры, опыт дружбы, охрана лута и уведомления. */
public final class FriendshipMind {
    private static final Set<Creeper> WARNED_CREEPERS = Collections.newSetFromMap(new WeakHashMap<>());

    private FriendshipMind() {
    }

    public static void register() {
        Platform.get().events().serverStopped(server -> WARNED_CREEPERS.clear());
        Platform.get().events().livingDeath((entity, source) -> {
            if (entity instanceof ServerPlayer player && player.level() instanceof ServerLevel world) {
                try (WorldSkills.Scope scope = WorldSkills.activate(player)) {
                    onOwnerDeath(world, player);
                }
            }
        });
        Platform.get().events().playerJoin((player, server) -> notifyLoot(player));
        Platform.get().events().playerDisconnect((player, server) -> {
            if (player.level() instanceof ServerLevel world) {
                for (BoryaEntity borya : nearbyBorya(world, player, 128.0)) {
                    if (FriendshipLoot.mayCollect(borya, player) && FriendshipLoot.hasRescued(borya)) {
                        FriendshipLoot.stashHome(borya);
                    }
                }
            }
        });
        Platform.get().events().useEntity((player, level, hand, target, hit) -> {
            if (!level.isClientSide && target instanceof BoryaEntity borya && player.getItemInHand(hand).isEmpty()) {
                if (FriendshipLoot.returnTo(borya, player)) {
                    return net.minecraft.world.InteractionResult.SUCCESS;
                }
                if (giveGift(borya, player)) {
                    return net.minecraft.world.InteractionResult.SUCCESS;
                }
            }
            if (!level.isClientSide && target instanceof BoryaEntity borya) {
                ItemStack held = player.getItemInHand(hand);
                if (GameCompat.edible(held) && FriendshipOwner.isOwner(borya, player)) {
                    try (WorldSkills.Scope scope = WorldSkills.activate(borya)) {
                        FriendshipCare.fed(borya, new FriendshipView(player));
                    }
                }
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
    }

    public static void tick(BoryaEntity borya) {
        FriendshipCare.tick(borya, !borya.level().isClientSide && borya.level() instanceof ServerLevel);
    }

    public static boolean graveModsActive() {
        return RecoveryModule.available(net.donila.friend.skills.BoryaSkills.RETURN_ITEMS);
    }

    public static boolean dontGetLost(BoryaEntity borya) {
        return FriendshipCare.dontGetLost(borya);
    }

    public static boolean shoulder(BoryaEntity borya) {
        return FriendshipCare.shoulder(borya);
    }

    public static boolean preferOwnerOverBurrow(BoryaEntity borya) {
        return FriendshipCare.preferOwnerOverBurrow(borya);
    }

    public static int followGiveUp(BoryaEntity borya) {
        return FriendshipCare.followGiveUp(borya);
    }

    public static double followSearch(BoryaEntity borya) {
        return FriendshipCare.followSearch(borya);
    }

    public static boolean forgiveCombatHit(BoryaEntity borya, Player player) {
        return FriendshipCare.forgiveCombatHit(borya, new FriendshipView(player));
    }

    public static int hitThreshold(BoryaEntity borya, Player player) {
        return FriendshipCare.hitThreshold(borya, new FriendshipView(player));
    }

    public static boolean apologize(BoryaEntity borya, Player player) {
        return FriendshipCare.apologize(borya, new FriendshipView(player));
    }

    static final class FriendshipView {
        final Player player;
        FriendshipView(Player player) { this.player = player; }
        boolean sameWorld(BoryaEntity who) { return player.level() == who.level(); }
        boolean server(BoryaEntity who) { return who.level() instanceof ServerLevel; }
        static final boolean SEPARATE_GUARD = false;
        void guard(BoryaEntity borya) { tickLootGuard(borya, player, world(borya)); }
        void notifyOwner(BoryaEntity borya) { notifyNearby(borya, player); }
        void expireGift(BoryaEntity borya, long now) {
            FriendshipCare.expire(borya.friendshipState().giftOffered, now,
                borya.friendshipState().giftOfferUntil, () -> dropGift(borya));
        }
        boolean night(BoryaEntity borya) { return world(borya).isNight(); }
        long day(BoryaEntity borya) { return world(borya).getDayTime(); }
        int id(BoryaEntity borya) { return borya.getId(); }
        java.util.UUID ownerId() { return player.getUUID(); }
        double speedSquared() { return player.getDeltaMovement().horizontalDistanceSqr(); }
        boolean campfire(BoryaEntity borya, int radius) { return nearLitCampfire(world(borya), player.blockPosition(), radius); }
        long time(BoryaEntity borya) { return borya.level().getGameTime(); }
        void shortenRefusal(BoryaEntity borya, long now) { borya.playerHits().shortenRefusal(player.getUUID(), now, 0.5); }
        void clearRefusal(BoryaEntity borya) { borya.playerHits().clearRefusal(player.getUUID()); }
        boolean sneaking() { return player.isShiftKeyDown(); }
        private ServerLevel world(BoryaEntity borya) { return (ServerLevel) borya.level(); }
        boolean warnCreeper(BoryaEntity borya) { return FriendshipMind.warnCreeper(borya, player, world(borya)); }
        boolean lava(BoryaEntity borya) {
            BlockPos ahead = player.blockPosition().relative(player.getDirection(), 2);
            return lavaNear(world(borya), ahead) && visible(borya, Vec3.atCenterOf(ahead));
        }
        boolean cliff(BoryaEntity borya) {
            BlockPos ahead = player.blockPosition().relative(player.getDirection(), 2);
            return FriendshipMind.cliff(world(borya), ahead) && visible(borya, Vec3.atCenterOf(ahead));
        }
    }

    private static boolean warnCreeper(BoryaEntity borya, Player owner, ServerLevel world) {
        return FriendshipCare.warn(world.getEntitiesOfClass(Creeper.class, owner.getBoundingBox().inflate(7.0)),
            creeper -> WARNED_CREEPERS.contains(creeper), creeper -> visible(borya, creeper.position()), creeper -> {
                Vec3 look = owner.getLookAngle();
                Vec3 to = creeper.position().subtract(owner.position()).normalize();
                return look.dot(to);
            }, creeper -> {
                WARNED_CREEPERS.add(creeper);
                borya.getLookControl().setLookAt(creeper);
                world.playSound(null, borya.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.NEUTRAL, 0.6F, 1.4F);
            });
    }

    private static void onOwnerDeath(ServerLevel world, ServerPlayer player) {
        if (!LootRecovery.enabled(graveModsActive())) return;
        LootRecovery.begin(nearbyBorya(world, player, 48.0), new FriendshipView(player), world.getGameTime(),
            who -> who.friendshipState().claim(FriendshipLoot.hasRescued(who)),
            (who, until) -> who.friendshipState().beginGuard(player.getUUID(), player.blockPosition(), until));
    }

    private static void tickLootGuard(BoryaEntity borya, Player owner, ServerLevel world) {
        FriendshipLoot.State state = borya.friendshipState();
        BlockPos death = state.target(() -> LootRecovery.enabled(graveModsActive()), world::getGameTime, () -> false);
        if (!state.patrol(death, 0, owner.getUUID())) return;
        boolean danger = LootRecovery.danger(hostiles(borya, 8.0).size(), Collections.singleton(death),
            pos -> lavaNear(world, pos) || world.getBlockState(pos).is(Blocks.FIRE) || world.getBlockState(pos).is(Blocks.CACTUS));
        var drops = world.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(death).inflate(5.0),
            drop -> FriendshipLoot.belongsTo(drop, owner));
        LootRecovery.watch(borya, owner.getUUID(), () -> new FriendshipView(owner), drops, danger,
            drop -> LootRecovery.reachable(drop.isAlive(), drop.onGround(), drop.getItem().getCount(), borya.distanceTo(drop)),
            drop -> LootRecovery.rescue(drop.getItem(), ItemStack::getCount,
                stack -> FriendshipLoot.rescue(borya, stack), drop::discard, drop::setItem),
            drop -> LootRecovery.preserve(0, age -> ((net.donila.friend.mixin.ItemAgeAccess) drop).mcfriend$age(age)),
            () -> state.lootOwner = owner.getUUID());
        LootRecovery.conclude(state, FriendshipLoot.hasRescued(borya), drops.isEmpty(), () -> FriendshipLoot.returnTo(borya, owner));
    }

    private static void notifyLoot(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel world)) {
            return;
        }
        FriendshipCare.owned(nearbyBorya(world, player, 128.0), new FriendshipView(player),
                borya -> notifyNearby(borya, player));
    }

    private static void notifyNearby(BoryaEntity borya, Player owner) {
        FriendshipLoot.State state = borya.friendshipState();
        LootRecovery.notifyNearby(borya, new FriendshipView(owner), state.pendingLootNotice,
                state.lootOwner, () -> state.pendingLootNotice = "");
    }

    public static void offerGift(BoryaEntity borya, Player owner, ItemStack gift) {
        borya.friendshipState().pendingGift = gift;
        borya.friendshipState().giftOffered = true;
        borya.friendshipState().giftOfferUntil = FriendshipCare.offerGift(borya, new FriendshipView(owner));
    }

    private static boolean giveGift(BoryaEntity borya, Player player) {
        ItemStack gift = borya.friendshipState().pendingGift;
        return FriendshipCare.acceptGift(borya, new FriendshipView(player),
            borya.friendshipState().giftOffered && !gift.isEmpty(), null, borya.friendshipState().giftOfferUntil,
            () -> player.getInventory().add(gift), () -> !gift.isEmpty(),
            () -> { player.drop(gift, false); return true; }, () -> {
                borya.friendshipState().pendingGift = ItemStack.EMPTY;
                borya.friendshipState().giftOffered = false;
            });
    }

    private static void dropGift(BoryaEntity borya) {
        ItemStack gift = borya.friendshipState().pendingGift;
        if (!gift.isEmpty()) {
            borya.spawnAtLocation(gift.copy());
        }
        borya.friendshipState().pendingGift = ItemStack.EMPTY;
        borya.friendshipState().giftOffered = false;
    }

    public static boolean nearLitCampfire(ServerLevel world, BlockPos center, int radius) {
        return FriendshipCare.campfire(BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius)),
                radius, pos -> pos.distSqr(center), pos -> {
            if (!world.hasChunkAt(pos)) return false;
            BlockState state = world.getBlockState(pos);
            return (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) && state.getValue(CampfireBlock.LIT);
        });
    }

    private static boolean lavaNear(ServerLevel world, BlockPos pos) {
        return FriendshipCare.nearby(BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)), around -> {
            return world.getFluidState(around).is(Fluids.LAVA) || world.getBlockState(around).is(Blocks.LAVA);
        });
    }

    private static boolean cliff(ServerLevel world, BlockPos pos) {
        return FriendshipCare.cliff(i -> !world.getFluidState(pos.below(i)).isEmpty(),
            i -> world.getBlockState(pos.below(i)).isAir());
    }

    private static boolean visible(BoryaEntity borya, Vec3 target) {
        HitResult hit = borya.level().clip(new ClipContext(borya.getEyePosition(), target,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, borya));
        return FriendshipCare.visible(hit.getType() == HitResult.Type.MISS, hit.getLocation().distanceTo(target));
    }

    static List<Mob> hostiles(BoryaEntity borya, double range) {
        return borya.level().getEntitiesOfClass(Mob.class, borya.getBoundingBox().inflate(range),
            mob -> mob instanceof Enemy && mob.isAlive());
    }

    private static List<BoryaEntity> nearbyBorya(ServerLevel world, Player player, double range) {
        return world.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(range), BoryaEntity::isAlive);
    }
}
