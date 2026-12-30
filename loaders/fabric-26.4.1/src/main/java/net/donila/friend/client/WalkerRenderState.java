package net.donila.friend.client;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Values copied during extraction. The model never retains a live companion. */
public class WalkerRenderState extends AvatarRenderState {
    java.util.List<net.minecraft.util.FormattedCharSequence> speech = java.util.List.of();
    float tailBlend;
    float spin;
    int coat = WalkerAppearance.NO_COAT;
    int baseSkin;
    int earStyle, earExpression;
    boolean previewEars;
    boolean showOffhand;
    BoryaGesture gesture;
    float gestureStart;

    WalkerRenderState() {
        showHat = showJacket = showLeftSleeve = showRightSleeve = showLeftPants = showRightPants = true;
    }
}
