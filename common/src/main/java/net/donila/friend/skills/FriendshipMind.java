package net.donila.friend.skills;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.recovery.RecoveryModule;
import net.donila.friend.platform.Platform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
                onOwnerDeath(world, player);
            }
        });
        Platform.get().events().playerJoin((player, server) -> notifyLoot(player));
        Platform.get().events().playerDisconnect((player, server) -> {
            if (player.level() instanceof ServerLevel world) {
                for (BoryaEntity borya : nearbyBorya(world, player, 128.0)) {
                    if (FriendshipOwner.isOwner(borya, player) && FriendshipLoot.hasRescued(borya)) {
                        FriendshipLoot.stashHome(borya);
                    }
                }
            }
        });
        Platform.get().events().useEntity((player, level, hand, target, hit) -> {
            if (!level.isClientSide && target instanceof BoryaEntity borya && player.getItemInHand(hand).isEmpty()) {
                if (FriendshipLoot.returnTo(borya, player)) {
                    borya.answer2(McFriend.id("friendship_loot_return"), player);
                    return net.minecraft.world.InteractionResult.SUCCESS;
                }
                if (borya.friendshipState().giftOffered && FriendshipOwner.isOwner(borya, player)
                    && !borya.friendshipState().pendingGift.isEmpty()) {
                    giveGift(borya, player);
                    return net.minecraft.world.InteractionResult.SUCCESS;
                }
            }
            if (!level.isClientSide && target instanceof BoryaEntity borya) {
                ItemStack held = player.getItemInHand(hand);
                if (held.has(DataComponents.FOOD) && FriendshipOwner.isOwner(borya, player)) {
                    FriendshipProgress.addXp(borya, player, FriendshipRules.XP_FEED, "feed", FriendshipRules.CD_FEED);
                    if (FriendshipProgress.learned(FriendshipRules.QUICK_RECONCILE) && borya.refusesHelp(player)) {
                        tryTreat(borya, player);
                    }
                }
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
    }

    public static void tick(BoryaEntity borya) {
        if (borya.level().isClientSide || !(borya.level() instanceof ServerLevel world)) {
            return;
        }
        Player owner = FriendshipOwner.owner(borya);
        if (owner == null) {
            return;
        }
        tickXp(borya, owner, world);
        if (FriendshipProgress.active(FriendshipRules.DANGER_SENSE, borya, owner)) {
            senseDanger(borya, owner, world);
        }
        if (FriendshipProgress.learned(FriendshipRules.LOOT_GUARD) && borya.friendshipState().lootDeath != null) {
            tickLootGuard(borya, owner, world);
        }
        if (borya.friendshipState().giftOffered && world.getGameTime() > borya.friendshipState().giftOfferUntil) {
            dropGift(borya);
        }
        notifyNearby(borya, owner);
    }

    public static boolean graveModsActive() {
        return RecoveryModule.available(net.donila.friend.skills.BoryaSkills.RETURN_ITEMS);
    }

    public static boolean dontGetLost(BoryaEntity borya) {
        Player owner = FriendshipOwner.owner(borya);
        return FriendshipProgress.active(FriendshipRules.DONT_GET_LOST, borya, owner);
    }

    public static boolean shoulder(BoryaEntity borya) {
        Player owner = FriendshipOwner.owner(borya);
        return owner != null
            && FriendshipProgress.active(FriendshipRules.SHOULDER_TO_SHOULDER, borya, owner)
            && borya.distanceTo(owner) <= 10.0
            && borya.getHealth() > borya.getMaxHealth() * 0.40F;
    }

    public static boolean preferOwnerOverBurrow(BoryaEntity borya) {
        Player owner = FriendshipOwner.owner(borya);
        if (owner == null || !dontGetLost(borya)) {
            return false;
        }
        if (borya.distanceTo(owner) > 24.0) {
            return false;
        }
        if (borya.getHealth() <= borya.getMaxHealth() * 0.35F) {
            return false;
        }
            return hostiles(borya, 12.0).size() < 3;
    }

    public static int followGiveUp(BoryaEntity borya) {
        return dontGetLost(borya) ? FriendshipRules.FOLLOW_GIVE_UP : FriendshipRules.FOLLOW_BASE_GIVE_UP;
    }

    public static double followSearch(BoryaEntity borya) {
        return dontGetLost(borya) ? 96.0 : 64.0;
    }

    public static boolean forgiveCombatHit(BoryaEntity borya, Player player) {
        if (!FriendshipProgress.active(FriendshipRules.QUICK_RECONCILE, borya, player)) {
            return false;
        }
        if (hostiles(borya, 8.0).isEmpty()) {
            return false;
        }
        long now = borya.level().getGameTime();
        if (now < borya.friendshipState().forgiveHitUntil) {
            return false;
        }
        borya.friendshipState().forgiveHitUntil = now + FriendshipRules.HIT_FORGIVE_COOLDOWN;
        borya.answer2(McFriend.id("friendship_careful"), player);
        return true;
    }

    public static int hitThreshold(BoryaEntity borya, Player player) {
        if (FriendshipProgress.active(FriendshipRules.QUICK_RECONCILE, borya, player)
            && !hostiles(borya, 8.0).isEmpty()) {
            return 4;
        }
        return 3;
    }

    public static boolean apologize(BoryaEntity borya, Player player) {
        if (!FriendshipProgress.learned(FriendshipRules.QUICK_RECONCILE)
            || !FriendshipOwner.isOwner(borya, player)
            || !borya.refusesHelp(player)) {
            return false;
        }
        long now = borya.level().getGameTime();
        if (now < borya.friendshipState().apologyUntil) {
            return false;
        }
        borya.playerHits().shortenRefusal(player.getUUID(), now, 0.5);
        borya.friendshipState().apologyUntil = now + FriendshipRules.APOLOGY_COOLDOWN;
        borya.answer2(McFriend.id("friendship_apology"), player);
        FriendshipProgress.addXp(borya, player, FriendshipRules.XP_GIFT_OR_PEACE, "peace", FriendshipRules.CD_GIFT_OR_PEACE);
        return true;
    }

    private static void tryTreat(BoryaEntity borya, Player player) {
        long now = borya.level().getGameTime();
        if (now < borya.friendshipState().treatUntil) {
            return;
        }
        borya.playerHits().clearRefusal(player.getUUID());
        borya.friendshipState().treatUntil = now + FriendshipRules.TREAT_COOLDOWN;
        borya.answer2(McFriend.id("friendship_treat"), player);
        FriendshipProgress.addXp(borya, player, FriendshipRules.XP_GIFT_OR_PEACE, "peace", FriendshipRules.CD_GIFT_OR_PEACE);
    }

    private static void tickXp(BoryaEntity borya, Player owner, ServerLevel world) {
        if (!FriendshipProgress.unlocked() || borya.refusesHelp(owner)) {
            return;
        }
        if (borya.tasks().behindByYou() && borya.distanceTo(owner) < 16.0) {
            borya.friendshipState().followWalk += owner.getDeltaMovement().horizontalDistance();
            if (borya.friendshipState().followWalk >= 120.0) {
                borya.friendshipState().followWalk = 0.0;
                FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_WALK, "walk", FriendshipRules.CD_WALK);
            }
        }
        if (!owner.isSleeping() && world.isNight() && borya.distanceTo(owner) <= 12.0 && (borya.byHome() || borya.isSleeping())) {
            FriendshipProgress.grantNight(borya, owner);
        }
        if (borya.distanceToSqr(owner) <= 36.0 && owner.getDeltaMovement().horizontalDistanceSqr() < 0.01
            && world.getGameTime() >= WorldSkills.get().friendshipCooldowns.getOrDefault("campfire", 0L)
            && (world.getGameTime() + borya.getId()) % 20 == 0
            && nearLitCampfire(world, owner.blockPosition(), 6)) {
            FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_CAMPFIRE, "campfire", FriendshipRules.CD_CAMPFIRE);
        }
        if (!hostiles(borya, 12.0).isEmpty() && borya.distanceTo(owner) <= 16.0 && !borya.runsAwayNow()) {
            FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_FIGHT, "fight", FriendshipRules.CD_FIGHT);
        }
        if (borya.byHome() && borya.distanceTo(owner) <= 16.0 && !borya.tasks().withoutDoes()) {
            FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_CHORES, "chores", FriendshipRules.CD_CHORES);
        }
        if (FriendshipProgress.learned(FriendshipRules.WALK_GIFTS) && !borya.byHome()) {
            WorldSkills.get().rareGiftActiveTicks++;
        }
    }

    private static void senseDanger(BoryaEntity borya, Player owner, ServerLevel world) {
        if (borya.distanceTo(owner) > 12.0 || borya.isSleeping() || borya.inFaint()) {
            return;
        }
        long now = world.getGameTime();
        for (Creeper creeper : world.getEntitiesOfClass(Creeper.class, owner.getBoundingBox().inflate(7.0))) {
            if (WARNED_CREEPERS.contains(creeper) || !visible(borya, creeper.position())) {
                continue;
            }
            Vec3 look = owner.getLookAngle();
            Vec3 to = creeper.position().subtract(owner.position()).normalize();
            double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, look.dot(to)))));
            if (angle > 95.0) {
                WARNED_CREEPERS.add(creeper);
                borya.getLookControl().setLookAt(creeper);
                world.playSound(null, borya.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.NEUTRAL, 0.6F, 1.4F);
                borya.answer2(McFriend.id("friendship_creeper"), owner);
                borya.friendshipState().lastDangerCreep = now;
                return;
            }
        }
        if (now >= borya.friendshipState().lastDangerLava + 300 && !owner.isShiftKeyDown()) {
            BlockPos ahead = owner.blockPosition().relative(owner.getDirection(), 2);
            if (lavaNear(world, ahead) && visible(borya, Vec3.atCenterOf(ahead))) {
                borya.friendshipState().lastDangerLava = now;
                borya.answer2(McFriend.id("friendship_lava"), owner);
                return;
            }
        }
        if (now >= borya.friendshipState().lastDangerCliff + 300 && !owner.isShiftKeyDown()) {
            BlockPos ahead = owner.blockPosition().relative(owner.getDirection(), 2);
            if (cliff(world, ahead) && visible(borya, Vec3.atCenterOf(ahead))) {
                borya.friendshipState().lastDangerCliff = now;
                borya.answer2(McFriend.id("friendship_cliff"), owner);
            }
        }
    }

    private static void onOwnerDeath(ServerLevel world, ServerPlayer player) {
        if (!FriendshipRules.lootGuardAllowed(graveModsActive())) {
            return;
        }
        for (BoryaEntity borya : nearbyBorya(world, player, 48.0)) {
            if (!FriendshipProgress.active(FriendshipRules.LOOT_GUARD, borya, player)) {
                continue;
            }
            if (borya.distanceTo(player) > 48.0) {
                continue;
            }
            borya.friendshipState().lootDeath = player.blockPosition();
            borya.friendshipState().lootGuardUntil = world.getGameTime() + FriendshipRules.LOOT_GUARD_TICKS;
        }
    }

    private static void tickLootGuard(BoryaEntity borya, Player owner, ServerLevel world) {
        BlockPos death = borya.friendshipState().lootDeath;
        if (death == null) {
            return;
        }
        boolean danger = lavaNear(world, death) || world.getBlockState(death).is(Blocks.FIRE)
            || world.getBlockState(death).is(Blocks.CACTUS)
            || hostiles(borya, 8.0).size() >= 2;
        var drops = world.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(death).inflate(5.0),
            drop -> FriendshipLoot.belongsTo(drop, owner));
        if (danger) {
            for (ItemEntity drop : drops) {
                if (!drop.onGround() || drop.getItem().isEmpty()) {
                    continue;
                }
                ItemStack before = drop.getItem().copy();
                ItemStack leftover = FriendshipLoot.rescue(borya, before);
                if (leftover.getCount() < before.getCount()) {
                    if (leftover.isEmpty()) {
                        drop.discard();
                    } else {
                        drop.setItem(leftover);
                    }
                }
            }
            borya.answer2(McFriend.id("friendship_loot_saved"), owner);
        } else {
            for (ItemEntity drop : drops) {
                ((net.donila.friend.mixin.ItemAgeAccess) drop).mcfriend$age(0);
            }
        }
        if (world.getGameTime() > borya.friendshipState().lootGuardUntil || drops.isEmpty() && !FriendshipLoot.hasRescued(borya)) {
            borya.friendshipState().lootDeath = null;
        }
        if (owner.isAlive() && borya.distanceTo(owner) <= 5.0 && FriendshipLoot.hasRescued(borya)) {
            FriendshipLoot.returnTo(borya, owner);
            borya.answer2(McFriend.id("friendship_loot_return"), owner);
        }
    }

    private static void notifyLoot(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel world)) {
            return;
        }
        for (BoryaEntity borya : nearbyBorya(world, player, 128.0)) {
            if (!FriendshipOwner.isOwner(borya, player)) {
                continue;
            }
            notifyNearby(borya, player);
        }
    }

    private static void notifyNearby(BoryaEntity borya, Player owner) {
        String notice = borya.friendshipState().pendingLootNotice;
        if (notice == null || notice.isEmpty() || borya.distanceTo(owner) > 8.0) {
            return;
        }
        String line = "chest".equals(notice) ? "friendship_loot_chest"
            : "bag".equals(notice) ? "friendship_loot_bag" : "friendship_loot_partial";
        borya.answer2(McFriend.id(line), owner);
        borya.friendshipState().pendingLootNotice = "";
    }

    public static void offerGift(BoryaEntity borya, Player owner, ItemStack gift) {
        borya.friendshipState().pendingGift = gift;
        borya.friendshipState().giftOffered = true;
        borya.friendshipState().giftOfferUntil = borya.level().getGameTime() + 1200;
        borya.answer2(McFriend.id("friendship_gift"), owner);
        FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_GIFT_OR_PEACE, "gift", FriendshipRules.CD_GIFT_OR_PEACE);
    }

    private static void giveGift(BoryaEntity borya, Player player) {
        ItemStack gift = borya.friendshipState().pendingGift;
        player.getInventory().add(gift);
        if (!gift.isEmpty()) {
            player.drop(gift, false);
        }
        borya.friendshipState().pendingGift = ItemStack.EMPTY;
        borya.friendshipState().giftOffered = false;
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
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
            if (!world.hasChunkAt(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if ((state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) && state.getValue(CampfireBlock.LIT)) {
                return true;
            }
        }
        return false;
    }

    private static boolean lavaNear(ServerLevel world, BlockPos pos) {
        for (BlockPos around : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (world.getFluidState(around).is(Fluids.LAVA) || world.getBlockState(around).is(Blocks.LAVA)) {
                return true;
            }
        }
        return false;
    }

    private static boolean cliff(ServerLevel world, BlockPos pos) {
        if (!world.getFluidState(pos.below()).isEmpty()) {
            return false;
        }
        for (int i = 1; i <= 6; i++) {
            BlockPos below = pos.below(i);
            if (!world.getBlockState(below).isAir() && world.getFluidState(below).isEmpty()) {
                return i >= 6;
            }
            if (!world.getFluidState(below).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean visible(BoryaEntity borya, Vec3 target) {
        HitResult hit = borya.level().clip(new ClipContext(borya.getEyePosition(), target,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, borya));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(target) < 1.5;
    }

    static List<Mob> hostiles(BoryaEntity borya, double range) {
        return borya.level().getEntitiesOfClass(Mob.class, borya.getBoundingBox().inflate(range),
            mob -> mob instanceof Enemy && mob.isAlive());
    }

    private static List<BoryaEntity> nearbyBorya(ServerLevel world, Player player, double range) {
        return world.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(range), BoryaEntity::isAlive);
    }

}
