package net.donila.friend.forge.hub;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.donila.friend.entity.CompanionMode;
import net.donila.friend.settings.Onboarding;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** CI-only mapping of a validated boolean plan to one real block in a fresh integrated world. */
final class StoryAcceptanceWorld {
    private enum Stage { LOAD, SETTLE, FAILURE, MOVE, RELEASE, SUCCESS, APPLY, FRAME }

    private static final BlockState UNLIT = Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false);
    private static final BlockState LIT = UNLIT.setValue(BlockStateProperties.LIT, true);
    private final String kit;
    private final CompletableFuture<Void> started = new CompletableFuture<>();
    private final CompletableFuture<Void> observed = new CompletableFuture<>();
    private Stage stage = Stage.LOAD;
    private UUID owner;
    private CompletableFuture<BlockPos> setup;
    private CompletableFuture<Void> failure;
    private CompletableFuture<Boolean> success;
    private CompletableFuture<Void> applied;
    private BlockPos fire;
    private LocalPlayer controlled;
    private Input savedInput;
    private final Input blockedInput = new Input();
    private ArmorStand camera;
    private boolean cameraRendered;
    private int firstTick;
    private int pendingTicks;
    private int frames;

    StoryAcceptanceWorld(Minecraft game, String kit) {
        this.kit = kit;
        Onboarding.markDone();
        var settings = new LevelSettings("Lua " + kit, GameType.CREATIVE, false, Difficulty.PEACEFUL,
                true, new GameRules(), WorldDataConfiguration.DEFAULT);
        ((CompanionMode) (Object) settings).mcfriend$choose(CompanionMode.Choice.PERSONAL);
        game.createWorldOpenFlows().createFreshLevel("ci-lua-" + kit + "-" + UUID.randomUUID(), settings,
                new WorldOptions(20270101L, false, false), WorldPresets::createNormalWorldDimensions);
    }

    String stage() {
        return stage.name();
    }

    void rendered() {
        if (stage == Stage.FRAME) frames++;
        if (stage == Stage.FAILURE && controlled != null
                && Minecraft.getInstance().gameRenderer.getMainCamera().getEntity() == camera) {
            cameraRendered = true;
        }
    }

    private void startCutaway(Minecraft game, LocalPlayer player) {
        require(game.getCameraEntity() == player && game.options.getCameraType() == CameraType.FIRST_PERSON
                && !game.options.keyUp.isDown(), "Expected an idle first-person player");
        // A detached viewpoint never enters the level, the entity list or the server.
        camera = new ArmorStand(game.level, player.getX() + 2, player.getY() + 1, player.getZ() + 1);
        camera.moveTo(camera.getX(), camera.getY(), camera.getZ(), 34, 30);
        controlled = player;
        savedInput = player.input;
        player.input = blockedInput;
        game.setCameraEntity(camera);
        game.options.keyUp.setDown(true);
        // Even exceptional completion runs the release on the client thread before join() can succeed or throw.
        failure = StoryAcceptanceLua.worldFailure(kit, started, observed)
                .whenCompleteAsync((ignored, error) -> restoreControls(game), game);
    }

    private void restoreControls(Minecraft game) {
        game.options.keyUp.setDown(false);
        if (controlled == null) return;
        controlled.input = savedInput;
        if (game.getCameraEntity() == camera) game.setCameraEntity(game.player);
        controlled = null;
    }

    void abort(Minecraft game) {
        restoreControls(game);
        observed.cancel(false);
    }

    private static BlockPos prepare(ServerPlayer player) {
        var level = player.serverLevel();
        var floor = player.blockPosition().atY(Math.min(player.getBlockY() + 16, level.getMaxBuildHeight() - 6));
        for (var pos : BlockPos.betweenClosed(floor.offset(-3, 0, -2), floor.offset(3, 3, 6))) {
            level.setBlockAndUpdate(pos, (pos.getY() == floor.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
        var fire = floor.offset(0, 1, 4);
        level.setBlockAndUpdate(fire.below(), Blocks.GOLD_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(fire, UNLIT);
        player.connection.teleport(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 0.5, 0, 22);
        return fire;
    }

    private boolean unchanged(Level level) {
        return level.getBlockState(fire) == UNLIT && level.getBlockState(fire.below()).is(Blocks.GOLD_BLOCK);
    }

    boolean tick(Minecraft game) throws IOException {
        var server = game.getSingleplayerServer();
        var player = game.player;
        if (stage == Stage.LOAD) {
            if (server == null || player == null || game.level == null || game.screen != null || game.getOverlay() != null) {
                return false;
            }
            owner = player.getUUID();
            setup = CompletableFuture.supplyAsync(() -> prepare(server.getPlayerList().getPlayer(owner)), server);
            stage = Stage.SETTLE;
            return false;
        }
        require(server != null && player != null && game.level != null && player.getUUID().equals(owner),
                "Lost the integrated world");
        if (stage == Stage.SETTLE) {
            if (!setup.isDone()) return false;
            fire = setup.join();
            if (game.screen != null || game.getOverlay() != null || !unchanged(game.level)
                    || !player.onGround() || !player.blockPosition().equals(fire.offset(0, 0, -4))
                    || game.gameRenderer.getMainCamera().getEntity() != player) return false;
            startCutaway(game, player);
            stage = Stage.FAILURE;
            return false;
        }

        require(game.screen == null && game.getOverlay() == null && !game.isPaused(), "Lost in-game controls");
        if (stage != Stage.FAILURE) {
            require(game.getCameraEntity() == player && game.gameRenderer.getMainCamera().getEntity() == player
                    && game.options.getCameraType() == CameraType.FIRST_PERSON, "Player camera was replaced");
        }
        if (stage != Stage.APPLY && stage != Stage.FRAME) {
            require(unchanged(game.level), "Partial Lua effect before commit");
        }
        double advance = player.getZ() - (fire.getZ() - 3.5);
        switch (stage) {
            case FAILURE -> {
                if (!failure.isDone()) {
                    require(game.getCameraEntity() == camera && player.input == blockedInput
                            && game.options.keyUp.isDown() && player.input.forwardImpulse == 0
                            && Math.abs(advance) < 0.1, "Cutaway failed to retain camera or block movement");
                    if (cameraRendered && started.isDone() && !observed.isDone()) {
                        started.join();
                        if (++pendingTicks == 1) firstTick = player.tickCount;
                        if (player.tickCount - firstTick >= 3) {
                            StoryAcceptance.capture(game, "lua-cutaway");
                            observed.complete(null);
                        }
                    }
                    return false;
                }
                failure.join();
                require(observed.isDone() && Math.abs(advance) < 0.1, "Missing pending ticks or unexpected movement");
                require(cameraRendered && game.getCameraEntity() == player && player.input == savedInput
                        && !game.options.keyUp.isDown(), "Lua completion did not restore camera and input");
                // Multiple client ticks can run between frames. Wait for the camera used for rendering too.
                if (game.gameRenderer.getMainCamera().getEntity() != player) return false;
                StoryAcceptance.capture(game, "lua-restored");
                System.out.println("CI_LUA_CAMERA_RESTORED " + kit);
                game.options.keyUp.setDown(true);
                stage = Stage.MOVE;
            }
            case MOVE -> {
                require(player.input.forwardImpulse > 0, "Forward input was suppressed after Lua failure");
                if (advance < 0.7) return false;
                game.options.keyUp.setDown(false);
                stage = Stage.RELEASE;
            }
            case RELEASE -> {
                require(player.input.forwardImpulse == 0, "Forward input stayed latched");
                if (player.getDeltaMovement().horizontalDistanceSqr() > 0.0001) return false;
                System.out.println("CI_LUA_CONTROL " + kit + " ticks=" + pendingTicks + " moved=" + advance);
                success = StoryAcceptanceLua.worldSuccess(kit);
                stage = Stage.SUCCESS;
            }
            case SUCCESS -> {
                if (!success.isDone()) return false;
                boolean lit = success.join();
                require(lit, "Expected a validated lit=true plan");
                applied = CompletableFuture.runAsync(() -> {
                    var ownerPlayer = server.getPlayerList().getPlayer(owner);
                    var level = ownerPlayer.serverLevel();
                    require(unchanged(level), "Failed step had already changed the server world");
                    require(ownerPlayer.getZ() > fire.getZ() - 3.0, "Server did not receive player movement");
                    require(level.setBlockAndUpdate(fire, UNLIT.setValue(BlockStateProperties.LIT, lit))
                            && level.getBlockState(fire) == LIT, "Successful plan did not light the server campfire");
                }, server);
                stage = Stage.APPLY;
            }
            case APPLY -> {
                if (!applied.isDone()) return false;
                applied.join();
                if (game.level.getBlockState(fire) == LIT) stage = Stage.FRAME;
            }
            case FRAME -> {
                require(game.level.getBlockState(fire) == LIT && game.level.getBlockState(fire.below()).is(Blocks.GOLD_BLOCK),
                        "Unexpected final client world state");
                return frames >= 8;
            }
            default -> throw new IllegalStateException("Unexpected world stage " + stage);
        }
        return false;
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
}
