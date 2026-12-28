package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

final class NewPickaxe extends ReplacementPick<BlockPos> implements Crafts {
    static final int RANK = 12;

    @Override
    public ItemStack master() {
        return this.workshop != null ? this.workshop.master() : (this.which == null ? ItemStack.EMPTY : new ItemStack(this.which.object()));
    }

    @Override BlockPos placeTable(BoryaEntity who) {
        BlockPos pos = WoodenThings.whereSetDown(MinePort.server(who), who, ErrandWorld.block(who));
        return pos != null && WoodenThings.setDownCraftingTable(who, MinePort.server(who), pos) ? pos : null;
    }

    @Override Workshop workshop(BlockPos table) { return new Workshop(table, List.of(which)); }
    @Override boolean tableExists(BoryaEntity who) {
        return MinePort.server(who).getBlockState(craftingTable).is(Blocks.CRAFTING_TABLE);
    }
    @Override double tableDistance(BoryaEntity who) { return craftingTable.distToCenterSqr(who.position()); }
    @Override void collect(BoryaEntity who) {
        Gaze.eye3(who, ErrandWorld.center(craftingTable));
        WoodenThings.tookAwayCraftingTable(who, MinePort.server(who), craftingTable);
    }
    @Override void mark(BoryaEntity who) { who.stockTree().streetCraftingTable(craftingTable); }
}
