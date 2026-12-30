package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CompanionRulesAcceptance {
    private static void check(boolean condition, String rule) {
        if (!condition) throw new AssertionError(rule);
    }

    public static void main(String[] args) {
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
