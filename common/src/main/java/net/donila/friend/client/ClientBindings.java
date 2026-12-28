package net.donila.friend.client;

import net.donila.friend.platform.Network;
import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.skills.MineWindow;
import net.donila.friend.skills.SkillSync;
import net.donila.friend.skills.SkillSnapshot;
import net.donila.friend.task.CraftingTableShow;

import net.minecraft.client.Minecraft;

@ClientOnly
final class ClientBindings {
    private ClientBindings() {}

    static void bag() {
        Platform.get().client().registerMenuScreen(BoryaBag.TYPE, BoryaBagScreen::new);
    }

    static void mineView() {
        SkillSync.mineView(true);
    }

    static void snapshot(BiConsumer<Minecraft, CompoundTag> accept) {
        Platform.get().network().onClient(SkillSnapshot.TYPE, (payload, context) ->
            context.client().execute(() -> accept.accept(context.client(), payload.data())));
    }

    static void disconnect() {
        SkillSync.forgets();
    }

    static final boolean LOCAL_PRESENTATION = true;

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud((canvas, delta) -> draw.accept(canvas, delta.getGameTimeDeltaPartialTick(false)));
    }

    static void onMineWindow(Network.Handler<MineWindow> handler) {
        Platform.get().network().onClient(MineWindow.TYPE, handler);
    }

    static void onPlacedMarks(Network.Handler<PlacedMarks> handler) {
        Platform.get().network().onClient(PlacedMarks.TYPE, handler);
    }

    static void onBoryaBeds(Network.Handler<BoryaBeds> handler) {
        Platform.get().network().onClient(BoryaBeds.TYPE, handler);
    }

    static void onCraftingTableShow(Network.Handler<CraftingTableShow> handler) {
        Platform.get().network().onClient(CraftingTableShow.TYPE, handler);
    }

    static void onHomeZones(Network.Handler<HomeZones> handler) {
        Platform.get().network().onClient(HomeZones.TYPE, handler);
    }
}
