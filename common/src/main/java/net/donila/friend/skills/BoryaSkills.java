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

    public static final String FIRST_AID = "first_aid";
    public static final String RETURN_ITEMS = "return_items";

    public static int bit(String id) {
        return switch (id) {
            case FIRST_AID -> 1;
            case RETURN_ITEMS -> 2;
            default -> 0;
        };
    }

    public static String fromBit(int bit) {
        return switch (bit) {
            case 1 -> FIRST_AID;
            case 2 -> RETURN_ITEMS;
            default -> null;
        };
    }

    private BoryaSkills() {
    }
}
