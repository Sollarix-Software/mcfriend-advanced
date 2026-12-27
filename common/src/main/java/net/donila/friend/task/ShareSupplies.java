package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Делится едой и факелами из мешка, оставляя себе запас. */
final class ShareSupplies implements Task {
    private final HelpApproach approach = new HelpApproach();
    private Player owner;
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
        Player player = FriendshipOwner.owner(who);
        if (player == null || !FriendshipProgress.active(FriendshipRules.SHARE_SUPPLIES, who, player)
            || who.distanceTo(player) > 8.0 || who.inFaint() || who.isSleeping()) {
            return false;
        }
        long now = who.level().getGameTime();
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
        if (this.owner == null || !owner.isAlive() || owner.level() != who.level()
            || !FriendshipOwner.isOwner(who, owner) || !(who.level() instanceof ServerLevel world)) {
            end(who);
            return;
        }
        if (who.distanceTo(this.owner) > 2.5 || !who.hasLineOfSight(owner)) {
            if (!approach.advance(who, owner.getX(), owner.getY(), owner.getZ(), 1.1)) end(who);
            return;
        }
        if (this.food) {
            if (!hungry(owner) || !giveFood(who, owner)) {
                end(who);
                return;
            }
            who.friendshipState().lastShareFood = world.getGameTime();
            who.answer2(McFriend.id("friendship_food"), this.owner);
        } else {
            if (holdingLight(owner) || !dark(who, owner)
                    || !giveTorch(who, owner, world, (pos, state) -> world.setBlock(pos, state, 3))) {
                end(who);
                return;
            }
            who.friendshipState().lastShareTorch = world.getGameTime();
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

    private static boolean hungry(Player player) {
        int food = player.getFoodData().getFoodLevel();
        return food <= 8 || player.getHealth() <= 8.0F && food < 20;
    }

    private static boolean dark(BoryaEntity who, Player player) {
        BlockPos feet = player.blockPosition();
        int light = who.level().getBrightness(LightLayer.BLOCK, feet);
        boolean underground = !who.level().canSeeSky(feet);
        return light <= 2 && (underground || who.level().isNight());
    }

    private static boolean holdingLight(Player player) {
        return player.getMainHandItem().is(Items.TORCH) || player.getOffhandItem().is(Items.TORCH)
            || player.getMainHandItem().is(Items.SOUL_TORCH) || player.getOffhandItem().is(Items.SOUL_TORCH)
            || player.getMainHandItem().is(Items.LANTERN) || player.getOffhandItem().is(Items.LANTERN);
    }

    private static int foodCount(BoryaEntity who) {
        int n = 0;
        for (int i = 0; i < 27; i++) {
            ItemStack stack = who.bag().getItem(i);
            if (edible(stack)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static int torchCount(BoryaEntity who) {
        int n = 0;
        for (int i = 0; i < 27; i++) {
            ItemStack stack = who.bag().getItem(i);
            if (stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static boolean edible(ItemStack stack) {
        if (stack.isEmpty() || !stack.has(DataComponents.FOOD)) {
            return false;
        }
        return FriendshipRules.edibleShare(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    static boolean giveFood(BoryaEntity who, Player player) {
        BoryaSack bag = (BoryaSack) who.bag();
        int left = foodCount(who) - 2;
        if (left <= 0) return false;
        int give = Math.min(2, left);
        for (int i = 0; i < 27 && give > 0; i++) {
            ItemStack stack = bag.getItem(i);
            if (!edible(stack)) {
                continue;
            }
            int take = Math.min(give, stack.getCount());
            ItemStack gift = stack.split(take);
            if (!player.getInventory().add(gift)) {
                player.drop(gift, false);
            }
            give -= take;
        }
        bag.setChanged();
        return true;
    }

    static boolean giveTorch(BoryaEntity who, Player player, ServerLevel world,
                             java.util.function.BiPredicate<BlockPos, BlockState> place) {
        BoryaSack bag = (BoryaSack) who.bag();
        int take = Math.min(2, torchCount(who) - 2);
        if (take <= 0) return false;
        for (int i = 0; i < 27; i++) {
            ItemStack stack = bag.getItem(i);
            if (!stack.is(Items.TORCH) && !stack.is(Items.SOUL_TORCH)) continue;
            boolean soul = stack.is(Items.SOUL_TORCH);
            BlockState floor = (soul ? Blocks.SOUL_TORCH : Blocks.TORCH).defaultBlockState();
            BlockState wall = (soul ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH).defaultBlockState();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos at = player.blockPosition().relative(side);
                if (!world.isEmptyBlock(at)) continue;
                BlockState state = floor;
                if (!state.canSurvive(world, at)) {
                    for (Direction facing : Direction.Plane.HORIZONTAL) {
                        state = wall.setValue(WallTorchBlock.FACING, facing);
                        if (state.canSurvive(world, at)) break;
                    }
                }
                if (!state.canSurvive(world, at)) continue;
                // Debit before callbacks can change the slot. On refusal restore the exact item.
                ItemStack payment = stack.split(1);
                boolean placed = false;
                try {
                    placed = place.test(at, state);
                    return placed;
                } finally {
                    if (!placed) {
                        if (bag.getItem(i) == stack && stack.getCount() < payment.getMaxStackSize()) {
                            stack.grow(1);
                        } else {
                            ItemStack remainder = bag.addItem(payment);
                            if (!remainder.isEmpty()) who.spawnAtLocation(remainder);
                        }
                    }
                    bag.setChanged();
                }
            }
            break;
        }
        for (int i = 0; i < 27 && take > 0; i++) {
            ItemStack stack = bag.getItem(i);
            if (!stack.is(Items.TORCH) && !stack.is(Items.SOUL_TORCH)) {
                continue;
            }
            int n = Math.min(take, stack.getCount());
            ItemStack gift = stack.split(n);
            if (!player.getInventory().add(gift)) {
                player.drop(gift, false);
            }
            take -= n;
        }
        bag.setChanged();
        return true;
    }
}
