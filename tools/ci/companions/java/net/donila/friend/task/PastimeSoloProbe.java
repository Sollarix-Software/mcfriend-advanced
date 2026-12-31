package net.donila.friend.task;

import static net.donila.friend.wheel.WheelAcceptance.open;
import static net.donila.friend.wheel.WheelAcceptance.pick;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Server-side game scenarios with the second connected player outside the invitation radius. */
public final class PastimeSoloProbe {
    private PastimeSoloProbe() {}

    private static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalStateException(reason);
    }

    private static void start(ServerPlayer player, BoryaEntity cat, String action) {
        var menu = open(player);
        require(menu.answer().stream().anyMatch(a -> action.equals(a.id()) && a.may()) && pick(player, action),
            "game action unavailable: " + action + " in " + menu.answer());
        require(Pastimes.busy(cat) && Pastimes.roundTarget(player.getUUID()) == cat
            && !Pastimes.choose(cat, player, "fun_start"), "solo game waited in a lobby: " + action);
    }

    private static void advance(int ticks) {
        for (int i = 0; i < ticks; i++) Pastimes.tick();
    }

    private static void face(ServerPlayer player, Vec3 point) {
        var to = point.subtract(player.getEyePosition());
        float yaw = (float)Math.toDegrees(Math.atan2(-to.x, to.z));
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot((float)-Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
    }

    private static void echo(ServerPlayer player, BoryaEntity cat) {
        var world = player.serverLevel();
        BlockPos note = player.blockPosition().south(3);
        var wall = note.north();
        try {
            for (int offset = -1; offset <= 1; offset++) {
                world.setBlockAndUpdate(note.east(offset), Blocks.NOTE_BLOCK.defaultBlockState());
            }
            start(player, cat, "fun_new_ECHO");
            face(player, Vec3.atCenterOf(note));
            require(!Pastimes.choose(cat, player, "fun_note"), "note scored before playback");
            advance(60);
            world.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            require(!Pastimes.choose(cat, player, "fun_note"), "note scored through a wall");
            world.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            require(Pastimes.choose(cat, player, "fun_note") && !Pastimes.choose(cat, player, "fun_note"),
                "note missed or repeated within one tick");
            require(Pastimes.choose(cat, player, "fun_leave"), "exit echo");
        } finally {
            world.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            for (int offset = -1; offset <= 1; offset++) world.setBlockAndUpdate(note.east(offset), Blocks.AIR.defaultBlockState());
        }
    }

    private static void hunt(ServerPlayer player, BoryaEntity cat) {
        var start = player.position();
        int flowers = player.getInventory().countItem(Items.DANDELION);
        cat.bag().setItem(0, new ItemStack(Items.DANDELION, 2));
        start(player, cat, "fun_new_HUNT");
        // Scan the play area without reading the server's secret location.
        for (int x = -14; x <= 14 && Pastimes.busy(cat); x += 2) {
            for (int z = -14; z <= 14 && Pastimes.busy(cat); z += 2) {
                player.setPos(cat.getX() + x, cat.getY(), cat.getZ() + z);
                Pastimes.tick();
            }
        }
        player.setPos(start.x, start.y, start.z);
        require(!Pastimes.busy(cat) && cat.bag().getItem(0).getCount() == 1
            && player.getInventory().countItem(Items.DANDELION) == flowers + 1, "missing or duplicate prize");
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(Items.DANDELION)) {
                player.getInventory().removeItem(i, 1);
                break;
            }
        }
    }

    public static void verify(ServerPlayer alpha, ServerPlayer beta, BoryaEntity first) {
        var origin = first.position();
        var start = alpha.position();
        var other = beta.position();
        float yaw = alpha.getYRot(), head = alpha.getYHeadRot(), pitch = alpha.getXRot();
        var world = alpha.serverLevel();
        var tile = first.blockPosition().below().south(2);
        var before = world.getBlockState(tile);
        var saved = first.bag().getItem(0);
        int lessons = first.fish().angling.lessons;
        try {
            beta.setPos(origin.x, origin.y, origin.z + 24);
            face(alpha, start.add(0, 0, 4)); // Avoid aiming at the visitor between the owner and the companion.
            start(alpha, first, "fun_new_STARE");
            advance(59);
            require(Pastimes.busy(first), "staring ended during its countdown");
            Pastimes.tick();
            require(!Pastimes.busy(first), "looking away did not end staring");

            start(alpha, first, "fun_new_seek");
            advance(199);
            require(Pastimes.hidden(first, alpha), "hiding timer or tracking");
            Pastimes.tick();
            require(!Pastimes.busy(first) && !Pastimes.hidden(first, alpha), "companion missed a visible player");

            start(alpha, first, "fun_new_TAG");
            first.setPos(origin.x, origin.y, origin.z + 29);
            alpha.setPos(origin.x, origin.y, origin.z - 29);
            advance(2);
            require(Pastimes.busy(first) && Pastimes.choose(first, alpha, "fun_leave"), "opposite arena edges");
            first.setPos(origin.x, origin.y, origin.z);
            alpha.setPos(start.x, start.y, start.z);

            require(!Pastimes.choose(first, alpha, "fun_new_SNOW") && !Pastimes.busy(first), "snowless game reserved the companion");
            world.setBlockAndUpdate(tile, Blocks.SNOW_BLOCK.defaultBlockState());
            start(alpha, first, "fun_new_SNOW");
            require(!Pastimes.snowHit(beta, first), "nonparticipant scored");
            for (int i = 0; i < 5; i++) require(Pastimes.snowHit(alpha, first), "snowball missed");
            require(!Pastimes.busy(first), "fifth hit did not end the game");
            world.setBlockAndUpdate(tile, before);

            echo(alpha, first);
            hunt(alpha, first);
            world.setBlockAndUpdate(tile, Blocks.WATER.defaultBlockState());
            first.bag().setItem(0, new ItemStack(Items.FISHING_ROD));
            first.fish().angling.lessons = 3;
            start(alpha, first, "fun_new_FISH");
            Pastimes.tick();
            require(Pastimes.busy(first) && Pastimes.choose(first, alpha, "fun_leave")
                && !Pastimes.casting(first), "fishing game did not release its rod");
            System.out.println("CI_PASTIME_SOLO_OK");
        } finally {
            Pastimes.cancel(first);
            first.bag().setItem(0, saved);
            first.fish().angling.lessons = lessons;
            world.setBlockAndUpdate(tile, before);
            first.setPos(origin.x, origin.y, origin.z);
            alpha.setPos(start.x, start.y, start.z);
            beta.setPos(other.x, other.y, other.z);
            alpha.setYRot(yaw);
            alpha.setYHeadRot(head);
            alpha.setXRot(pitch);
        }
    }
}
