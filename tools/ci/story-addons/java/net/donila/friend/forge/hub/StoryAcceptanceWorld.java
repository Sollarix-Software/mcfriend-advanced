package net.donila.friend.forge.hub;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.donila.friend.entity.CompanionMode;
import net.donila.friend.settings.Onboarding;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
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

    boolean tick(Minecraft game) {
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
            failure = StoryAcceptanceLua.worldFailure(kit, started, observed);
            stage = Stage.FAILURE;
            return false;
        }

        require(game.screen == null && game.getOverlay() == null && !game.isPaused(), "Lost in-game controls");
        require(game.getCameraEntity() == player && game.gameRenderer.getMainCamera().getEntity() == player
                && game.options.getCameraType() == CameraType.FIRST_PERSON, "Player camera was replaced");
        if (stage != Stage.APPLY && stage != Stage.FRAME) {
            require(unchanged(game.level), "Partial Lua effect before commit");
        }
        double advance = player.getZ() - (fire.getZ() - 3.5);
        switch (stage) {
            case FAILURE -> {
                if (!failure.isDone()) {
                    if (started.isDone() && !observed.isDone()) {
                        started.join();
                        if (++pendingTicks == 1) firstTick = player.tickCount;
                        if (player.tickCount - firstTick >= 3) observed.complete(null);
                    }
                    return false;
                }
                failure.join();
                require(observed.isDone() && Math.abs(advance) < 0.1, "Missing pending ticks or unexpected movement");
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
