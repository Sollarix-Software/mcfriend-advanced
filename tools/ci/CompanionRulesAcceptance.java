package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CompanionRulesAcceptance {
    private static void check(boolean condition, String rule) {
        if (!condition) throw new AssertionError(rule);
    }

    private static void sharedAccess() {
        UUID owner = UUID.randomUUID(), guest = UUID.randomUUID(), other = UUID.randomUUID(), fourth = UUID.randomUUID();
        SharedHousehold old = new SharedHousehold();
        check(old.initialize(owner) && !old.claim(guest) && old.manager(owner), "import old primary owner once");
        SharedHousehold home = new SharedHousehold();
        check(home.initialize(null) && !home.initialize(guest) && !home.orders(guest), "auto detection cannot claim a home");
        check(home.claim(owner) && !home.claim(other) && home.manager(owner), "first valid manual claim wins");
        check(!home.trust(guest, other, "Other") && !home.offer(other, guest, 0), "visitors cannot delegate");
        check(home.trust(owner, guest, "Guest") && home.orders(guest) && !home.manager(guest), "trusted role");
        check(!home.trust(guest, other, "Other") && !home.revoke(guest, guest), "order access does not delegate");
        check(home.revoke(owner, guest) && !home.orders(guest), "revoked access");
        check(home.offer(owner, guest, 100) && !home.answer(other, 101, true)
            && !home.answer(guest, 1300, true) && home.manager(owner), "transfer target and deadline");
        check(home.offer(owner, guest, 2000) && home.answer(guest, 2001, false)
            && !home.answer(guest, 2002, true) && home.manager(owner), "declined transfer is final");
        check(home.trust(owner, other, "Other") && home.offer(owner, guest, 3000)
            && home.answer(guest, 3001, true) && home.manager(guest)
            && !home.orders(owner) && !home.orders(other), "accepted transfer clears old delegation");
        check(home.offer(guest, owner, 4500) && home.replace(fourth) && !home.answer(owner, 4501, true)
            && home.trusted().isEmpty() && home.manager(fourth), "operator recovery cancels old offers");

        ErrandQueue queue = new ErrandQueue();
        check(queue.offer(owner, "A") && !queue.offer(owner, "duplicate") && queue.offer(guest, "B")
            && queue.offer(other, "C") && !queue.offer(fourth, "D"), "one pending per player and three slots");
        check(queue.remove(guest) && queue.offer(fourth, "D"), "disconnect frees a slot");
        queue.retain(id -> !other.equals(id));
        StringBuilder ran = new StringBuilder();
        while (!queue.empty()) queue.next((id, kind) -> ran.append(kind));
        check("AD".equals(ran.toString()), "revoke removes queued work, FIFO preserved");
    }

    public static void main(String[] args) {
        sharedAccess();
        CompanionRegistry registry = new CompanionRegistry();
        Map<UUID, UUID> owners = new HashMap<>();
        UUID first = UUID.randomUUID(), second = UUID.randomUUID(), entity = UUID.randomUUID();
        registry.restore(null, owners, null, null);
        check(!registry.personal(), "existing shared world");
        owners.put(first, entity);
        registry.restore(null, owners, null, null);
        check(first.equals(registry.ownerOf(entity)), "early personal world");
        check(!registry.maySpawn(first, () -> false), "unloaded companion");
        check(!registry.register(second, entity), "duplicate assignment");
        registry.restore(false, owners, entity, first);
        check(!registry.personal() && registry.ownerOf(entity) == null, "explicit shared mode");
        registry.restore(true);
        check(!registry.maySpawn(first, () -> true), "unidentified companion");
        check(registry.observeLegacy(entity) && !registry.maySpawn(second, () -> false), "pending assignment");
        check(registry.assignLegacy(first) && !registry.assignLegacy(second), "assign once");
        owners.clear();
        registry.save(owners::put);
        registry.restore(true, owners, entity, first);
        check(entity.equals(registry.entity(first)) && registry.maySpawn(second, () -> false), "restore assignment");

        for (int i = -1; i < CompanionLooks.scarfCount(); i++)
            check(CompanionLooks.scarfIndex(CompanionLooks.scarf(i)) == i, "scarf round trip");
        check(CompanionLooks.scarfIndex("unknown") == -1, "unknown scarf");
        check(!CompanionLooks.valid("A", 0, -2) && !CompanionLooks.valid("A", 0, 10), "scarf bounds");
        check(CompanionLooks.valid("", 0, -1) && CompanionLooks.valid("Боря", 5, 9), "valid styles");
        check("Боря".equals(CompanionLooks.strip("  Боря\t")), "trim name");
        check(CompanionLooks.valid("Боря", 5) && !CompanionLooks.valid("Боря", 6)
            && !CompanionLooks.valid("§a", 0), "validate style");
        System.out.println("Companion ownership and appearance passed");
    }
}
