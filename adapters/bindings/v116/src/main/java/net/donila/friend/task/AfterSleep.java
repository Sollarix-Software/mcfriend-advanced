package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Stacks;

import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class AfterSleep extends MineBedReturn<BlockPos, BlockState, ItemStack> {
    static BlockPos headboard(BlockPos where, BlockState s) {
        return s.get((Property)BedBlock.PART) == BedPart.HEAD ? where.toImmutable() : where.offset((Direction)s.get((Property)BedBlock.FACING)).toImmutable();
    }

    @Override BlockPos bedPosition(BoryaEntity who) { return who.pickaxe().bedAfterSleep; }
    @Override BlockState state(BoryaEntity who, BlockPos p) { return Sleep.level(who).getBlockState(p); }
    @Override boolean bedBlock(BlockState s) { return s.getBlock() instanceof BedBlock; }
    @Override BlockPos head(BlockPos p, BlockState s) { return headboard(p, s); }
    @Override BlockPos feet(BlockPos head, BlockState s) {
        return head.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite());
    }
    @Override ItemStack bedStack(BlockState s) { return new ItemStack(s.getBlock()); }
    @Override boolean canStore(BoryaEntity who, ItemStack bed) {
        return who.bag() instanceof SimpleInventory && ((SimpleInventory)who.bag()).canInsert(bed);
    }
    @Override boolean removeHead(BoryaEntity who, BlockPos head) {
        who.swingHand(Hand.MAIN_HAND);
        return Sleep.level(who).breakBlock(head, false, who);
    }
    @Override void breakEffect(BoryaEntity who, BlockPos feet, BlockState state) {
        Sleep.level(who).syncWorldEvent(2001, feet, Block.getRawIdFromState(state));
    }
    @Override void removeFeet(BoryaEntity who, BlockPos feet) { Sleep.level(who).removeBlock(feet, false); }
    @Override void store(BoryaEntity who, ItemStack bed) { ((SimpleInventory)who.bag()).addStack(bed); }

    @Override int slots(BoryaEntity who) { return who.bag().size(); }
    @Override boolean bedIn(BoryaEntity who, int slot) { return who.bag().getStack(slot).getItem() instanceof BedItem; }
    @Override boolean bedInHand(BoryaEntity who) { return who.getOffHandStack().getItem() instanceof BedItem; }
    @Override void display(BoryaEntity who, int slot) {
        ItemStack bed = who.bag().getStack(slot);
        who.equipStack(EquipmentSlot.OFFHAND, Stacks.copyWithCount(bed, 1));
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }
    @Override void hide(BoryaEntity who) {
        who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }
    @Override String toss(BoryaEntity who, int slot) {
        ItemStack bed = who.bag().getStack(slot);
        ItemStack one = bed.split(1);
        who.bag().setStack(slot, bed.isEmpty() ? ItemStack.EMPTY : bed);
        ItemEntity lying = Toss.underFeet(who, one, owner.player.getPos());
        return lying == null ? null : PositionText.format(lying.getBlockPos());
    }
}
