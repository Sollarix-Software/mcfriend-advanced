package net.donila.friend.task;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.ToughAsNailsAccess;
import net.minecraft.world.entity.player.Player;

public final class ToughAsNails extends SurvivalReminders<Player> {
    public static void register() {
        FriendModules.register(ID, ID, ToughAsNails::new);
    }

    static Player recipient(BoryaEntity who, Map<UUID, Long> reminders) {
        return new ToughAsNails().nearest(who, reminders);
    }

    @Override boolean supportsTemperature() { return true; }
    @Override Iterable<? extends Player> players(BoryaEntity who) {
        return who.level().players();
    }
    @Override double distance(BoryaEntity who, Player player) {
        return who.distanceToSqr(player);
    }
    @Override UUID idOf(Player player) { return player.getUUID(); }
    @Override boolean eligible(BoryaEntity who, Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative()
            && who.allowsControl(player) && !who.refusesHelp(player);
    }
    @Override String temperature(ToughAsNailsAccess access, BoryaEntity who, Player player) {
        return access.temperature(player, who.level(), who.blockPosition());
    }
    @Override boolean tell(BoryaEntity who, Player player, String line) {
        return who.answer2(McFriend.id(line), player);
    }
}
