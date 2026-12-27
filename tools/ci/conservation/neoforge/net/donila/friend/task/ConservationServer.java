package net.donila.friend.task;

import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.SubscribeEvent;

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
