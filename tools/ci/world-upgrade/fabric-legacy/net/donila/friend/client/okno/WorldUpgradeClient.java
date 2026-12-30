package net.donila.friend.client.okno;

import net.donila.friend.okno.BoryaWindowOpen;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.okno.BoryaWindowState;
import net.donila.friend.platform.Platform;
import net.donila.friend.settings.Onboarding;
import net.donila.friend.skills.BoryaSkills;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.item.Items;

public final class WorldUpgradeClient implements ClientModInitializer {
    private Stage stage = Stage.TITLE;
    private long started = System.nanoTime();

    private java.util.concurrent.CompletableFuture<Void> bedCheck;
    private enum Stage { TITLE, WORLD, WINDOW, ORDER, DONE }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient game) {
        if (this.stage == Stage.DONE) return;
        try {
            long elapsed = (System.nanoTime() - this.started) / 1_000_000;
            require(elapsed < (this.stage == Stage.WORLD ? 180_000 : 25_000),
                "timed out in " + this.stage + ", screen=" + game.currentScreen);
            if (this.stage == Stage.TITLE && game.currentScreen instanceof TitleScreen) {
                Onboarding.markDone();
                net.donila.friend.skills.SkillMirrorAcceptance.check();
                game.startIntegratedServer("ci-upgrade");
                next(Stage.WORLD);
            } else if (this.stage == Stage.WORLD && game.player != null && game.currentScreen == null) {
                if (this.bedCheck == null) {
                    var server = game.getServer();
                    var viewer = game.player.getUuid();
                    this.bedCheck = java.util.concurrent.CompletableFuture.runAsync(
                        () -> {
                            var player = server.getPlayerManager().getPlayer(viewer);
                            // The saved home in world_upgrade_smoke.py belongs to [I;1,2,3,4].
                            require(SharedAccess.skills(server, new java.util.UUID(0x100000002L, 0x300000004L)),
                                "saved home lost its original owner");
                            require(player != null && BoryaWindowServer.whose(player) == null,
                                "upgraded world exposed the companion camera to a guest");
                            require(SharedAccess.setManager(server, viewer), "assign the fixture's home owner");
                            net.donila.friend.task.BedAccessAcceptance.check(server.getOverworld());
                            net.donila.friend.task.SackAcceptance.check(server.getOverworld());
                            net.donila.friend.task.ExpeditionAcceptance.check(server.getOverworld());
                            net.donila.friend.entity.RevivalAcceptance.check(server.getOverworld());
                            net.donila.friend.task.FriendshipAcceptance.check(server.getOverworld());
                            net.donila.friend.task.LegacyOrderAcceptance.check(server.getOverworld());
                            net.donila.friend.task.LeadHomeAcceptance.check(server.getOverworld());
                            net.donila.friend.task.TargetAcceptance.check(server.getOverworld());
                            net.donila.friend.okno.WindowAcceptance.check(server.getOverworld());
                        }, server);
                }
                if (!this.bedCheck.isDone()) return;
                this.bedCheck.join();
                Platform.get().sendToServer(new BoryaWindowOpen());
                next(Stage.WINDOW);
            } else if (this.stage == Stage.WINDOW && game.currentScreen instanceof BoryaWindowScreen window) {
                BoryaWindowState state = BoryaWindowScreen.state;
                if (state == null || elapsed < 750) return;
                require(state.x() == 5 && state.y() == 101 && state.z() == 5, "read the saved companion position");
                require(state.inHand().getItem() == Items.WOODEN_AXE, "read the saved main-hand equipment");
                var arrows = window.getScreenHandler().getSlot(6).getStack();
                require(arrows.getItem() == Items.ARROW && arrows.getCount() == 13, "read the saved ammunition slot");
                require(BoryaSkills.bagSlots() == 18, "read the saved bag skill");
                game.player.closeHandledScreen();
                net.donila.friend.client.wheel.OrderScreenAcceptance.open(game);
                next(Stage.ORDER);
            } else if (this.stage == Stage.ORDER && elapsed >= 1000) {
                require(net.donila.friend.client.wheel.OrderScreenAcceptance.visible(game), "order screen");
                System.out.println("CI_LEGACY_ORDER_SCREEN_OK");
                System.out.println("CI_WORLD_UPGRADE_CLIENT_OK");
                next(Stage.DONE);
                game.scheduleStop();
            }
        } catch (Exception failure) {
            System.err.println("CI_WORLD_UPGRADE_CLIENT_FAILED " + this.stage);
            failure.printStackTrace();
            next(Stage.DONE);
            game.scheduleStop();
        }
    }

    private void next(Stage stage) {
        this.stage = stage;
        this.started = System.nanoTime();
    }

    private static void require(boolean passed, String detail) {
        if (!passed) throw new IllegalStateException(detail);
    }
}
