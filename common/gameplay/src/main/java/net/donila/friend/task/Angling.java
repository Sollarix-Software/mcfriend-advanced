package net.donila.friend.task;

import net.donila.friend.platform.CompanionTag;

/** Only completed catches survive a reload. Never replay a cast or a tournament on load. */
final class Angling {
    int lessons, catches, treasure, wins;
    String water = "";
    int x, y, z;
    final int[] fish = new int[4];
    long invited;

    int level() { return PastimeRules.level(lessons, catches); }

    void catchItem(int points, int kind) {
        if (points <= 0) return;
        if (catches < Integer.MAX_VALUE) catches++;
        if (points == 5 && treasure < Integer.MAX_VALUE) treasure++;
        if (kind >= 0 && kind < fish.length && fish[kind] < Integer.MAX_VALUE) fish[kind]++;
    }

    int favorite() {
        int result = -1;
        for (int i = 0; i < fish.length; i++) if (fish[i] > 0 && (result < 0 || fish[i] > fish[result])) result = i;
        return result;
    }

    void save(CompanionTag state) {
        CompanionTag tag = new CompanionTag();
        tag.putInt("Lessons", lessons);
        tag.putInt("Catches", catches);
        tag.putInt("Treasure", treasure);
        tag.putInt("Wins", wins);
        tag.putIntArray("Kinds", fish.clone());
        tag.putString("Lake", water);
        tag.putIntArray("Shore", new int[]{x, y, z});
        state.put("CompanionFishing", tag);
    }

    void load(CompanionTag state) {
        CompanionTag tag = state.child("CompanionFishing");
        lessons = Math.min(3, Math.max(0, tag.getInt("Lessons")));
        catches = Math.max(0, tag.getInt("Catches"));
        treasure = Math.min(catches, Math.max(0, tag.getInt("Treasure")));
        wins = Math.max(0, tag.getInt("Wins"));
        int[] kinds = tag.getIntArray("Kinds");
        for (int i = 0; i < fish.length; i++) fish[i] = i < kinds.length ? Math.max(0, kinds[i]) : 0;
        int[] shore = tag.getIntArray("Shore");
        water = shore.length == 3 ? tag.getString("Lake") : "";
        if (!water.isEmpty()) {
            x = shore[0]; y = shore[1]; z = shore[2];
        }
    }
}
