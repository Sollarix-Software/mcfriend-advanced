package net.donila.friend.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** Check the actual key used by this release and distinguish it from the obsolete one. */
public final class FurnaceAcceptance {
    private FurnaceAcceptance() {}

    public static void verify() throws IOException {
        boolean modern;
        try (var stream = AbstractFurnaceBlockEntity.class.getResourceAsStream("AbstractFurnaceBlockEntity.class")) {
            String constants = new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
            modern = constants.contains("lit_time_remaining");
            if (!modern && !constants.contains("BurnTime")) {
                throw new AssertionError("Unknown furnace save format");
            }
        }
        CompoundTag tag = new CompoundTag();
        if (FurnaceData.burnTime(tag) != 0) throw new AssertionError("Empty furnace must be cold");
        tag.putShort("BurnTime", (short) 321);
        tag.putInt("lit_time_remaining", 70000);
        if (FurnaceData.burnTime(tag) != (modern ? 70000 : 321)) {
            throw new AssertionError("Wrong furnace key or integer width");
        }
    }
}
