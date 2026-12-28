package net.donila.friend.task;

import java.util.List;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.ResourceLocation;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class Workshop extends BenchRoutine {
    private final BlockPos craftingTable;

    static final class Station {
        final BlockPos pos;
        final Vec3 center;
        BlockPos whereTo;

        Station(BlockPos pos) {
            this.pos = pos.immutable();
            center = ErrandWorld.center(this.pos);
        }
    }

    static final class Phrases {
        final List<ResourceLocation> lines = java.util.Arrays.asList(Lines.TOOL_SHORT_MADE, Lines.STONE_MADE, Lines.IRON_MADE);
    }

    static final class Work {
        Vec3 hand;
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

    boolean tick(BoryaEntity who, ServerLevel world, Object whose) {
        return craft(who, new HouseholdAccess.Area(world));
    }

    @Override boolean exists(HouseholdAccess.Area area) {
        return area.world.getBlockState(craftingTable).is(Blocks.CRAFTING_TABLE);
    }

    @Override void hit(BoryaEntity who, HouseholdAccess.Area area) {
        ServerLevel world3 = area.world;
        world3.playSound(null, this.craftingTable, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.7F, 0.85F + who.getRandom().nextFloat() * 0.2F);
    }

    @Override void finishedItem(BoryaEntity who, HouseholdAccess.Area area) {
        ServerLevel world3 = area.world;
        ItemStack remainder = work.remainder;
        if (!remainder.isEmpty()) {
            who.spawnAtLocation(remainder);
        }
        world3.playSound(null, who.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.5F);
    }

    @Override void readMain(BoryaEntity who) { work.main = who.getMainHandItem(); }

    @Override void exchange(BoryaEntity who, int i) {
        ItemStack s = HouseholdAccess.stack(who, i);
        ItemStack inPaw = work.main;
        who.bag().setItem(i, inPaw);
        who.setItemInHand(InteractionHand.MAIN_HAND, s);
        who.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
        McFriend.LOGGER.info("Боря: добыча — {} в лапу вместо {}", s.getHoverName().getString(), inPaw.getHoverName().getString());
    }
}
