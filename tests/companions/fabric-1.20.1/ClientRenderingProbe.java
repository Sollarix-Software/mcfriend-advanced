package net.donila.friend.client;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.client.mixin.PlayerInfoTextures;
import net.donila.friend.client.skills.LockFragment;
import net.donila.friend.entity.CompanionLooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;

/** Check the native drawing contract without opening a window or creating an OpenGL context. */
public final class ClientRenderingProbe {
    private ClientRenderingProbe() {}

    public static void verify() {
        net.donila.friend.client.okno.CameraPoolProbe.verify();
        net.donila.friend.client.skills.SkillSliceProbe.verify();
        checkPortrait();
        if (CompanionLooks.tintArgb(0x802060ff, 0xffffff) != 0x802060ff
                || CompanionLooks.tintArgb(0x80ffffff, 0x00ff80) != 0x803fff9f
                || CompanionLooks.tint(0.0F) != 0.25F || CompanionLooks.tint(1.0F) != 1.0F) {
            throw new AssertionError("coat tint or alpha");
        }
        if (WalkerAppearance.dye(-1) != null || WalkerAppearance.dye(16) != null
                || WalkerAppearance.dye(0) == null || WalkerAppearance.dye(15) == null
                || WalkerAppearance.tailBlend(0.5F) != 0.5F) {
            throw new AssertionError("walker coat bounds or tail motion");
        }
        if (ModSettingsScreen.optionsWidth(480) != 150 || ModSettingsScreen.optionsWidth(240) != 112
                || ModSettingsScreen.OPTIONS_GAP != 8 || ModSettingsScreen.optionsWidth(0) < 1) {
            throw new AssertionError("settings button width");
        }
        Button done = Button.builder(CommonComponents.GUI_DONE, ignored -> {}).width(200).build();
        Button settings = ModSettingsScreen.optionsButton(null, 240, done).build();
        if (done.getWidth() != 112 || settings.getWidth() != done.getWidth()) {
            throw new AssertionError("options footer widths");
        }
        try {
            ResourceLocation id = new ResourceLocation("mcfriend", "probe");
            TabEntry entry = new TabEntry();
            TabTexture.set(entry, id);
            if (!entry.pending || !id.equals(entry.textures.get(Type.SKIN)) || entry.textures.size() != 1) {
                throw new AssertionError("incorrect tab skin");
            }
            checkSprites(id);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void checkPortrait() {
        PortraitFrame frame = new PortraitFrame(3, 10, 74, 91);
        if (frame.centerX() != 38 || frame.centerY() != 50) throw new AssertionError("portrait center");
        class Clip extends GuiGraphics {
            int depth = 1;
            Clip() { super(null, null); }
            @Override public void enableScissor(int left, int top, int right, int bottom) {
                if (left != 3 || top != 10 || right != 74 || bottom != 91) throw new AssertionError("portrait bounds");
                depth++;
            }
            @Override public void disableScissor() { depth--; }
        }
        Clip canvas = new Clip();
        PortraitRenderer.clipped(canvas, frame, () -> {
            if (canvas.depth != 2) throw new AssertionError("missing portrait clip");
        });
        RuntimeException failure = new IllegalStateException();
        try {
            PortraitRenderer.clipped(canvas, frame, () -> { throw failure; });
            throw new AssertionError("render failure swallowed");
        } catch (RuntimeException expected) {
            if (expected != failure) throw expected;
        }
        if (canvas.depth != 1) throw new AssertionError("outer clip lost");
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    @SuppressWarnings("unchecked")
    private static void checkSprites(ResourceLocation id) throws ReflectiveOperationException {
        var listening = field(Sprites.class, "listening");
        boolean wasListening = listening.getBoolean(null);
        var failed = field(Blur.class, "didNotWork");
        var textures = (Map<ResourceLocation, ResourceLocation>)field(Sprites.class, "TEXTURES").get(null);
        var sizes = (Map<ResourceLocation, int[]>)field(Sprites.class, "SIZES").get(null);
        try {
            listening.setBoolean(null, true);
            textures.put(id, id);
            sizes.put(id, new int[]{10, 14});
            var render = Class.forName("net.donila.friend.client.skills.SkillGraphics").getDeclaredMethod(
                "shard", GuiGraphics.class, ResourceLocation.class, LockFragment.class, int.class);
            render.setAccessible(true);
            Draw capture = new Draw();
            render.invoke(null, capture, id, new LockFragment(8, 12), -1);
            if (!capture.called) throw new AssertionError("missing lock fragment");

            // With no texture entry or game instance a second lookup would fail.
            textures.remove(id);
            sizes.put(id, null);
            if (Sprites.size(id) != null || textures.containsKey(id)) {
                throw new AssertionError("missing sprite must stay cached until reload");
            }
            textures.put(id, id);
            failed.setBoolean(null, true);
            Sprites.reset();
            if (textures.containsKey(id) || sizes.containsKey(id) || failed.getBoolean(null)) {
                throw new AssertionError("stale sprite or disabled blur after pack reload");
            }
        } finally {
            listening.setBoolean(null, wasListening);
            Sprites.reset();
        }
    }

    private static final class Draw extends GuiGraphics {
        boolean called;
        Draw() { super(null, null); }

        @Override public void blit(ResourceLocation id, int x, int y, int w, int h, float u, float v,
                                   int sourceW, int sourceH, int width, int height) {
            if (x != 0 || y != 0 || u != 8 || v != 12 || w != 2 || h != 2
                    || sourceW != 2 || sourceH != 2 || width != 10 || height != 14) {
                throw new AssertionError("lock UVs and destination must remain independent");
            }
            called = true;
        }
    }

    private static final class TabEntry extends PlayerInfo implements PlayerInfoTextures {
        final Map<Type, ResourceLocation> textures = new EnumMap<>(Type.class);
        boolean pending;
        TabEntry() { super(new GameProfile(UUID.randomUUID(), "Probe"), false); }
        public Map<Type, ResourceLocation> mcfriend$textures() { return textures; }
        public void mcfriend$setPendingTextures(boolean value) { pending = value; }
    }
}
