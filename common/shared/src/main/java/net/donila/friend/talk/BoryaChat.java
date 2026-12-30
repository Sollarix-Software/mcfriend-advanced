package net.donila.friend.talk;

import java.util.Comparator;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class BoryaChat extends CompanionChat {
    private final ServerPlayer from;

    private BoryaChat(ServerPlayer from) { this.from = from; }

    public static void onMessage(ServerPlayer from, String message) {
        if (from.isSpectator()) return;
        MinecraftServer server = from.serverLevel().getServer();
        if (server.isSameThread()) new BoryaChat(from).request(server, message);
        else server.execute(() -> new BoryaChat(from).request(server, message));
    }

    @Override java.util.UUID listener() { return from.getUUID(); }

    @Override boolean connected() {
        return net.donila.friend.entity.Companions.connected(from);
    }

    @Override BoryaEntity closest(double maxDistance) {
        return from.serverLevel().getEntities(ModEntities.BORYA, candidate ->
                canAnswer(candidate, maxDistance))
            .stream().min(Comparator.comparingDouble(from::distanceToSqr)).orElse(null);
    }

    @Override void deliver(BoryaEntity borya, String text) {
        Platform.get().sendToPlayer(from, new ChatReply(borya.getName().getString(), text));
    }

    @Override boolean canAnswer(BoryaEntity borya, double maxDistance) {
        return from.isAlive() && !from.isSpectator() && borya.allowsControl(from) && borya.isAlive() && !borya.isSleeping() && !borya.inFaint()
            && borya.level() == from.level() && borya.distanceToSqr(from) <= maxDistance;
    }
}
