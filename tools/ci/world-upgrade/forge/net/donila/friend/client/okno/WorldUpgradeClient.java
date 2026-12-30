package net.donila.friend.client.okno;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Enemies;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.donila.friend.okno.BoryaWindowOpen;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.okno.BoryaWindowState;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.BoryaSkills;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.donila.friend.settings.Onboarding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.item.Items;

@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class WorldUpgradeClient {
    private static final WorldUpgradeClient TEST = new WorldUpgradeClient();
    private Stage stage = Stage.TITLE;
    private long started = System.nanoTime();

    private enum Stage { TITLE, WORLD, WINDOW, DONE }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) TEST.tick(Minecraft.getInstance());
    }

    private void tick(Minecraft game) {
        if (this.stage == Stage.DONE) return;
        try {
            long elapsed = (System.nanoTime() - this.started) / 1_000_000;
            require(elapsed < (this.stage == Stage.WORLD ? 180_000 : 25_000),
                "timed out in " + this.stage + ", screen=" + game.screen);
            if (this.stage == Stage.TITLE && game.screen instanceof TitleScreen) {
                Onboarding.markDone();
                game.createWorldOpenFlows().loadLevel(game.screen, "ci-upgrade");
                next(Stage.WORLD);
            } else if (this.stage == Stage.WORLD && game.player != null && game.screen == null) {
                var server = game.getSingleplayerServer();
                var viewer = game.player.getUUID();
                server.submit(() -> {
                    var player = server.getPlayerList().getPlayer(viewer);
                    // The saved home in world_upgrade_smoke.py belongs to [I;1,2,3,4].
                    require(SharedAccess.skills(server, new java.util.UUID(0x100000002L, 0x300000004L)),
                        "saved home lost its original owner");
                    require(player != null && BoryaWindowServer.whose(player) == null,
                        "upgraded world exposed the companion camera to a guest");
                    require(SharedAccess.setManager(server, viewer), "assign the fixture's home owner");
                }).join();
                Platform.get().sendToServer(new BoryaWindowOpen());
                next(Stage.WINDOW);
            } else if (this.stage == Stage.WINDOW && game.screen instanceof BoryaWindowScreen window) {
                BoryaWindowState state = BoryaWindowScreen.state;
                if (state == null || elapsed < 750) return;
                require(state.x() == 5 && state.y() == 101 && state.z() == 5, "read the saved companion position");
                require(state.inHand().is(Items.WOODEN_AXE), "read the saved main-hand equipment");
                var arrows = window.getMenu().getSlot(6).getItem();
                require(arrows.is(Items.ARROW) && arrows.getCount() == 13, "read the saved ammunition slot");
                require(BoryaSkills.bagSlots() == 18, "read the saved bag skill");
                var server = game.getSingleplayerServer();
                var id = game.player.getUUID();
                server.submit(() -> verifyTargeting(server.getPlayerList().getPlayer(id))).join();
                System.out.println("CI_WORLD_UPGRADE_CLIENT_OK");
                next(Stage.DONE);
                game.stop();
            }
        } catch (Exception failure) {
            System.err.println("CI_WORLD_UPGRADE_CLIENT_FAILED " + this.stage);
            failure.printStackTrace();
            next(Stage.DONE);
            game.stop();
        }
    }

    private static void verifyTargeting(ServerPlayer player) {
        var world = player.serverLevel();
        var area = new AABB(4, 100, 4, 7, 104, 7);
        var companion = world.getEntitiesOfClass(BoryaEntity.class, area).get(0);
        var mob = EntityType.ZOMBIE.create(world);
        mob.setPos(companion.getX() + 1, companion.getY(), companion.getZ());
        var normal = TargetingConditions.forNonCombat().ignoreLineOfSight();
        var playerOnly = normal.copy().selector(candidate -> ((Player) candidate).isAlive());
        require(Enemies.nearestBorya(mob, normal, area, mob.getX(), mob.getEyeY(), mob.getZ()) == companion,
            "ordinary predicate lost the companion");
        require(Enemies.nearestBorya(mob, playerOnly, area, mob.getX(), mob.getEyeY(), mob.getZ()) == null
            && !Enemies.nearestOther(mob, player, playerOnly), "player-only predicate replaced the player");
        System.out.println("CI_FORGE_TARGET_OK");
    }

    private void next(Stage stage) {
        this.stage = stage;
        this.started = System.nanoTime();
    }

    private static void require(boolean passed, String detail) {
        if (!passed) throw new IllegalStateException(detail);
    }
}
