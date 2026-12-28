package net.donila.friend.home;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HomeZones(List<HomeZones.Zone> zones2) implements CustomPacketPayload {
    public static final Type<HomeZones> TYPE = new Type(McFriend.id("home_zones"));
    public static final StreamCodec<FriendlyByteBuf, HomeZones> CODEC = CustomPacketPayload.codec(HomeZones::write, HomeZones::read);

    public static final int HOME_ROLE = HomeMarkers.HOME_ROLE;
    public static final int CAMP_ROLE = HomeMarkers.CAMP_ROLE;
    public static final int OLD_HOME_ROLE = HomeMarkers.OLD_HOME_ROLE;

    public static HomeZones from(List<HomeGuess.Score> scores) {
        return from(scores, (HomeMemory.Home)null);
    }

    public static HomeZones from(List<HomeGuess.Score> scores, HomeMemory memory) {
        return HomeMarkers.from(memory);
    }

    public static HomeZones from(List<HomeGuess.Score> scores, HomeMemory.Home home) {
        return HomeMarkers.from(scores, home);
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) { ZoneCodec.write(buf, this); }

    public static HomeZones read(FriendlyByteBuf buf) { return ZoneCodec.read(buf); }

    public record Zone(float[] x, float[] z, int lower, int top, float chance, int clue, float[] share, float nature, float livedIn, int borya) {
    }
}
