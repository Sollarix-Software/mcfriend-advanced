package net.donila.friend.task;

import static net.donila.friend.wheel.WheelAcceptance.open;
import static net.donila.friend.wheel.WheelAcceptance.pick;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelAcceptance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Two connected players on the server probe's temporary stone platform. */
public final class PastimeProbe {
    private PastimeProbe() {}

    private static void choose(ServerPlayer player, String id) {
        var menu = open(player);
        if (menu.answer().stream().noneMatch(a -> id.equals(a.id()) && a.may()) || !pick(player, id))
            throw new IllegalStateException("game action unavailable: " + id + " in " + menu.answer());
    }

    private static void hiddenMenu(ServerPlayer guest, BoryaEntity cat) {
        if (!Pastimes.hidden(cat, guest) || guest.hasLineOfSight(cat))
            throw new IllegalStateException("expected a hidden companion behind a wall");
        var menu = open(guest);
        if (menu.bed() != Long.MIN_VALUE
                || menu.answer().stream().noneMatch(a -> "visitor_menu".equals(a.id()) && "-1".equals(a.text()))
                || menu.answer().stream().anyMatch(a -> !a.id().equals("visitor_menu") && !a.id().equals("fun_leave"))
                || Wheel.takeSelection(guest) != null || Wheel.guestProfile(guest)
                || BoryaWindowServer.whose(guest) == cat)
            throw new IllegalStateException("hide-and-seek exposes a target or extra actions " + menu.answer());
        for (String id : new String[]{Wheel.GO, "life_pet", "актив", "fun_fish_teach", "fun_abort"}) {
            open(guest);
            if (pick(guest, id)) throw new IllegalStateException("guest packet accepted while hiding: " + id);
        }
        choose(guest, "fun_leave");
        if (Pastimes.hidden(cat, guest) || pick(guest, "fun_leave"))
            throw new IllegalStateException("leave was replayed or tracking did not reset");
    }

    private static void personal(ServerPlayer guest, ServerPlayer owner, BoryaEntity cat) {
        var world = guest.serverLevel();
        var wall = guest.blockPosition().east();
        var lower = world.getBlockState(wall);
        var upper = world.getBlockState(wall.above());
        float yaw = guest.getYRot(), head = guest.getYHeadRot(), pitch = guest.getXRot();
        try {
            double vertical = guest.getEyeY() - cat.getBoundingBox().getCenter().y;
            guest.setYRot(-90);
            guest.setYHeadRot(-90);
            guest.setXRot((float)Math.toDegrees(Math.atan2(vertical, cat.getX() - guest.getX())));
            for (String id : new String[]{"fun_fish_teach", "fun_new_HUNT"}) {
                open(guest);
                if (pick(guest, id)) throw new IllegalStateException("guest used the owner's items: " + id);
            }
            choose(guest, "fun_new_HIDE");
            open(guest);
            if (Pastimes.busy(cat) || pick(guest, "fun_start"))
                throw new IllegalStateException("game started before the owner gave consent");
            choose(owner, "fun_accept");
            world.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(wall.above(), Blocks.STONE.defaultBlockState());
            hiddenMenu(guest, cat);
            if (Pastimes.busy(cat)) throw new IllegalStateException("host left but game is still active");
        } finally {
            guest.setYRot(yaw);
            guest.setYHeadRot(head);
            guest.setXRot(pitch);
            world.setBlockAndUpdate(wall, lower);
            world.setBlockAndUpdate(wall.above(), upper);
        }
    }

    /** The invite radius is 16 blocks. A guest cannot be required to see the hiding companion. */
    public static void shared(ServerPlayer owner, ServerPlayer guest, BoryaEntity cat) {
        var world = guest.serverLevel();
        var saved = guest.position();
        var wall = cat.blockPosition().south(4);
        var lower = world.getBlockState(wall);
        var upper = world.getBlockState(wall.above());
        try {
            cat.tasks().interrupted(cat, "CI game setup");
            cat.stop();
            guest.setPos(cat.getX(), cat.getY(), cat.getZ() + 10);
            world.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            world.setBlockAndUpdate(wall.above(), Blocks.STONE.defaultBlockState());
            WheelAcceptance.lobby(owner, cat);
            var invitation = open(guest);
            if (invitation.answer().stream().anyMatch(a -> !a.id().equals("visitor_menu")
                    && !a.id().equals("fun_accept") && !a.id().equals("fun_decline"))
                    || pick(guest, "life_pet")) throw new IllegalStateException("remote visitor gained extra actions");
            choose(guest, "fun_accept");
            if (!pick(owner, "fun_start")) throw new IllegalStateException("host could not start from the lobby");
            if (BoryaWindowServer.whose(owner) != null) throw new IllegalStateException("owner camera during hide-and-seek");
            hiddenMenu(guest, cat);
            choose(owner, "fun_leave");
            if (BoryaWindowServer.whose(owner) != cat || Pastimes.busy(cat)
                    || open(guest).answer().stream().anyMatch(a -> a.id().startsWith("fun_")))
                throw new IllegalStateException("wrong permissions after the game");
            System.out.println("CI_SHARED_GAME_WHEEL_OK");
        } finally {
            Pastimes.cancel(cat);
            guest.setPos(saved.x, saved.y, saved.z);
            world.setBlockAndUpdate(wall, lower);
            world.setBlockAndUpdate(wall.above(), upper);
        }
    }

    public static void verify(ServerPlayer alpha, ServerPlayer beta, BoryaEntity first, BoryaEntity second) {
        PastimeSoloProbe.verify(alpha, beta, first);
        var world = alpha.serverLevel();
        var tile = first.blockPosition().below().south(2);
        var other = second.blockPosition().below().south(2);
        var before = world.getBlockState(tile);
        var beside = world.getBlockState(other);
        var a = first.bag().getItem(0);
        var b = second.bag().getItem(0);
        int lessonA = first.fish().angling.lessons, lessonB = second.fish().angling.lessons;
        try {
            personal(alpha, beta, second);
            world.setBlockAndUpdate(tile, Blocks.WATER.defaultBlockState());
            world.setBlockAndUpdate(other, Blocks.WATER.defaultBlockState());
            first.bag().setItem(0, new ItemStack(Items.FISHING_ROD));
            second.bag().setItem(0, new ItemStack(Items.FISHING_ROD));
            first.fish().angling.lessons = 3;
            second.fish().angling.lessons = 3;
            if (!Pastimes.choose(first, alpha, "fun_new_FISH") || Pastimes.choose(first, alpha, "fun_pairs")
                    || !Pastimes.choose(second, beta, "fun_pair") || !Pastimes.choose(first, alpha, "fun_pairs")
                    || !Pastimes.busy(first) || !Pastimes.busy(second)
                    || !Pastimes.choose(second, beta, "fun_leave") || Pastimes.busy(first) || Pastimes.busy(second)) {
                throw new IllegalStateException("two fishing teams and clean cancellation");
            }
            System.out.println("CI_PASTIME_INVITES_OK");
        } finally {
            Pastimes.cancel(first);
            Pastimes.cancel(second);
            first.fish().angling.lessons = lessonA;
            second.fish().angling.lessons = lessonB;
            first.bag().setItem(0, a);
            second.bag().setItem(0, b);
            world.setBlockAndUpdate(tile, before);
            world.setBlockAndUpdate(other, beside);
        }
    }
}
