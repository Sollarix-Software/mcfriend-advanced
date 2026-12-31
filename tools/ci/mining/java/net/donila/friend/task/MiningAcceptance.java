package net.donila.friend.task;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.okno.TaskLine;
import net.donila.friend.settings.Onboarding;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

public final class MiningAcceptance implements ClientModInitializer {
    private static final String STOP = "шахта_хватит";
    private static final WheelPick FINISH = new WheelPick(STOP, Long.MIN_VALUE);
    private enum Stage { CREATE_WORLD, LOAD, SERVER, WHEEL, FINISHED, FOLLOW, DONE }

    private Stage stage = Stage.CREATE_WORLD;
    private long started = System.nanoTime();
    private CompletableFuture<BoryaEntity> serverResult;
    private CompletableFuture<Boolean> cancelled;
    private long wheelOpened;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft game) {
        if (this.stage == Stage.DONE) return;
        try {
            require(System.nanoTime() - this.started < 210_000_000_000L, "timeout in " + this.stage + ", screen=" + game.screen);
            switch (this.stage) {
                case CREATE_WORLD -> {
                    if (game.getOverlay() != null) return;
                    Onboarding.markDone();
                    LevelSettings settings = new LevelSettings("Mining acceptance", GameType.SURVIVAL, false,
                        Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                    game.createWorldOpenFlows().createFreshLevel("ci-mining", settings,
                        new WorldOptions(20261031L, false, false), WorldPresets::createNormalWorldDimensions, new TitleScreen());
                    this.stage = Stage.LOAD;
                }
                case LOAD -> {
                    if (game.screen != null || game.player == null || game.getSingleplayerServer() == null) return;
                    var server = game.getSingleplayerServer();
                    var id = game.player.getUUID();
                    this.serverResult = new CompletableFuture<>();
                    server.execute(() -> {
                        try {
                            this.serverResult.complete(serverScenarios(server.getPlayerList().getPlayer(id)));
                        } catch (Exception failure) {
                            this.serverResult.completeExceptionally(failure);
                        }
                    });
                    this.stage = Stage.SERVER;
                }
                case SERVER -> {
                    if (!this.serverResult.isDone()) return;
                    this.serverResult.join();
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R));
                    this.stage = Stage.WHEEL;
                }
                case WHEEL -> {
                    if (!(game.screen instanceof WheelScreen wheel)) return;
                    if (this.wheelOpened == 0) this.wheelOpened = System.nanoTime();
                    if (System.nanoTime() - this.wheelOpened < 700_000_000L) return;
                    WheelShow show = (WheelShow) field(WheelScreen.class, "wheel").get(wheel);
                    require(show.answer().stream().anyMatch(a -> a.id().equals("mine_status")
                        && a.text().equals("Готовится к шахте · За углём и железом")), "preparation and goal missing from R");
                    for (Object button : (List<?>) field(WheelScreen.class, "button").get(wheel)) {
                        WheelShow.Answer answer = (WheelShow.Answer) field(button.getClass(), "answer").get(button);
                        if (!answer.id().equals(STOP)) continue;
                        require(answer.may() && answer.text().equals("Закончить вылазку"), "finish action unavailable");
                        wheel.mouseClicked(field(button.getClass(), "placeX").getFloat(button),
                            field(button.getClass(), "placeY").getFloat(button), 0);
                        this.stage = Stage.FINISHED;
                        return;
                    }
                    throw new IllegalStateException("finish action missing from R");
                }
                case FINISHED -> {
                    require(System.nanoTime() - this.wheelOpened < 6_000_000_000L, "R click did not cancel before the torch request timeout");
                    if (this.cancelled == null) {
                        this.cancelled = new CompletableFuture<>();
                        game.getSingleplayerServer().execute(() -> {
                            OwnMine mine = this.serverResult.join().ownMine();
                            this.cancelled.complete(!mine.preparing() && mine.trip() == null);
                        });
                    } else if (this.cancelled.isDone()) {
                        boolean finished = this.cancelled.join();
                        this.cancelled = null;
                        if (!finished) return;
                        System.out.println("CI_MINING_WHEEL_OK");
                        var server = game.getSingleplayerServer();
                        var id = game.player.getUUID();
                        server.submit(() -> {
                            var player = server.getPlayerList().getPlayer(id);
                            var borya = this.serverResult.join();
                            var level = player.serverLevel();
                            level.setDayTime(30000L); // Following is disabled on day one.
                            BlockPos start = borya.blockPosition();
                            for (BlockPos floor : BlockPos.betweenClosed(start.offset(-2, -1, 0), start.offset(2, -1, 14))) {
                                level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
                            }
                            player.connection.teleport(start.getX() + 0.5, start.getY(), start.getZ() + 12.5, 0, 0);
                            borya.otherWorld().follow(borya, id);
                            borya.ownMine().waitForPickaxe(id, level.getGameTime(), OwnMine.Goal.DIAMOND);
                            require(borya.ownMine().finish(borya, id), "could not cancel pickaxe wait");
                            require(borya.switched(BoryaEntity.BEHIND_ME) && borya.otherWorld().canFollow(id)
                                && !borya.otherWorld().canFollow(java.util.UUID.randomUUID()), "cancel lost follow target");
                            borya.setNoAi(false);
                        }).join();
                        this.stage = Stage.FOLLOW;
                    }
                }
                case FOLLOW -> {
                    var server = game.getSingleplayerServer();
                    var id = game.player.getUUID();
                    if (!server.submit(() -> {
                        var borya = this.serverResult.join();
                        var player = server.getPlayerList().getPlayer(id);
                        if (borya.distanceTo(player) > 5.0) return false;
                        require(!borya.ownMine().preparing() && borya.ownMine().trip() == null, "cancelled trip resumed");
                        borya.ownMine().requestTorches(borya, player, OwnMine.Goal.TOP);
                        return borya.ownMine().finish(borya, id);
                    }).join()) return;
                    System.out.println("CI_MINING_FOLLOW_OK");
                    this.stage = Stage.DONE;
                    game.stop();
                }
                default -> { }
            }
        } catch (Exception failure) {
            System.err.println("CI_MINING_FAILED " + this.stage);
            failure.printStackTrace();
            this.stage = Stage.DONE;
            game.stop();
        }
    }

    private static BoryaEntity serverScenarios(ServerPlayer player) throws Exception {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000L);
        level.setWeatherParameters(12000, 0, false, false);
        OpenSkills.opens2("mine", "к1");
        OpenSkills.opens2("mine", "к2");
        OpenSkills.opens2("mine", "сам");
        BlockPos feet = player.blockPosition().above(12);
        for (BlockPos floor : BlockPos.betweenClosed(feet.offset(-4, -1, -4), feet.offset(4, -1, 4))) {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        }
        player.connection.teleport(feet.getX() + 0.5, feet.getY(), feet.getZ() - 2.5, 0, 0);
        BoryaEntity borya = ModEntities.BORYA.create(level);
        require(borya != null, "could not create Borya");
        borya.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
        borya.setNoAi(true);
        require(level.addFreshEntity(borya), "could not spawn Borya");
        OwnMine mine = borya.ownMine();
        var owner = player.getUUID();
        require(net.donila.friend.entity.SharedAccess.claim(borya, owner), "mining fixture requires task access");
        OwnMine.Goal goal = OwnMine.Goal.TOP;
        Wheel.prepareMine(borya, owner, level, goal);
        require(!mine.preparing() && mine.trip() == null, "left without a pickaxe");
        borya.bag().setItem(0, new ItemStack(Items.STONE_PICKAXE));
        Wheel.prepareMine(borya, owner, level, goal);
        require(!mine.preparing() && mine.trip() == null, "left without food");
        borya.bag().setItem(1, new ItemStack(Items.COOKED_BEEF, 8));
        Wheel.prepareMine(borya, owner, level, goal);
        require(mine.requestingTorches() && mine.trip() == null, "left without torches");
        for (int count : new int[]{0, 1, 2}) {
            player.getInventory().setItem(0, new ItemStack(Items.TORCH, count));
            int expected = OwnMine.carriedTorchCount(borya) + count;
            mine.answerTorchRequest(borya, player, true);
            require(mine.requestingTorches() && mine.trip() == null && OwnMine.carriedTorchCount(borya) == expected
                && player.getInventory().getItem(0).isEmpty(), "incomplete torch request lost at " + expected);
        }
        require(!mine.finish(borya, java.util.UUID.randomUUID()), "another player cancelled preparation");
        require(Wheel.choice(player, FINISH) && !mine.preparing(), "could not cancel preparation");
        require(!Wheel.choice(player, FINISH), "repeated preparation cancellation changed state");
        System.out.println("CI_MINING_EQUIPMENT_OK");

        require(OwnMine.carriedTorchCount(borya) == 3, "cancel lost donated torches");
        borya.bag().setItem(2, new ItemStack(Items.TORCH, 4));
        require(OwnMine.prepareTorchesFromBag(borya), "four torches should suffice");
        borya.bag().setItem(2, new ItemStack(Items.TORCH, 16));
        mine.foundOn(feet);
        require(Wheel.choice(player, new WheelPick("в_шахту:верх", Long.MIN_VALUE)), "could not select coal and iron in R");
        OwnMine.Expedition trip = mine.trip();
        require(trip != null && trip.goals2 == goal && trip.step2 == OwnMine.Step.DOWN, "selected goal was lost");
        require(TaskLine.from(borya).lines().equals("В шахте · За углём и железом"), "task line lost goal");

        BlockPos first = feet.east();
        BlockPos remaining = first.east();
        level.setBlockAndUpdate(first, Blocks.COAL_ORE.defaultBlockState());
        level.setBlockAndUpdate(remaining, Blocks.COAL_ORE.defaultBlockState());
        Pickaxe pickaxe = borya.pickaxe();
        pickaxe.selfOffFrom = feet;
        require(pickaxe.began2(level, borya, first), "could not select the fixture vein");
        HimselfIntoMine task = new HimselfIntoMine();
        task.begin(borya);
        Mines digging = new Mines();
        digging.begin(borya);
        // VeinWork declares the private operation. Its world and position type parameters erase to Object.
        Method strike = VeinWork.class.getDeclaredMethod("beat", BoryaEntity.class, Object.class, Pickaxe.class, Object.class);
        strike.setAccessible(true);
        for (int tick = 0; tick < 200 && level.getBlockState(first).is(Blocks.COAL_ORE); tick++) {
            strike.invoke(digging, borya, level, pickaxe, first);
        }
        require(level.getBlockState(first).isAir(), "Borya did not mine the first block");
        int loot = pickaxe.own2(borya, Items.COAL);
        require(loot > 0, "Borya did not collect the coal");
        task.mines2 = digging;
        task.minesOreVein = pickaxe.oreVein;
        task.end(borya);

        level.setBlockAndUpdate(first, Blocks.IRON_ORE.defaultBlockState());
        task.begin(borya);
        pickaxe.selfOffFrom = feet;
        require(remaining.equals(pickaxe.next(level, borya, null)), "resume did not revalidate the changed vein");
        player.connection.teleport(remaining.getX() + 0.5, remaining.getY() + 1, remaining.getZ() + 0.5, 0, 0);
        require(pickaxe.next(level, borya, null) == null, "selected ore under a player");
        pickaxe.noAvailableOre(level);
        player.connection.teleport(feet.getX() + 0.5, feet.getY(), feet.getZ() - 2.5, 0, 0);
        require(pickaxe.began2(level, borya, remaining) && remaining.equals(pickaxe.next(level, borya, null)),
            "temporary obstruction blacklisted the vein");
        Mines resumed = new Mines();
        resumed.begin(borya);
        strike.invoke(resumed, borya, level, pickaxe, remaining);
        require(remaining.equals(resumed.beat2), "remaining ore did not start breaking");
        task.mines2 = resumed;
        task.minesOreVein = pickaxe.oreVein;
        field(Tasks.class, "current").set(borya.tasks(), task);
        require(Wheel.choice(player, FINISH), "could not finish during mining");
        require(pickaxe.oreVein == null && task.mines2 == null, "mining kept its target");
        require(trip.step2 == OwnMine.Step.UP && level.getBlockState(remaining).is(Blocks.COAL_ORE), "cancellation did not stop digging");
        require(!Wheel.choice(player, FINISH) && pickaxe.own2(borya, Items.COAL) == loot, "finishing twice changed the loot");
        task.tick(borya);
        require(trip.step2 == OwnMine.Step.FROM_GIVE && pickaxe.own2(borya, Items.COAL) == loot, "return lost loot");
        task.tick(borya);
        require(mine.trip() == null, "return did not complete");
        borya.tasks().interrupted(borya, "CI fixture reset");
        System.out.println("CI_MINING_RETURN_AND_RESUME_OK");

        mine.requestTorches(borya, player, goal);
        return borya;
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
}
