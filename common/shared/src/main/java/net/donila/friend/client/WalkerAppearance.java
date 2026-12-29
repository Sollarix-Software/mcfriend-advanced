package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/** Model choices shared by the live renderer and the extracted render state. */
@ClientOnly
final class WalkerAppearance {
    static final boolean SLIM = true;
    static final float SHADOW_RADIUS = 0.5F;
    static final int NO_COAT = -1;

    private WalkerAppearance() {}

    static DyeColor dye(int coat) {
        return CompanionLooks.coat(coat) >= 0 ? DyeColor.byId(coat) : null;
    }

    static float tailBlend(float tuck) {
        return tuck * tuck * (3.0F - 2.0F * tuck);
    }

    static boolean showOffhand(ItemStack item, boolean flower, boolean showing) {
        return showing || flower || item.is(ItemTags.FISHES) || item.is(ItemTags.SWORDS) || item.is(ItemTags.AXES);
    }
}
