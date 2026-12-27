package net.donila.friend.neoforge;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.task.KitchenOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipeInput;

final class DelightKitchen implements KitchenOrder.Kitchen {
    private final CookingPotBlockEntity pot;
    private final CuttingBoardBlockEntity board;
    private ItemStack expected = ItemStack.EMPTY;

    private DelightKitchen(CookingPotBlockEntity pot, CuttingBoardBlockEntity board) {
        this.pot = pot;
        this.board = board;
    }

    static void register() {
        KitchenOrder.register(DelightKitchen::find);
    }

    static DelightKitchen find(ServerPlayer player, BoryaEntity who) {
        ServerLevel level = player.serverLevel();
        var home = who.home().home();
        if (home == null || !player.getUUID().equals(home.whose())) return null;
        int x = (int) Math.floor(home.x()), z = (int) Math.floor(home.z());
        for (int cx = (x - 24) >> 4; cx <= (x + 24) >> 4; cx++) {
            for (int cz = (z - 24) >> 4; cz <= (z + 24) >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (var be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof CookingPotBlockEntity pot) || !access(player, who, pot)) continue;
                    for (var pos : BlockPos.betweenClosed(pot.getBlockPos().offset(-1, 0, -1), pot.getBlockPos().offset(1, 0, 1))) {
                        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) continue;
                        var kitchen = new DelightKitchen(pot, board);
                        if (kitchen.valid(player, who) && kitchen.plan(level, who.bag()) != null) return kitchen;
                    }
                }
            }
        }
        return null;
    }

    private static boolean access(ServerPlayer player, BoryaEntity who, BlockEntity station) {
        ServerLevel level = player.serverLevel();
        var home = who.home().home();
        var pos = station.getBlockPos();
        return player.isAlive() && !player.isSpectator() && who.level() == level
            && home != null && player.getUUID().equals(home.whose()) && BoryaBed.inHome(home, pos)
            && level.isLoaded(pos) && level.getBlockEntity(pos) == station
            && level.getWorldBorder().isWithinBounds(pos) && level.mayInteract(player, pos);
    }

    @Override public BlockPos target() { return pot.getBlockPos(); }

    @Override public boolean valid(ServerPlayer player, BoryaEntity who) {
        return access(player, who, pot) && access(player, who, board) && pot.isHeated();
    }

    private record Plan(int beef, int knife, int carrot, int potato, int bowl, int spare,
                        CuttingBoardRecipe cutting, ItemStack minced, ItemStack result) {}

    private Plan plan(ServerLevel level, Container bag) {
        if (!board.isEmpty()) return null;
        var inventory = pot.getInventory();
        for (int i = 0; i < inventory.getSlots(); i++) if (!inventory.getStackInSlot(i).isEmpty()) return null;
        var recipes = level.getRecipeManager();
        var cutting = recipes.byKey(ResourceLocation.parse("farmersdelight:cutting/beef")).orElse(null);
        var cooking = recipes.byKey(ResourceLocation.parse("farmersdelight:cooking/beef_stew")).orElse(null);
        if (cutting == null || !(cutting.value() instanceof CuttingBoardRecipe cut)
                || cooking == null || !(cooking.value() instanceof CookingPotRecipe stew)
                || cut.getResults().size() != 1 || !stew.getOutputContainer().is(Items.BOWL)) return null;
        int beef = -1, knife = -1, carrot = -1, potato = -1, bowl = -1, spare = -1;
        for (int i = 0; i < BoryaSkills.bagSlots(); i++) {
            var stack = bag.getItem(i);
            if (stack.isEmpty()) spare = i;
            else if (stack.is(Items.BEEF)) beef = i;
            else if (stack.is(Items.CARROT)) carrot = i;
            else if (stack.is(Items.POTATO)) potato = i;
            else if (stack.is(Items.BOWL)) bowl = i;
            else if (cut.getTool().test(stack)) knife = i;
        }
        if (beef < 0 || knife < 0 || carrot < 0 || potato < 0 || bowl < 0 || spare < 0) return null;
        var input = new CuttingBoardRecipeInput(bag.getItem(beef).copyWithCount(1), bag.getItem(knife));
        if (!cut.matches(input, level)) return null;
        var minced = cut.assemble(input, level.registryAccess());
        if (minced.isEmpty() || !bag.canPlaceItem(spare, minced)) return null;
        ItemStackHandler preview = new ItemStackHandler(CookingPotBlockEntity.INVENTORY_SIZE);
        preview.setStackInSlot(0, minced.copyWithCount(1));
        preview.setStackInSlot(1, bag.getItem(carrot).copyWithCount(1));
        preview.setStackInSlot(2, bag.getItem(potato).copyWithCount(1));
        var wrapper = new RecipeWrapper(preview);
        if (!stew.matches(wrapper, level)) return null;
        var result = stew.assemble(wrapper, level.registryAccess());
        if (result.getCount() != 1) return null;
        return new Plan(beef, knife, carrot, potato, bowl, spare, cut, minced, result);
    }

    @Override public boolean step(ServerPlayer player, BoryaEntity who) {
        if (!valid(player, who)) return true;
        var inv = pot.getInventory();
        if (expected.isEmpty()) {
            if (board.getBlockPos().distToCenterSqr(who.position()) > 16 || !start(player.serverLevel(), who)) {
                player.sendSystemMessage(Component.translatable("mcfriend.kitchen.need"));
                return true;
            }
            return false;
        }
        var result = inv.getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT);
        if (result.isEmpty()) return false;
        if (!ItemStack.matches(result, expected)) return true;
        if (who.distanceToSqr(player) > 25) return false;
        var destination = player.getInventory();
        int slot = destination.getSlotWithRemainingSpace(result);
        if (slot < 0) slot = destination.getFreeSlot();
        if (slot < 0) return false;
        var portion = inv.extractItem(CookingPotBlockEntity.OUTPUT_SLOT, 1, false);
        if (portion.isEmpty()) return false;
        destination.setItem(slot, portion.copyWithCount(destination.getItem(slot).getCount() + 1));
        destination.setChanged();
        player.displayClientMessage(Component.translatable("mcfriend.kitchen.ready"), true);
        return true;
    }

    // One server tick. The pot owns all ingredients after insertion, even on cancellation.
    private boolean start(ServerLevel level, BoryaEntity who) {
        Container bag = who.bag();
        Plan p = plan(level, bag);
        if (p == null) return false;
        var meat = bag.getItem(p.beef).copyWithCount(1);
        if (!board.addItem(meat).isEmpty()) return false;
        var cuts = p.cutting.rollResults(level.random, 0, new RecipeWrapper(board.getInventory()));
        board.removeItem();
        if (cuts.size() != 1 || !ItemStack.isSameItemSameComponents(cuts.getFirst(), p.minced)
                || cuts.getFirst().getCount() > cuts.getFirst().getMaxStackSize()) return false;
        bag.removeItem(p.beef, 1);
        bag.getItem(p.knife).hurtAndBreak(1, level, null, item -> {});
        var minced = cuts.getFirst().copy();
        var inv = pot.getInventory();
        inv.setStackInSlot(0, minced.split(1));
        bag.setItem(p.spare, minced);
        inv.setStackInSlot(1, bag.removeItem(p.carrot, 1));
        inv.setStackInSlot(2, bag.removeItem(p.potato, 1));
        inv.setStackInSlot(CookingPotBlockEntity.CONTAINER_SLOT, bag.removeItem(p.bowl, 1));
        bag.setChanged();
        who.swing(InteractionHand.MAIN_HAND);
        expected = p.result;
        return true;
    }
}
