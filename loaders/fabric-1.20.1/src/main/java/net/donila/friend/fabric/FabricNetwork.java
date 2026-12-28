package net.donila.friend.fabric;

import net.donila.friend.platform.Network;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Fabric implementation of the networking services used by the shared code. */
public final class FabricNetwork implements Network {

    private final java.util.Map<Class<?>, Type<?>> outgoing = new java.util.HashMap<>();
    private final java.util.Map<Class<?>, Type<?>> incoming = new java.util.HashMap<>();

    @Override
    public <T extends Payload> void s2c(Type<T> type) {
        outgoing.put(type.message(), type);
    }

    @Override
    public <T extends Payload> void c2s(Type<T> type) {
        incoming.put(type.message(), type);
    }

    @Override
    public <T extends Payload> void onServer(Class<T> message, Handler<T> handler) {
        Type<?> type = incoming.get(message);
        ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, connection, buf, sender) -> {
            T payload = message.cast(type.reader().read(buf));
            server.execute(() -> handler.handle(payload, new ServerContext(server, player)));
        });
    }

    @Override
    public <T extends Payload> void onClient(Class<T> message, Handler<T> handler) {
        Type<?> type = outgoing.get(message);
        ClientPlayNetworking.registerGlobalReceiver(type.id(), (client, connection, buf, sender) -> {
            T payload = message.cast(type.reader().read(buf));
            client.execute(() -> handler.handle(payload, new ClientContext(client)));
        });
    }

    private record ServerContext(MinecraftServer server, ServerPlayer player) implements Context {
        @Override
        public Minecraft client() {
            return null;
        }

        @Override
        public void execute(Runnable task) {
            server.execute(task);
        }
    }

    private record ClientContext(Minecraft client) implements Context {
        @Override
        public MinecraftServer server() {
            return null;
        }

        @Override
        public ServerPlayer player() {
            return null;
        }

        @Override
        public void execute(Runnable task) {
            client.execute(task);
        }
    }
}
