package net.donila.friend.talk;

import java.util.Comparator;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class BoryaChat extends CompanionChat {
    private final ServerPlayerEntity from;

    private BoryaChat(ServerPlayerEntity from) { this.from = from; }

    public static void onMessage(ServerPlayerEntity from, String message) {
        if (from.isSpectator()) return;
        MinecraftServer server = from.getServerWorld().getServer();
        if (server.isOnThread()) new BoryaChat(from).request(server, message);
        else server.execute(() -> new BoryaChat(from).request(server, message));
    }

    @Override java.util.UUID listener() { return from.getUuid(); }

    @Override boolean connected() {
        return net.donila.friend.entity.Companions.connected(from);
    }

    @Override BoryaEntity closest(double maxDistance) {
        return from.getServerWorld().getEntitiesByType(ModEntities.BORYA, candidate ->
                canAnswer((BoryaEntity) candidate, maxDistance))
            .stream().map(BoryaEntity.class::cast).min(Comparator.comparingDouble(from::squaredDistanceTo)).orElse(null);
    }

    @Override void deliver(BoryaEntity borya, String text) {
        Platform.get().sendToPlayer(from, new ChatReply(borya.getName().getString(), text));
    }

    @Override boolean canAnswer(BoryaEntity borya, double maxDistance) {
        return borya.allowsControl(from) && from.isAlive() && !from.isSpectator() && borya.isAlive() && !borya.isSleeping() && !borya.inFaint()
            && borya.getEntityWorld() == from.getEntityWorld() && borya.squaredDistanceTo(from) <= maxDistance;
    }
}
