package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public abstract class SkillPackets {
    static final boolean LIVE_RECORD = false;

    static CompoundTag readPresentation(java.nio.file.Path path) throws java.io.IOException {
        return net.minecraft.nbt.NbtIo.read(path);
    }

    static void writePresentation(CompoundTag tag, java.nio.file.Path path) throws java.io.IOException {
        net.minecraft.nbt.NbtIo.write(tag, path);
    }

    static boolean canSendSnapshot(ServerPlayer player) { return Platform.get().canSend(player, SkillSnapshot.TYPE); }
    static void snapshot(ServerPlayer player, CompoundTag tag, int answered) {
        Platform.get().sendToPlayer(player, new SkillSnapshot(tag));
    }

    static void registerPackets() {
        var platform = Platform.get();
        platform.network().s2c(SkillSnapshot.TYPE, SkillSnapshot.CODEC);
        platform.network().c2s(Purchase.TYPE, Purchase.CODEC);
        platform.network().c2s(MineView.TYPE, MineView.CODEC);
        platform.network().onServer(MineView.TYPE, (notice, context) -> context.execute(() ->
            SkillSync.mineView(context.player(), notice.closed)));
        platform.network().onServer(Purchase.TYPE, (request, context) -> context.execute(() ->
            SkillSync.purchase(context.player(), request.branch(), request.skill())));
    }

    @ClientOnly
    public static boolean request(String branch, String skill) {
        if (!Platform.get().canSendToServer(Purchase.TYPE)) return false;
        Platform.get().sendToServer(new Purchase(branch, skill));
        return true;
    }

    @ClientOnly
    public static void mineView(boolean closed) {
        if (WorldSkills.clientView() && Platform.get().canSendToServer(MineView.TYPE)) Platform.get().sendToServer(new MineView(closed));
    }

    private record MineView(boolean closed) implements CustomPacketPayload {
        static final Type<MineView> TYPE = new Type<>(McFriend.id("mine_skill_view"));
        static final StreamCodec<RegistryFriendlyByteBuf, MineView> CODEC = StreamCodec.of(
            (buf, notice) -> buf.writeBoolean(notice.closed), buf -> new MineView(buf.readBoolean()));
        @Override public Type<MineView> type() { return TYPE; }
    }

    private record Purchase(String branch, String skill) implements CustomPacketPayload {
        static final Type<Purchase> TYPE = new Type<>(McFriend.id("skill_purchase"));
        static final StreamCodec<RegistryFriendlyByteBuf, Purchase> CODEC = StreamCodec.of(
            (buf, request) -> {
                buf.writeUtf(request.branch, 16);
                buf.writeUtf(request.skill, 48);
            },
            buf -> new Purchase(buf.readUtf(16), buf.readUtf(48)));

        @Override public Type<Purchase> type() { return TYPE; }
    }
}
