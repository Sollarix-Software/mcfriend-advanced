package net.donila.friend.box;

/** Do not inspect inventory slots before checking the lock and ungenerated loot. */
public final class ContainerProtection {
    private ContainerProtection() {}

    public static boolean locked(java.util.function.Predicate<String> contains) {
        return locked(contains.test("Lock") || contains.test("lock"),
            contains.test("LootTable") || contains.test("loot_table"));
    }

    public static boolean locked(boolean lock, boolean lootTable) {
        return lock || lootTable;
    }
}
