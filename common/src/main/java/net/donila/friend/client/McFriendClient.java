package net.donila.friend.client;

import net.donila.friend.module.FriendModules;
import net.donila.friend.module.recovery.RecoveryHud;
import net.donila.friend.module.recovery.RecoveryNetwork;
import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.donila.friend.platform.Platform;
import net.donila.friend.client.glow.PointerHud;
import net.donila.friend.client.okno.BoryaWindowClient;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.talk.CarrySpeech;
import net.donila.friend.talk.ChatReply;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Peepers;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.glow.TrackPayload;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.skills.MineWindow;
import net.donila.friend.skills.SkillSync;
import net.donila.friend.skills.SkillSnapshot;
import net.donila.friend.task.CraftingTableShow;
import net.donila.friend.wheel.WheelShow;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;

@ClientOnly
public class McFriendClient {
    static KeyMapping toggleEyes;
    static KeyMapping togglePaths;
    static KeyMapping toggleRoute;
    static KeyMapping togglePlaced;
    static KeyMapping openSkills;
    static KeyMapping openWheel;
    static KeyMapping openMark;

    public static void init() {
        RecoveryNetwork.registerClient();
        CompanionProfile.register();
        FriendModules.clientStarted();
        Platform.get().client().registerEntityRenderer(ModEntities.FRIEND, FriendRenderer::new);
        Platform.get().client().registerEntityRenderer(ModEntities.WALKER, WalkerRenderer::new);
        Platform.get().client().registerEntityRenderer(ModEntities.BORYA, BoryaRenderer::new);
        Platform.get().client().registerMenuScreen(BoryaBag.TYPE, BoryaBagScreen::new);
        Platform.get().client().registerEntityRenderer(Peepers.PEEPER, PeeperRenderer::new);
        if (Platform.get().isDevelopment()) {
            toggleEyes = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.toggle_eyes", Type.KEYSYM, 295, "category.mcfriend"));
            togglePaths = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.toggle_paths", Type.KEYSYM, 296, "category.mcfriend"));
            toggleRoute = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.toggle_route", Type.KEYSYM, 297, "category.mcfriend"));
        }
        togglePlaced = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.toggle_placed", Type.KEYSYM, 298, "category.mcfriend"));

        openSkills = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.skills", Type.KEYSYM, 75, "category.mcfriend"));
        SkillsScreen.key = openSkills;
        openWheel = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.wheel", Type.KEYSYM, 82, "category.mcfriend"));
        BubbleHud.loadSettings();
        WheelScreen.key = openWheel;
        ClientCheck.register();
        openMark = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.mark", Type.KEYSYM, 66, "category.mcfriend"));
        BoryaWindowClient.register();
        net.donila.friend.skills.HomeSkillNetwork.registerClient();
        net.donila.friend.skills.FriendshipNetwork.registerClient();
        Platform.get().network().onClient(MineWindow.TYPE, (payload, context) -> context.client().execute(() -> SkillsScreen.mineAtOnceNow = true));
        WheelShow.KIND.onClient((payload, context) -> context.client().execute(() -> {
            if (context.client().screen == null) {
                context.client().setScreen(new WheelScreen(payload));
            }
        }));
        PathReport.KIND.onClient((payload, context) -> PathDebugRenderer.accept(payload));
        RouteReport.KIND.onClient((payload, context) -> RouteDebugRenderer.accept(payload));
        ChiselMode.KIND.onClient((payload, context) -> context.client().execute(() -> ChiselRenderer.showing(payload.on())));
        net.donila.friend.talk.PrivateSpeech.KIND.onClient((payload, context) ->
            context.execute(() -> {
                var client = context.client();
                if (client.level != null && client.level.getEntity(payload.entityId()) instanceof net.donila.friend.entity.BoryaEntity borya
                        && borya.isOwnedBy(client.player)) {
                    borya.bubble().acceptPrivateSpeech(payload.speech());
                }
            }));
        CarrySpeech.KIND.onClient((payload, context) -> context.client().execute(() -> BubbleHud.showCarrySpeech(payload)));
        ChatReply.KIND.onClient((payload, context) -> context.client().execute(() -> BubbleHud.showChatReply(payload)));
        TraceMode.KIND.onClient((payload, context) -> context.client().execute(() -> Tracer.set(context.client(), payload.on()))
        );
        BoxReport.KIND.onClient((payload, context) -> context.client().execute(() -> BoxRenderer.accept(payload)));
        Platform.get().network().onClient(PlacedMarks.TYPE, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
        Platform.get().network().onClient(BoryaBeds.TYPE, (payload, context) -> context.client().execute(() -> BedPawRenderer.accept(payload)));
        Platform.get().network().onClient(
            CraftingTableShow.TYPE, (payload, context) -> context.client().execute(() -> CraftingTableGhost.show(payload.on(), payload.furnace()))
        );
        Platform.get().network().onClient(HomeZones.TYPE, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
        GlowSettings.load();
        Platform.get().client().playJoin((handler, client) -> ModSettingsScreen.joined());
        Platform.get().client().tickEnd(ModSettingsScreen::openIfNeeded);
        TrackPayload.KIND.onClient((payload, context) -> context.client().execute(() -> {
            PointerHud.accept(payload, context.client().level);
        }));
        HoldKeys.KIND.onClient((payload, context) -> {
            Minecraft client = Minecraft.getInstance();
            client.options.keyUp.setDown(payload.forward());
            client.options.keySprint.setDown(payload.sprint());
            client.options.keyJump.setDown(payload.jump());
            if (client.player != null) {
                client.player.setSprinting(payload.sprint());
            }
        });
        Platform.get().network().onClient(SkillSnapshot.TYPE, (payload, context) -> context.client().execute(() -> {
            if (context.client().getConnection() != null) {
                ModSettingsScreen.companionMode(payload.data().getBoolean("PersonalCompanions"));
                SkillSync.accepted2(payload.data(), context.client().getConnection().registryAccess());
            }
        }));
        Platform.get().client().playDisconnect((handler, client) -> {
            ClientKeys.disconnect();
            SkillSync.forgets();
            client.options.keyUp.setDown(false);
            client.options.keySprint.setDown(false);
            client.options.keyJump.setDown(false);
        });
        Platform.get().client().tickEnd(ClientLanguage::tick);
        Platform.get().client().tickEnd(client -> {
            if (client.player != null && client.player.tickCount % 40 == 0) SkillSync.savePresentation();
        });
        Platform.get().client().tickEnd(BoryaTabIcon::tick);
        Platform.get().client().tickEnd(Bubbles::listen);
        Platform.get().client().tickEnd(ClientWorldLoaded::tick);
        Platform.get().client().hud((canvas, share2) -> {
            BubbleHud.draw(canvas);
            PointerHud.render(canvas, share2.getGameTimeDeltaPartialTick(false));
            RecoveryHud.render(canvas);
        });
        Platform.get().client().tickEnd(client -> ClientKeys.tick(new Keys(client)));
        Platform.get().client().afterEntities(FrameMeter::frame);
        Platform.get().client().afterEntities(ChiselRenderer::render);
        Platform.get().client().afterEntities(EyesDebugRenderer::render);
        Platform.get().client().afterEntities(PathDebugRenderer::render);
        Platform.get().client().afterEntities(BoxRenderer::render);
        Platform.get().client().afterEntities(RouteDebugRenderer::render);
        Platform.get().client().afterEntities(PlacedRenderer::render);
        Platform.get().client().afterEntities(BedPawRenderer::render);
        Platform.get().client().afterEntities(CraftingTableGhost::render);
    }

    static final class Keys {
        final Minecraft client;

        Keys(Minecraft client) { this.client = client; }
        boolean pressed(KeyMapping key) { return key != null && key.consumeClick(); }
        boolean legacyZones() { return false; }
        Object screen() { return client.screen; }
        void skills() { client.setScreen(new SkillsScreen()); }
        void returned() { SkillSync.mineView(true); }
        void message(String text) {
            client.player.displayClientMessage(Component.literal(text), true);
        }

        long look() {
            return client.hitResult instanceof BlockHitResult block
                && block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                ? block.getBlockPos().asLong() : Long.MIN_VALUE;
        }
    }
}
