package net.donila.friend.task;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.ToughAsNailsAccess;
import net.minecraft.entity.player.PlayerEntity;

public final class ToughAsNails extends SurvivalReminders<PlayerEntity> {
    public static void register() {
        FriendModules.register(ID, ID, ToughAsNails::new);
    }

    static PlayerEntity recipient(BoryaEntity who, Map<UUID, Long> reminders) {
        return new ToughAsNails().nearest(who, reminders);
    }

    @Override boolean supportsTemperature() { return false; }
    @Override Iterable<? extends PlayerEntity> players(BoryaEntity who) {
        return who.getEntityWorld().getPlayers();
    }
    @Override double distance(BoryaEntity who, PlayerEntity player) {
        return who.squaredDistanceTo(player);
    }
    @Override UUID idOf(PlayerEntity player) { return player.getUuid(); }
    @Override boolean eligible(BoryaEntity who, PlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative()
            && who.allowsControl(player) && !who.refusesHelp(player);
    }
    @Override String temperature(ToughAsNailsAccess access, BoryaEntity who, PlayerEntity player) {
        return "";
    }
    @Override boolean tell(BoryaEntity who, PlayerEntity player, String line) {
        return who.answer2(McFriend.id(line), player);
    }
}
