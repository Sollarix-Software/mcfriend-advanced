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
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

public final class MiningAcceptance implements ClientModInitializer {
    private static final String STOP = "шахта_хватит";
    private static final WheelPick FINISH = new WheelPick(STOP, Long.MIN_VALUE);
    private enum Stage { TITLE, SELECT_WORLD, CREATE_WORLD, LOAD, SERVER, WHEEL, FINISHED, DONE }

    private Stage stage = Stage.TITLE;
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
            require(System.nanoTime() - this.started < 210_000_000_000L, "timeout in " + this.stage);
            switch (this.stage) {
                case TITLE -> {
                    if (game.screen instanceof TitleScreen) {
                        Onboarding.markDone();
                        game.setScreen(new SelectWorldScreen(game.screen));
                        this.stage = Stage.SELECT_WORLD;
                    }
                }
                case SELECT_WORLD -> {
                    if (game.screen instanceof CreateWorldScreen) this.stage = Stage.CREATE_WORLD;
                    else if (game.screen instanceof SelectWorldScreen) create(game.screen);
                }
                case CREATE_WORLD -> {
                    if (create(game.screen)) this.stage = Stage.LOAD;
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
                        this.stage = Stage.DONE;
                        game.stop();
                    }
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
        OwnMine.Goal goal = OwnMine.Goal.TOP;
        Wheel.prepareMine(borya, owner, level, goal);
        require(!mine.preparing() && mine.trip() == null, "left without a pickaxe");
        borya.bag().setItem(0, new ItemStack(Items.STONE_PICKAXE));
        Wheel.prepareMine(borya, owner, level, goal);
        require(!mine.preparing() && mine.trip() == null, "left without food");
        borya.bag().setItem(1, new ItemStack(Items.COOKED_BEEF, 8));
        Wheel.prepareMine(borya, owner, level, goal);
        require(mine.requestingTorches() && mine.trip() == null, "left without torches");
        require(!mine.finish(borya, java.util.UUID.randomUUID()), "another player cancelled preparation");
        require(Wheel.choice(player, FINISH) && !mine.preparing(), "could not cancel preparation");
        require(!Wheel.choice(player, FINISH), "repeated preparation cancellation changed state");
        System.out.println("CI_MINING_EQUIPMENT_OK");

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
        Method strike = Mines.class.getDeclaredMethod("beat", BoryaEntity.class, ServerLevel.class, Pickaxe.class, BlockPos.class);
        strike.setAccessible(true);
        for (int tick = 0; tick < 200 && level.getBlockState(first).is(Blocks.COAL_ORE); tick++) {
            strike.invoke(digging, borya, level, pickaxe, first);
        }
        require(level.getBlockState(first).isAir(), "Borya did not mine the first block");
        int loot = pickaxe.own2(borya, Items.COAL);
        require(loot > 0, "Borya did not collect the coal");
        field(HimselfIntoMine.class, "mines2").set(task, digging);
        field(HimselfIntoMine.class, "minesOreVein").set(task, pickaxe.oreVein);
        task.end(borya);

        level.setBlockAndUpdate(first, Blocks.IRON_ORE.defaultBlockState());
        task.begin(borya);
        pickaxe.selfOffFrom = feet;
        require(remaining.equals(pickaxe.next(level, borya, null)), "resume did not revalidate the changed vein");
        Mines resumed = new Mines();
        resumed.begin(borya);
        strike.invoke(resumed, borya, level, pickaxe, remaining);
        require(remaining.equals(field(Mines.class, "beat2").get(resumed)), "remaining ore did not start breaking");
        field(HimselfIntoMine.class, "mines2").set(task, resumed);
        field(HimselfIntoMine.class, "minesOreVein").set(task, pickaxe.oreVein);
        field(Tasks.class, "current").set(borya.tasks(), task);
        require(Wheel.choice(player, FINISH), "could not finish during mining");
        require(pickaxe.oreVein == null && field(HimselfIntoMine.class, "mines2").get(task) == null, "mining kept its target");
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

    private static boolean create(Screen screen) {
        if (screen == null) return false;
        for (var widget : screen.children()) {
            if (widget instanceof AbstractButton button && button.active
                && button.getMessage().getString().equals(I18n.get("selectWorld.create"))) {
                return screen.mouseClicked(button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0, 0);
            }
        }
        return false;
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
