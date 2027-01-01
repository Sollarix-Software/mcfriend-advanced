package net.donila.friend.client;

import java.util.List;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.EarStyle;
import net.donila.friend.forge.hub.HubClient;
import net.donila.friend.forge.hub.PresenceClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Forge-only, read-only view over the same baked model as local personalization. */
public final class HubWardrobePreview {
    private static final List<String> SHAPES = List.of(
            "none", "auto", "classic", "small", "large", "folded", "tufted", "fluffy", "bent", "notched");
    private final WardrobePreview model = new WardrobePreview();

    public record Look(int skin, int scarf, int ears, List<Component> labels) {}

    public static int ears(PresenceClient.Look look) {
        return EarStyle.encode(SHAPES.indexOf(look.earShape()), look.moving());
    }

    public static Look describe(HubClient.Appearance appearance) {
        HubClient.Preset preset = appearance.active();
        boolean standard = preset == null;
        BoryaSkins.Skin coat = BoryaSkins.byKey(standard ? "black" : preset.skin());
        String color = standard ? "orange" : preset.scarf();
        int scarf = CompanionLooks.scarfIndex(color);
        int shape = standard ? EarStyle.AUTO : preset.earShape() == null ? -1 : SHAPES.indexOf(preset.earShape());
        Boolean motion = standard ? Boolean.TRUE : preset.moving();
        Component name = appearance.name().isBlank() ? Component.translatable("entity.mcfriend.borya")
                : label(appearance.name());
        Component title = standard ? Component.translatable("mcfriend.hub.standard") : label(preset.title());
        if ((!standard && !coat.key().equals(preset.skin())) || (scarf < 0 && !"none".equals(color))
                || shape < 0 || motion == null) {
            return new Look(-1, -1, 0, List.of(name, title, Component.translatable("mcfriend.hub.incomplete")));
        }
        Component scarfName = Component.translatable(scarf < 0 ? "mcfriend.ears.no_scarf" : "color.minecraft." + color);
        return new Look(coat.id(), scarf, EarStyle.encode(shape, motion), List.of(name, title,
                Component.translatable("mcfriend.hub.skin", coat.name()),
                Component.translatable("mcfriend.ears.scarf", scarfName),
                Component.translatable("mcfriend.ears.shape", Component.translatable("mcfriend.ears." + shape)),
                Component.translatable(motion ? "mcfriend.ears.moving" : "mcfriend.ears.still")));
    }

    private static Component label(String value) {
        return Component.literal(value.replaceAll("[\\p{Cc}\\p{Cf}§]", ""));
    }

    public void draw(GuiGraphics graphics, Font font, Look look, int x, int y, int mouseX, int mouseY) {
        if (look.skin() >= 0) {
            graphics.fill(x - 141, y - 54, x - 39, y + 44, 0xFF2D3844);
            model.draw(graphics, x - 141, y - 54, 102, 98, look.skin(), look.scarf(),
                    -12, mouseX, mouseY, look.ears(), EarStyle.IDLE, true);
        }
        int left = look.skin() >= 0 ? x - 26 : x - 135;
        int line = y - 49;
        int index = 0;
        for (Component label : look.labels()) {
            String text = label.getString();
            int available = x + 140 - left;
            if (font.width(text) > available) text = font.plainSubstrByWidth(text, available - 10) + "…";
            graphics.drawString(font, text, left, line, index == 0 ? 0xFFCF88 : index == 1 ? 0xFFFFFF : 0xDDEAFF);
            line += index++ == 1 ? 19 : 14;
        }
    }
}
