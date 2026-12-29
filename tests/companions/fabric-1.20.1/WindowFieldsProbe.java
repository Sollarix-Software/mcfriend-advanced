package net.donila.friend.okno;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class WindowFieldsProbe {
    private WindowFieldsProbe() {}

    public static void verify() {
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var field = new DataValue<>(254, EntityDataSerializers.INT, 317);
            List<DataValue<?>> values = List.of(field, new DataValue<>(0, EntityDataSerializers.BOOLEAN, true));
            var gear = new ArrayList<>(Collections.nCopies(6, ItemStack.EMPTY));
            gear.set(5, new ItemStack(Items.IRON_HELMET));
            WindowFields.write(buf, values, gear);
            var decoded = WindowFields.read(buf);
            if (!decoded.values().equals(values) || decoded.equipment().size() != 6
                    || !decoded.equipment().get(5).is(Items.IRON_HELMET) || buf.isReadable()) {
                throw new AssertionError("window field or equipment order changed");
            }

            buf.clear();
            field.write(buf);
            reject(() -> WindowFields.read(buf));
            buf.clear();
            field.write(buf);
            field.write(buf);
            reject(() -> WindowFields.read(buf));

            for (int count : new int[]{-1, 49, Integer.MAX_VALUE}) {
                buf.clear();
                buf.writeVarInt(count);
                reject(() -> BoryaWindowBeings.readIt(buf));
            }
            var scene = new ArrayList<BoryaWindowBeings.Being>();
            for (int count : new int[]{0, 48}) {
                for (int id = 0; id < count; id++) {
                    scene.add(new BoryaWindowBeings.Being(id, ResourceIds.vanilla("cow"), 1, 2, 3,
                        0, 0, 0, 0, 2, values, gear, 0, true, 0, 0, null, 0));
                }
                buf.clear();
                new BoryaWindowBeings(scene).write(buf);
                if (BoryaWindowBeings.readIt(buf).who2().size() != count || buf.isReadable()) {
                    throw new AssertionError("window entity count " + count);
                }
            }
        } finally {
            buf.release();
        }
    }

    private static void reject(Runnable read) {
        try {
            read.run();
            throw new AssertionError("invalid window payload accepted");
        } catch (DecoderException expected) {
            // Rejected before allocating untrusted sizes or applying ambiguous fields.
        }
    }
}
