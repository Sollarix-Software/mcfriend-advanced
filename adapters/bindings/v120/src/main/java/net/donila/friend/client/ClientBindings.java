package net.donila.friend.client;

import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.skills.SkillSync;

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

}
