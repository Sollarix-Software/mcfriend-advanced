package net.donila.friend.skills;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class SkillSync {
    private static final Map<UUID, CompoundTag> SENT = new HashMap<>();
    private static boolean received;

    private SkillSync() {}

    public static void register() {
        var platform = Platform.get();
        platform.network().s2c(SkillSnapshot.TYPE, SkillSnapshot.CODEC);
        platform.network().c2s(Purchase.TYPE, Purchase.CODEC);
        platform.network().c2s(MineView.TYPE, MineView.CODEC);
        platform.network().onServer(MineView.TYPE, (notice, context) -> context.execute(() -> {
            if (!Companions.connected(context.player())) return;
            try (var scope = WorldSkills.activate(context.player())) {
                if (MineProgress.take(MineProgress.PICKAXE)) {
                    if (notice.closed) MineProgress.inGame();
                    else MineProgress.windowMineOpens();
                }
            }
        }));
        platform.network().onServer(Purchase.TYPE, (request, context) -> context.execute(() ->
            purchase(context.player(), request.branch(), request.skill())));
        platform.events().playerJoin((player, server) -> send(player, true));
        platform.events().playerDisconnect((player, server) -> SENT.remove(player.getUUID()));
        platform.events().serverTickEnd(server -> {
            if (server.getTickCount() % 20 == 0) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, false);
            }
        });
        platform.events().serverStopped(server -> SENT.clear());
    }

    static boolean purchase(ServerPlayer player, String branch, String skill) {
        if (!Companions.connected(player)) return false;
        boolean purchased = false;
        try (var scope = WorldSkills.activate(player)) {
            if (player.isAlive() && !player.isSpectator()) purchased = SkillPurchases.buy(branch, skill);
        }
        send(player, true);
        return purchased;
    }

    public static void send(ServerPlayer player, boolean force) {
        var platform = Platform.get();
        if (!platform.canSend(player, SkillSnapshot.TYPE)) return;
        var server = player.serverLevel().getServer();
        CompoundTag tag = WorldSkills.forOwner(server, player.getUUID()).save(new CompoundTag(), server.registryAccess());
        if (!force && tag.equals(SENT.get(player.getUUID()))) return;
        SENT.put(player.getUUID(), tag);
        platform.sendToPlayer(player, new SkillSnapshot(tag));
    }

    @ClientOnly
    public static boolean request(String branch, String skill) {
        if (!Platform.get().canSendToServer(Purchase.TYPE)) return false;
        Platform.get().sendToServer(new Purchase(branch, skill));
        return true;
    }

    public static void accepted2(CompoundTag data, HolderLookup.Provider registries) {
        WorldSkills previous = WorldSkills.get();
        WorldSkills snapshot = WorldSkills.load(data, registries);
        if (received) {
            snapshot.wallShow = previous.wallShow;
            snapshot.nodeShow = previous.nodeShow;
            snapshot.tierFearShow = previous.tierFearShow;
            snapshot.wallMineShow = previous.wallMineShow;
            snapshot.nodeMineShow = previous.nodeMineShow;
            snapshot.tierMineShow = previous.tierMineShow;
            snapshot.tierBoryaShow = previous.tierBoryaShow;
            snapshot.tierGardenShow = previous.tierGardenShow;
            snapshot.tierHerdShow = previous.tierHerdShow;
            snapshot.lockFearBroke = previous.lockFearBroke;
            snapshot.pickaxeMineShow = previous.pickaxeMineShow;
        }
        snapshot.windowMineOpensMs = previous.windowMineOpensMs;
        snapshot.returnWiggle = previous.returnWiggle;
        snapshot.firstDigWaitSms = previous.firstDigWaitSms;
        WorldSkills.substitute(snapshot);
        received = true;
    }

    public static void forgets() {
        WorldSkills.resetClient();
        received = false;
    }

    @ClientOnly
    public static void mineView(boolean closed) {
        if (Platform.get().canSendToServer(MineView.TYPE)) Platform.get().sendToServer(new MineView(closed));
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
