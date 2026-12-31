package net.donila.friend.debug;

import net.minecraft.SharedConstants;
import net.minecraft.commands.Commands;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.permissions.PermissionSet;

/** Exercise both /borya predicates on the same serverless source used to inspect the command tree. */
public final class CommandSyncAcceptance {
    private CommandSyncAcceptance() {}

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        check(PermissionSet.NO_PERMISSIONS, false);
        check(PermissionSet.ALL_PERMISSIONS, true);
        System.out.println("CI_COMMAND_SYNC_OK");
    }

    private static void check(PermissionSet permissions, boolean operator) {
        var source = Commands.createCompilationContext(permissions);
        if (source.getServer() != null || source.getPlayer() != null) {
            throw new AssertionError("Expected a serverless command source");
        }
        if (BoryaCommand.canUseRoot(source) != (CompanionCommands.FOR_KIDS || operator)
                || BoryaCommand.canManageAi(source) != operator) {
            throw new AssertionError("Wrong /borya permissions during command sync, operator=" + operator);
        }
    }
}
