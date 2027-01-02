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
        HubSession session = HubPanel.session();
        if (!session.paired() || session.renewing() || session.status() != HubSession.Status.CONNECTED) return null;
        return new HubAccount(session.installationId());
    }

    public static boolean canLink() { return HubBinding.ENABLED; }

    public static void link(Screen parent) {
        if (canLink()) HubPanel.open(parent);
    }

    public boolean active() {
        HubSession session = HubPanel.session();
        return sameInstallation() && !session.renewing() && session.status() == HubSession.Status.CONNECTED;
    }

    /** A draft can survive token rotation. This identity check alone never grants access. */
    public boolean sameInstallation() {
        return HubBinding.ENABLED && installation.equals(HubPanel.session().installationId());
    }

    public boolean canReadLibrary() { return allows("library:read"); }
    public boolean canWriteLibrary() { return allows("library:write"); }

    private boolean allows(String scope) {
        if (!active()) return false;
        HubSession session = HubPanel.session();
        var device = session.device();
        return device != null && installation.equals(device.deviceId()) && device.scopes().contains(scope)
                && session.access().scopes().contains(scope);
    }

    /** Public to the kits, but never exposes an access token, arbitrary path or request headers. */
    public CompletableFuture<String> library(String query, String cursor, String language) {
        return request("GET", "library:read", null, query, cursor, language);
    }

    public CompletableFuture<String> addToLibrary(String storyId) {
        return request("PUT", "library:write", storyId, null, null, null);
    }

    public CompletableFuture<String> removeFromLibrary(String storyId) {
        return request("DELETE", "library:write", storyId, null, null, null);
    }

    public static final class LibraryFailure extends IOException {
        private final int status;
        private LibraryFailure(int status) {
            super("Library request failed");
            this.status = status;
        }
        public int status() { return status; }
    }

    private CompletableFuture<String> request(String method, String scope, String id, String query, String cursor,
                                              String language) {
        if (!active()) return CompletableFuture.failedFuture(new LibraryFailure(401));
        if (!allows(scope)) return CompletableFuture.failedFuture(new LibraryFailure(403));
        if (!method.equals("GET") && (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")))
            return CompletableFuture.failedFuture(new LibraryFailure(400));

        var session = HubPanel.session();
        var access = session.access();
        return CompletableFuture.supplyAsync(() -> {
            try {
                return new HubClient().library(access, method, id, query, cursor, language);
            } catch (IOException | RuntimeException error) {
                int status = error instanceof HubClient.Failure f ? f.status() : 0;
                throw new CompletionException(new LibraryFailure(status));
            }
        }).handleAsync((body, error) -> {
            if (!active() || access != session.access()) throw new CompletionException(new LibraryFailure(401));
            if (!allows(scope)) throw new CompletionException(new LibraryFailure(403));
            if (error != null) {
                var failure = error.getCause() instanceof LibraryFailure known ? known : new LibraryFailure(0);
                if (!method.equals("GET") && (failure.status == 401 || failure.status == 403)) session.open();
                throw new CompletionException(failure);
            }
            return body;
        }, Minecraft.getInstance());
    }

    public CompletableFuture<Boolean> verifyLibrary() { return verify(true); }

    /** A transient failure leaves the proof inconclusive. Only true permits a protected action. */
    public CompletableFuture<Boolean> verify() { return verify(false); }

    private CompletableFuture<Boolean> verify(boolean library) {
        if (!active() || library && !canReadLibrary()) return CompletableFuture.completedFuture(false);
        var access = HubPanel.session().access();
        return CompletableFuture.supplyAsync(() -> {
            try {
                var device = new HubClient().installation(access);
                return installation.equals(device.deviceId()) && (!library || device.scopes().contains("library:read"));
            } catch (IOException unavailable) {
                if (unavailable instanceof HubClient.Failure f && (f.status() == 401 || f.status() == 403)) return false;
                throw new CompletionException(unavailable);
            }
        }).thenApplyAsync(valid -> {
            if (!sameInstallation()) return false;
            if (!active() || access != HubPanel.session().access()) {
                throw new IllegalStateException("Session changed during verification");
            }
            if (!valid && library) HubPanel.session().open();
            return valid;
        }, Minecraft.getInstance());
    }
}
