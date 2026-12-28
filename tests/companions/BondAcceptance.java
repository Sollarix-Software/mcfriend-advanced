package net.donila.friend.skills;

import java.util.Arrays;
import java.util.UUID;

public final class BondAcceptance {
    private BondAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void verify() {
        UUID owner = UUID.randomUUID(), other = UUID.randomUUID();
        check(owner.equals(FriendshipCare.chooseOwner(owner, other, () -> other)), "personal before house");
        check(owner.equals(FriendshipCare.chooseOwner(null, owner, () -> { throw new AssertionError("offline house owner"); })),
            "house before neighbours");
        check(other.equals(FriendshipCare.chooseOwner(null, null, () -> other)), "original shared mode");
        check(!FriendshipCare.eligible(owner, other, true, false, true), "foreign player");
        check(LootRecovery.start(owner, owner, null, 48, false) && !LootRecovery.start(owner, owner, other, 48, false)
            && !LootRecovery.start(owner, owner, null, 49, false), "owner and rescue radius");
        check(!LootRecovery.active(true, 100, 100) && !LootRecovery.active(false, 0, 100)
            && LootRecovery.active(true, 99, 100), "guard expiry");
        check(LootRecovery.returnable(owner, owner, true, false, true, 5)
            && !LootRecovery.returnable(owner, other, true, false, true, 5)
            && !LootRecovery.returnable(owner, owner, true, false, false, 1)
            && !LootRecovery.returnable(owner, owner, true, true, true, 1)
            && !LootRecovery.returnable(owner, owner, true, false, true, 6), "return eligibility");
        int[] counts = new int[2];
        check(LootRecovery.guard(Arrays.asList(0, 1, 2), true, i -> i != 0,
            i -> ++counts[0] == 1, i -> counts[1]++), "partial rescue");
        check(!LootRecovery.guard(Arrays.asList(1), true, i -> true, i -> false, i -> counts[1]++), "full bag");
        check(!LootRecovery.guard(Arrays.asList(1), false, i -> true, i -> false, i -> counts[1]++)
            && counts[0] == 2 && counts[1] == 1, "protect or rescue all reachable items");
    }
}
