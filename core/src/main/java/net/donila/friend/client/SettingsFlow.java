package net.donila.friend.client;

import java.util.Arrays;
import java.util.List;

/** Only local worlds expose server settings. */
final class SettingsFlow {
    enum View { HUB, WELCOME, APPEARANCE, AI, BEHAVIOR, INTEGRATIONS, FINISH, REPORT }

    private final List<View> pages;

    SettingsFlow(boolean remote) {
        pages = remote ? Arrays.asList(View.WELCOME, View.APPEARANCE, View.FINISH)
            : Arrays.asList(View.WELCOME, View.APPEARANCE, View.AI, View.BEHAVIOR, View.INTEGRATIONS, View.FINISH);
    }

    int count() { return pages.size(); }
    int step(View view) { return Math.max(1, pages.indexOf(view) + 1); }

    View back(View view, boolean onboarding) {
        if (!onboarding) return View.HUB;
        int i = pages.indexOf(view);
        return i > 0 ? pages.get(i - 1) : view;
    }

    View next(View view) {
        int i = pages.indexOf(view);
        return i >= 0 && i + 1 < count() ? pages.get(i + 1) : view;
    }

    /** One connection, including the interval before the first profile arrives. */
    static final class Prompts {
        private boolean welcome, name, prompted, shared;

        void joined() { welcome = true; }
        void mode(boolean personal) { shared = !personal; }
        void profile(boolean unnamed) { name = unnamed && !prompted; }
        void openedAppearance() { prompted = true; name = false; }
        void finished() { welcome = false; }
        void disconnect() { welcome = name = prompted = shared = false; }
        boolean pending() { return welcome || name; }

        View poll(boolean done, boolean available) {
            if (welcome && !done && (shared || available)) {
                welcome = name = false;
                prompted = available;
                return View.WELCOME;
            }
            if (done) welcome = false;
            if (!name) return null;
            openedAppearance();
            return View.APPEARANCE;
        }
    }
}
