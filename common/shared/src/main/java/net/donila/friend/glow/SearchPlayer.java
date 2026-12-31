package net.donila.friend.glow;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class SearchPlayer extends SearchSight {
    private final ServerPlayer player;

    public SearchPlayer(ServerPlayer player) { this.player = player; }
    static SearchPlayer find(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        return player == null ? null : new SearchPlayer(player);
    }

    static int ticks(MinecraftServer server) { return server.getTickCount(); }
    static UUID id(BoryaEntity borya) { return borya.getUUID(); }
    UUID id() { return player.getUUID(); }
    long time() { return player.serverLevel().getGameTime(); }
    void send(TrackPayload packet) { Platform.get().sendToPlayer(player, packet); }
    void tell(String text) {
        player.displayClientMessage(Component.literal(PlayerLanguage.tr(player, text)), true);
    }

    @Override BoryaEntity candidate() { return BoryaWindowServer.whose(player); }
    @Override boolean inWorld(BoryaEntity who) { return who.level() == player.level(); }
    @Override boolean allowed(BoryaEntity who) { return net.donila.friend.entity.SharedAccess.orders(who, id())
        && !net.donila.friend.task.Pastimes.hidden(who, player); }
    @Override double distance(BoryaEntity who) { return player.distanceTo(who); }
    @Override boolean visible(BoryaEntity who) { return player.hasLineOfSight(who); }
    @Override boolean inView(BoryaEntity borya) {
        Vec3 eyes = player.getEyePosition();
        Vec3 center = borya.getBoundingBox().getCenter();
        return Locator.inView(center.x - eyes.x, center.y - eyes.y, center.z - eyes.z,
            player.getYRot(), player.getXRot());
    }
}
