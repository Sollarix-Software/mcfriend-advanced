package net.donila.friend.debug;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.HomeRepair;

/** Server-side repair scenario. The command adapter supplies the selected companion and player. */
abstract class RepairScenario {
    enum Operation { SNAPSHOT, SCAN, ACCEPT, PAUSE, RESUME, STATUS }

    abstract BoryaEntity borya();
    abstract void say(String text);
    abstract void fail(String text);
    abstract boolean prepare(BoryaEntity borya, HomeRepair repair);
    abstract boolean add(BoryaEntity borya, String key, int count);

    final int run(Operation action) {
        BoryaEntity borya = borya();
        if (borya == null) {
            fail("CI_REPAIR_NO_BORYA");
            return 0;
        }
        HomeRepair repair = borya.homeRepair();
        switch (action) {
            case SNAPSHOT: {
                boolean ok = repair.captureCi(borya);
                say(ok ? "CI_REPAIR_SNAPSHOT" : "CI_REPAIR_SNAPSHOT_FAIL");
                return ok ? 1 : 0;
            }
            case SCAN: {
                boolean ok = prepare(borya, repair);
                say(ok ? "CI_REPAIR_SCAN " + repair.status() : "CI_REPAIR_SCAN_EMPTY");
                return ok ? 1 : 0;
            }
            case ACCEPT: {
                boolean ok = repair.acceptCi(borya);
                say(ok ? "CI_REPAIR_ACCEPT " + repair.status() : "CI_REPAIR_ACCEPT_FAIL");
                return ok ? 1 : 0;
            }
            case PAUSE: {
                repair.pauseCi();
                say("CI_REPAIR_PAUSE " + repair.status());
                return 1;
            }
            case RESUME: {
                boolean ok = repair.resumeCi(borya);
                say(ok ? "CI_REPAIR_RESUME " + repair.status() : "CI_REPAIR_RESUME_FAIL");
                return ok ? 1 : 0;
            }
            case STATUS: {
                say("CI_REPAIR_STATUS " + repair.status());
                return 1;
            }
            default: throw new AssertionError(action);
        }
    }

    final int give(String itemId, int count) {
        BoryaEntity borya = borya();
        if (borya == null) {
            fail("CI_REPAIR_NO_BORYA");
            return 0;
        }
        if (!add(borya, itemId.contains(":") ? itemId : "minecraft:" + itemId, count)) {
            fail("CI_REPAIR_BAD_ITEM");
            return 0;
        }
        say("CI_REPAIR_GIVE " + itemId + " " + count);
        return 1;
    }
}
