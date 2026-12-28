package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;

abstract class ChestTransfer extends ChestSite {
    static final int WILL_REACH = 1200;
    static final int PAUSE = 10;
    private int step2;
    private int pause;
    private int began;
    private final Parcel parcel = new Parcel();

    final void begin(BoryaEntity who) {
        this.step2 = 0;
        this.pause = 0;
        this.began = ErrandWorld.age(who);
        this.parcel.reset();
    }

    final Result transfer(HouseholdAccess.Area area, BoryaEntity who, Consumer<Contents> task) {
        if (!present(area) || !net.donila.friend.box.HomeStorage.allowed(area.world, chest, who.home().home())) {
            close(area);
            return Result.NOT_STEPPED_TO;
        }

        if (this.step2 == 0) {
            double dx = who.getX() - (this.chest.getX() + 0.5);
            double dz = who.getZ() - (this.chest.getZ() + 0.5);
            if (Math.hypot(dx, dz) <= 1.8 && Math.abs(who.getY() - this.chest.getY()) < 2.5) {
                this.stop(who);
                if (chestOrBarrel(area) && Box.at(area.world, who.home().home(), chest) != null) {
                    Box.open(area.world, this.chest);
                    Gaze.eye3(who, ErrandWorld.center(this.chest));
                    this.step2 = 1;
                    this.pause = PAUSE;
                    return Result.GO;
                } else {
                    return Result.NOT_STEPPED_TO;
                }
            } else {
                if (ErrandWorld.age(who) - this.began > WILL_REACH) {
                    return Result.NOT_STEPPED_TO;
                }

                this.parcel.toward(who, this.chest, ErrandWorld.center(this.chest), 1.5);
                return Result.GO;
            }
        } else {
            Gaze.eye3(who, ErrandWorld.center(this.chest));
            if (this.pause > 0) {
                this.pause--;
                return Result.GO;
            }

            if (this.step2 == 1) {
                Contents contents = new Contents(Box.at(area.world, who.home().home(), chest));
                if (contents.box != null) {
                    for (int i = 0; i < contents.size(); i++) contents.before.add(contents.get(i).copy());
                    task.accept(contents);
                    for (int i = 0; i < contents.before.size(); i++) {
                        if (contents.before.get(i).getCount() > contents.get(i).getCount()) {
                            net.donila.friend.box.HomeStorage.remember(who, chest, contents.before.get(i));
                        }
                    }
                    contents.changed();
                    HouseholdAccess.changed(who);
                }

                HouseholdAccess.swing(who);
                this.step2 = 2;
                this.pause = PAUSE;
                return Result.GO;
            } else {
                Box.close(area.world, this.chest);
                this.step2 = 3;
                return Result.READY;
            }
        }
    }

    final void close(HouseholdAccess.Area area) {
        if (this.chest != null && (this.step2 == 1 || this.step2 == 2)) {
            Box.close(area.world, this.chest);
        }

        this.step2 = 0;
    }

    void stop(BoryaEntity who) {
        if (this.parcel.go2(who)) {
            who.stop();
        }
    }

    enum Result {
        GO,
        READY,
        NOT_STEPPED_TO;
    }
}
