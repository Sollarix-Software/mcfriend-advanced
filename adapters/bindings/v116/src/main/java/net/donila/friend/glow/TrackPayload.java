package net.donila.friend.glow;

import net.donila.friend.McFriend;
import net.donila.friend.net.CustomPayload;
import net.donila.friend.net.PacketCodec;
import net.minecraft.network.PacketByteBuf;

public record TrackPayload(int action, double x, double y, double z, boolean valid) implements CustomPayload {
    public static final int PASSIVE = 0;
    public static final int SEARCH_ON = 1;
    public static final int SEARCH_OFF = 2;
    public static final int SEARCH_FOUND = 3;
    public static final int POS = 4;
    public static final int HIDE = 5;
    public static final int SHOW = 6;

    public TrackPayload(int action) {
        this(action, 0.0, 0.0, 0.0, false);
    }

    public static final CustomPayload.Id<TrackPayload> TYPE = new CustomPayload.Id<>(McFriend.id("track"));
    public static final PacketCodec<PacketByteBuf, TrackPayload> CODEC = CustomPayload.codecOf(TrackPayload::write, TrackPayload::read);

    public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }

    public void write(PacketByteBuf buf) {
        buf.writeByte(this.action);
        if (this.action == POS) {
            buf.writeBoolean(this.valid);
            if (this.valid) {
                buf.writeDouble(this.x);
                buf.writeDouble(this.y);
                buf.writeDouble(this.z);
            }
        }
    }

    public static TrackPayload read(PacketByteBuf buf) {
        int action = buf.readUnsignedByte();
        if (action == POS) {
            boolean valid = buf.readBoolean();
            if (valid) {
                return new TrackPayload(action, buf.readDouble(), buf.readDouble(), buf.readDouble(), true);
            }
            return new TrackPayload(action, 0.0, 0.0, 0.0, false);
        }
        return new TrackPayload(action);
    }
}
