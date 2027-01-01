package net.donila.friend.forge.hub;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.NativeImage;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CompanionMode;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.settings.Onboarding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Exercise the real TAB overlay and entity renderers with deterministic session inputs in an isolated world. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class PresenceRendering {
    private static final UUID ID = UUID.fromString("1dbbd3ca-ffd0-3463-a3aa-e67a55b21379");
    private static final String[] FRAMES = {
        "left-blue", "left-red", "right-red", "hidden", "legacy", "companion-blue", "companion-red"
    };
    private static long started;
    private static int frame;
    private static int preparedFrame = -1;
    private static int rendered;
    private static RemotePlayer remote;
    private static PlayerInfo row;
    private static BoryaEntity companion;
    private static int[] previous;

    static void start(Minecraft game) {
        started = System.nanoTime();
        Onboarding.markDone();
        var settings = new LevelSettings("Presence", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                true, new GameRules(), WorldDataConfiguration.DEFAULT);
        ((CompanionMode) (Object) settings).mcfriend$choose(CompanionMode.Choice.PERSONAL);
        game.createWorldOpenFlows().createFreshLevel("ci-presence", settings,
                new WorldOptions(20270101L, false, false), WorldPresets::createNormalWorldDimensions);
    }

    private static void prepare(Minecraft game) {
        // Decode the listed player as the real packet handler does. The offline UUID is supplied by the fixture.
        var data = new FriendlyByteBuf(Unpooled.buffer());
        try {
            data.writeEnumSet(EnumSet.of(Action.ADD_PLAYER, Action.UPDATE_GAME_MODE, Action.UPDATE_LISTED), Action.class);
            data.writeVarInt(1);
            data.writeUUID(ID);
            data.writeUtf("Lena");
            data.writeVarInt(0);
            data.writeVarInt(GameType.SURVIVAL.getId());
            data.writeBoolean(true);
            game.getConnection().handlePlayerInfoUpdate(new ClientboundPlayerInfoUpdatePacket(data));
        } finally {
            data.release();
        }
        row = game.getConnection().getPlayerInfo(ID);
        require(row != null, "missing player info");
        remote = new RemotePlayer(game.level, new GameProfile(ID, "Lena"));
        remote.setNoGravity(true);
        remote.moveTo(game.player.getX(), game.player.getY() + 10, game.player.getZ(), 0, 0);
        game.level.addPlayer(-801, remote);
        companion = ModEntities.BORYA.create(game.level);
        require(companion != null, "missing companion");
        companion.setOwnerId(ID);
        companion.setNoGravity(true);
        companion.moveTo(remote.getX() + 2, remote.getY(), remote.getZ(), 0, 0);
        game.level.putNonPlayerEntity(-802, companion);
        var local = game.getConnection().getPlayerInfo(game.player.getUUID());
        var own = new PresenceClient.Look("Local", "black", "orange", "left", "auto", false);
        boolean previousWatch = HubPresence.watch;
        try {
            HubPresence.watch = false;
            HubPresence.update(game.level, false, false, game.getConnection().getListedOnlinePlayers(), id -> own);
            require(local != null && HubPresence.tab(local) == own && HubPresence.shoulder(game.player) == own,
                    "disabling other players hid the local companion");
            require(HubPresence.tab(row) == null && HubPresence.shoulder(remote) == null, "other players still visible");
        } finally {
            HubPresence.watch = previousWatch;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(TickEvent.ClientTickEvent event) {
        if (started == 0 || event.phase != TickEvent.Phase.END) return;
        var game = Minecraft.getInstance();
        try {
            require(System.nanoTime() - started < 210_000_000_000L, "loading or rendering timeout");
            if (game.level == null || game.player == null || game.screen != null || game.getOverlay() != null) return;
            if (frame == FRAMES.length) {
                if (!CloudGameChecks.world(game)) return;
                System.out.println("CI_HUB_CLOUD_WORLD_OK");
                System.out.println("CI_HUB_PRESENCE_OK");
                started = 0;
                game.stop();
                return;
            }
            if (remote == null) prepare(game);
            boolean installed = frame >= 4, supportsBinding = frame >= 5, hidden = frame == 3;
            var look = new PresenceClient.Look("Mica", "ginger", frame == 0 || frame == 5 ? "blue" : "red",
                    frame == 2 ? "right" : "left", "tufted", false);
            HubPresence.update(game.level, installed, supportsBinding, game.getConnection().getListedOnlinePlayers(),
                    id -> ID.equals(id) && !hidden ? look : null);
            preparedFrame = frame;
            require((HubPresence.shoulder(remote) != null) == (!hidden && !installed), "wrong shoulder visibility");
            require((HubPresence.companion(companion) != null) == supportsBinding, "wrong companion binding");
            var tabName = game.gui.getTabList().getNameForDisplay(row).getString();
            require(tabName.contains("\ue001") == !hidden && tabName.contains("Lena"), "wrong TAB icon");
            if (rendered < 5) return;
            int[] current = capture(game);
            if (frame == 1 || frame == 2 || frame == 3 || frame == 6) {
                int changed = 0;
                int scarf = 0;
                for (int i = 0; i < current.length; i++) {
                    // NativeImage pixels are ABGR. Check the scarf itself, independent of idle animation.
                    if ((previous[i] >> 16 & 255) > (previous[i] & 255) + 35
                            && (current[i] & 255) > (current[i] >> 16 & 255) + 35) scarf++;
                    if (Math.abs((previous[i] & 255) - (current[i] & 255)) > 35
                            || Math.abs((previous[i] >> 16 & 255) - (current[i] >> 16 & 255)) > 35) changed++;
                }
                System.out.println("CI_HUB_FRAME " + FRAMES[frame] + " changed=" + changed);
                require(changed > 12, "unchanged model");
                if (frame == 1 || frame == 6) require(scarf > 12, "scarf did not change from blue to red");
            }
            previous = current;
            rendered = 0;
            if (++frame == FRAMES.length) {
                HubPresence.disconnect();
                require(HubPresence.tab(row) == null && HubPresence.companion(companion) == null, "stale after logout");
                preparedFrame = -1;
                HubLinkScreen.session().start();
            }
        } catch (Throwable failure) {
            System.err.println("CI_HUB_PRESENCE_FAILED frame=" + frame);
            failure.printStackTrace();
            started = 0;
            game.stop();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void name(RenderNameTagEvent event) {
        if (started != 0 && (event.getEntity() == remote || event.getEntity() == companion)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void display(RenderGuiEvent.Post event) {
        if (started == 0 || remote == null || preparedFrame != frame) return;
        var game = Minecraft.getInstance();
        if (game.screen != null || game.level == null) return;
        var g = event.getGuiGraphics();
        int width = g.guiWidth(), height = g.guiHeight();
        g.flush();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        g.fill(0, 0, width, height, 0xff1d262c);
        game.gui.getTabList().render(g, width, game.level.getScoreboard(), null);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, width / 2, height - 15, frame >= 4 ? 88 : 100, 0, 0,
                frame >= 4 ? companion : remote);
        rendered++;
    }

    private static int[] capture(Minecraft game) throws Exception {
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(Path.of("ci-hub", FRAMES[frame] + ".png"));
            int w = image.getWidth() / 2, h = image.getHeight() * 3 / 4;
            int[] pixels = new int[w * h];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = image.getPixelRGBA(w / 2 + i % w, image.getHeight() - h + i / w);
            }
            return pixels;
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new IllegalStateException(message);
    }
}
