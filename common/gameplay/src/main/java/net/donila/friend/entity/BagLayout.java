package net.donila.friend.entity;

import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.skills.WorldSkills;

/** Keep menu indices separate from the persistent container indices. */
final class BagLayout {
    static final int HAND = SackRules.USUALLY2;
    static final int ARMOR = HAND + 1;
    static final int TOOLS = ARMOR + 4;
    static final int PLAYER = TOOLS + SackRules.IN_WINDOW.length + SackRules.BLOCK.length + SackRules.STOCK.length;

    interface AddSlot {
        void add(int index, int x, int y);
    }

    interface Transfer {
        boolean move(int start, int end, boolean reverse);
    }

    static void install(AddSlot storage, AddSlot hand, AddSlot armor, AddSlot equipment, AddSlot inventory, AddSlot hotbar) {
        for (int i = 0; i < HAND; i++) storage.add(i, 8 + i % 9 * 18, 18 + i / 9 * 18);
        hand.add(0, -30, 18);
        for (int i = 0; i < 4; i++) armor.add(i, -30, 48 + i * 18);
        int x = 8;
        for (int slot : SackRules.IN_WINDOW) {
            equipment.add(slot, x, 72);
            x += 18;
        }
        x = 8;
        for (int slot : SackRules.BLOCK) {
            equipment.add(slot, x, 90);
            x += 18;
        }
        for (int slot : SackRules.STOCK) {
            equipment.add(slot, x, 90);
            x += 18;
        }
        for (int i = 0; i < 27; i++) inventory.add(i + 9, 8 + i % 9 * 18, 121 + i / 9 * 18);
        for (int i = 0; i < 9; i++) hotbar.add(i, 8 + i * 18, 179);
    }

    static int visible(BoryaEntity owner) {
        if (owner == null) return HomeSkillNetwork.slots();
        try (WorldSkills.Scope scope = WorldSkills.activate(owner)) {
            return BoryaSkills.bagSlots();
        }
    }

    static boolean transfer(int slot, int size, BoryaEntity owner, Transfer action) {
        return slot < PLAYER ? action.move(PLAYER, size, true) : action.move(0, visible(owner), false);
    }

    static boolean mayOpen(boolean sneaking, boolean creative, boolean spectator) {
        return sneaking && creative && !spectator;
    }

    static boolean mayEdit(boolean creative, boolean spectator, boolean alive, boolean companionAlive,
                           boolean sameWorld, double distanceSquared, boolean allowed) {
        return creative && !spectator && alive && companionAlive && sameWorld && distanceSquared <= 64.0 && allowed;
    }
}
