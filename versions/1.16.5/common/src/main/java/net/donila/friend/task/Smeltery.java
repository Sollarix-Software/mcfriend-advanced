package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

import net.donila.friend.task.Furnace;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

final class Smeltery extends SmeltingRoutine {
    private final BlockPos furnace;

    static final class Kiln extends HouseholdAccess.Area {
        final AbstractFurnaceBlockEntity block;
        Kiln(ServerWorld world, BlockPos pos) {
            super(world);
            block = Furnace.there(world, pos);
        }
    }

    Smeltery(BlockPos furnace) {
        super(new Workshop.Station(furnace));
        this.furnace = station.pos;
    }

    boolean tick(BoryaEntity who, ServerWorld world, Object whose) {
        return finished() || smelt(who, new Kiln(world, furnace), whose);
    }

    @Override void placed(Kiln kiln) {
        ServerWorld world3 = kiln.world;
        world3.playSound(null, this.furnace, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 0.5f, 1.3f);
    }

    @Override void pickedUp(BoryaEntity who, Kiln kiln) {
        ServerWorld world3 = kiln.world;
        world3.playSound(null, who.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.3f, 1.2f);
    }
}
