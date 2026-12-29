package net.donila.friend.client.wheel;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.resources.ResourceLocation;

@ClientOnly
final class WheelButtons {
    private static final ResourceLocation BUTTON = net.donila.friend.platform.ResourceIds.vanilla("widget/button");
    private static final ResourceLocation BUTTON_ABOVE = net.donila.friend.platform.ResourceIds.vanilla("widget/button_highlighted");
    private static final ResourceLocation BUTTON_CANNOT = net.donila.friend.platform.ResourceIds.vanilla("widget/button_disabled");

    private WheelButtons() {}

    static ResourceLocation sprite(boolean may, boolean aimed) {
        return !may ? BUTTON_CANNOT : (aimed ? BUTTON_ABOVE : BUTTON);
    }
}
