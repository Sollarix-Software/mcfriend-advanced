package net.donila.friend.task;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.VersionChecker;
import net.minecraftforge.fml.VersionChecker.Status;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@EventBusSubscriber(modid = "mcfriend")
public final class ConservationServer {
    @SubscribeEvent
    public static void verify(ServerStartedEvent event) {
        var server = event.getServer();
        try {
            if ("1".equals(System.getenv("MCFRIEND_TEST_UPDATES"))) {
                check("current", Status.UP_TO_DATE);
                check("old", Status.OUTDATED);
                check("incompatible", Status.BETA);
                check("offline", Status.FAILED);
                System.out.println("CI_UPDATE_CHECK_OK");
            }
            ConservationAcceptance.furnace(server.overworld());
            ConservationAcceptance.beforeRestart(server.overworld());
        } finally {
            server.halt(false);
        }
    }

    private static void check(String name, Status expected) {
        var info = ModList.get().getModContainerById("probe_" + name).orElseThrow().getModInfo();
        var result = VersionChecker.getResult(info);
        for (int i = 0; i < 300 && result.status() == Status.PENDING; i++) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(interrupted);
            }
            result = VersionChecker.getResult(info);
        }
        ConservationAcceptance.require(result.status() == expected, name + " " + result);
        if (expected == Status.OUTDATED) {
            ConservationAcceptance.require("1.2.3".equals(String.valueOf(result.target())), "unexpected update " + result);
        }
    }
}
