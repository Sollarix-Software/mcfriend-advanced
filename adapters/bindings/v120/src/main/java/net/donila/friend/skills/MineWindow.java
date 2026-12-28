package net.donila.friend.skills;


import net.donila.friend.platform.Network;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
public record MineWindow() implements Network.Payload {
    public static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return net.donila.friend.platform.Platform.get().canSend(player, ID);
    }

    public static void open(net.minecraft.server.level.ServerPlayer player) {
        SkillSync.sendNow(player);
        net.donila.friend.platform.Platform.get().sendToPlayer(player, new MineWindow());
    }

    public static final ResourceLocation ID = McFriend.id("mine_window_open");
    public ResourceLocation id() {
        return ID;
    }

    public void write(FriendlyByteBuf buf) {
    }

    public static MineWindow read(FriendlyByteBuf buf) {
        return new MineWindow();
    }
}
