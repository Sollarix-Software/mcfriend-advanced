package net.donila.friend.client;

import net.donila.friend.client.SpeechDisplay.Where;

/** Check the independent packet and entity display paths without touching the player's settings. */
public final class SpeechProbe {
    public static void verify() {
        Where previous = SpeechDisplay.where;
        try {
            for (Where mode : Where.values()) {
                SpeechDisplay.where = mode;
                boolean both = mode == Where.AND_THERE_AND_THERE;
                if (SpeechDisplay.chat() != (both || mode == Where.CHAT)
                        || SpeechDisplay.head() != (both || mode == Where.ABOVE_HEAD)
                        || SpeechDisplay.caption(true) != (mode != Where.CHAT)
                        || !SpeechDisplay.caption(false)) throw new AssertionError(mode.name());
            }
        } finally {
            SpeechDisplay.where = previous;
        }
        System.out.println("CI_SPEECH_MODES_OK");
    }
}
