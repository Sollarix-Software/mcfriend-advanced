package net.donila.friend.client;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.donila.friend.client.mixin.PlayerInfoTextures;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;

@ClientOnly
final class TabTexture {
    private TabTexture() {}

    static void set(PlayerInfo info, ResourceLocation texture) throws ReflectiveOperationException {
        if (!(info instanceof PlayerInfoTextures access)) {
            throw new NoSuchFieldException("PlayerInfo texture accessor unavailable");
        }
        access.mcfriend$textures().put(MinecraftProfileTexture.Type.SKIN, texture);
        access.mcfriend$setPendingTextures(true);
    }
}
