package net.donila.friend.diary;

public abstract class DiaryClock {
    public static String timeTo(long clock) {
        long tr = Math.floorMod(clock, 24000L);
        if (tr < 500L || tr >= 23000L) {
            return "рассвет";
        } else if (tr < 4000L) {
            return "утро";
        } else if (tr < 5500L) {
            return "почти день";
        } else if (tr < 7500L) {
            return "день";
        } else if (tr < 10500L) {
            return "вторая половина дня";
        } else if (tr < 13000L) {
            return "вечер";
        } else {
            return tr < 22000L ? "ночь" : "перед рассветом";
        }
    }

}
