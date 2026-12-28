package net.donila.friend.skills;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Network;
import net.donila.friend.platform.Platform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public abstract class SkillPackets {
    static final boolean LIVE_RECORD = true;

    static CompoundTag readPresentation(java.nio.file.Path path) throws java.io.IOException {
        return net.minecraft.nbt.NbtIo.read(path.toFile());
    }

    static void writePresentation(CompoundTag tag, java.nio.file.Path path) throws java.io.IOException {
        net.minecraft.nbt.NbtIo.write(tag, path.toFile());
    }

    private static final int MAX_NAME = 32;
    private static final int MAX_WALLS = 8;
    private static final int MAX_NODES = 32;

    static boolean canSendSnapshot(ServerPlayer player) { return Platform.get().canSend(player, Snapshot.ID); }
    static void snapshot(ServerPlayer player, CompoundTag tag, int answered) {
        Platform.get().sendToPlayer(player, new Snapshot(answered, tag));
    }

    static void registerPackets() {
        var network = Platform.get().network();
        network.s2c(Snapshot.TYPE);
        network.c2s(Buy.TYPE);
        network.c2s(ShowTier.TYPE);
        network.c2s(ShowTree.TYPE);
        network.c2s(Notice.TYPE);
        network.onServer(Buy.class, (buy, context) ->
            answer(context, () -> SkillSync.buyFor(context.player(), buy.branch, buy.node)));
        network.onServer(ShowTier.class, (show, context) -> answer(context, () -> SkillPurchases.showTier(show.branch, show.tier)));
        network.onServer(ShowTree.class, (show, context) -> answer(context, () -> SkillPurchases.showTree(show.branch, show.walls, show.nodes)));
        network.onServer(Notice.class, (notice, context) -> answer(context, () -> SkillSync.applyNotice(notice.kind)));
    }

    private static void answer(Network.Context context, BooleanSupplier request) {
        context.execute(() -> SkillSync.answer(context.player(), context.server(), request));
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(Snapshot.class, (snapshot, context) -> context.execute(() -> SkillSync.acknowledge(snapshot.data, snapshot.answered)));
        Platform.get().client().playDisconnect((handler, minecraft) -> SkillSync.forget());
    }

    @ClientOnly
    public static boolean buy(String branch, String node) {
        if (!Platform.get().canSendToServer(Buy.ID)) return false;
        SkillSync.pending();
        Platform.get().sendToServer(new Buy(branch, node));
        return true;
    }

    @ClientOnly
    public static void showTier(String branch, int tier) {
        request(new ShowTier(branch, tier));
    }

    @ClientOnly
    public static void showTree(String branch, List<Integer> walls, List<String> nodes) {
        if (walls != null && nodes != null) {
            request(new ShowTree(branch, List.copyOf(walls), List.copyOf(nodes)));
        }
    }

    @ClientOnly
    public static void notice(int kind) {
        request(new Notice(kind));
    }

    @ClientOnly
    private static void request(Network.Payload payload) {
        if (WorldSkills.remoteClient() && Platform.get().canSendToServer(payload.id())) {
            SkillSync.pending();
            Platform.get().sendToServer(payload);
        }
    }

    private static int readCount(FriendlyByteBuf buf, int max) {
        int count = buf.readVarInt();
        if (count < 0 || count > max) {
            throw new DecoderException("mcfriend: list of " + count + " entries, at most " + max + " allowed");
        }

        return count;
    }

    /** Сервер → клиент: навыки мира в том же виде, что в mcfriend_skills, и сколько запросов игрока учтено. */
    private record Snapshot(int answered, CompoundTag data) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("skills_snapshot");
        static final Network.Type<Snapshot> TYPE = new Network.Type<>(Snapshot.class, ID, buf -> {
            int answered = buf.readVarInt();
            CompoundTag data = buf.readNbt();
            return new Snapshot(answered, data == null ? new CompoundTag() : data);
        });

        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeVarInt(this.answered);
            buf.writeNbt(this.data);
        }
    }

    /** Клиент → сервер: купить узел ветки. */
    private record Buy(String branch, String node) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("skill_buy");
        static final Network.Type<Buy> TYPE = new Network.Type<>(Buy.class, ID, buf -> new Buy(buf.readUtf(MAX_NAME), buf.readUtf(MAX_NAME)));

        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.branch, MAX_NAME);
            buf.writeUtf(this.node, MAX_NAME);
        }
    }

    /** Клиент → сервер: окно доиграло повышение ступени ветки. */
    private record ShowTier(String branch, int tier) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("skill_show_tier");
        static final Network.Type<ShowTier> TYPE = new Network.Type<>(ShowTier.class, ID, buf -> new ShowTier(buf.readUtf(MAX_NAME), buf.readVarInt()));

        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.branch, MAX_NAME);
            buf.writeVarInt(this.tier);
        }
    }

    /** Клиент → сервер: окно боя или шахты показало эти стенки и узлы. */
    private record ShowTree(String branch, List<Integer> walls, List<String> nodes) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("skill_show_tree");
        static final Network.Type<ShowTree> TYPE = new Network.Type<>(ShowTree.class, ID, buf -> {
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
        });

        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(this.branch, MAX_NAME);
            buf.writeVarInt(this.walls.size());
            this.walls.forEach(buf::writeVarInt);
            buf.writeVarInt(this.nodes.size());
            this.nodes.forEach(node -> buf.writeUtf(node, MAX_NAME));
        }
    }

    /** Клиент → сервер: отметка окна (замок боя, кирка шахты, окно шахты открыто, игрок вернулся в игру). */
    private record Notice(int kind) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("skill_notice");
        static final Network.Type<Notice> TYPE = new Network.Type<>(Notice.class, ID, buf -> new Notice(buf.readUnsignedByte()));

        @Override
        public ResourceLocation id() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeByte(this.kind);
        }
    }
}
