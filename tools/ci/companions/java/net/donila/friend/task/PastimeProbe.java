package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Two connected players on the server probe's temporary stone platform. */
public final class PastimeProbe {
    private PastimeProbe() {}

    public static void verify(ServerPlayer alpha, ServerPlayer beta, BoryaEntity first, BoryaEntity second) {
        var world = alpha.serverLevel();
        var tile = first.blockPosition().below().south(2);
        var other = second.blockPosition().below().south(2);
        var before = world.getBlockState(tile);
        var beside = world.getBlockState(other);
        var a = first.bag().getItem(0);
        var b = second.bag().getItem(0);
        int lessonA = first.fish().angling.lessons, lessonB = second.fish().angling.lessons;
        try {
            if (Pastimes.choose(second, alpha, "fun_fish_teach") || Pastimes.choose(second, alpha, "fun_new_HUNT")
                    || !Pastimes.choose(second, alpha, "fun_new_HIDE") || Pastimes.busy(second)
                    || Pastimes.choose(second, alpha, "fun_start") || !Pastimes.choose(second, beta, "fun_accept")
                    || !Pastimes.choose(second, alpha, "fun_start") || !Pastimes.hidden(second, alpha)
                    || !Pastimes.choose(second, alpha, "fun_leave") || Pastimes.hidden(second, alpha)
                    || Pastimes.busy(second)) throw new IllegalStateException("guest consent and search protection");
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
