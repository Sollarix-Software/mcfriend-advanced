package net.donila.friend.skills;

/** Идентификаторы новых узлов в основной ветке «Боря». */
public final class BoryaSkills {
    public static final String BAG_II = "bag_2";
    public static final String BAG_III = "bag_3";
    public static final String BUILD_I = "build_fence";
    public static final String BUILD_II = "build_wall";

    public static int bagSlots() {
        if (learned(BAG_III)) return 27;
        return learned(BAG_II) ? 18 : 9;
    }

    public static boolean learned(String id) {
        return OpenSkills.opens("borya", id);
    }

    public static final String BED = "грядка";
    public static final String BEAST = "звери";

    private BoryaSkills() {
    }
}
