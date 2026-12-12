package net.donila.friend.home;


import net.donila.friend.platform.Network;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
public record HomeZones(List<HomeZones.Zone> zones2) implements Network.Payload {
    public static final ResourceLocation ID = McFriend.id("home_zones");
    public static HomeZones from(List<HomeGuess.Score> scores) {
        return from(scores, null);
    }

    public static HomeZones from(List<HomeGuess.Score> scores, HomeMemory.Home home) {
        List<HomeZones.Zone> zones2 = new ArrayList<>();

        for (HomeGuess.Score o : scores) {
            float[] x = new float[o.zones().x().length];
            float[] z = new float[x.length];

            for (int i = 0; i < x.length; i++) {
                x[i] = (float)o.zones().x()[i];
                z[i] = (float)o.zones().z()[i];
            }

            zones2.add(
                new HomeZones.Zone(
                    x,
                    z,
                    o.zones().lower(),
                    o.zones().top(),
                    (float)o.chance(),
                    o.clue(),
                    (float[])o.features().share().clone(),
                    o.features().nature(),
                    o.features().livedIn(),
                    home != null && HomeGuess.inside(o.zones(), home.x(), home.z()) ? home.tier().ordinal() : -1
                )
            );
        }

        return new HomeZones(zones2);
    }

    public ResourceLocation id() {
        return ID;
    }

    public void write(FriendlyByteBuf buf) {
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

    public static HomeZones read(FriendlyByteBuf buf) {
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
