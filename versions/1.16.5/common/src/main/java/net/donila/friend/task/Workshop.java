package net.donila.friend.task;

import java.util.List;
import net.donila.friend.talk.Lines;
import net.minecraft.util.Identifier;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.WoodenThings;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class Workshop extends BenchRoutine {
    private final BlockPos craftingTable;

    static final class Station {
        final BlockPos pos;
        final Vec3d center;
        BlockPos whereTo;

        Station(BlockPos pos) {
            this.pos = pos.toImmutable();
            center = ErrandWorld.center(this.pos);
        }
    }

    static final class Phrases {
        final List<Identifier> lines = java.util.Arrays.asList(Lines.TOOL_SHORT_MADE, Lines.STONE_MADE, Lines.IRON_MADE);
    }

    static final class Work {
        Vec3d hand;
        ItemStack wasLeft = ItemStack.EMPTY;
        ItemStack made = ItemStack.EMPTY;
        ItemStack product;
        ItemStack remainder;
        ItemStack main;
    }

    Workshop(BlockPos craftingTable, List<? extends WoodenThings.Product> what) {
        super(new Station(craftingTable), what);
        this.craftingTable = station.pos;
    }

    BlockPos craftingTable() { return craftingTable; }

    ItemStack master() {
        return now2() == null ? ItemStack.EMPTY : new ItemStack(now2().object());
    }

    boolean tick(BoryaEntity who, ServerWorld world, Object whose) {
        return craft(who, new HouseholdAccess.Area(world));
    }

    @Override boolean exists(HouseholdAccess.Area area) {
        return area.world.getBlockState(craftingTable).isOf(Blocks.CRAFTING_TABLE);
    }

    @Override void hit(BoryaEntity who, HouseholdAccess.Area area) {
        ServerWorld world3 = area.world;
        world3.playSound(null, this.craftingTable, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, 0.7f, 0.85f + who.getEntityWorld().random.nextFloat() * 0.2f);
    }

    @Override void finishedItem(BoryaEntity who, HouseholdAccess.Area area) {
        ServerWorld world3 = area.world;
        ItemStack remainder = work.remainder;
        if (!remainder.isEmpty()) {
            who.dropStack(remainder);
        }
        world3.playSound(null, who.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.3f, 1.5f);
    }

    @Override void readMain(BoryaEntity who) { work.main = who.getMainHandStack(); }

    @Override void exchange(BoryaEntity who, int i) {
        ItemStack s = HouseholdAccess.stack(who, i);
        ItemStack inPaw = work.main;
        who.bag().setStack(i, inPaw);
        who.setStackInHand(Hand.MAIN_HAND, s);
        who.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0F);
        McFriend.LOGGER.info("Боря: добыча — {} в лапу вместо {}", s.getName().getString(), inPaw.getName().getString());
    }
}
