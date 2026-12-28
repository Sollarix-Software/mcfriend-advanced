package net.donila.friend.skills;

import java.util.Collections;
import java.util.Map;

/** Проверка правил ветки «Дружба» без Minecraft: CI компилирует этот класс вместе с FriendshipRules. */
public final class FriendshipAcceptance {
    public static void main(String[] args) {
        expect(FriendshipRules.totalXpFor(9) == FriendshipRules.TOTAL_XP, "total xp");
        expect(FriendshipRules.xpNeededForNext(0) == 60, "first point");
        expect(FriendshipRules.xpNeededForNext(8) == 400, "ninth point");
        expect(FriendshipRules.applyDailyCap(100, 40) == 20, "daily cap");
        expect(FriendshipRules.applyDailyCap(120, 10) == 0, "daily cap full");

        expect(!FriendshipRules.reachable(FriendshipRules.SHARE_SUPPLIES, Collections.emptySet(), false), "locked branch");
        expect(FriendshipRules.reachable(FriendshipRules.SHARE_SUPPLIES, Collections.emptySet(), true), "root node");
        expect(!FriendshipRules.reachable(FriendshipRules.DANGER_SENSE, Collections.emptySet(), true), "needs parent");
        expect(FriendshipRules.reachable(FriendshipRules.DANGER_SENSE, Collections.singleton(FriendshipRules.SHARE_SUPPLIES), true), "top line");
        expect(FriendshipRules.reachable(FriendshipRules.QUICK_RECONCILE, Collections.singleton(FriendshipRules.DONT_GET_LOST), true), "either parent");
        expect(FriendshipRules.reachable(FriendshipRules.LOOT_GUARD, Collections.singleton(FriendshipRules.SHOULDER_TO_SHOULDER), true), "loot guard");
        expect(!FriendshipRules.reachable(FriendshipRules.WALK_GIFTS, Collections.singleton(FriendshipRules.CAMP_REST), true), "gifts need household");

        expect(FriendshipRules.alternatives("missing").isEmpty(), "unknown skill");
        expect(FriendshipRules.alternatives(FriendshipRules.QUICK_RECONCILE).size() == 2, "two alternatives");

        expect("ores".equals(FriendshipRules.categoryOfSign("Руды!")), "sign ores");
        expect("wood".equals(FriendshipRules.categoryOfSign("§aLogs")), "sign wood");
        expect("misc".equals(FriendshipRules.categoryOfSign("разное")), "sign misc");
        expect(FriendshipRules.unrecognizedPersonalSign("Не трогать!"), "personal sign");
        expect(FriendshipRules.exactItemName("  Булыжник ", "булыжник"), "exact item");
        expect(FriendshipRules.lootGuardAllowed(false) && !FriendshipRules.lootGuardAllowed(true), "grave mods");
        expect(FriendshipRules.lootTier("minecraft:diamond_sword", false) == 1, "loot tier 1");
        expect(FriendshipRules.safeFurnaceFuel("minecraft:coal", 1), "safe fuel");
        expect(!FriendshipRules.safeFurnaceFuel("minecraft:lava_bucket", 1), "unsafe fuel");
        expect(!FriendshipRules.edibleShare("minecraft:rotten_flesh"), "inedible share");
        expect(FriendshipRules.giftTier(90, 8, 1, true) == 3, "rare gift");
        expect(FriendshipRules.giftTier(70, 2, 1, true) == 1, "common gift");

        Map<String, Long> defaults = FriendshipRules.nbtDefaults();
        expect(defaults.get("earnedFriendship") == 0L, "nbt earned");
        expect(defaults.get("friendshipDay") == -1L, "nbt day");
        expect(defaults.get("lastGiftDay") == -1L, "nbt gift");
        expect(defaults.get("lastRareGiftDay") == -1L, "nbt rare");
        expect(FriendshipRules.nbtKeys().size() == 6, "nbt keys");
        expect(FriendshipRules.NODES.size() == 9, "nine nodes");
        expect(FriendshipRules.RARE_GIFT_CHANCE_PERCENT == 4, "rare chance");
        expect(FriendshipRules.LOOT_GUARD_TICKS == 12000, "loot pause");
        expect(FriendshipRules.DAILY_XP_CAP == 120, "xp cap");

        System.out.println("CI_FRIENDSHIP_RULES_OK");
    }

    private static void expect(boolean passed, String detail) {
        if (!passed) {
            throw new AssertionError(detail);
        }
    }
}
