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
import net.donila.friend.talk.PrivateSpeech;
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
import net.donila.friend.task.CraftingTableShow;
import net.donila.friend.wheel.WheelShow;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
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
        FriendModules.clientStarted();
        Platform.get().client().registerEntityRenderer(ModEntities.FRIEND, FriendRenderer::new);
        Platform.get().client().registerEntityRenderer(ModEntities.WALKER, WalkerRenderer::new);
        Platform.get().client().registerEntityRenderer(ModEntities.BORYA, BoryaRenderer::new);
        MenuScreens.register(BoryaBag.TYPE, BoryaBagScreen::new);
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
        Platform.get().client().playJoin((handler, client) -> ModSettingsScreen.joined());
        Platform.get().client().tickEnd(ModSettingsScreen::openIfNeeded);
        WheelScreen.key = openWheel;
        ClientCheck.register();
        openMark = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.mark", Type.KEYSYM, 66, "category.mcfriend"));
        BoryaWindowClient.register();
        net.donila.friend.skills.HomeSkillNetwork.registerClient();
        SkillSync.registerClient();
        net.donila.friend.skills.FriendshipNetwork.registerClient();
        Platform.get().network().onClient(MineWindow.class, (payload, context) -> context.client().execute(() -> SkillsScreen.mineAtOnceNow = true));
        Platform.get().network().onClient(WheelShow.class, (payload, context) -> context.client().execute(() -> {
            if (context.client().screen == null) {
                context.client().setScreen(new WheelScreen(payload));
            }
        }));
        Platform.get().network().onClient(PathReport.class, (payload, context) -> PathDebugRenderer.accept(payload));
        Platform.get().network().onClient(RouteReport.class, (payload, context) -> RouteDebugRenderer.accept(payload));
        Platform.get().network().onClient(ChiselMode.class, (payload, context) -> context.client().execute(() -> ChiselRenderer.showing(payload.on())));
        CompanionProfile.register();
        Platform.get().network().onClient(PrivateSpeech.class, (payload, context) -> context.execute(() -> {
            if (context.client().level == null) return;
            Object target = context.client().level.getEntity(payload.entityId());
            if (target instanceof net.donila.friend.entity.BoryaEntity) {
                net.donila.friend.entity.BoryaEntity borya = (net.donila.friend.entity.BoryaEntity)target;
                if (borya.ownerId().isPresent() && borya.allowsControl(context.client().player)) {
                    borya.bubble().acceptPrivateSpeech(payload.speech());
                }
            }
        }));
        Platform.get().network().onClient(CarrySpeech.class, (payload, context) -> context.client().execute(() -> BubbleHud.showCarrySpeech(payload)));
        Platform.get().network().onClient(ChatReply.class, (payload, context) -> context.client().execute(() -> BubbleHud.showChatReply(payload)));
        Platform.get().network().onClient(
            TraceMode.class, (payload, context) -> context.client().execute(() -> Tracer.set(context.client(), payload.on()))
        );
        Platform.get().network().onClient(BoxReport.class, (payload, context) -> context.client().execute(() -> BoxRenderer.accept(payload)));
        Platform.get().network().onClient(PlacedMarks.class, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
        Platform.get().network().onClient(BoryaBeds.class, (payload, context) -> context.client().execute(() -> BedPawRenderer.accept(payload)));
        Platform.get().network().onClient(
            CraftingTableShow.class, (payload, context) -> context.client().execute(() -> CraftingTableGhost.show(payload.on(), payload.furnace()))
        );
        Platform.get().network().onClient(HomeZones.class, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
        GlowSettings.load();
        Platform.get().network().onClient(TrackPayload.class, (payload, context) -> context.client().execute(() -> {
            PointerHud.accept(payload, context.client().level);
        }));
        Platform.get().network().onClient(HoldKeys.class, (payload, context) -> {
            Minecraft client = Minecraft.getInstance();
            client.options.keyUp.setDown(payload.forward());
            client.options.keySprint.setDown(payload.sprint());
            client.options.keyJump.setDown(payload.jump());
            if (client.player != null) {
                client.player.setSprinting(payload.sprint());
            }
        });
        Platform.get().client().playDisconnect((handler, client) -> {
            ClientKeys.disconnect();
            client.options.keyUp.setDown(false);
            client.options.keySprint.setDown(false);
            client.options.keyJump.setDown(false);
        });
        Platform.get().client().tickEnd(ClientLanguage::tick);
        Platform.get().client().tickEnd(BoryaTabIcon::tick);
        Platform.get().client().tickEnd(Bubbles::listen);
        Platform.get().client().tickEnd(ClientWorldLoaded::tick);
        // 1.20.1 hands the HUD hook no DeltaTracker: the partial tick comes from the game itself.
        Platform.get().client().hud(canvas -> {
            BubbleHud.draw(canvas);
            PointerHud.render(canvas, Minecraft.getInstance().getFrameTime());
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
        void returned() { SkillSync.notice(SkillSync.MINE_BACK_IN_GAME); }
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
