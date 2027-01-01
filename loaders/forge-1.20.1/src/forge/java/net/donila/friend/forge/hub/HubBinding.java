package net.donila.friend.forge.hub;

import net.donila.friend.McFriend;
import net.minecraft.network.Connection;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * The optional channel advertises permission to render the synced OWNER binding.
 * The server already associates it with the tracked entity through SynchedEntityData.
 * No game payload, profile secret or probe is sent to unmodified peers.
 */
@Mod.EventBusSubscriber(modid = "mcfriend", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HubBinding {
    static final boolean ENABLED = "1".equals(System.getenv("MCFRIEND_HUB_CI"));
    private static SimpleChannel channel;

    @SubscribeEvent
    public static void register(FMLCommonSetupEvent event) {
        if (ENABLED) {
            var optional = NetworkRegistry.acceptMissingOr("1");
            channel = NetworkRegistry.newSimpleChannel(McFriend.id("hub_looks_v1"), () -> "1", optional, optional);
        }
    }

    static boolean supported(Connection connection) {
        return channel != null && channel.isRemotePresent(connection);
    }

    private HubBinding() {}
}
