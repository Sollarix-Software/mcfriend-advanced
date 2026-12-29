package net.donila.friend.debug;

import net.minecraft.world.item.Items;

public final class CommandAccessProbe {
    private CommandAccessProbe() {}

    public static void verify() {
        check(true, false, false, true, true);
        check(false, false, false, false, false);
        check(false, true, false, false, false);
        check(false, true, true, false, true);
        check(true, true, false, false, false);
        check(true, true, true, false, true);
        check(true, false, true, false, false);

        var helmet = SceneItems.helmet();
        var tag = helmet.getTag();
        if (!helmet.is(Items.LEATHER_HELMET) || helmet.isDamageableItem() || tag == null
                || !tag.getBoolean("Unbreakable") || (tag.getInt("HideFlags") & 4) == 0) {
            throw new AssertionError("scene helmet must be unbreakable with its tooltip hidden");
        }
    }

    private static void check(boolean player, boolean dedicated, boolean operator, boolean host, boolean expected) {
        boolean managesAi = CompanionCommands.canManageAi(dedicated, player, operator, host);
        if (managesAi != expected || BoryaCommand.rootAllowed(operator, managesAi)
                != (CompanionCommands.FOR_KIDS || operator || expected)) {
            throw new AssertionError("wrong /borya access for player=" + player + ", dedicated=" + dedicated
                + ", operator=" + operator + ", host=" + host);
        }
    }
}
