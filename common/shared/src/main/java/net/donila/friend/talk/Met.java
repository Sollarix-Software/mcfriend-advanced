package net.donila.friend.talk;

import net.minecraft.resources.ResourceLocation;

public final class Met extends Encounters<ResourceLocation> {
    @Override protected ResourceLocation parse(String key) { return ResourceLocation.tryParse(key); }
}
