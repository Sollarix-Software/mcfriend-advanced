package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MineWindow() implements CustomPacketPayload {
    public static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return net.donila.friend.platform.Platform.get().canSend(player, TYPE);
    }

    public static void open(net.minecraft.server.level.ServerPlayer player) {
        net.donila.friend.platform.Platform.get().sendToPlayer(player, new MineWindow());
    }

    public static final Type<MineWindow> TYPE = new Type(McFriend.id("mine_window_open"));
    public static final StreamCodec<FriendlyByteBuf, MineWindow> CODEC = CustomPacketPayload.codec(MineWindow::write, MineWindow::read);

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) {
    }

    private static MineWindow read(FriendlyByteBuf buf) {
        return new MineWindow();
    }
}
