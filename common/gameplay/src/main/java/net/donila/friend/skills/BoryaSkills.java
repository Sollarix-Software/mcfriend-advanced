package net.donila.friend.skills;

import static net.donila.friend.skills.HomeSkillLayout.HOME;

/** Идентификаторы новых узлов в основной ветке «Боря». */
public final class BoryaSkills {
    public static final String BAG_II = "bag_2";
    public static final String BAG_III = "bag_3";
    public static final String BUILD_UNLOCK = "build_unlock";
    public static final String FRIENDSHIP_UNLOCK = FriendshipRules.UNLOCK;
    public static final String BUILD_I = "build_fence";
    public static final String BUILD_II = "build_wall";

    public static final String TACZ_SINGLE = "tacz_single";
    public static final String TACZ_RELOAD = "tacz_reload";
    public static final String TACZ_SEQUENCE = "tacz_sequence";

    static int homeSkillCount() {
        return HOME.length;
    }

    static String homeSkill(int index) {
        return index >= 0 && index < HOME.length ? HOME[index] : null;
    }

    public static int homeSkillIndex(String id) {
        for (int i = 0; i < HOME.length; i++) {
            if (HOME[i].equals(id)) return i;
        }
        return -1;
    }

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
        if (FIRST_AID.equals(id)) return 1;
        if (RETURN_ITEMS.equals(id)) return 2;
        return 0;
    }

    public static String fromBit(int bit) {
        if (bit == 1) return FIRST_AID;
        if (bit == 2) return RETURN_ITEMS;
        return null;
    }

    private BoryaSkills() {
    }
}
