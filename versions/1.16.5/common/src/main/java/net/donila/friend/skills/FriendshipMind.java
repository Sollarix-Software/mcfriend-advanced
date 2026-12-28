package net.donila.friend.skills;
import java.util.List;
import java.util.UUID;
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
        final FriendshipActivity activity = new FriendshipActivity();
        long treatUntil;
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
        state.until = FriendshipCare.offerGift(who, new FriendshipView(player));
    }

    public static boolean acceptGift(BoryaEntity who, PlayerEntity player) {
        State state = who.friendshipState();
        return FriendshipCare.acceptGift(who, new FriendshipView(player), state.hasGift(), state.recipient, state.until,
                () -> player.inventory.insertStack(state.gift), state::hasGift,
                () -> who.dropStack(state.gift.copy()) != null, () -> state.gift = ItemStack.EMPTY);
    }

    public static void tick(BoryaEntity borya) {
        FriendshipCare.tick(borya, borya.getEntityWorld() instanceof ServerWorld);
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

    public static boolean forgiveCombatHit(BoryaEntity borya, PlayerEntity player) {
        return FriendshipCare.forgiveCombatHit(borya, new FriendshipView(player));
    }

    public static int hitThreshold(BoryaEntity borya, PlayerEntity player) {
        return FriendshipCare.hitThreshold(borya, new FriendshipView(player));
    }

    public static void fed(BoryaEntity who, PlayerEntity owner) {
        FriendshipCare.fed(who, new FriendshipView(owner));
    }

    public static boolean apologize(BoryaEntity borya, PlayerEntity player) {
        return FriendshipCare.apologize(borya, new FriendshipView(player));
    }

    static final class FriendshipView {
        final PlayerEntity player;
        FriendshipView(PlayerEntity player) { this.player = player; }
        boolean sameWorld(BoryaEntity who) { return player.getEntityWorld() == who.getEntityWorld(); }
        boolean server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld; }
        static final boolean SEPARATE_GUARD = true;
        void guard(BoryaEntity borya) {} // The dedicated task handles offline owners.
        void notifyOwner(BoryaEntity borya) {} // There is no home deposit notice in this format.
        void expireGift(BoryaEntity borya, long now) {
            State state = borya.friendshipState();
            FriendshipCare.expire(state.hasGift(), now, state.until, () -> {
                if (borya.dropStack(state.gift.copy()) != null) state.gift = ItemStack.EMPTY;
            });
        }
        boolean night(BoryaEntity borya) { return world(borya).isNight(); }
        long day(BoryaEntity borya) { return world(borya).getTimeOfDay(); }
        int id(BoryaEntity borya) { return borya.getEntityId(); }
        java.util.UUID ownerId() { return player.getUuid(); }
        double speedSquared() {
            net.minecraft.util.math.Vec3d movement = player.getVelocity();
            return movement.x * movement.x + movement.z * movement.z;
        }
        boolean campfire(BoryaEntity borya, int radius) { return nearLitCampfire(world(borya), player.getBlockPos(), radius); }
        long time(BoryaEntity borya) { return borya.getEntityWorld().getTime(); }
        void shortenRefusal(BoryaEntity borya, long now) { borya.shortenRefusal(player, now); }
        void clearRefusal(BoryaEntity borya) { borya.clearRefusal(player); }
        boolean sneaking() { return player.isSneaking(); }
        private ServerWorld world(BoryaEntity borya) { return (ServerWorld) borya.getEntityWorld(); }
        boolean warnCreeper(BoryaEntity borya) { return FriendshipMind.warnCreeper(borya, player, world(borya)); }
        boolean lava(BoryaEntity borya) {
            BlockPos ahead = player.getBlockPos().offset(player.getHorizontalFacing(), 2);
            return lavaNear(world(borya), ahead) && visible(borya, Vec3d.ofCenter(ahead));
        }
        boolean cliff(BoryaEntity borya) {
            BlockPos ahead = player.getBlockPos().offset(player.getHorizontalFacing(), 2);
            return FriendshipMind.cliff(world(borya), ahead) && visible(borya, Vec3d.ofCenter(ahead));
        }
    }

    private static boolean warnCreeper(BoryaEntity borya, PlayerEntity owner, ServerWorld world) {
        return FriendshipCare.warn(world.getEntitiesByClass(CreeperEntity.class, owner.getBoundingBox().expand(7.0), CreeperEntity::isAlive),
            creeper -> creeper.getUuid().equals(borya.friendshipState().warnedCreeper), creeper -> visible(borya, creeper.getPos()), creeper -> {
                Vec3d look = owner.getRotationVec(1.0F);
                Vec3d to = creeper.getPos().subtract(owner.getPos()).normalize();
                return look.dotProduct(to);
            }, creeper -> {
                borya.friendshipState().warnedCreeper = creeper.getUuid();
                borya.getLookControl().lookAt(creeper.getPos());
                world.playSound(null, borya.getBlockPos(), SoundEvents.ENTITY_CREEPER_PRIMED, SoundCategory.NEUTRAL, 0.6F, 1.4F);
            });
    }

    public static boolean nearLitCampfire(ServerWorld world, BlockPos center, int radius) {
        return FriendshipCare.campfire(BlockPos.iterate(center.add(-radius, -2, -radius), center.add(radius, 2, radius)),
                radius, pos -> pos.getSquaredDistance(center), pos -> {
            net.minecraft.block.BlockState state = world.getBlockState(pos);
            return state.getBlock() instanceof CampfireBlock && state.get(CampfireBlock.LIT);
        });
    }

    private static boolean lavaNear(ServerWorld world, BlockPos pos) {
        return FriendshipCare.nearby(BlockPos.iterate(pos.add(-1, -1, -1), pos.add(1, 1, 1)), around -> {
            return world.getFluidState(around).isIn(net.minecraft.tag.FluidTags.LAVA) || world.getBlockState(around).isOf(Blocks.LAVA);
        });
    }

    private static boolean cliff(ServerWorld world, BlockPos pos) {
        return FriendshipCare.cliff(i -> !world.getFluidState(pos.down(i)).isEmpty(),
            i -> world.getBlockState(pos.down(i)).isAir());
    }

    private static boolean visible(BoryaEntity borya, Vec3d target) {
        HitResult hit = borya.getEntityWorld().raycast(new RaycastContext(borya.getCameraPosVec(1.0F), target,
            RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, borya));
        return FriendshipCare.visible(hit.getType() == HitResult.Type.MISS, hit.getPos().distanceTo(target));
    }

    static List<HostileEntity> hostiles(BoryaEntity borya, double range) {
        return borya.getEntityWorld().getEntitiesByClass(HostileEntity.class, borya.getBoundingBox().expand(range),
            mob -> mob.isAlive());
    }
}
