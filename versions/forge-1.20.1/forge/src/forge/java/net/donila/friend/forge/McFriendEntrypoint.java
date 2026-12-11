package net.donila.friend.forge;

import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod(McFriendForge.MOD_ID)
public final class McFriendEntrypoint {
    public McFriendEntrypoint(FMLJavaModLoadingContext context) {
        McFriendForge.initialize(context.getModEventBus());
    }
}
