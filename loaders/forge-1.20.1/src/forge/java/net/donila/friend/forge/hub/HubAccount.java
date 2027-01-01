package net.donila.friend.forge.hub;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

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
        HubSession session = HubLinkScreen.session();
        return sameInstallation() && !session.renewing() && session.status() == HubSession.Status.CONNECTED;
    }

    /** A draft can survive token rotation. This identity check alone never grants access. */
    public boolean sameInstallation() {
        return HubBinding.ENABLED && installation.equals(HubLinkScreen.session().installationId());
    }

    /** A transient failure leaves the proof inconclusive. Only true permits a protected action. */
    public CompletableFuture<Boolean> verify() {
        if (!active()) return CompletableFuture.completedFuture(false);
        var access = HubLinkScreen.session().access();
        return CompletableFuture.supplyAsync(() -> {
            try {
                return installation.equals(new HubClient().installation(access).deviceId());
            } catch (IOException unavailable) {
                if (unavailable instanceof HubClient.Failure f && (f.status() == 401 || f.status() == 403)) return false;
                throw new CompletionException(unavailable);
            }
        }).thenApplyAsync(valid -> {
            if (!sameInstallation()) return false;
            if (!active() || access != HubLinkScreen.session().access()) {
                throw new IllegalStateException("Session changed during verification");
            }
            return valid;
        }, Minecraft.getInstance());
    }
}
