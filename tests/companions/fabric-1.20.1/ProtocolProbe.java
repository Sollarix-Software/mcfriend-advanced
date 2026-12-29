package net.donila.friend.skills;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.EncoderException;
import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.PacketProtocol;
import net.minecraft.network.FriendlyByteBuf;

public final class ProtocolProbe {
    private ProtocolProbe() {}

    public static void verify() {
        if (!PacketProtocol.LIVE_RECORD || PacketProtocol.LOCAL_PRESENTATION
                || !PacketProtocol.SEND_TREE || !PacketProtocol.NOTIFY_EVERY_MINE_OPEN
                || !"recovery_buy".equals(PacketProtocol.RECOVERY_BUY)) {
            throw new AssertionError("incorrect skill or recovery protocol");
        }
        SkillReplies replies = new SkillReplies();
        if (!replies.accept(0)) throw new AssertionError("initial snapshot");
        replies.pending();
        replies.pending();
        if (replies.accept(0) || replies.accept(1)) throw new AssertionError("stale snapshot during purchase");
        if (!replies.accept(2) || !replies.accept(2)) throw new AssertionError("acknowledgement or broadcast");
        if (replies.accept(1)) throw new AssertionError("rollback after acknowledgement");
        replies.reset();
        if (!replies.accept(0)) throw new AssertionError("new connection retained pending acknowledgements");

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            String name = "🐈".repeat(24);
            new CompanionStyle.Update(name, 0).write(buffer);
            if (!name.equals(buffer.readUtf(48))) throw new AssertionError("valid Unicode name");
            buffer.clear();
            try {
                new CompanionStyle.Update("a".repeat(49), 0).write(buffer);
                throw new AssertionError("sender exceeded receiver limit");
            } catch (EncoderException expected) {
                // Both peers limit the payload to 48 UTF-16 code units.
            }
        } finally {
            buffer.release();
        }
    }
}
