package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.McFriend;

/** Prefer the former owner's pick, then the held pick, then a bag slot. */
abstract class LessonPick<T> {
    abstract T main(BoryaEntity who);
    abstract T none();
    abstract boolean empty(T stack);
    abstract boolean owner(T stack);
    abstract boolean pick(T stack);
    abstract int slots(BoryaEntity who);
    abstract T item(BoryaEntity who, int i);
    abstract String name(T stack);
    abstract void stash(BoryaEntity who,T stack);
    abstract void display(BoryaEntity who,T stack);

    T foundPickaxe(BoryaEntity who) {
        T hand = main(who);
        if (owner(hand)) return hand;
        T any = pick(hand) ? hand : none();
        for (int i = 0; i < slots(who); i++) {
            T stack = item(who, i);
            if (owner(stack)) return stack;
            if (empty(any) && pick(stack)) any = stack;
        }
        return any;
    }

    void equip(BoryaEntity who) {
        T pick = foundPickaxe(who);
        if (!empty(pick)) {
            T hand = main(who);
            if (!empty(hand)) stash(who, hand);
            display(who, pick);
            who.show2(true);
        }
        McFriend.LOGGER.info("Боря: учёба кирке — достаю кирку {}", empty(pick) ? "(кирки нет)" : name(pick));
    }
}
