package net.donila.friend.task;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
final class ShareSupplies extends SupplySharing<Player> {
    @Override Player player(BoryaEntity who) { return FriendshipOwner.owner(who); }
    @Override Iterable<? extends Player> players(BoryaEntity who) { return CampWorld.guests(who); }
    @Override java.util.UUID id(Player player) { return ErrandWorld.id(player); }
    @Override boolean active(BoryaEntity who, Player player) { return ErrandWorld.activePlayer(who, player); }
    @Override boolean present(BoryaEntity who, Player player) { return FriendshipOwner.perkFor(who, player); }
    @Override double distance(BoryaEntity who, Player player) { return who.distanceTo(player); }
    @Override boolean visible(BoryaEntity who, Player player) { return who.hasLineOfSight(player); }
    @Override boolean advance(HelpApproach approach, BoryaEntity who, Player player, double speed) {
        return approach.advance(who, player.getX(), player.getY(), player.getZ(), speed);
    }
    @Override void answer(BoryaEntity who, Player player, String id) { who.answer2(McFriend.id(id), player); }
    @Override boolean give(BoryaEntity who, Player player, boolean food) {
        if (food) return giveFood(who, player);
        ServerLevel world = HouseholdAccess.world(who);
        return giveTorch(who, player, world, (pos, state) -> world.setBlock(pos, state, 3));
    }

    @Override boolean hungry(Player player) {
        int food = player.getFoodData().getFoodLevel();
        return needsFood(food, player.getHealth());
    }

    @Override boolean dark(BoryaEntity who, Player player) {
        BlockPos feet = player.blockPosition();
        int light = who.level().getBrightness(LightLayer.BLOCK, feet);
        boolean underground = !who.level().canSeeSky(feet);
        return needsLight(light, underground, who.level().isNight());
    }

    @Override boolean holdingLight(Player player) {
        return player.getMainHandItem().is(Items.TORCH) || player.getOffhandItem().is(Items.TORCH)
            || player.getMainHandItem().is(Items.SOUL_TORCH) || player.getOffhandItem().is(Items.SOUL_TORCH)
            || player.getMainHandItem().is(Items.LANTERN) || player.getOffhandItem().is(Items.LANTERN);
    }

    private static boolean edible(ItemStack stack) {
        if (stack.isEmpty() || !GameCompat.edible(stack)) {
            return false;
        }
        return FriendshipRules.edibleShare(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    static boolean matches(ItemStack stack, boolean food) {
        return food ? edible(stack) : stack.getItem() == Items.TORCH || stack.getItem() == Items.SOUL_TORCH;
    }

    private static void transfer(BoryaEntity who, Player player, int slot, int n) {
        ItemStack gift = HouseholdAccess.stack(who, slot).split(n);
        player.getInventory().add(gift);
        if (!gift.isEmpty()) {
            player.drop(gift, false);
        }
    }

    static boolean giveFood(BoryaEntity who, Player player) {
        return share(who, true, giftSize(count(who, true)), (slot, n) -> transfer(who, player, slot, n));
    }

    static boolean giveTorch(BoryaEntity who, Player player, ServerLevel world,
                             java.util.function.BiPredicate<BlockPos, BlockState> place) {
        return new Torch<Direction>() {
            private final BoryaSack bag = (BoryaSack) who.bag();
            private BlockPos at;
            private BlockState state;
            private BlockState wall;
            private ItemStack stack;
            private ItemStack payment;

            Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
            boolean emptyAt(Direction side) {
                at = player.blockPosition().relative(side);
                return world.isEmptyBlock(at);
            }
            void floor(int slot) {
                stack = bag.getItem(slot);
                boolean soul = stack.is(Items.SOUL_TORCH);
                state = (soul ? Blocks.SOUL_TORCH : Blocks.TORCH).defaultBlockState();
                wall = (soul ? Blocks.SOUL_WALL_TORCH : Blocks.WALL_TORCH).defaultBlockState();
            }
            void wall(Direction facing) { state = wall.setValue(WallTorchBlock.FACING, facing); }
            boolean survives() { return state.canSurvive(world, at); }
            boolean place() { return place.test(at, state); }
            void debit() { payment = stack.split(1); }
            boolean canRestore(int slot) {
                return bag.getItem(slot) == stack && stack.getCount() < payment.getMaxStackSize();
            }
            void restore() { stack.grow(1); }
            void returnToBag(BoryaEntity who) {
                ItemStack remainder = bag.addItem(payment);
                if (!remainder.isEmpty()) who.spawnAtLocation(remainder);
            }
        }.give(who, (slot, n) -> transfer(who, player, slot, n));
    }
}
