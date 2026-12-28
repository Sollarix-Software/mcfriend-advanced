package net.donila.friend.task;

import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

public final class AfterSleep extends MineBedReturn<BlockPos, BlockState, ItemStack> {
    static BlockPos headboard(BlockPos where, BlockState s) {
        return s.getValue(BedBlock.PART) == BedPart.HEAD ? where.immutable() : where.relative((Direction)s.getValue(BedBlock.FACING)).immutable();
    }

    @Override BlockPos bedPosition(BoryaEntity who) { return who.pickaxe().bedAfterSleep; }
    @Override BlockState state(BoryaEntity who, BlockPos p) { return Sleep.level(who).getBlockState(p); }
    @Override boolean bedBlock(BlockState s) { return s.getBlock() instanceof BedBlock; }
    @Override BlockPos head(BlockPos p, BlockState s) { return headboard(p, s); }
    @Override BlockPos feet(BlockPos head, BlockState s) {
        return head.relative(((Direction)s.getValue(BedBlock.FACING)).getOpposite());
    }
    @Override ItemStack bedStack(BlockState s) { return new ItemStack(s.getBlock()); }
    @Override boolean canStore(BoryaEntity who, ItemStack bed) {
        return who.bag() instanceof SimpleContainer && ((SimpleContainer)who.bag()).canAddItem(bed);
    }
    @Override boolean removeHead(BoryaEntity who, BlockPos head) {
        who.swing(InteractionHand.MAIN_HAND);
        return Sleep.level(who).destroyBlock(head, false, who);
    }
    @Override void breakEffect(BoryaEntity who, BlockPos feet, BlockState state) {
        Sleep.level(who).levelEvent(2001, feet, Block.getId(state));
    }
    @Override void removeFeet(BoryaEntity who, BlockPos feet) { Sleep.level(who).removeBlock(feet, false); }
    @Override void store(BoryaEntity who, ItemStack bed) { ((SimpleContainer)who.bag()).addItem(bed); }

    @Override int slots(BoryaEntity who) { return who.bag().getContainerSize(); }
    @Override boolean bedIn(BoryaEntity who, int slot) { return who.bag().getItem(slot).getItem() instanceof BedItem; }
    @Override boolean bedInHand(BoryaEntity who) { return who.getOffhandItem().getItem() instanceof BedItem; }
    @Override void display(BoryaEntity who, int slot) {
        ItemStack bed = who.bag().getItem(slot);
        who.setItemSlot(EquipmentSlot.OFFHAND, bed.copyWithCount(1));
        who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }
    @Override void hide(BoryaEntity who) {
        who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }
    @Override String toss(BoryaEntity who, int slot) {
        ItemStack bed = who.bag().getItem(slot);
        ItemStack one = bed.split(1);
        who.bag().setItem(slot, bed.isEmpty() ? ItemStack.EMPTY : bed);
        ItemEntity lying = Toss.underFeet(who, one, owner.player.position());
        return lying == null ? null : lying.blockPosition().toShortString();
    }
}
