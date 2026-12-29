package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerPlayer;

/** Exercise the packing operation independently of the expedition supply target. */
public final class TorchTransferAcceptance {
    private TorchTransferAcceptance() {}

    public static void offerStack(BoryaEntity miner, ServerPlayer player) {
        int moved = new MinePort(miner).transfer(player.getInventory(), MinePreparation.Supply.TORCH, 16, null);
        if (moved != 4) throw new IllegalStateException("partial stack accepted " + moved + " torches");
    }
}
