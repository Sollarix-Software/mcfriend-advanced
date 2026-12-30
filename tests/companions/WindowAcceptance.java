package net.donila.friend.client.okno;

/** No world, renderer or registered Minecraft client required. */
public final class WindowAcceptance {
    private WindowAcceptance() {}

    public static void verify() {
        WindowSession state = new WindowSession();
        state.arrange(1920, 1080, 2);
        if (state.k != 1.5F || state.pixelsPerUnit != 3) throw new AssertionError("window scale");
        if (state.scroll(-1.0)) throw new AssertionError("history closed");
        if (!state.click(state.x0 + 30 * state.k, state.y0 + 218 * state.k, true) || !state.historyOpen) {
            throw new AssertionError("history tab in scaled coordinates");
        }
        state.historyRows(20);
        for (int i = 0; i < 10; i++) state.scroll(-1.0);
        if (state.rowY(4) != -1 || state.rowY(5) != 34 || state.rowY(19) != 188 || state.rowY(20) != -1) {
            throw new AssertionError("last page of dialogue");
        }
        state.historyRows(2);
        if (state.rowY(0) != 34) throw new AssertionError("shorter history");

        for (int tab = 1; tab < 4; tab++) {
            double x = state.x0 + WindowSession.start(tab) * state.k;
            double y = state.y0 + 218 * state.k;
            if (!state.click(x - 0.25, y, true) || state.tab != tab - 1) {
                throw new AssertionError("left of tab boundary " + tab);
            }
            if (!state.click(x, y, true) || state.tab != tab || !state.historyOpen || state.count(10) != 0) {
                throw new AssertionError("profile tab / speech isolation " + tab);
            }
            if (!state.click(x, y, true) || state.historyOpen) throw new AssertionError("close profile");
        }
        int[] sounds = new int[2];
        for (int i = 0; i <= 400; i++) {
            double elapsed = state.moment(100 + i, () -> sounds[0]++, () -> sounds[1]++);
            if (elapsed != Math.min(i, 335)) throw new AssertionError("opening timeline");
        }
        if (sounds[0] != 1 || sounds[1] != 1) throw new AssertionError("play each sound once");

        WindowPortrait portrait = new WindowPortrait();
        portrait.liveTick(7);
        portrait.liveTick(7);
        if (portrait.onDoll) throw new AssertionError("ignore one missed tick");
        portrait.liveTick(7);
        if (!portrait.onDoll) throw new AssertionError("switch to snapshot after two missed ticks");
        for (int tick = 8; tick < 27; tick++) portrait.liveTick(tick);
        if (!portrait.onDoll) throw new AssertionError("wait for steady live updates");
        portrait.liveTick(27);
        if (portrait.onDoll) throw new AssertionError("return to live view after twenty ticks");
        System.out.println("CI_WINDOW_OK");
    }
}
