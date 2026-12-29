package net.donila.friend.skills;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.platform.WirePacket;
import net.minecraft.network.FriendlyByteBuf;

/** Wire formats. SkillSync registers only the requests supported by the peer. */
final class SkillRequests {
    private SkillRequests() {}

    record Buy(String branch, String node) implements WirePacket {
        static final PacketKind<Buy> KIND = new PacketKind<>(Buy.class, McFriend.id(PacketProtocol.SKILL_BUY),
            (buf, buy) -> {
                buf.writeUtf(buy.branch, PacketProtocol.SKILL_BRANCH_LIMIT);
                buf.writeUtf(buy.node, PacketProtocol.SKILL_NODE_LIMIT);
            }, buf -> new Buy(buf.readUtf(PacketProtocol.SKILL_BRANCH_LIMIT), buf.readUtf(PacketProtocol.SKILL_NODE_LIMIT)));

        @Override public PacketKind<?> kind() { return KIND; }
    }

    record MineView(boolean closed) implements WirePacket {
        static final PacketKind<MineView> KIND = new PacketKind<>(MineView.class, McFriend.id("mine_skill_view"),
            (buf, notice) -> buf.writeBoolean(notice.closed), buf -> new MineView(buf.readBoolean()));

        @Override public PacketKind<?> kind() { return KIND; }
    }

    private static final int MAX_NAME = 32;
    private static final int MAX_WALLS = 8;
    private static final int MAX_NODES = 32;

    static boolean validBuy(String branch, String skill) {
        return branch != null && branch.length() <= PacketProtocol.SKILL_BRANCH_LIMIT
            && skill != null && skill.length() <= PacketProtocol.SKILL_NODE_LIMIT;
    }

    static boolean validName(String name) {
        return name != null && name.length() <= MAX_NAME;
    }

    private static int readCount(FriendlyByteBuf buf, int max) {
        int count = buf.readVarInt();
        if (count < 0 || count > max) {
            throw new DecoderException("mcfriend: list of " + count + " entries, at most " + max + " allowed");
        }

        return count;
    }

    /** Клиент → сервер: окно доиграло повышение ступени ветки. */
    record ShowTier(String branch, int tier) implements WirePacket {
        static final PacketKind<ShowTier> KIND = new PacketKind<>(ShowTier.class, McFriend.id("skill_show_tier"),
            (buf, packet) -> packet.write(buf), buf -> new ShowTier(buf.readUtf(MAX_NAME), buf.readVarInt()));

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.branch, MAX_NAME);
            buf.writeVarInt(this.tier);
        }
    }

    /** Клиент → сервер: окно боя или шахты показало эти стенки и узлы. */
    record ShowTree(String branch, List<Integer> walls, List<String> nodes) implements WirePacket {
        static final PacketKind<ShowTree> KIND = new PacketKind<>(ShowTree.class, McFriend.id("skill_show_tree"),
            (buf, packet) -> packet.write(buf), ShowTree::read);

        ShowTree {
            if (!validName(branch) || walls.size() > MAX_WALLS || nodes.size() > MAX_NODES
                    || !nodes.stream().allMatch(SkillRequests::validName)) {
                throw new IllegalArgumentException("Invalid skill presentation packet");
            }
            walls = List.copyOf(walls);
            nodes = List.copyOf(nodes);
        }

        // Old saves can contain duplicate or retired nodes. Normalize only the
        // outgoing view, leaving the original world record untouched.
        static ShowTree presentation(String branch, List<Integer> walls, List<String> nodes) {
            if (!OpenSkills.FIGHT.equals(branch) && !OpenSkills.MINE.equals(branch)) return null;
            return new ShowTree(branch,
                walls.stream().filter(wall -> wall != null && SkillPurchases.knownWall(branch, wall))
                    .distinct().limit(MAX_WALLS).toList(),
                nodes.stream().filter(node -> validName(node) && SkillPurchases.knownNode(branch, node))
                    .distinct().limit(MAX_NODES).toList());
        }

        private static ShowTree read(FriendlyByteBuf buf) {
            String branch = buf.readUtf(MAX_NAME);
            int wallCount = readCount(buf, MAX_WALLS);
            List<Integer> walls = new ArrayList<>(wallCount);
            for (int i = 0; i < wallCount; i++) {
                walls.add(buf.readVarInt());
            }

            int nodeCount = readCount(buf, MAX_NODES);
            List<String> nodes = new ArrayList<>(nodeCount);
            for (int i = 0; i < nodeCount; i++) {
                nodes.add(buf.readUtf(MAX_NAME));
            }

            return new ShowTree(branch, walls, nodes);
        }

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.branch, MAX_NAME);
            buf.writeVarInt(this.walls.size());
            this.walls.forEach(buf::writeVarInt);
            buf.writeVarInt(this.nodes.size());
            this.nodes.forEach(node -> buf.writeUtf(node, MAX_NAME));
        }
    }

    /** Клиент → сервер: отметка окна (замок боя, кирка шахты, окно шахты открыто, игрок вернулся в игру). */
    record Notice(int code) implements WirePacket {
        static final PacketKind<Notice> KIND = new PacketKind<>(Notice.class, McFriend.id("skill_notice"),
            (buf, packet) -> packet.write(buf), buf -> new Notice(buf.readUnsignedByte()));

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeByte(this.code);
        }
    }
}
