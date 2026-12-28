package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class PicksUpOre implements Task {
    static final int RANK = 11;
    static final int LONG = 300;
    private final ErrandWorld.Dropped drop = new ErrandWorld.Dropped();
    private int with;
    private final Parcel parcel = new Parcel();

    @Override
    public String name() {
        return "подбирает твою руду";
    }

    @Override
    public String doing() {
        return "идёт за рудой";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this ? drop.item != null && drop.item.isAlive() : who.underGround().droppedItem() != null && Underground.free(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        drop.item = who.underGround().droppedItem();
        this.with = HelpMovement.now(who);
        this.parcel.reset();
        if (drop.item != null) {
            drop.request(who, ErrandWorld.time(who) + LONG + 40L);
            McFriend.LOGGER
                .info("Боря: под землёй — ты обронил руду ({}), подберу: {}", drop.name(), drop.location());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (drop.item != null && drop.item.isAlive()) {
            Gaze.eye3(who, drop.item);
            if (Pickup.tookOut2(who, drop.item)) {
                who.stop();
            } else {
                this.parcel.toward(who, ErrandWorld.block(drop.item), ErrandWorld.position(drop.item), 1.5);
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return drop.item == null || !drop.item.isAlive() || HelpMovement.now(who) - this.with > 300;
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        who.notWanted("твоя руда");
        if (drop.item != null) {
            Gaze.release2(who, drop.item);
            if (drop.item.isAlive() && HelpMovement.now(who) - this.with > 300) {
                who.underGround().cannotReach(drop.item);
                McFriend.LOGGER.info("Боря: под землёй — твою руду не достать, оставляю: {}", drop.location());
            }
        }

        drop.item = null;
    }
}
