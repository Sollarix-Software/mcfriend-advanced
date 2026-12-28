/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.WoodenThings;
import net.donila.friend.task.Crafts;
import net.donila.friend.task.Workshop;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

final class NewPickaxe extends ReplacementPick<BlockPos> implements Crafts {
    static final int RANK = 12;

    @Override
    public ItemStack master() {
        return this.workshop != null ? this.workshop.master() : (this.which == null ? ItemStack.EMPTY : new ItemStack((ItemConvertible)this.which.object()));
    }

    @Override BlockPos placeTable(BoryaEntity who) {
        BlockPos pos = WoodenThings.whereSetDown(MinePort.server(who), who, ErrandWorld.block(who));
        return pos != null && WoodenThings.setDownCraftingTable(who, MinePort.server(who), pos) ? pos : null;
    }

    @Override Workshop workshop(BlockPos table) { return new Workshop(table, List.of(which)); }
    @Override boolean tableExists(BoryaEntity who) {
        return MinePort.server(who).getBlockState(craftingTable).getBlock() == net.minecraft.block.Blocks.CRAFTING_TABLE;
    }
    @Override double tableDistance(BoryaEntity who) { return ErrandWorld.center(craftingTable).squaredDistanceTo(who.getPos()); }
    @Override void collect(BoryaEntity who) {
        Gaze.eye3(who, ErrandWorld.center(craftingTable));
        WoodenThings.tookAwayCraftingTable(who, MinePort.server(who), craftingTable);
    }
    @Override void mark(BoryaEntity who) { who.stockTree().streetCraftingTable(craftingTable); }
}
