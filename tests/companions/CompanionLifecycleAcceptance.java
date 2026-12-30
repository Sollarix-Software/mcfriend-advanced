package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;

public final class CompanionLifecycleAcceptance {
    private CompanionLifecycleAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void verify() {
        relations();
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

    private static void relations() {
        UUID owner = UUID.randomUUID(), guest = UUID.randomUUID(), stranger = UUID.randomUUID();
        PlayerRelations before = new PlayerRelations();
        CompanionTag tag = new CompanionTag();
        CompanionSave.readRelations(before, tag, 100);
        check(!before.knows(owner) && "5.0".equals(before.scoreText(owner)) && !before.knows(owner),
            "old world and read-only lookup");
        before.see(owner, 100);
        before.see(guest, 100);
        before.gift(guest, true, 110);
        before.hit(owner, 111);
        before.hit(owner, 112);
        CompanionSave.writeRelations(before, tag);
        check(tag.children("PlayerRelations").size() == 2, "one record per player");
        PlayerRelations after = new PlayerRelations();
        after.rescued(stranger);
        CompanionSave.readRelations(after, tag, 120);
        check(!after.knows(stranger) && after.see(guest, 120) == null, "reload replaces state without repeating greetings");
        after.gift(guest, true, 1309);
        check(after.trust(guest).value() == 6 && after.trust(owner).value() == 3, "saved scores and cooldown");
        check(after.friend(guest) && !after.avoids(guest) && after.avoids(owner) && !after.friend(owner),
            "friend and offender roles survive reload independently of ownership");
        check(after.see(guest, 1310) == PlayerRelations.Greeting.WARM
            && after.see(owner, 1310) == PlayerRelations.Greeting.WARY, "recognition after separation");
        after.gift(guest, true, 1310);
        check(after.trust(guest).value() == 7 && before.trust(guest).value() == 6, "independent companions");
        CompanionTag bad = new CompanionTag();
        bad.putUuid("Player", owner);
        bad.putDouble("Trust", Double.NaN);
        tag.putChildren("PlayerRelations", java.util.Arrays.asList(bad, new CompanionTag()));
        CompanionSave.readRelations(after, tag, 1400);
        check(!after.knows(owner) && !after.knows(guest), "ignore malformed histories");
    }
}
