package net.donila.friend.task;
import net.donila.friend.entity.BoryaEntity;

abstract class GiftAvailability {
    static boolean free(BoryaEntity who) {
        Task task2 = who.tasks().current();
        return !ErrandWorld.wet(who)
            && (
                task2 == null
                    || task2 instanceof NothingToDo
                    || task2 instanceof HomeIdle
                    || task2 instanceof AtEntrance
                    || task2 instanceof Pickup
                    || task2 instanceof Tell
                    || task2 instanceof Afar
                    || task2 instanceof Flower
                    || task2 instanceof Blocks
                    || Follow.standsWithYou(who)
            );
    }

    static boolean trouble(BoryaEntity who) {
        Task task2 = who.tasks().current();
        return who.isSleeping()
            || who.angry()
            || task2 instanceof Foe
            || task2 instanceof Fight
            || task2 instanceof Boom
            || task2 instanceof Faint
            || task2 instanceof Fallen
            || task2 instanceof Fear
            || task2 instanceof WalledIn
            || task2 instanceof Sleep;
    }

}
