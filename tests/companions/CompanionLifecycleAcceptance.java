package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;

public final class CompanionLifecycleAcceptance {
    private CompanionLifecycleAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void verify() {
        check(FirstAppearance.fresh(1199, true) && !FirstAppearance.fresh(1200, true)
            && !FirstAppearance.fresh(50, false), "shared first join");
        check(FirstAppearance.firstDay(true, 0, 23999) && !FirstAppearance.firstDay(true, 0, 24000)
            && !FirstAppearance.firstDay(false, 0, 0), "first day");
        check(FirstAppearance.yaw(0, 1) == 0.0F, "look at player");
        check(CompanionBehavior.hitRemark(1, 3, 0, 0, true) == null, "asleep");
        check("player_hit_warning".equals(CompanionBehavior.hitRemark(2, 3, 0, 0, false)), "warn");
        check("player_hit_refuse".equals(CompanionBehavior.hitRemark(3, 3, 10, 100, false))
            && CompanionBehavior.hitRemark(4, 3, 10, 100, false) == null, "refusal and cooldown");
        check(!MusicResponse.shouldComment(true, 9, 10, false) && MusicResponse.shouldComment(true, 10, 10, false)
            && !MusicResponse.shouldComment(false, 11, 10, false) && !MusicResponse.shouldComment(true, 11, 10, true), "music");
        check(Math.abs(MusicResponse.sway(10) - 0.45) < 1E-8, "music movement");
        check(!ChunkRetention.unchanged(5L, 3, null, 3) && ChunkRetention.unchanged(5L, 3, 5L, 3)
            && !ChunkRetention.unchanged(5L, 4, 5L, 3) && !ChunkRetention.unchanged(6L, 3, 5L, 3), "ticket change");
        CompanionTag tag = new CompanionTag();
        check(CompanionSave.timer(tag, "ОбиделсяДо", 1300) == -1, "old absent timer");
        tag.putLong("ОбиделсяДо", Long.MAX_VALUE);
        check(CompanionSave.timer(tag, "ОбиделсяДо", 1300) == 1300, "timer clamp");
        check(CompanionSave.conduct(-1) == BoryaEntity.SeeOff.NO
            && CompanionSave.conduct(Integer.MAX_VALUE) == BoryaEntity.SeeOff.NO, "unknown departure");
        CompanionTag old = new CompanionTag();
        String id = UUID.randomUUID().toString();
        old.putLong(id, Long.MIN_VALUE);
        old.putLong("broken", 17L);
        tag.put("borya", old);
        ChunkRetention positions = new ChunkRetention();
        positions.read(tag);
        CompanionTag saved = new CompanionTag();
        positions.write(saved);
        check(positions.hasSavedCompanion() && saved.child("borya").keys().size() == 1
            && saved.child("borya").getLong(id) == Long.MIN_VALUE, "old ticket map");
        saved.putLongArray("НораВход", new long[] { -5, 0, Long.MAX_VALUE });
        check(saved.getLongArray("НораВход")[2] == Long.MAX_VALUE, "burrow positions");
    }
}
