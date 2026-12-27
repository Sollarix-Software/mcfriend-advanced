package net.donila.friend.task;

import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@EventBusSubscriber(modid = "mcfriend")
public final class ConservationServer {
    @SubscribeEvent
    public static void verify(ServerStartedEvent event) {
        var server = event.getServer();
        try {
            ConservationAcceptance.furnace(server.overworld());
            ConservationAcceptance.beforeRestart(server.overworld());
        } finally {
            server.halt(false);
        }
    }
}
