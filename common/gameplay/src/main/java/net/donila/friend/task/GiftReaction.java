package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;

/** A gift is displayed only until the response or hand-off completes. */
abstract class GiftReaction extends GiftAccess implements Task {
    int takeIn;
    int lookWith2;

    static boolean ready(int age, int started, boolean facing) {
        return facing || age - started >= 12;
    }

    final boolean inspected(BoryaEntity who, int ticks) {
        int age = ErrandWorld.age(who);
        if (lookWith2 < 0) {
            if (!ready(age, takeIn, who.eyes().onPrepGoals())) return false;
            lookWith2 = age;
        }
        return age - lookWith2 >= ticks;
    }

    static boolean pieceWithHold(BoryaEntity who) {
        String text = who.bubble().text();
        return text != null && text.toLowerCase(Locale.ROOT).contains("держи");
    }

    final void release(BoryaEntity who) {
        Gaze.release2(who, hand);
        Gaze.release2(who, you);
        you = null;
        hand = null;
    }
}
