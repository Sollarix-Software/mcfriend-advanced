import java.util.UUID;
import net.donila.friend.module.PlayerHits;

class PlayerHitsAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        UUID owner = new UUID(0, 1);
        UUID guest = new UUID(0, 2);
        for (int threshold : new int[]{3, 4}) {
            PlayerHits hits = new PlayerHits();
            for (int i = 1; i < threshold; i++) {
                check(hits.hit(owner, 10L * i, threshold) == i, "warning stage");
                check(!hits.refuses(owner, 10L * i), "premature refusal");
            }
            check(hits.hit(owner, 50, threshold) == threshold, "first refusal");
            check(hits.hit(guest, 51, threshold) == 1 && !hits.refuses(guest, 51), "other player");
            check(hits.hit(owner, 160, threshold) > threshold, "repeat after speech cooldown");
            PlayerHits restored = new PlayerHits();
            restored.restore(hits.activeRefusals(200), 200);
            check(restored.refuses(owner, 1359) && !restored.refuses(owner, 1360), "extended deadline");
            check(restored.hit(owner, 1361, threshold) == 1, "new burst after a pause");
            hits.clearRefusal(owner);
            check(hits.hit(owner, 201, threshold) == 1, "apology");
        }
        System.out.println("CI_PLAYER_HITS_OK");
    }
}
