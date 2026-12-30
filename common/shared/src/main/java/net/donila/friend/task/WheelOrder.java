package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.server.level.ServerPlayer;

/** An optional order offered on the wheel and scheduled by the same companion. */
public interface WheelOrder extends Task {
    java.util.UUID requester();
    WheelShow.Answer action(ServerPlayer player, BoryaEntity who);
    boolean choose(ServerPlayer player, BoryaEntity who, String id);
}
