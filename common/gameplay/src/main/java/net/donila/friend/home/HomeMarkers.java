package net.donila.friend.home;
import java.util.ArrayList;
import java.util.List;

/** Shared map markers, independent of the loader's packet codec. */
public final class HomeMarkers {
    private HomeMarkers() {}

    public static final int HOME_ROLE = 10;
    public static final int CAMP_ROLE = 11;
    public static final int OLD_HOME_ROLE = 12;

    public static HomeZones from(HomeMemory memory) {
        if (memory == null) {
            return new HomeZones(List.of());
        }
        List<HomeZones.Zone> zones2 = new ArrayList<>();
        float[] emptyFraction = new float[HomeGuess.Material.values().length];
        HomeMemory.Home primary = memory.primaryHome();
        if (primary != null && primary.cornerX().length >= 3) {
            zones2.add(new HomeZones.Zone(
                primary.cornerX(), primary.cornerZ(), primary.lower(), primary.top(),
                1.0F, 0, emptyFraction, 0.0F, 0.0F, HOME_ROLE
            ));
        }
        HomeMemory.Home time = memory.temporaryHome();
        if (time != null && time.cornerX().length >= 3) {
            zones2.add(new HomeZones.Zone(
                time.cornerX(), time.cornerZ(), time.lower(), time.top(),
                0.5F, 0, emptyFraction, 0.0F, 0.0F, CAMP_ROLE
            ));
        }
        for (HomeMemory.OldHome st : memory.old()) {
            float x0 = (float)(st.x() - 10.0);
            float x1 = (float)(st.x() + 10.0);
            float z0 = (float)(st.z() - 10.0);
            float z1 = (float)(st.z() + 10.0);
            int y = primary != null ? primary.lower() : 62;
            zones2.add(new HomeZones.Zone(
                new float[]{x0, x1, x1, x0}, new float[]{z0, z0, z1, z1}, y, y + 6,
                0.0F, 0, emptyFraction, 0.0F, 0.0F, OLD_HOME_ROLE
            ));
        }
        return new HomeZones(zones2);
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

}
