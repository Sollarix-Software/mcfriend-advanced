package net.donila.friend.home;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class HomeGuess extends HomeSurvey {
    public static final double BASIS = -2.74;
    public static final double STOCK = 0.05;
    public static final double NATURE = -0.33;
    public static final double LIVED_IN_WEIGHT = 1.2;
    public static final double LIVED_IN_BEHIND = 1200.0;

    private HomeGuess() {
    }

    public static HomeGuess.Tier tier(double p) {
        HomeGuess.Tier result = HomeGuess.Tier.BUILDING;

        for (HomeGuess.Tier with : HomeGuess.Tier.values()) {
            if (p >= with.offFrom) {
                result = with;
            }
        }

        return result;
    }

    public static HomeGuess.Tier tier(double p, HomeGuess.Tier was) {
        if (was == null) {
            return tier(p);
        }

        HomeGuess.Tier[] all = HomeGuess.Tier.values();
        int i = was.ordinal();

        while (i + 1 < all.length && p >= all[i + 1].offFrom + 0.05) {
            i++;
        }

        while (i > 0 && p < all[i].offFrom - 0.05) {
            i--;
        }

        return all[i];
    }

    public static String word(int clue) {
        StringBuilder s = new StringBuilder();

        for (HomeGuess.Clue by : HomeGuess.Clue.values()) {
            if ((clue & by.bit()) != 0) {
                s.append(s.length() == 0 ? "" : ", ").append(by.word2);
            }
        }

        return s.toString();
    }

    public static String material2(float[] share) {
        List<HomeGuess.Material> orderly = new ArrayList<>(java.util.Arrays.asList(HomeGuess.Material.values()));
        orderly.sort(Comparator.<HomeGuess.Material>comparingDouble(mX -> share[mX.ordinal()]).reversed());
        StringBuilder s = new StringBuilder();

        for (HomeGuess.Material m : orderly) {
            if (share[m.ordinal()] >= 0.05F) {
                s.append(s.length() == 0 ? "" : ", ").append(String.format(Locale.ROOT, "%s %.0f%%", m.word2, share[m.ordinal()] * 100.0F));
            }
        }

        return s.toString();
    }

    public static double chance(HomeGuess.Features p) {
        double sum = -2.74;

        for (HomeGuess.Clue by : HomeGuess.Clue.values()) {
            if (p.exists(by)) {
                sum += by.weight;
            }
        }

        for (HomeGuess.Material m : HomeGuess.Material.values()) {
            sum += m.weight * p.share2(m);
        }

        sum += -0.33 * p.nature();
        sum += 1.2 * p.livedIn();
        return 1.0 / (1.0 + Math.exp(-sum));
    }

    public static boolean inside(Zones.Zone zones, double px, double pz) {
        double[] x = zones.x();
        double[] z = zones.z();
        int n = x.length;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) {
                return false;
            }
        }

        return true;
    }

    static double min(double[] a) {
        double m = Double.MAX_VALUE;

        for (double v : a) {
            m = Math.min(m, v);
        }

        return m;
    }

    static double max(double[] a) {
        double m = -Double.MAX_VALUE;

        for (double v : a) {
            m = Math.max(m, v);
        }

        return m;
    }

    public enum Material {
        HANDY("подручное", -0.74),
        STONE("камень", -0.08),
        TREE("дерево", 0.0),
        PROCESSED("обработанное", 0.53);

        public final String word2;
        public final double weight;

        Material(String word2, double weight) {
            this.word2 = word2;
            this.weight = weight;
        }
    }

    public record Score(Zones.Zone zones, HomeGuess.Features features, double chance) {
        public int clue() {
            return this.features.clue();
        }

        public HomeGuess.Tier tier() {
            return HomeGuess.tier(this.chance);
        }

        public boolean home() {
            return this.tier() == HomeGuess.Tier.HOME;
        }

        public boolean exists(HomeGuess.Clue by) {
            return this.features.exists(by);
        }

        public String word() {
            return HomeGuess.word(this.clue());
        }

        public String material2() {
            return HomeGuess.material2(this.features.share());
        }
    }

    public record Features(int clue, float[] share, int area, float nature, float livedIn, float foreign) {
        public boolean exists(HomeGuess.Clue by) {
            return (this.clue & by.bit()) != 0;
        }

        public float share2(HomeGuess.Material m) {
            return this.share[m.ordinal()];
        }
    }

    public enum Tier {
        BUILDING("ПОСТРОЙКА", "просто постройка", 0.0),
        SHACK("ВРЕМЯНКА", "времянка", 0.2),
        ALMOST_HOME("ПОЧТИ_ДОМ", "почти дом", 0.5),
        HOME("ДОМ", "дом", 0.8);

        public final String savedName;

        public static Tier fromSavedName(String name) {
            for (Tier value : values()) {
                if (value.savedName.equals(name)) {
                    return value;
                }
            }
            return valueOf(name);
        }

        public final String word2;
        public final double offFrom;

        Tier(String savedName, String word2, double offFrom) {
            this.savedName = savedName;
            this.word2 = word2;
            this.offFrom = offFrom;
        }
    }

    public enum Clue {
        WALL("стены", 0.0),
        BOX("коробка", 0.69),
        ROOF("крыша", 0.62),
        DOOR("дверь", 0.45),
        WINDOW("окна", 0.52),
        BED("кровать", 1.0),
        CHEST("сундуки", 0.79),
        THING("вещи в сундуках", 0.06),
        CRAFTING_TABLE("верстак", 0.515),
        FURNACE("печь", 0.515),
        LIGHT_N("свет", 0.26),
        DECOR("декор", 0.72),
        CRAMPED("тесно", -0.31),
        WALLED("замуровано", -0.83),
        SPENDS_NIGHT("ночует тут", 1.5);

        public final String word2;
        public final double weight;

        Clue(String word2, double weight) {
            this.word2 = word2;
            this.weight = weight;
        }

        public int bit() {
            return 1 << this.ordinal();
        }
    }
}
