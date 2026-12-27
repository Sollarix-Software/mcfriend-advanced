package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.LightType;
import net.minecraft.block.Blocks;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.block.BlockState;

/** Делится едой и факелами из мешка, оставляя себе запас. */
final class ShareSupplies implements Task {
    private final HelpApproach approach = new HelpApproach();
    private PlayerEntity owner;
    private boolean food;

    @Override
    public String name() {
        return "Поделиться припасами";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!approach.ready(who)) return false;
        if (!FriendshipProgress.unlocked()) return false;
        PlayerEntity player = FriendshipOwner.owner(who);
        if (player == null || !FriendshipProgress.active(FriendshipRules.SHARE_SUPPLIES, who, player)
            || who.distanceTo(player) > 8.0 || who.inFaint() || who.isSleeping()) {
            return false;
        }
        long now = who.getEntityWorld().getTime();
        if (hungry(player) && now >= who.friendshipState().lastShareFood + 1200 && foodCount(who) > 2) {
            this.owner = player;
            this.food = true;
            return true;
        }
        if (dark(who, player) && now >= who.friendshipState().lastShareTorch + 900 && torchCount(who) > 2
            && !holdingLight(player)) {
            this.owner = player;
            this.food = false;
            return true;
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.owner == null || !owner.isAlive() || owner.getEntityWorld() != who.getEntityWorld()
            || !FriendshipOwner.perkFor(who, owner) || !(who.getEntityWorld() instanceof ServerWorld)) {
            end(who);
            return;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (who.distanceTo(this.owner) > 2.5 || !who.canSee(owner)) {
            if (!approach.advance(who, owner.getX(), owner.getY(), owner.getZ(), 1.1)) end(who);
            return;
        }
        if (this.food) {
            if (!hungry(owner) || !giveFood(who, owner)) {
                end(who);
                return;
            }
            who.friendshipState().lastShareFood = world.getTime();
            who.answer2(McFriend.id("friendship_food"), this.owner);
        } else {
            if (holdingLight(owner) || !dark(who, owner)
                    || !giveTorch(who, owner, world, (pos, state) -> world.setBlockState(pos, state, 3))) {
                end(who);
                return;
            }
            who.friendshipState().lastShareTorch = world.getTime();
            who.answer2(McFriend.id("friendship_torch"), this.owner);
        }
        this.owner = null;
    }

    @Override
    public void end(BoryaEntity who) {
        this.owner = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.owner == null;
    }

    private static boolean hungry(PlayerEntity player) {
        int food = player.getHungerManager().getFoodLevel();
        return food <= 8 || player.getHealth() <= 8.0F && food < 20;
    }

    private static boolean dark(BoryaEntity who, PlayerEntity player) {
        BlockPos feet = player.getBlockPos();
        int light = who.getEntityWorld().getLightLevel(LightType.BLOCK, feet);
        boolean underground = !who.getEntityWorld().isSkyVisible(feet);
        return light <= 2 && (underground || who.getEntityWorld().isNight());
    }

    private static boolean holdingLight(PlayerEntity player) {
        return player.getMainHandStack().getItem() == Items.TORCH || player.getOffHandStack().getItem() == Items.TORCH
            || player.getMainHandStack().getItem() == Items.SOUL_TORCH || player.getOffHandStack().getItem() == Items.SOUL_TORCH
            || player.getMainHandStack().getItem() == Items.LANTERN || player.getOffHandStack().getItem() == Items.LANTERN;
    }

    private static int foodCount(BoryaEntity who) {
        int n = 0;
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            ItemStack stack = who.bag().getStack(i);
            if (edible(stack)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static int torchCount(BoryaEntity who) {
        int n = 0;
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            ItemStack stack = who.bag().getStack(i);
            if (stack.getItem() == Items.TORCH || stack.getItem() == Items.SOUL_TORCH) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static boolean edible(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getFoodComponent() == null) {
            return false;
        }
        return FriendshipRules.edibleShare(Registry.ITEM.getId(stack.getItem()).toString());
    }

    static boolean giveFood(BoryaEntity who, PlayerEntity player) {
        BoryaSack bag = (BoryaSack) who.bag();
        int left = foodCount(who) - 2;
        if (left <= 0) return false;
        int give = Math.min(2, left);
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots() && give > 0; i++) {
            ItemStack stack = bag.getStack(i);
            if (!edible(stack)) {
                continue;
            }
            int take = Math.min(give, stack.getCount());
            ItemStack gift = stack.split(take);
            player.inventory.insertStack(gift);
            if (!gift.isEmpty()) {
                player.dropItem(gift, false);
            }
            give -= take;
        }
        bag.markDirty();
        return true;
    }

    static boolean giveTorch(BoryaEntity who, PlayerEntity player, ServerWorld world,
                             java.util.function.BiPredicate<BlockPos, BlockState> place) {
        BoryaSack bag = (BoryaSack) who.bag();
        int take = Math.min(2, torchCount(who) - 2);
        if (take <= 0) return false;
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            ItemStack stack = bag.getStack(i);
            if (stack.getItem() != Items.TORCH && stack.getItem() != Items.SOUL_TORCH) continue;
            boolean soul = stack.getItem() == Items.SOUL_TORCH;
            BlockState floor = (soul ? Blocks.SOUL_TORCH : Blocks.TORCH).getDefaultState();
            BlockState wall = (soul ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH).getDefaultState();
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos at = player.getBlockPos().offset(side);
                if (!world.isAir(at)) continue;
                BlockState state = floor;
                if (!state.canPlaceAt(world, at)) {
                    for (Direction facing : Direction.Type.HORIZONTAL) {
                        state = wall.with(WallTorchBlock.FACING, facing);
                        if (state.canPlaceAt(world, at)) break;
                    }
                }
                if (!state.canPlaceAt(world, at)) continue;
                // Debit before callbacks can change the slot. On refusal restore the exact item.
                ItemStack payment = stack.split(1);
                boolean placed = false;
                try {
                    placed = place.test(at, state);
                    return placed;
                } finally {
                    if (!placed) {
                        if (bag.getStack(i) == stack && stack.getCount() < payment.getMaxCount()) {
                            stack.increment(1);
                        } else {
                            ItemStack remainder = bag.addStack(payment);
                            if (!remainder.isEmpty()) who.dropStack(remainder);
                        }
                    }
                    bag.markDirty();
                }
            }
            break;
        }
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots() && take > 0; i++) {
            ItemStack stack = bag.getStack(i);
            if (stack.getItem() != Items.TORCH && stack.getItem() != Items.SOUL_TORCH) {
                continue;
            }
            int n = Math.min(take, stack.getCount());
            ItemStack gift = stack.split(n);
            player.inventory.insertStack(gift);
            if (!gift.isEmpty()) {
                player.dropItem(gift, false);
            }
            take -= n;
        }
        bag.markDirty();
        return true;
    }
}
