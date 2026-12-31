package net.donila.friend.glow;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.text.LiteralText;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class SearchPlayer extends SearchSight {
    private final ServerPlayerEntity player;

    public SearchPlayer(ServerPlayerEntity player) { this.player = player; }
    static SearchPlayer find(MinecraftServer server, UUID id) {
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
        return player == null ? null : new SearchPlayer(player);
    }

    static int ticks(MinecraftServer server) { return server.getTicks(); }
    static UUID id(BoryaEntity borya) { return borya.getUuid(); }
    UUID id() { return player.getUuid(); }
    long time() { return player.getServerWorld().getTime(); }
    void send(TrackPayload packet) { Platform.get().sendToPlayer(player, packet); }
    void tell(String text) {
        player.sendMessage(new LiteralText(PlayerLanguage.tr(player, text)), true);
    }

    @Override BoryaEntity candidate() { return BoryaWindowServer.whose(player); }
    @Override boolean inWorld(BoryaEntity who) { return who.getEntityWorld() == player.getEntityWorld(); }
    @Override boolean allowed(BoryaEntity who) { return net.donila.friend.entity.SharedAccess.orders(who, id())
        && !net.donila.friend.task.Pastimes.hidden(who, player); }
    @Override double distance(BoryaEntity who) { return player.distanceTo(who); }
    @Override boolean visible(BoryaEntity who) { return player.canSee(who); }
    @Override boolean inView(BoryaEntity borya) {
        Vec3d eyes = player.getCameraPosVec(1.0F);
        Vec3d center = borya.getBoundingBox().getCenter();
        return Locator.inView(center.x - eyes.x, center.y - eyes.y, center.z - eyes.z,
            player.yaw, player.pitch);
    }
}
