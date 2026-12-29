package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

final class Smeltery extends SmeltingRoutine {
    private final BlockPos furnace;

    static final class Kiln extends HouseholdAccess.Area {
        final AbstractFurnaceBlockEntity block;
        Kiln(ServerLevel world, BlockPos pos) {
            super(world);
            block = Furnace.accessible(world, pos);
        }
    }

    Smeltery(BlockPos furnace) {
        super(new Workshop.Station(furnace));
        this.furnace = station.pos;
    }

    boolean tick(BoryaEntity who, ServerLevel world, Object whose) {
        return finished() || smelt(who, new Kiln(world, furnace), whose);
    }

    @Override void placed(Kiln kiln) {
        ServerLevel world3 = kiln.world;
        world3.playSound(null, this.furnace, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
    }

    @Override void pickedUp(BoryaEntity who, Kiln kiln) {
        ServerLevel world3 = kiln.world;
        world3.playSound(null, who.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.2F);
    }
}
