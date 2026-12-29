package net.donila.friend.home;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record HomeZones(List<HomeZones.Zone> zones2) implements WirePacket {
    public static final PacketKind<HomeZones> KIND = new PacketKind<>(
        HomeZones.class, McFriend.id("home_zones"), (buf, packet) -> packet.write(buf), HomeZones::read);

    @Override public PacketKind<?> kind() { return KIND; }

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

    public void write(FriendlyByteBuf buf) { ZoneCodec.write(buf, this); }

    public static HomeZones read(FriendlyByteBuf buf) { return ZoneCodec.read(buf); }

    public record Zone(float[] x, float[] z, int lower, int top, float chance, int clue, float[] share, float nature, float livedIn, int borya) {
    }
}
