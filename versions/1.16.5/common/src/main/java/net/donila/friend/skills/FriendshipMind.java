package net.donila.friend.skills;

import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class FriendshipMind {
    private FriendshipMind() {}

    public static final class State {
        double followWalk;
        double previousX, previousZ;
        UUID walker;
        UUID lastOwner;
        public final FriendshipLoot loot = new FriendshipLoot();
        long lastDangerLava, lastDangerCliff, lastDangerCreep;
        UUID warnedCreeper;
        public long forgiveHitUntil, apologyUntil;
        public long campCooldownUntil, campRestSince, lastShareFood, lastShareTorch;
        public int campHealed;
        private ItemStack gift = ItemStack.EMPTY;
        private UUID recipient;
        private long until;

        public boolean hasGift() { return !gift.isEmpty(); }

        public void read(NbtCompound tag) {
            loot.read(tag);
            campCooldownUntil = tag.getLong("FriendshipCampUntil");
            lastShareFood = tag.getLong("FriendshipFood");
            lastShareTorch = tag.getLong("FriendshipTorch");
            gift = ItemStack.fromNbt(tag.getCompound("FriendshipGift"));
            recipient = tag.containsUuid("FriendshipRecipient") ? tag.getUuid("FriendshipRecipient") : null;
            until = tag.getLong("FriendshipGiftUntil");
        }

        public void write(NbtCompound tag) {
            loot.write(tag);
            tag.putLong("FriendshipCampUntil", campCooldownUntil);
            tag.putLong("FriendshipFood", lastShareFood);
            tag.putLong("FriendshipTorch", lastShareTorch);
            if (hasGift()) {
                tag.put("FriendshipGift", gift.writeNbt(new NbtCompound()));
                if (recipient != null) tag.putUuid("FriendshipRecipient", recipient);
                tag.putLong("FriendshipGiftUntil", until);
            }
        }
    }

    public static void offerGift(BoryaEntity who, PlayerEntity player, ItemStack gift) {
        State state = who.friendshipState();
        state.gift = gift;
        state.recipient = player.getUuid();
        state.until = who.getEntityWorld().getTime() + 1200;
        who.answer2(McFriend.id("friendship_gift"), player);
        FriendshipProgress.addXp(who, player, FriendshipRules.XP_GIFT_OR_PEACE, "gift", FriendshipRules.CD_GIFT_OR_PEACE);
    }

    public static boolean acceptGift(BoryaEntity who, PlayerEntity player) {
        State state = who.friendshipState();
        if (!state.hasGift() || !player.getUuid().equals(state.recipient)
                || who.distanceTo(player) > 5 || who.getEntityWorld().getTime() > state.until
                || !FriendshipOwner.isOwner(who, player)) return false;
        player.inventory.insertStack(state.gift);
        if (state.hasGift() && who.dropStack(state.gift.copy()) != null) state.gift = ItemStack.EMPTY;
        return true;
    }

    public static void tick(BoryaEntity borya) {
        if (!FriendshipProgress.unlocked() || !(borya.getEntityWorld() instanceof ServerWorld)
                || !borya.isAlive() || borya.inFaint()) return;
        ServerWorld world = (ServerWorld) borya.getEntityWorld();
        State state = borya.friendshipState();
        if (state.hasGift() && world.getTime() > state.until && borya.dropStack(state.gift.copy()) != null)
            state.gift = ItemStack.EMPTY;
        PlayerEntity owner = FriendshipOwner.owner(borya);
        state.lastOwner = owner == null ? null : owner.getUuid();
        if (!FriendshipOwner.perkFor(borya, owner)) {
            borya.friendshipState().walker = null;
            return;
        }
        tickXp(borya, owner, world);
        if (FriendshipProgress.learned(FriendshipRules.DANGER_SENSE)
                && (world.getTime() + borya.getEntityId()) % 10 == 0) senseDanger(borya, owner, world);
    }

    public static boolean dontGetLost(BoryaEntity borya) {
        PlayerEntity owner = FriendshipOwner.owner(borya);
        return FriendshipProgress.active(FriendshipRules.DONT_GET_LOST, borya, owner);
    }

    public static boolean shoulder(BoryaEntity borya) {
        PlayerEntity owner = FriendshipOwner.owner(borya);
        return owner != null
            && FriendshipProgress.active(FriendshipRules.SHOULDER_TO_SHOULDER, borya, owner)
            && borya.distanceTo(owner) <= 10.0
            && borya.getHealth() > borya.getMaxHealth() * 0.40F;
    }

    public static int followGiveUp(BoryaEntity borya) {
        return dontGetLost(borya) ? FriendshipRules.FOLLOW_GIVE_UP : FriendshipRules.FOLLOW_BASE_GIVE_UP;
    }

    public static double followSearch(BoryaEntity borya) {
        return dontGetLost(borya) ? 96.0 : 64.0;
    }

    public static boolean forgiveCombatHit(BoryaEntity borya, PlayerEntity player) {
        if (!FriendshipProgress.active(FriendshipRules.QUICK_RECONCILE, borya, player)) {
            return false;
        }
        if (hostiles(borya, 8.0).isEmpty()) {
            return false;
        }
        long now = borya.getEntityWorld().getTime();
        if (now < borya.friendshipState().forgiveHitUntil) {
            return false;
        }
        borya.friendshipState().forgiveHitUntil = now + FriendshipRules.HIT_FORGIVE_COOLDOWN;
        borya.answer2(McFriend.id("friendship_careful"), player);
        return true;
    }

    public static int hitThreshold(BoryaEntity borya, PlayerEntity player) {
        if (FriendshipProgress.active(FriendshipRules.QUICK_RECONCILE, borya, player)
            && !hostiles(borya, 8.0).isEmpty()) {
            return 4;
        }
        return 3;
    }

    public static void fed(BoryaEntity who, PlayerEntity owner) {
        FriendshipProgress.addXp(who, owner, FriendshipRules.XP_FEED, "feed", FriendshipRules.CD_FEED);
    }

    public static boolean apologize(BoryaEntity borya, PlayerEntity player) {
        if (borya.inFaint() || borya.perished() || borya.distanceTo(player) > 8.0F
            || !FriendshipProgress.learned(FriendshipRules.QUICK_RECONCILE)
            || !FriendshipOwner.isOwner(borya, player)
            || !borya.refusesHelp(player)) {
            return false;
        }
        long now = borya.getEntityWorld().getTime();
        if (now < borya.friendshipState().apologyUntil) {
            return false;
        }
        borya.shortenRefusal(player, now);
        borya.friendshipState().apologyUntil = now + FriendshipRules.APOLOGY_COOLDOWN;
        borya.answer2(McFriend.id("friendship_apology"), player);
        FriendshipProgress.addXp(borya, player, FriendshipRules.XP_GIFT_OR_PEACE, "peace", FriendshipRules.CD_GIFT_OR_PEACE);
        return true;
    }

    private static void tickXp(BoryaEntity borya, PlayerEntity owner, ServerWorld world) {
        if (!FriendshipProgress.unlocked() || borya.refusesHelp(owner)) {
            return;
        }
        State state = borya.friendshipState();
        boolean walking = borya.tasks().behindByYou() && borya.distanceTo(owner) < 16.0;
        if (walking && owner.getUuid().equals(state.walker)) {
            double step = Math.hypot(owner.getX() - state.previousX, owner.getZ() - state.previousZ);
            if (step < 4.0) state.followWalk += step;
            if (state.followWalk >= 120.0) {
                state.followWalk = 0.0;
                FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_WALK, "walk", FriendshipRules.CD_WALK);
            }
        } else {
            state.followWalk = 0.0;
        }
        state.walker = walking ? owner.getUuid() : null;
        state.previousX = owner.getX();
        state.previousZ = owner.getZ();
        if ((world.getTime() + borya.getEntityId()) % 20 != 0) return;
        if (!owner.isSleeping() && world.isNight() && borya.distanceTo(owner) <= 12.0 && (borya.byHome() || borya.isSleeping())) {
            FriendshipProgress.grantNight(borya, owner);
        }
        if (borya.squaredDistanceTo(owner) <= 36.0 && (owner.getVelocity().x * owner.getVelocity().x + owner.getVelocity().z * owner.getVelocity().z) < 0.01
            && world.getTime() >= WorldSkills.get().friendshipCooldowns.getOrDefault("campfire", 0L)

            && nearLitCampfire(world, owner.getBlockPos(), 6)) {
            FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_CAMPFIRE, "campfire", FriendshipRules.CD_CAMPFIRE);
        }
        if (!hostiles(borya, 12.0).isEmpty() && borya.distanceTo(owner) <= 16.0 && !borya.runsAwayNow()) {
            FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_FIGHT, "fight", FriendshipRules.CD_FIGHT);
        }
        if (borya.byHome() && borya.distanceTo(owner) <= 16.0 && !borya.tasks().withoutDoes()) {
            FriendshipProgress.addXp(borya, owner, FriendshipRules.XP_CHORES, "chores", FriendshipRules.CD_CHORES);
        }
        if (FriendshipProgress.learned(FriendshipRules.WALK_GIFTS) && !borya.byHome()) {
            WorldSkills.get().rareGiftActiveTicks += 20L;
            WorldSkills.get().changed();
        }
    }

    private static void senseDanger(BoryaEntity borya, PlayerEntity owner, ServerWorld world) {
        if (borya.distanceTo(owner) > 12.0 || borya.isSleeping() || borya.inFaint()) {
            return;
        }
        long now = world.getTime();
        for (CreeperEntity creeper : world.getEntitiesByClass(CreeperEntity.class, owner.getBoundingBox().expand(7.0), CreeperEntity::isAlive)) {
            if (creeper.getUuid().equals(borya.friendshipState().warnedCreeper) || !visible(borya, creeper.getPos())) {
                continue;
            }
            Vec3d look = owner.getRotationVec(1.0F);
            Vec3d to = creeper.getPos().subtract(owner.getPos()).normalize();
            double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, look.dotProduct(to)))));
            if (angle > 95.0) {
                borya.friendshipState().warnedCreeper = creeper.getUuid();
                borya.getLookControl().lookAt(creeper.getPos());
                world.playSound(null, borya.getBlockPos(), SoundEvents.ENTITY_CREEPER_PRIMED, SoundCategory.NEUTRAL, 0.6F, 1.4F);
                borya.answer2(McFriend.id("friendship_creeper"), owner);
                borya.friendshipState().lastDangerCreep = now;
                return;
            }
        }
        if (now >= borya.friendshipState().lastDangerLava + 300 && !owner.isSneaking()) {
            BlockPos ahead = owner.getBlockPos().offset(owner.getHorizontalFacing(), 2);
            if (lavaNear(world, ahead) && visible(borya, Vec3d.ofCenter(ahead))) {
                borya.friendshipState().lastDangerLava = now;
                borya.answer2(McFriend.id("friendship_lava"), owner);
                return;
            }
        }
        if (now >= borya.friendshipState().lastDangerCliff + 300 && !owner.isSneaking()) {
            BlockPos ahead = owner.getBlockPos().offset(owner.getHorizontalFacing(), 2);
            if (cliff(world, ahead) && visible(borya, Vec3d.ofCenter(ahead))) {
                borya.friendshipState().lastDangerCliff = now;
                borya.answer2(McFriend.id("friendship_cliff"), owner);
            }
        }
    }

    public static boolean nearLitCampfire(ServerWorld world, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -2, -radius), center.add(radius, 2, radius))) {
            if (pos.getSquaredDistance(center) > radius * radius) continue;
            net.minecraft.block.BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CampfireBlock && state.get(CampfireBlock.LIT)) return true;
        }
        return false;
    }

    private static boolean lavaNear(ServerWorld world, BlockPos pos) {
        for (BlockPos around : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
            if (world.getFluidState(around).isIn(net.minecraft.tag.FluidTags.LAVA) || world.getBlockState(around).isOf(Blocks.LAVA)) {
                return true;
            }
        }
        return false;
    }

    private static boolean cliff(ServerWorld world, BlockPos pos) {
        if (!world.getFluidState(pos.down()).isEmpty()) {
            return false;
        }
        for (int i = 1; i <= 6; i++) {
            BlockPos below = pos.down(i);
            if (!world.getBlockState(below).isAir() && world.getFluidState(below).isEmpty()) {
                return i >= 6;
            }
            if (!world.getFluidState(below).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean visible(BoryaEntity borya, Vec3d target) {
        HitResult hit = borya.getEntityWorld().raycast(new RaycastContext(borya.getCameraPosVec(1.0F), target,
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, borya));
        return hit.getType() == HitResult.Type.MISS || hit.getPos().distanceTo(target) < 1.5;
    }

    static List<HostileEntity> hostiles(BoryaEntity borya, double range) {
        return borya.getEntityWorld().getEntitiesByClass(HostileEntity.class, borya.getBoundingBox().expand(range),
            mob -> mob.isAlive());
    }

}
