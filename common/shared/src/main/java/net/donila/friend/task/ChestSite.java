package net.donila.friend.task;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;

abstract class ChestSite {
    BlockPos chest;
    BlockPos sentOff;
    BlockPos opens;
    BlockPos whereTo;
    BlockPos other;
    private net.minecraft.world.level.block.entity.BlockEntity selected;

    BlockPos chest() { return chest; }
    void select(BoryaEntity who, BlockPos pos) {
        this.chest = pos;
        this.selected = chest != null && who.level().isLoaded(chest) ? who.level().getBlockEntity(chest) : null;
    }

    boolean present(HouseholdAccess.Area site) {
        ServerLevel world3 = site.world;
        return selected != null && world3.isLoaded(chest)
            && selected == world3.getBlockEntity(chest);
    }

    boolean chestOrBarrel(HouseholdAccess.Area site) {
        return site.world.getBlockState(chest).getBlock() instanceof ChestBlock
            || site.world.getBlockState(chest).getBlock() instanceof BarrelBlock;
    }

    void sent() { sentOff = whereTo.immutable(); }

    int deposit(BoryaEntity who, HouseholdAccess.Area site, double far) {
        ServerLevel world3 = site.world;
        Container boxN = Box.at(world3, who.home().home(), chest);
        return boxN == null ? 0 : Excess.placed2(who, boxN, Butchercraft.meatStock(world3, this.chest), this.chest, far);
    }

    static final class Contents {
        final Container box;
        final java.util.List<net.minecraft.world.item.ItemStack> before = new java.util.ArrayList<>();

        Contents(Container box) { this.box = box; }
        int size() { return box.getContainerSize(); }
        net.minecraft.world.item.ItemStack get(int slot) { return box.getItem(slot); }
        void changed() { box.setChanged(); }
    }
}
