package net.donila.friend.task;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.FriendshipOwner;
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
final class ShareSupplies extends SupplySharing<PlayerEntity> {
    @Override PlayerEntity player(BoryaEntity who) { return FriendshipOwner.owner(who); }
    @Override Iterable<? extends PlayerEntity> players(BoryaEntity who) { return CampWorld.guests(who); }
    @Override java.util.UUID id(PlayerEntity player) { return ErrandWorld.id(player); }
    @Override boolean active(BoryaEntity who, PlayerEntity player) { return ErrandWorld.activePlayer(who, player); }
    @Override boolean present(BoryaEntity who, PlayerEntity player) { return FriendshipOwner.perkFor(who, player); }
    @Override double distance(BoryaEntity who, PlayerEntity player) { return who.distanceTo(player); }
    @Override boolean visible(BoryaEntity who, PlayerEntity player) { return who.canSee(player); }
    @Override boolean advance(HelpApproach approach, BoryaEntity who, PlayerEntity player, double speed) {
        return approach.advance(who, player.getX(), player.getY(), player.getZ(), speed);
    }
    @Override void answer(BoryaEntity who, PlayerEntity player, String id) { who.answer2(McFriend.id(id), player); }
    @Override boolean give(BoryaEntity who, PlayerEntity player, boolean food) {
        if (food) return giveFood(who, player);
        ServerWorld world = HouseholdAccess.world(who);
        return giveTorch(who, player, world, (pos, state) -> world.setBlockState(pos, state, 3));
    }

    @Override boolean hungry(PlayerEntity player) {
        int food = player.getHungerManager().getFoodLevel();
        return needsFood(food, player.getHealth());
    }

    @Override boolean dark(BoryaEntity who, PlayerEntity player) {
        BlockPos feet = player.getBlockPos();
        int light = who.getEntityWorld().getLightLevel(LightType.BLOCK, feet);
        boolean underground = !who.getEntityWorld().isSkyVisible(feet);
        return needsLight(light, underground, who.getEntityWorld().isNight());
    }

    @Override boolean holdingLight(PlayerEntity player) {
        return player.getMainHandStack().getItem() == Items.TORCH || player.getOffHandStack().getItem() == Items.TORCH
            || player.getMainHandStack().getItem() == Items.SOUL_TORCH || player.getOffHandStack().getItem() == Items.SOUL_TORCH
            || player.getMainHandStack().getItem() == Items.LANTERN || player.getOffHandStack().getItem() == Items.LANTERN;
    }

    private static boolean edible(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getFoodComponent() == null) {
            return false;
        }
        return FriendshipRules.edibleShare(Registry.ITEM.getId(stack.getItem()).toString());
    }

    static boolean matches(ItemStack stack, boolean food) {
        return food ? edible(stack) : stack.getItem() == Items.TORCH || stack.getItem() == Items.SOUL_TORCH;
    }

    private static void transfer(BoryaEntity who, PlayerEntity player, int slot, int n) {
        ItemStack gift = HouseholdAccess.stack(who, slot).split(n);
        player.inventory.insertStack(gift);
        if (!gift.isEmpty()) {
            player.dropItem(gift, false);
        }
    }

    static boolean giveFood(BoryaEntity who, PlayerEntity player) {
        return share(who, true, giftSize(count(who, true)), (slot, n) -> transfer(who, player, slot, n));
    }

    static boolean giveTorch(BoryaEntity who, PlayerEntity player, ServerWorld world,
                             java.util.function.BiPredicate<BlockPos, BlockState> place) {
        return new Torch<Direction>() {
            private final BoryaSack bag = (BoryaSack) who.bag();
            private BlockPos at;
            private BlockState state;
            private BlockState wall;
            private ItemStack stack;
            private ItemStack payment;

            Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
            boolean emptyAt(Direction side) {
                at = player.getBlockPos().offset(side);
                return world.isAir(at);
            }
            void floor(int slot) {
                stack = bag.getStack(slot);
                boolean soul = stack.getItem() == Items.SOUL_TORCH;
                state = (soul ? Blocks.SOUL_TORCH : Blocks.TORCH).getDefaultState();
                wall = (soul ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH).getDefaultState();
            }
            void wall(Direction facing) { state = wall.with(WallTorchBlock.FACING, facing); }
            boolean survives() { return state.canPlaceAt(world, at); }
            boolean place() { return place.test(at, state); }
            void debit() { payment = stack.split(1); }
            boolean canRestore(int slot) {
                return bag.getStack(slot) == stack && stack.getCount() < payment.getMaxCount();
            }
            void restore() { stack.increment(1); }
            void returnToBag(BoryaEntity who) {
                ItemStack remainder = bag.addStack(payment);
                if (!remainder.isEmpty()) who.dropStack(remainder);
            }
        }.give(who, (slot, n) -> transfer(who, player, slot, n));
    }
}
