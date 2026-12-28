package net.donila.friend.skills;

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

    // The request-counter protocol can receive an older snapshot before a
    // purchase is acknowledged. Do not roll back the window while waiting.
    private static final long ANSWER_WAIT_MS = 3000L;
    private static volatile int requested;
    private static volatile long requestedAtMs;

    public static final int FIGHT_LOCK_BROKE = 0;
    public static final int FIGHT_LOCK_CLOSED = 1;
    public static final int MINE_PICKAXE_SHOWN = 2;
    public static final int MINE_WINDOW_OPENED = 3;
    public static final int MINE_BACK_IN_GAME = 4;

    private SkillSync() {}

    public static void register() {
        registerPackets();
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
        if (!Companions.connected(player)) return;
        try (var scope = WorldSkills.activate(player)) {
            if (MineProgress.take(MineProgress.PICKAXE)) {
                if (closed) MineProgress.inGame();
                else MineProgress.windowMineOpens();
            }
        }
    }

    static boolean buyFor(ServerPlayer player, String branch, String skill) {
        boolean bought = player.isAlive() && !player.isSpectator() && SkillPurchases.buy(branch, skill);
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
            boolean bought = HomeSkillView.request(branch, id, player.isAlive(), player.isSpectator());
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
        if (!LIVE_RECORD && !canSendSnapshot(player)) return;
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
        if (tag.equals(SENT.put(player.getUUID(), tag)) && !force) return;
        if (!LIVE_RECORD || canSendSnapshot(player)) {
            snapshot(player, tag, handled.getOrDefault(player.getUUID(), 0));
        }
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
        if (server == null || !Companions.connected(player)) return;
        boolean changed = false;
        try (var scope = WorldSkills.activate(player)) {
            changed = request.getAsBoolean();
        } finally {
            handled.merge(player.getUUID(), 1, Integer::sum);
            if (changed) broadcast(server, true);
            else sendNow(player);
        }
    }

    @ClientOnly
    static void pending() {
        if (WorldSkills.remoteClient()) {
            requested++;
            requestedAtMs = System.currentTimeMillis();
        }
    }

    @ClientOnly
    static void acknowledge(CompoundTag data, int answered) {
        net.donila.friend.client.ModSettingsScreen.companionMode(data.getBoolean("PersonalCompanions"));
        if (!WorldSkills.remoteClient()) return;
        if (answered < requested && System.currentTimeMillis() - requestedAtMs < ANSWER_WAIT_MS) return;
        substitute(WorldSkills.load(data), WorldSkills.get());
    }

    @ClientOnly
    static void forget() {
        if (WorldSkills.remoteClient()) WorldSkills.resetClient();
        requested = 0;
        requestedAtMs = 0L;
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
        savePresentation();
        presentation = null;
        lastShown = null;
        WorldSkills.resetClient();
    }

    private static void substitute(WorldSkills snapshot, WorldSkills previous) {
        snapshot.windowMineOpensMs = previous.windowMineOpensMs;
        snapshot.returnWiggle = previous.returnWiggle;
        snapshot.firstDigWaitSms = previous.firstDigWaitSms;
        WorldSkills.substitute(snapshot);
    }
}
