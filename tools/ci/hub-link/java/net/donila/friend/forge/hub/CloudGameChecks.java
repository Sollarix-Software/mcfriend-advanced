package net.donila.friend.forge.hub;

import java.util.UUID;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.entity.PlayerRelations;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.mind.Settings;
import net.donila.friend.settings.HitReactions;

final class CloudGameChecks {
    private CloudGameChecks() {}

    static void run() throws ReflectiveOperationException {
        var previous = SpeechDisplay.where();
        int glow = GlowSettings.glow();
        int marker = GlowSettings.marker();
        try {
            require(HubCloud.apply(new HubMemory.Settings("both", "#2468AC", "#F1AB23", 64, false,
                    false, true, false)), "settings not saved");
            require(SpeechDisplay.where() == SpeechDisplay.Where.AND_THERE_AND_THERE
                    && GlowSettings.glow() == 0x2468AC && GlowSettings.marker() == 0xF1AB23, "visual settings");
            require(HubCloud.behavior() == null && HitReactions.enabled() == Settings.get().reactToHits,
                    "behavior outside singleplayer");
            require(HubCloud.apply(new HubMemory.Settings(null, null, "#123456", null,
                    null, null, null, null)), "partial locator");
            require(HubCloud.apply(new HubMemory.Settings(null, null, null, null,
                    null, null, null, null)), "empty cloud");
            require(!HubCloud.apply(new HubMemory.Settings("head", "invalid", null, null,
                    null, null, null, null)), "malformed settings accepted");
            require(SpeechDisplay.where() == SpeechDisplay.Where.AND_THERE_AND_THERE
                    && GlowSettings.glow() == 0x2468AC && GlowSettings.marker() == 0x123456, "absent fields changed");
        } finally {
            SpeechDisplay.where(previous);
            GlowSettings.set(glow, marker);
        }
        var relations = new PlayerRelations();
        var owner = UUID.randomUUID();
        var restore = PlayerRelations.class.getDeclaredMethod("restore", UUID.class, double.class,
                long.class, long.class, long.class);
        restore.setAccessible(true);
        restore.invoke(relations, owner, 6.5d, 0L, 0L, 1L);
        relations.gift(owner, true, 1201L);
        require(Double.valueOf(6.5).equals(HubBond.savedTrust(relations, owner))
                && HubBond.savedTrust(relations, UUID.randomUUID()) == null, "saved owner trust");
        restore.invoke(relations, owner, 7.5d, 0L, 0L, 2L);
        require(HubBond.savedTrust(relations, owner) == null, "ambiguous trust");
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
