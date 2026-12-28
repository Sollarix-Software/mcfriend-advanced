package net.donila.friend.nodes.built;

public final class Belts {
    private Belts() {
    }

    public static double[] of(String meter) {
        switch (meter) {
            case "сытость": return new double[]{3.0, 5.0, 7.0};
            case "отношения": return new double[]{1.0, 4.0, 6.0, 8.0};
            case "желание внимания": return new double[0];
            default: throw new IllegalArgumentException("показателя «" + meter + "» словарь нод не знает — правь пояса в ноды.html");
        }
    }
}
