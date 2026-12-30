package net.donila.friend.skills;

import java.util.List;
import net.donila.friend.platform.NbtCompat;
import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.skills.SkillRequests.Buy;
import net.donila.friend.skills.SkillRequests.MineView;
import net.donila.friend.skills.SkillRequests.Notice;
import net.donila.friend.skills.SkillRequests.ShowTier;
import net.donila.friend.skills.SkillRequests.ShowTree;
import net.minecraft.server.MinecraftServer;
import java.util.function.Consumer;
import java.util.function.BooleanSupplier;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public final class SkillSync extends SkillPackets {
    private static final Map<UUID, CompoundTag> SENT = new HashMap<>();
    private static final Map<UUID, Integer> handled = new HashMap<>();
    private static int ticks;
    private static java.nio.file.Path presentation;
    private static CompoundTag lastShown;

    static final boolean LIVE_RECORD = PacketProtocol.LIVE_RECORD;
    private static final SkillReplies replies = new SkillReplies();

    public static final int FIGHT_LOCK_BROKE = 0;
    public static final int FIGHT_LOCK_CLOSED = 1;
    public static final int MINE_PICKAXE_SHOWN = 2;
    public static final int MINE_WINDOW_OPENED = 3;
    public static final int MINE_BACK_IN_GAME = 4;

    private SkillSync() {}

    public static void register() {
        SkillSnapshot.KIND.s2c();
        Buy.KIND.c2s();
        if (PacketProtocol.SEND_TREE) {
            ShowTier.KIND.c2s();
            ShowTree.KIND.c2s();
        }
        if (LIVE_RECORD) Notice.KIND.c2s();
        else MineView.KIND.c2s();

        Buy.KIND.onServer((buy, context) -> context.execute(() -> {
            ServerPlayer player = context.player();
            if (LIVE_RECORD) answer(player, context.server(), () -> buyFor(player, buy.branch(), buy.node()));
            else purchase(player, buy.branch(), buy.node());
        }));
        if (PacketProtocol.SEND_TREE) {
            ShowTier.KIND.onServer((show, context) -> context.execute(() ->
                answer(context.player(), context.server(), () -> SkillPurchases.showTier(show.branch(), show.tier()))));
            ShowTree.KIND.onServer((show, context) -> context.execute(() ->
                answer(context.player(), context.server(), () -> SkillPurchases.showTree(show.branch(), show.walls(), show.nodes()))));
        }
        if (LIVE_RECORD) {
            Notice.KIND.onServer((notice, context) -> context.execute(() ->
                answer(context.player(), context.server(), () -> applyNotice(notice.code()))));
        } else {
            MineView.KIND.onServer((notice, context) -> context.execute(() -> mineView(context.player(), notice.closed())));
        }

        var events = Platform.get().events();
        events.playerJoin((player, server) -> send(player, true));
        events.playerDisconnect((player, server) -> {
            SENT.remove(player.getUUID());
            handled.remove(player.getUUID());
        });
        events.serverTickEnd(server -> {
            if ((LIVE_RECORD ? ++ticks : server.getTickCount()) % 20 == 0) broadcast(server, false);
        });
        events.serverStopped(server -> {
            SENT.clear();
            handled.clear();
        });
    }

    private static void broadcast(MinecraftServer server, boolean force) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, force);
    }

    static void mineView(ServerPlayer player, boolean closed) {
        if (!Companions.connected(player) || !net.donila.friend.entity.SharedAccess.skills(
                player.serverLevel().getServer(), player.getUUID())) return;
        try (var scope = WorldSkills.activate(player)) {
            if (MineProgress.take(MineProgress.PICKAXE)) {
                if (closed) MineProgress.inGame();
                else MineProgress.windowMineOpens();
            }
        }
    }

    static boolean buyFor(ServerPlayer player, String branch, String skill) {
        boolean bought = player.isAlive() && !player.isSpectator()
            && net.donila.friend.entity.SharedAccess.skills(player.serverLevel().getServer(), player.getUUID())
            && SkillPurchases.buy(branch, skill);
        if (!bought) PurchaseFeedback.rejected(player, branch, skill);
        if (LIVE_RECORD) HomeSkillNetwork.refresh(player);
        return bought;
    }

    static boolean purchase(ServerPlayer player, String branch, String skill) {
        if (!Companions.connected(player)) return false;
        boolean purchased;
        try (var scope = WorldSkills.activate(player)) {
            purchased = buyFor(player, branch, skill);
        }
        afterPurchase(player);
        return purchased;
    }

    static void purchaseBranch(ServerPlayer player, String branch, String id,
                               Consumer<MinecraftServer> broadcast, Runnable restore) {
        if (!Companions.connected(player)) return;
        try (var scope = WorldSkills.activate(player)) {
            boolean bought = net.donila.friend.entity.SharedAccess.skills(player.serverLevel().getServer(), player.getUUID())
                && HomeSkillView.request(branch, id, player.isAlive(), player.isSpectator());
            if (!bought) PurchaseFeedback.rejected(player, HomeSkillView.rejectedBranch(branch, id), id);
            if (LIVE_RECORD) {
                if (bought) broadcast.accept(player.serverLevel().getServer());
                else restore.run();
                sendNow(player);
                return;
            }
        }
        afterPurchase(player);
    }

    public static void afterPurchase(ServerPlayer buyer) {
        if (LIVE_RECORD) {
            HomeSkillNetwork.refresh(buyer);
            sendNow(buyer);
            return;
        }
        var server = buyer.serverLevel().getServer();
        refresh(buyer, true);
        if (!Companions.personal(server)) {
            for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
                if (viewer != buyer) refresh(viewer, false);
            }
        }
    }

    private static void refresh(ServerPlayer player, boolean force) {
        send(player, force);
        HomeSkillNetwork.send(player, force);
        FriendshipNetwork.refresh(player, force);
    }

    static void openMineWindow(ServerPlayer player) {
        if (LIVE_RECORD) sendNow(player);
        Platform.get().sendToPlayer(player, new MineWindow());
    }

    public static void sendNow(ServerPlayer player) { send(player, true); }

    public static void send(ServerPlayer player, boolean force) {
        if (!SkillSnapshot.KIND.canSend(player)) return;
        var server = player.serverLevel().getServer();
        CompoundTag tag;
        if (LIVE_RECORD) {
            try (var scope = WorldSkills.activate(player)) {
                tag = WorldSkills.get().save(new CompoundTag());
            }
        } else {
            tag = WorldSkills.forOwner(server, player.getUUID()).save(new CompoundTag());
            tag.putUUID("Viewer", player.getUUID());
        }
        tag.putBoolean("PersonalCompanions", Companions.personal(server));
        UUID id = player.getUUID();
        if (!force && tag.equals(SENT.get(id))) return;
        Platform.get().sendToPlayer(player, new SkillSnapshot(handled.getOrDefault(id, 0), tag));
        SENT.put(id, tag);
    }

    static boolean applyNotice(int kind) {
        return switch (kind) {
            case FIGHT_LOCK_BROKE -> OpenSkills.fight() && FightProgress.lockBroke(true);
            case FIGHT_LOCK_CLOSED -> !OpenSkills.fight() && FightProgress.lockBroke(false);
            case MINE_PICKAXE_SHOWN -> MineProgress.take(MineProgress.PICKAXE) && MineProgress.showPickaxe();
            case MINE_WINDOW_OPENED -> {
                MineProgress.windowMineOpens();
                yield false;
            }
            case MINE_BACK_IN_GAME -> MineProgress.inGame();
            default -> false;
        };
    }

    static void answer(ServerPlayer player, MinecraftServer server, BooleanSupplier request) {
        if (server == null || player == null) return;
        UUID id = player.getUUID();
        ServerPlayer current = server.getPlayerList().getPlayer(id);
        // Respawn replaces the player but keeps the connection. Acknowledge the
        // old request without charging the replacement or a new login.
        if (current == null || current.connection != player.connection) return;
        boolean changed = false;
        try {
            if (current == player && net.donila.friend.entity.SharedAccess.skills(server, id)) {
                try (var scope = WorldSkills.activate(current)) {
                    changed = request.getAsBoolean();
                }
            }
        } finally {
            handled.merge(id, 1, Integer::sum);
            SENT.remove(id); // retry on the next broadcast if the channel is temporarily unavailable
            if (changed) broadcast(server, true);
            else sendNow(current);
        }
    }

    @ClientOnly
    public static void registerClient() {
        SkillSnapshot.KIND.onClient((snapshot, context) -> {
            var client = context.client();
            var connection = client.getConnection();
            if (connection == null) return;
            context.execute(() -> {
                if (client.getConnection() != connection) return;
                if (LIVE_RECORD && !replies.accept(snapshot.answered())) return;
                CompoundTag data = snapshot.data();
                net.donila.friend.client.ModSettingsScreen.companionMode(NbtCompat.flag(data, "PersonalCompanions"));
                if (PacketProtocol.LOCAL_PRESENTATION) accepted2(data, connection.registryAccess());
                else if (WorldSkills.remoteClient()) substitute(WorldSkills.load(data), WorldSkills.get());
            });
        });
    }

    @ClientOnly
    private static boolean sendRequest(WirePacket packet) {
        if (!packet.kind().canSendToServer()) return false;
        Platform platform = Platform.get();
        try {
            if (LIVE_RECORD && WorldSkills.remoteClient()) return replies.send(() -> platform.submitRequest(packet));
            return platform.submitRequest(packet);
        } catch (RuntimeException error) {
            McFriend.LOGGER.warn("Could not send skill request {}", packet.getClass().getSimpleName(), error);
            return false;
        }
    }

    @ClientOnly
    public static boolean request(String branch, String skill) {
        return SkillRequests.validBuy(branch, skill) && sendRequest(new Buy(branch, skill));
    }

    @ClientOnly
    public static boolean buy(String branch, String node) {
        return request(branch, node);
    }

    @ClientOnly
    public static void showTier(String branch, int tier) {
        if (PacketProtocol.SEND_TREE && WorldSkills.remoteClient() && SkillRequests.validName(branch)) {
            sendRequest(new ShowTier(branch, tier));
        }
    }

    @ClientOnly
    public static void showTree(String branch, List<Integer> walls, List<String> nodes) {
        if (PacketProtocol.SEND_TREE && WorldSkills.remoteClient() && walls != null && nodes != null) {
            ShowTree tree = ShowTree.presentation(branch, walls, nodes);
            if (tree != null) sendRequest(tree);
        }
    }

    @ClientOnly
    public static void notice(int kind) {
        if (LIVE_RECORD && WorldSkills.remoteClient()) sendRequest(new Notice(kind));
    }

    @ClientOnly
    public static void mineView(boolean closed) {
        if (LIVE_RECORD) notice(closed ? MINE_BACK_IN_GAME : MINE_WINDOW_OPENED);
        else if (WorldSkills.clientView()) sendRequest(new MineView(closed));
    }

    public static void accepted2(CompoundTag data, HolderLookup.Provider registries) {
        WorldSkills previous = WorldSkills.get();
        WorldSkills snapshot = WorldSkills.load(data, registries);
        if (presentation != null && !snapshot.presentationId.equals(previous.presentationId)) {
            savePresentation();
            presentation = null;
            lastShown = null;
            previous = snapshot;
        }
        if (presentation == null && data.hasUUID("Viewer") && data.hasUUID("PresentationId")) {
            presentation = Platform.get().configDir().resolve("mcfriend-views")
                .resolve(snapshot.presentationId + "-" + data.getUUID("Viewer") + ".dat");
            try {
                CompoundTag saved = readPresentation(presentation);
                if (saved != null) {
                    previous = WorldSkills.load(saved, registries);
                    lastShown = saved;
                }
            } catch (java.io.IOException error) {
                McFriend.LOGGER.warn("Could not read skill presentation", error);
            }
        }
        if (lastShown != null) {
            snapshot.pointsBoryaShow = previous.pointsBoryaShow;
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
        substitute(snapshot, previous);
        if (lastShown == null) lastShown = shown(snapshot);
    }

    private static CompoundTag shown(WorldSkills skills) {
        CompoundTag tag = skills.save(new CompoundTag());
        for (String key : java.util.Set.copyOf(tag.getAllKeys())) {
            if (!key.contains("Показан") && !key.equals("замокБояСломан")) tag.remove(key);
        }
        return tag;
    }

    public static void savePresentation() {
        if (presentation == null) return;
        CompoundTag current = shown(WorldSkills.get());
        if (current.equals(lastShown)) return;
        try {
            java.nio.file.Files.createDirectories(presentation.getParent());
            writePresentation(current, presentation);
            lastShown = current;
        } catch (java.io.IOException error) {
            McFriend.LOGGER.warn("Could not save skill presentation", error);
        }
    }

    public static void forgets() {
        replies.reset();
        if (PacketProtocol.LOCAL_PRESENTATION) {
            savePresentation();
            presentation = null;
            lastShown = null;
        }
        if (!LIVE_RECORD || WorldSkills.remoteClient()) WorldSkills.resetClient();
    }

    private static void substitute(WorldSkills snapshot, WorldSkills previous) {
        snapshot.windowMineOpensMs = previous.windowMineOpensMs;
        snapshot.returnWiggle = previous.returnWiggle;
        snapshot.firstDigWaitSms = previous.firstDigWaitSms;
        WorldSkills.substitute(snapshot);
    }
}
