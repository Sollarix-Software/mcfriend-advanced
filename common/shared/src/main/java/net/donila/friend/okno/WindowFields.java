package net.donila.friend.okno;

import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Both window payloads carry tracked fields, a sentinel, then all six equipment slots. */
record WindowFields(List<DataValue<?>> values, List<ItemStack> equipment) {
    private static final int END = 255;

    static WindowFields capture(Entity entity) {
        List<DataValue<?>> values = new ArrayList<>();
        for (DataItem<?> field : WindowData.all(entity)) {
            if (field != null) values.add(field.value());
        }
        List<ItemStack> equipment = new ArrayList<>(BoryaWindowFigure.PLACE.size());
        for (EquipmentSlot slot : BoryaWindowFigure.PLACE) {
            equipment.add(entity instanceof LivingEntity living ? living.getItemBySlot(slot).copy() : ItemStack.EMPTY);
        }
        return new WindowFields(values, equipment);
    }

    static void write(FriendlyByteBuf buf, List<DataValue<?>> values, List<ItemStack> equipment) {
        if (equipment.size() != BoryaWindowFigure.PLACE.size()) throw new EncoderException("Invalid window equipment");
        BitSet seen = new BitSet(END);
        for (DataValue<?> field : values) {
            int id = field.id();
            if (id < 0 || id >= END || seen.get(id)) throw new EncoderException("Invalid window field " + id);
            seen.set(id);
            WindowData.write(buf, field);
        }
        buf.writeByte(END);
        for (ItemStack stack : equipment) WindowData.write(buf, stack);
    }

    static WindowFields read(FriendlyByteBuf buf) {
        List<DataValue<?>> values = new ArrayList<>();
        BitSet seen = new BitSet(END);
        while (true) {
            if (!buf.isReadable()) throw new DecoderException("Missing window field terminator");
            int id = buf.readUnsignedByte();
            if (id == END) break;
            if (seen.get(id)) throw new DecoderException("Duplicate window field " + id);
            seen.set(id);
            values.add(WindowData.value(buf, id));
        }
        List<ItemStack> equipment = new ArrayList<>(BoryaWindowFigure.PLACE.size());
        for (int i = 0; i < BoryaWindowFigure.PLACE.size(); i++) equipment.add(WindowData.item(buf));
        return new WindowFields(values, equipment);
    }
}
