package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.platform.PositionText;

public final class Hide extends HideWorld {
    static final int RANK = 2;
    static final double NEARBY = 2.0;
    static final int STEPPED_TO = 2;
    static final double OFF_FROM_PLACE = 4.0;
    static final int GO = 1200;
    public static final String HID2 = "спрятался от дождя";
    private Shelter.Place place3;
    private int trip = -1;
    private int went;
    private boolean ended;
    private int steppedTo;
    static final double WITH_YOU_SHELTERED = 24.0;
    static final int DRY_AROUND = 4;

    @Override
    public String name() {
        return "укрыться";
    }

    @Override
    public int rank() {
        return 2;
    }

    @Override
    public String doing() {
        return this.place3 == null ? "" : "идёт в укрытие: " + this.place3.word();
    }

    public static boolean withByYouHid(BoryaEntity who) {
        if (who.switched("ходить за мной") && who.weather().outsideRain() && who.youStopped()) {
            ErrandWorld.Recipient target = new ErrandWorld.Recipient();
            target.player = who.nearbyOwner(-1.0);
            if (target.player != null && dryTowardYou(who, target)) {
                return false;
            }

            if (who.weather().inSheltered()) {
                return target.player == null || Math.hypot(who.getX() - target.player.getX(), who.getZ() - target.player.getZ()) <= 24.0;
            }

            Shelter.Place m = who.sheltered2().place3();
            return m != null
                && target.player != null
                && m.kind() != Shelter.Kind.THERE
                && Math.hypot(m.where().getX() + 0.5 - target.player.getX(), m.where().getZ() + 0.5 - target.player.getZ()) <= 24.0;
        } else {
            return false;
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Weather weather = who.weather();
        if (!weather.outsideRain() || who.ordered()) {
            return false;
        } else if (who.inPathHome()) {
            return false;
        } else if (who.switched("ходить за мной") && !withByYouHid(who)) {
            return false;
        } else {
            Shelter.Place m = who.sheltered2().place3();
            if (m != null && m.kind() != Shelter.Kind.THERE && !steppedTo2(who, m.where())) {
                boolean home = m.kind() == Shelter.Kind.HOME || m.kind() == Shelter.Kind.HOME_BY_FURNACE;

                boolean notThere = who.sheltered2().hid2() == null || Math.sqrt(ErrandWorld.distanceSquared(who.sheltered2().hid2(), m.where())) > 1.5;
                return !dry(who) || home && (notThere || Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(who), m.where())) > 4.5);
            } else {
                return false;
            }
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.place3 = who.sheltered2().place3();
        this.went = 0;
        this.ended = false;
        this.trip = -1;
        this.steppedTo = 0;
        if (this.place3 == null) {
            this.ended = true;
        } else {
            who.runsAway(true);
            who.withoutShovel(true);
            if (!ErrandWorld.send(who, this.place3.where())) {
                this.notSteppedTo(who, "ноги не взяли цель");
            } else {
                this.trip = who.trip();
                McFriend.LOGGER.info("Боря: иду в укрытие — {} ({})", this.place3.word(), PositionText.format(this.place3.where()));
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && this.place3 != null) {
            if (!ErrandWorld.level(who).isRaining() && !storm(who)) {
                if (this.go2(who)) {
                    who.stop();
                }

                this.ended = true;
                McFriend.LOGGER.info("Боря: дождь кончился — в укрытие не бегу");
            } else if (steppedTo2(who, this.place3.where())) {
                if (this.go2(who)) {
                    who.stop();
                }

                this.steppedToHereTo(who);
            } else if (!this.go2(who)) {
                double far = Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(who), this.place3.where()));
                if (far <= 2.0 && this.steppedTo < 2 && ErrandWorld.send(who, this.place3.where())) {
                    this.steppedTo++;
                    this.trip = who.trip();
                } else if (far <= 2.0 && dry(who)) {
                    this.steppedToHereTo(who);
                } else {
                    this.notSteppedTo(who, String.format(Locale.ROOT, "ноги встали в %.1f бл от места", far));
                }
            } else {
                if (++this.went > 1200) {
                    who.stop();
                    this.notSteppedTo(who, "за 60 с не дошёл");
                }
            }
        }
    }

    private void steppedToHereTo(BoryaEntity who) {
        this.ended = true;
        who.sheltered2().hid2(this.place3.where());
        who.aboutRain().hid2(who, this.place3.kind());
        who.diary().write(ErrandWorld.time(who), "спрятался от дождя", this.place3.kind().word2, "", 1, "укрыться", who.weather().now2().what().word2);
        McFriend.LOGGER.info("Боря: спрятался от дождя — {}", this.place3.kind().word2);
    }

    private void notSteppedTo(BoryaEntity who, String whySo) {
        this.ended = true;
        McFriend.LOGGER.info("Боря: до укрытия не дошёл — {}", whySo);
        who.sheltered2().failure(who, this.place3.where());
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        who.runsAway(false);
        who.withoutShovel(false);
        this.trip = -1;
        this.place3 = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    private boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    static {
        Diary.category2("спрятался от дождя", Diary.Category.IMPRESSIONS);
    }

    private static boolean dryTowardYou(BoryaEntity who, ErrandWorld.Recipient target) {
        for (int dx = -DRY_AROUND; dx <= DRY_AROUND; dx++) {
            for (int dz = -DRY_AROUND; dz <= DRY_AROUND; dz++) {
                if (dx * dx + dz * dz <= DRY_AROUND * DRY_AROUND && rain(who, target.player, dx, dz)) return false;
            }
        }
        return true;
    }
}
