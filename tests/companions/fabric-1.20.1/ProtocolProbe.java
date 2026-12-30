package net.donila.friend.skills;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
        if (replies.send(() -> false) || !replies.accept(0)) throw new AssertionError("declined send reserved a reply");
        try {
            replies.send(() -> { throw new EncoderException("injected send error"); });
            throw new AssertionError("send did not fail");
        } catch (EncoderException expected) {
            if (!replies.accept(0)) throw new AssertionError("failed send reserved a reply");
        }
        replies.send(() -> true);
        replies.send(() -> true);
        if (replies.accept(0) || replies.accept(1)) throw new AssertionError("stale snapshot during purchase");
        if (!replies.accept(2) || !replies.accept(2)) throw new AssertionError("acknowledgement or broadcast");
        if (replies.accept(1)) throw new AssertionError("rollback after acknowledgement");
        replies.reset();
        if (!replies.accept(0)) throw new AssertionError("new connection retained pending acknowledgements");

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            treeLimits(buffer);
            buffer.clear();
            buffer.writeVarInt(1);
            buffer.writeNbt(null);
            try {
                SkillPackets.readSnapshot(buffer);
                throw new AssertionError("missing skill data must not reset the client");
            } catch (DecoderException expected) {
                buffer.clear();
            }
            String name = "🐈".repeat(24);
            new CompanionStyle.Update(name, 0, -1).write(buffer);
            if (!name.equals(buffer.readUtf(48))) throw new AssertionError("valid Unicode name");
            buffer.clear();
            try {
                new CompanionStyle.Update("a".repeat(49), 0, -1).write(buffer);
                throw new AssertionError("sender exceeded receiver limit");
            } catch (EncoderException expected) {
                // Both peers limit the payload to 48 UTF-16 code units.
            }
        } finally {
            buffer.release();
        }
    }

    private static void treeLimits(FriendlyByteBuf buffer) {
        var walls = new ArrayList<>(Collections.nCopies(8, 1));
        var nodes = new ArrayList<>(Collections.nCopies(32, "к1"));
        var max = new SkillRequests.ShowTree(OpenSkills.MINE, walls, nodes);
        walls.add(2);
        nodes.add("к2");
        max.write(buffer);
        if (!buffer.readUtf(32).equals(OpenSkills.MINE) || buffer.readVarInt() != 8) throw new AssertionError("walls");
        for (int i = 0; i < 8; i++) buffer.readVarInt();
        if (buffer.readVarInt() != 32) throw new AssertionError("nodes");
        for (int i = 0; i < 32; i++) buffer.readUtf(32);
        if (buffer.isReadable()) throw new AssertionError("trailing bytes");
        reject(walls, max.nodes());
        reject(max.walls(), nodes);
        reject(max.walls(), List.of("n".repeat(33)));
        if (SkillRequests.validBuy("b".repeat(33), "к1") || SkillRequests.validBuy("mine", "n".repeat(33))) {
            throw new AssertionError("oversized purchase");
        }
        nodes.add("retired");
        var normalized = SkillRequests.ShowTree.presentation(OpenSkills.MINE, walls, nodes);
        if (!normalized.walls().equals(List.of(1, 2)) || !normalized.nodes().equals(List.of("к1", "к2"))
                || nodes.size() != 34 || walls.size() != 9) throw new AssertionError("legacy presentation");
    }

    private static void reject(List<Integer> walls, List<String> nodes) {
        try {
            new SkillRequests.ShowTree(OpenSkills.FIGHT, walls, nodes);
            throw new AssertionError("invalid tree accepted");
        } catch (IllegalArgumentException expected) {
            // Validate before enqueueing, including when a loader encodes asynchronously.
        }
    }
}
