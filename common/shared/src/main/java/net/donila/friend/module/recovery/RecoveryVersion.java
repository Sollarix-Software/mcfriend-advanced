package net.donila.friend.module.recovery;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.donila.friend.platform.SavedRecord;

final class RecoveryVersion extends SavedRecord {
    final Map<UUID, RecoveryTarget> targets = new HashMap<>();

    static RecoveryVersion get(MinecraftServer server) {
        return fetch(server.overworld(), "mcfriend_recovery", RecoveryVersion::new, RecoveryVersion::load, false);
    }

    private static RecoveryVersion load(CompoundTag tag) {
        RecoveryVersion data = new RecoveryVersion();
        data.targets.putAll(RecoveryTarget.loadAll(tag));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return RecoveryTarget.saveAll(tag, targets);
    }

    static boolean sameStack(ItemStack first, ItemStack second) {
        return net.donila.friend.platform.GameCompat.same(first, second);
    }
}
