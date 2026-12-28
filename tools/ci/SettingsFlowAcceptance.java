package net.donila.friend.client;

import net.donila.friend.client.SettingsFlow.View;

public final class SettingsFlowAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void route(boolean remote, View... pages) {
        SettingsFlow flow = new SettingsFlow(remote);
        check(flow.count() == pages.length, "step count");
        View page = View.WELCOME;
        for (int i = 0; i < pages.length; i++) {
            check(page == pages[i] && flow.step(page) == i + 1, "wrong step");
            check(flow.back(page, false) == View.HUB, "back to hub");
            if (i > 0) check(flow.back(page, true) == pages[i - 1], "back in wizard");
            page = flow.next(page);
        }
        check(page == View.FINISH, "last page");
    }

    public static void main(String[] args) {
        route(false, View.WELCOME, View.APPEARANCE, View.AI, View.BEHAVIOR, View.INTEGRATIONS, View.FINISH);
        route(true, View.WELCOME, View.APPEARANCE, View.FINISH);

        SettingsFlow.Prompts modern = new SettingsFlow.Prompts();
        modern.joined();
        check(modern.poll(false, false) == null, "wait for mode");
        modern.mode(true);
        modern.profile(true);
        check(modern.poll(false, true) == View.WELCOME, "profile ready");
        modern.profile(true);
        check(!modern.pending(), "duplicate naming prompt");
        modern.disconnect();
        modern.joined();
        modern.mode(false);
        check(modern.poll(false, false) == View.WELCOME, "shared mode");
        modern.disconnect();
        modern.joined();
        modern.mode(true);
        check(modern.poll(false, false) == null, "wait for delayed personal profile");
        modern.profile(true);
        check(modern.poll(false, true) == View.WELCOME, "personal setup after mode");
        modern.disconnect();
        modern.profile(true);
        check(modern.poll(true, true) == View.APPEARANCE, "name after previous onboarding");
        modern.profile(true);
        check(!modern.pending(), "duplicate late profile");
        System.out.println("CI_SETTINGS_FLOW_OK");
    }
}
