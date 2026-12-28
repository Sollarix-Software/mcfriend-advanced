package net.donila.friend.task;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.inventory.Inventory;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.ChestBlock;

abstract class ChestSite {
    BlockPos chest;
    BlockPos sentOff;
    BlockPos opens;
    BlockPos whereTo;
    BlockPos other;
    private net.minecraft.block.entity.BlockEntity selected;

    BlockPos chest() { return chest; }
    void select(BoryaEntity who, BlockPos pos) {
        this.chest = pos;
        this.selected = chest != null && ((ServerWorld)who.getEntityWorld()).getChunkManager().isChunkLoaded(chest.getX() >> 4, chest.getZ() >> 4) ? who.getEntityWorld().getBlockEntity(chest) : null;
    }

    boolean present(HouseholdAccess.Area site) {
        ServerWorld world3 = site.world;
        return selected != null && world3.getChunkManager().isChunkLoaded(chest.getX() >> 4, chest.getZ() >> 4)
            && selected == world3.getBlockEntity(chest);
    }

    boolean chestOrBarrel(HouseholdAccess.Area site) {
        return site.world.getBlockState(chest).getBlock() instanceof ChestBlock
            || site.world.getBlockState(chest).getBlock() instanceof BarrelBlock;
    }

    void sent() { sentOff = whereTo.toImmutable(); }

    int deposit(BoryaEntity who, HouseholdAccess.Area site, double far) {
        ServerWorld world3 = site.world;
        Inventory boxN = Box.at(world3, who.home().home(), chest);
        return boxN == null ? 0 : Excess.placed2(who, boxN, this.chest, far);
    }

    static final class Contents {
        final Inventory box;
        final java.util.List<net.minecraft.item.ItemStack> before = new java.util.ArrayList<>();

        Contents(Inventory box) { this.box = box; }
        int size() { return box.size(); }
        net.minecraft.item.ItemStack get(int slot) { return box.getStack(slot); }
        void changed() { box.markDirty(); }
    }
}
