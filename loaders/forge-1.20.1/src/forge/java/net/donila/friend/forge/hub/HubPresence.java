package net.donila.friend.forge.hub;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WorldLoaded;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-thread view of the current level. TAB, shoulders and tracked companions share one lookup. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class HubPresence {
    static boolean publish = true, watch = true, showName = true, icons = true, miniatures = true;
    static final Set<String> disabled = new HashSet<>();
    private static PresenceClient client;
    private static ClientLevel world;
    private static Map<UUID, PlayerInfo> listed = Map.of();
    private static Function<UUID, PresenceClient.Look> snapshots;
    private static boolean modded, bound;
    private static BoryaEntity rendering;
    private static PresenceClient.Look renderLook;
    private static HubClient.Access rejected;

    private HubPresence() {}

    public static boolean enabled() { return HubBinding.ENABLED; }

    public static void gameSettings(Screen parent) {
        if (HubBinding.ENABLED) Minecraft.getInstance().setScreen(new HubGameScreen(parent));
    }

    public static PresenceClient.Status status() {
        return client == null ? PresenceClient.Status.OFF : client.status();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { disconnect(); }

    private static HubClient.Access renderingAccess;

    static void disconnect() {
        renderingAccess = null;
        if (client != null) client.disconnect();
        listed = Map.of();
        snapshots = null;
        rejected = null;
        world = null;
        rendering = null;
        renderLook = null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!HubBinding.ENABLED || event.phase != TickEvent.Phase.END) return;
        Minecraft game = Minecraft.getInstance();
        HubGameOptions.load();
        if (game.level != world && world != null) disconnect();
        var connection = game.getConnection();
        if (game.level == null || game.player == null || connection == null) {
            if (world != null) disconnect();
            return;
        }
        HubSession session = HubLinkScreen.session();
        var access = session.access();
        if (renderingAccess != null && renderingAccess != access) disconnect();
        renderingAccess = access;
        var server = game.getCurrentServer();
        if (access == null || session.renewing()) {
            if (world != null) disconnect();
            return;
        }

        // A local integrated server runs this build. No discovery endpoint is invented for solo play.
        var rows = connection.getListedOnlinePlayers();
        UUID self = game.player.getUUID();
        if (game.hasSingleplayerServer()) {
            update(game.level, true, true, rows, id -> self.equals(id) ? personal(session) : null);
            return;
        }
        String key = server == null ? null : HubGameOptions.serverKey(server.ip);
        if (key == null || disabled.contains(key)) {
            if (world != null) disconnect();
            return;
        }

        boolean installed = WorldLoaded.KIND.canSendToServer();
        if (client == null) client = new PresenceClient();
        var scopes = session.device() == null ? access.scopes() : session.device().scopes();
        boolean sharing = publish && scopes.contains("presence:publish");
        // A private wardrobe is still visible to its owner after offer.clear. Never reuse it for another row.
        update(game.level, installed, installed && HubBinding.supported(connection.getConnection()), rows,
                id -> !sharing && self.equals(id) ? personal(session) : client.look(id));
        if (!listed.containsKey(self)) {
            disconnect();
            return;
        }
        if (status() == PresenceClient.Status.EXPIRED && session.canRefresh()) {
            client.disconnect();
            session.expireAccess();
            return;
        }
        if (status() == PresenceClient.Status.DENIED && rejected != access && session.canRefresh()) {
            rejected = access;
            session.open();
        }
        var target = ServerAddress.parseString(server.ip);
        // Prioritize loaded characters before distant TAB entries when the subscription budget is full.
        Set<UUID> priority = new java.util.LinkedHashSet<>();
        for (Player player : game.level.players()) {
            if (listed.containsKey(player.getUUID())) priority.add(player.getUUID());
        }
        priority.addAll(listed.keySet());
        client.update(access, target.getHost(), target.getPort(), self, priority,
                sharing, watch && scopes.contains("presence:read"),
                showName, false);
    }

    static PresenceClient.Look personal(HubSession session) {
        var appearance = session.appearance();
        if (appearance == null) return null;
        var preset = appearance.active();
        if (preset == null) return new PresenceClient.Look(appearance.name(), "black", "orange", "left", "auto", true);
        if (preset.skin() == null || preset.scarf() == null || preset.earShape() == null || preset.moving() == null) {
            return null;
        }
        return new PresenceClient.Look(appearance.name(), preset.skin(), preset.scarf(), preset.shoulder(),
                preset.earShape(), preset.moving());
    }

    static void update(ClientLevel level, boolean hasMod, boolean bindingSupported,
                       Collection<PlayerInfo> rows, Function<UUID, PresenceClient.Look> lookup) {
        Map<UUID, PlayerInfo> next = new LinkedHashMap<>();
        Set<UUID> ambiguous = new HashSet<>();
        Map<String, UUID> names = new LinkedHashMap<>();
        for (PlayerInfo row : rows) {
            var profile = row.getProfile();
            UUID id = profile.getId();
            if (id == null || profile.getName() == null || profile.getName().isBlank()) continue;
            if (next.put(id, row) != null) ambiguous.add(id);
            UUID other = names.put(profile.getName().toLowerCase(Locale.ROOT), id);
            if (other != null) {
                ambiguous.add(other);
                ambiguous.add(id);
            }
        }
        next.entrySet().removeIf(entry -> ambiguous.contains(entry.getKey()) || !visible(level, entry.getValue()));
        if (client != null) {
            Player local = Minecraft.getInstance().player;
            if (local != null && listed.containsKey(local.getUUID())
                    && listed.get(local.getUUID()) != next.get(local.getUUID())) client.disconnect();
            listed.forEach((id, previous) -> {
                if (previous != next.get(id)) client.remove(id);
            });
        }
        world = level;
        modded = hasMod;
        bound = bindingSupported;
        listed = next;
        snapshots = lookup;
    }

    private static boolean visible(ClientLevel level, PlayerInfo row) {
        var profile = row.getProfile();
        if (row.getGameMode() == GameType.SPECTATOR || profile.getProperties().containsKey("NPC")) return false;
        if (row.getTabListDisplayName() != null
                && !row.getTabListDisplayName().getString().equals(profile.getName())) return false;
        Player loaded = level.getPlayerByUUID(profile.getId());
        return loaded == null || (!loaded.isInvisible() && !loaded.isSpectator() && loaded.isAlive()
                && loaded.getGameProfile().getName().equals(profile.getName()));
    }

    private static PresenceClient.Look lookup(UUID id) {
        if (!HubBinding.ENABLED || world == null || world != Minecraft.getInstance().level || snapshots == null) return null;
        PlayerInfo row = listed.get(id);
        if (row == null || !visible(world, row)) return null;
        if (!watch && world.getPlayerByUUID(id) != Minecraft.getInstance().player) return null;
        return snapshots.apply(id);
    }

    public static PresenceClient.Look tab(PlayerInfo info) {
        if (!icons || listed.get(info.getProfile().getId()) != info) return null;
        return lookup(info.getProfile().getId());
    }

    public static PresenceClient.Look shoulder(AbstractClientPlayer player) {
        if (modded || !miniatures || player.level() != world || player.isInvisible() || player.isSpectator()
                || player.isSleeping() || player.isFallFlying() || player.isVisuallySwimming()
                || world.getPlayerByUUID(player.getUUID()) != player) return null;
        PresenceClient.Look look = lookup(player.getUUID());
        if (look == null) return null;
        boolean left = "left".equals(look.shoulder());
        if (!left && !"right".equals(look.shoulder())) return null;
        return (left ? player.getShoulderEntityLeft() : player.getShoulderEntityRight()).isEmpty() ? look : null;
    }

    public static PresenceClient.Look companion(BoryaEntity entity) {
        if (!modded || !bound || entity.level() != world || !entity.isAlive() || entity.isInvisible()
                || world.getEntity(entity.getId()) != entity) return null;
        return entity.ownerId().map(HubPresence::lookup).orElse(null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof BoryaEntity borya) {
            rendering = borya;
            renderLook = companion(borya);
        }
    }

    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (event.getEntity() == rendering) {
            rendering = null;
            renderLook = null;
        }
    }

    public static PresenceClient.Look rendered(BoryaEntity entity) {
        return rendering == entity ? renderLook : null;
    }

    @SubscribeEvent
    public static void label(RenderNameTagEvent event) {
        if (event.getEntity() instanceof BoryaEntity borya) {
            var look = rendered(borya);
            if (look != null && !look.name().isBlank()) event.setContent(Component.literal(look.name()));
        }
    }
}
