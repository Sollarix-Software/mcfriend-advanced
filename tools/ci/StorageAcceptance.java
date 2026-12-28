package net.donila.friend.box;

import java.util.UUID;
import net.donila.friend.skills.FriendshipRules;

public final class StorageAcceptance {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static void offer(StockRouting<String> route, String pos, int distance, boolean origin, String... contents) {
        route.consider(pos, distance, StockRouting.rank("oak", origin, contents.length, i -> contents[i],
            String::isEmpty, String::equals, item -> item.equals("iron") ? 1 : 2));
    }

    public static void main(String[] args) {
        UUID owner = UUID.randomUUID(), other = UUID.randomUUID();
        StorageLedger<Integer, String, String, UUID> data = new StorageLedger<>();
        check(data.permits(1, owner, false) && !data.permits(1, owner, true));
        data.put(1, owner, false);
        data.put(2, owner, false);
        data.put(1, other, true);
        check(!data.permits(1, owner, false) && data.permits(1, other, true));
        check(!data.permits(1, null, false));
        check(data.indicate(owner, 1, true) && !data.indicate(owner, 1, true));
        check(data.indicate(owner, 1, false));
        data.remember("A", owner, 2, "oak", String::equals);
        check(data.origin("A", owner, 1, 2, "oak", String::equals));
        check(!data.origin("B", owner, 1, 2, "oak", String::equals));
        check(!data.origin("A", other, 1, 2, "oak", String::equals));
        StorageLedger<Integer, String, String, UUID> reload = new StorageLedger<>();
        data.write(reload::put);
        check(!reload.permits(2, owner, false) && reload.permits(1, other, true));
        check(!reload.origin("A", owner, 1, 2, "oak", String::equals));
        check(data.replaced(2) && !data.replaced(2) && data.permits(2, owner, false));
        check(!data.permits(1, owner, false) && !data.origin("A", owner, 1, 2, "oak", String::equals));
        for (int i = 0; i < 37; i++) data.remember("A", owner, i, "item" + i, String::equals);
        check(!data.origin("A", owner, 0, 0, "item0", String::equals));
        check(data.origin("A", owner, 1, 1, "item1", String::equals));

        check("wood".equals(FriendshipRules.categoryOfItem("minecraft:oak_log")));
        check(FriendshipRules.labelRank("wood", "oak", true, null, "oak", "wood") == 0);
        check(FriendshipRules.labelRank("wood", "oak", false, "wood", "oak", "wood") == 1);
        check(FriendshipRules.labelRank("wood", "oak", false, "wood", null, "wood") == 2);
        check(FriendshipRules.labelRank("wood", "oak", false, null, null, "wood") == 3);
        check(FriendshipRules.labelRank("wood", "oak", false, null, null, "misc") == 4);
        check(FriendshipRules.labelRank("wood", "oak", false, null, "private", null) < 0);

        StockRouting<String> route = new StockRouting<>();
        offer(route, "mixed", 1, false, "", "iron");
        offer(route, "wood", 4, false, "birch");
        check("wood".equals(route.best()));
        offer(route, "oak", 9, false, "oak");
        offer(route, "nearer", 6, false, "oak");
        check("nearer".equals(route.best()));
        offer(route, "source", 25, true);
        check("source".equals(route.best()));
        System.out.println("CI_STORAGE_OK");
    }
}
