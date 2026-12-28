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
import net.donila.friend.task.CraftingTableShow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

@ClientOnly
final class ClientBindings {
    private ClientBindings() {}

    static void bag() {
        MenuScreens.register(BoryaBag.TYPE, BoryaBagScreen::new);
    }

    static void mineView() {
        SkillSync.notice(SkillSync.MINE_BACK_IN_GAME);
    }

    static void snapshot(BiConsumer<Minecraft, CompoundTag> accept) {
        SkillSync.registerClient();
    }

    static void disconnect() {
        // SkillSync.registerClient installs the corresponding reset hook.
    }

    static final boolean LOCAL_PRESENTATION = false;

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud(canvas -> draw.accept(canvas, Minecraft.getInstance().getFrameTime()));
    }

    static void onMineWindow(Network.Handler<MineWindow> handler) {
        Platform.get().network().onClient(MineWindow.class, handler);
    }

    static void onPlacedMarks(Network.Handler<PlacedMarks> handler) {
        Platform.get().network().onClient(PlacedMarks.class, handler);
    }

    static void onBoryaBeds(Network.Handler<BoryaBeds> handler) {
        Platform.get().network().onClient(BoryaBeds.class, handler);
    }

    static void onCraftingTableShow(Network.Handler<CraftingTableShow> handler) {
        Platform.get().network().onClient(CraftingTableShow.class, handler);
    }

    static void onHomeZones(Network.Handler<HomeZones> handler) {
        Platform.get().network().onClient(HomeZones.class, handler);
    }
}
