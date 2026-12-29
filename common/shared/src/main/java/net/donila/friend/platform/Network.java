package net.donila.friend.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Network callbacks are independent of the wire type used to register them. */
public interface Network extends PacketTransport {
    @FunctionalInterface
    interface Handler<T> {
        void handle(T payload, Context context);
    }

    /** Side-agnostic view of the packet context, so handler bodies read the same on both sides. */
    interface Context {

        MinecraftServer server();

        ServerPlayer player();

        Minecraft client();

        /** Run on the thread that owns this side. */
        void execute(Runnable task);
    }
}
