package net.donila.friend.client.mixin;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.Map;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerInfo.class)
public interface PlayerInfoTextures {
    @Accessor("textureLocations")
    Map<MinecraftProfileTexture.Type, ResourceLocation> mcfriend$textures();

    @Accessor("pendingTextures")
    void mcfriend$setPendingTextures(boolean value);
}
