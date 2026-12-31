package net.donila.friend.client.wheel;

import java.util.List;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.donila.friend.task.Pastimes;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelAsk;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Use actual wheel buttons and network handlers, including the integrated server's AI ticks. */
public final class WheelGameAcceptance {
    private WheelGameAcceptance() {}

    public static void prepare(Minecraft game) {
        var id = game.player.getUUID();
        var server = game.getSingleplayerServer();
        server.submit(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            var level = player.serverLevel();
            level.setDayTime(2000);
            var floor = player.blockPosition().above(24);
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    level.setBlockAndUpdate(floor.offset(x, 0, z), Blocks.STONE.defaultBlockState());
                }
            }
            player.teleportTo(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 0.5);
            var cat = Wheel.nearest2(player);
            if (cat == null) {
                cat = ModEntities.BORYA.create(level);
                cat.setPos(player.getX() + 2, player.getY(), player.getZ());
                if (!level.addFreshEntity(cat)) throw new IllegalStateException("missing companion");
            } else {
                cat.teleportTo(player.getX() + 2, player.getY(), player.getZ());
                cat.tasks().interrupted(cat, "CI game setup");
            }
        }).join();
        open();
    }

    public static void open() {
        Platform.get().sendToServer(new WheelAsk(WheelAsk.NOWHERE));
    }

    @SuppressWarnings("unchecked")
    public static void click(Minecraft game, String action) throws ReflectiveOperationException {
        if (!(game.screen instanceof WheelScreen screen)) throw new IllegalStateException("wheel closed before " + action);
        var field = WheelScreen.class.getDeclaredField("button");
        field.setAccessible(true);
        var buttons = (List<WheelLayout.Button>) field.get(screen);
        for (var button : buttons) {
            if (!action.equals(button.answer.id())) continue;
            if (!button.answer.may()) throw new IllegalStateException(action + " blocked: " + button.answer.whySo());
            screen.mouseClicked(button.placeX, button.placeY, 0);
            return;
        }
        throw new IllegalStateException(action + " missing from " + buttons.stream().map(b -> b.answer.id()).toList());
    }

    public static boolean playing(Minecraft game) {
        var id = game.player.getUUID();
        var server = game.getSingleplayerServer();
        return server.submit(() -> {
            var player = server.getPlayerList().getPlayer(id);
            return Pastimes.hidden(Pastimes.roundTarget(id), player);
        }).join();
    }
}
