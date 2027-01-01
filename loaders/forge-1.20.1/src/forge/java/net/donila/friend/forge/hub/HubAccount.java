package net.donila.friend.forge.hub;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Client-side proof of the current installation. No device credentials leave the host. */
public final class HubAccount {
    private final String installation;

    private HubAccount(String installation) { this.installation = installation; }

    public static HubAccount current() {
        if (!HubBinding.ENABLED) return null;
        HubSession session = HubLinkScreen.session();
        if (!session.paired() || session.renewing() || session.status() != HubSession.Status.CONNECTED) return null;
        return new HubAccount(session.installationId());
    }

    public static boolean canLink() { return HubBinding.ENABLED; }

    public static void link(Screen parent) {
        if (canLink()) Minecraft.getInstance().setScreen(new HubLinkScreen(parent));
    }

    public boolean active() {
        HubAccount current = current();
        return current != null && current.installation.equals(installation);
    }

    /** Called on the game thread. Check the server again before each protected action. */
    public CompletableFuture<Boolean> verify() {
        if (!active()) return CompletableFuture.completedFuture(false);
        var access = HubLinkScreen.session().access();
        return CompletableFuture.supplyAsync(() -> {
            try {
                return installation.equals(new HubClient().installation(access).deviceId());
            } catch (IOException | RuntimeException unavailable) {
                return false;
            }
        }).thenApplyAsync(valid -> valid && active(), Minecraft.getInstance());
    }
}
