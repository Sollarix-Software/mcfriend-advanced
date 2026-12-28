package net.donila.friend.home;
import java.util.ArrayList;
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

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zones2.size());

        for (HomeZones.Zone z2 : this.zones2) {
            buf.writeVarInt(z2.x().length);

            for (int i = 0; i < z2.x().length; i++) {
                buf.writeFloat(z2.x()[i]);
                buf.writeFloat(z2.z()[i]);
            }

            buf.writeVarInt(z2.lower());
            buf.writeVarInt(z2.top());
            buf.writeFloat(z2.chance());
            buf.writeVarInt(z2.clue());

            for (float share2 : z2.share()) {
                buf.writeFloat(share2);
            }

            buf.writeFloat(z2.nature());
            buf.writeFloat(z2.livedIn());
            buf.writeVarInt(z2.borya() + 1);
        }
    }

    private static HomeZones read(FriendlyByteBuf buf) {
        int howMany = buf.readVarInt();
        List<HomeZones.Zone> zones2 = new ArrayList<>(howMany);

        for (int k = 0; k < howMany; k++) {
            int n = buf.readVarInt();
            float[] x = new float[n];
            float[] z = new float[n];

            for (int i = 0; i < n; i++) {
                x[i] = buf.readFloat();
                z[i] = buf.readFloat();
            }

            int lower = buf.readVarInt();
            int top = buf.readVarInt();
            float chance = buf.readFloat();
            int clue = buf.readVarInt();
            float[] share = new float[HomeGuess.Material.values().length];

            for (int i = 0; i < share.length; i++) {
                share[i] = buf.readFloat();
            }

            float nature = buf.readFloat();
            float livedIn = buf.readFloat();
            zones2.add(new HomeZones.Zone(x, z, lower, top, chance, clue, share, nature, livedIn, buf.readVarInt() - 1));
        }

        return new HomeZones(zones2);
    }

    public record Zone(float[] x, float[] z, int lower, int top, float chance, int clue, float[] share, float nature, float livedIn, int borya) {
    }
}
