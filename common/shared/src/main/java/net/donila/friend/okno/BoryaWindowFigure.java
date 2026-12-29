package net.donila.friend.okno;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public record BoryaWindowFigure(
    int borya,
    double x,
    double y,
    double z,
    int tick,
    List<DataValue<?>> numbers,
    List<ItemStack> thing,
    float windup,
    boolean rightSide,
    int pain,
    int deaths,
    float swim,
    boolean inWater,
    int pulls,
    int bed,
    float turns,
    float tilt,
    float body,
    float head
) implements WirePacket {
    public static final PacketKind<BoryaWindowFigure> KIND = new PacketKind<>(
        BoryaWindowFigure.class, McFriend.id("borya_window_figure"), BoryaWindowFigure::written2, BoryaWindowFigure::readIt);
    public static final List<EquipmentSlot> PLACE = List.of(
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    );

    public static BoryaWindowFigure from(BoryaEntity b) {
        WindowFields fields = WindowFields.capture(b);
        Direction bed = b.getBedOrientation();
        return new BoryaWindowFigure(
            b.getId(),
            b.getX(),
            b.getY(),
            b.getZ(),
            b.tickCount,
            fields.values(),
            fields.equipment(),
            b.attackAnim,
            b.swingingArm != InteractionHand.OFF_HAND,
            b.hurtTime,
            b.deathTime,
            b.getSwimAmount(1.0F),
            b.isInWater(),
            b.getUseItemRemainingTicks(),
            bed == null ? -1 : bed.get2DDataValue(),
            b.getYRot(),
            b.getXRot(),
            b.yBodyRot,
            b.yHeadRot
        );
    }

    private static void written2(FriendlyByteBuf buf, BoryaWindowFigure f) {
        buf.writeVarInt(f.borya);
        buf.writeDouble(f.x);
        buf.writeDouble(f.y);
        buf.writeDouble(f.z);
        buf.writeVarInt(f.tick);

        WindowFields.write(buf, f.numbers, f.thing);

        buf.writeFloat(f.windup);
        buf.writeBoolean(f.rightSide);
        buf.writeVarInt(f.pain);
        buf.writeVarInt(f.deaths);
        buf.writeFloat(f.swim);
        buf.writeBoolean(f.inWater);
        buf.writeVarInt(f.pulls);
        buf.writeByte(f.bed + 1);
        buf.writeFloat(f.turns);
        buf.writeFloat(f.tilt);
        buf.writeFloat(f.body);
        buf.writeFloat(f.head);
    }

    private static BoryaWindowFigure readIt(FriendlyByteBuf buf) {
        int borya = buf.readVarInt();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        int tick = buf.readVarInt();
        WindowFields fields = WindowFields.read(buf);
        float windup = buf.readFloat();
        boolean rightSide = buf.readBoolean();
        int pain = buf.readVarInt();
        int deaths = buf.readVarInt();
        float swim = buf.readFloat();
        boolean inWater = buf.readBoolean();
        int pulls = buf.readVarInt();
        int bed = buf.readByte() - 1;
        float turns = buf.readFloat();
        float tilt = buf.readFloat();
        float body = buf.readFloat();
        float head = buf.readFloat();
        return new BoryaWindowFigure(borya, x, y, z, tick, fields.values(), fields.equipment(), windup, rightSide, pain, deaths, swim, inWater, pulls, bed, turns, tilt, body, head);
    }

    public PacketKind<?> kind() {
        return KIND;
    }
}
