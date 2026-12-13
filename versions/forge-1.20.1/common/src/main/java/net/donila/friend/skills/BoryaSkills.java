package net.donila.friend.skills;

/** Идентификаторы новых узлов в основной ветке «Боря». */
public final class BoryaSkills {
    public static final String BED = "грядка";
    public static final String BEAST = "звери";

    public static final String FIRST_AID = "first_aid";
    public static final String RETURN_ITEMS = "return_items";

    public static boolean learned(String id) {
        return OpenSkills.opens("borya", id);
    }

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
