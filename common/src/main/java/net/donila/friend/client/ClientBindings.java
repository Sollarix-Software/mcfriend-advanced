package net.donila.friend.client;

import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.skills.SkillSync;
import net.donila.friend.skills.SkillSnapshot;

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
        SkillSnapshot.KIND.onClient((payload, context) ->
            context.client().execute(() -> accept.accept(context.client(), payload.data())));
    }

    static void disconnect() {
        SkillSync.forgets();
    }

    static final boolean LOCAL_PRESENTATION = true;

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud((canvas, delta) -> draw.accept(canvas, delta.getGameTimeDeltaPartialTick(false)));
    }

}
