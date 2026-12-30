package net.donila.friend.client;

import java.util.concurrent.CompletableFuture;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;

/** Client-only draft. A separate confirmation keeps closing a local mark and editing a draft offline. */
@ClientOnly
final class ReportPanel {
    static final int LINE_HEIGHT = 11;
    private static final int PAGE_BUTTON_HEIGHT = 24;
    private final ModSettingsScreen screen;
    private final ReportClient service = ReportClient.fromBuild();
    private final String version = Platform.get().modVersion();
    private final String side;
    private String what, expected = "", steps = "";
    private String notice;
    private BugReport review;
    private CompletableFuture<Integer> pending;
    private int issue;
    private int page;
    int previewY, firstLine, lastLine;

    ReportPanel(ModSettingsScreen screen, String mark, String side) {
        this.screen = screen;
        this.side = side;
        this.what = mark.replaceAll("\\R", " ");
    }

    private BugReport draft() {
        return new BugReport(service.target, version, side, what, expected, steps);
    }

    void init(SettingsPanel panel) {
        firstLine = lastLine = 0;
        panel.place(156, true);
        int x = panel.innerX(), w = panel.innerW(), y = panel.contentY, bottom = panel.footerY;
        int half = (w - 6) / 2;
        if (issue > 0) {
            screen.reportLabel(y + 32, "mcfriend.report.created", issue);
            screen.action(x, bottom, half, "gui.done", screen::closeToParent);
            screen.action(x + half + 6, bottom, half, "mcfriend.report.link", () -> copy(BugReport.ISSUES + issue));
            if (notice != null) screen.reportLabel(y + 60, notice);
        } else if (pending != null) {
            screen.reportLabel(y + 42, "mcfriend.report.sending");
        } else if (review != null) {
            previewY = screen.reportLabel(y, "mcfriend.report.warning") + 4;
            int count = screen.wrapReport(review);
            int space = bottom - previewY - 4;
            if (count * LINE_HEIGHT > space) space -= PAGE_BUTTON_HEIGHT;
            int perPage = Math.max(1, space / LINE_HEIGHT);
            int pages = Math.max(1, (count + perPage - 1) / perPage);
            page = Math.min(page, pages - 1);
            firstLine = page * perPage;
            lastLine = Math.min(count, firstLine + perPage);
            if (pages > 1) {
                int nav = bottom - PAGE_BUTTON_HEIGHT;
                screen.reportLabel(nav + 6, "mcfriend.settings.step", page + 1, pages);
                if (page > 0) screen.action(x, nav, w / 3, "mcfriend.report.prev", () -> go(page - 1));
                if (page + 1 < pages) screen.action(x + w - w / 3, nav, w / 3, "mcfriend.report.next", () -> go(page + 1));
            }
            // The publish button is on the opposite side from Review to avoid accidental double clicks.
            screen.action(x, bottom, half, "mcfriend.report.publish", this::publish);
            screen.action(x + half + 6, bottom, half, "mcfriend.report.edit", this::back);
        } else {
            screen.reportLabel(y, draft().contextKey(), service.target, version);
            screen.reportField(y + 24, "mcfriend.report.what", BugReport.WHAT_LIMIT, what, value -> what = value);
            screen.reportField(y + 56, "mcfriend.report.expected", BugReport.EXPECTED_LIMIT, expected, value -> expected = value);
            screen.reportField(y + 88, "mcfriend.report.steps", BugReport.STEPS_LIMIT, steps, value -> steps = value);
            boolean direct = service.endpoint != null;
            screen.reportLabel(y + 122, notice != null ? notice : direct ? "mcfriend.report.hint" : "mcfriend.report.offline");
            int button = direct ? (w - 12) / 3 : half;
            screen.action(x, bottom, button, "mcfriend.settings.back", this::back);
            screen.action(x + button + 6, bottom, button, "mcfriend.report.copy", () -> copy(draft().text()));
            if (direct) screen.action(x + 2 * button + 12, bottom, w - 2 * button - 12, "mcfriend.report.review", this::review);
        }
    }

    private void go(int next) {
        page = next;
        screen.rebuildPanel();
    }

    private void copy(String text) {
        screen.copyReport(text);
        notice = "mcfriend.report.copied";
        screen.rebuildPanel();
    }

    private void review() {
        BugReport report = draft();
        if (report.complete()) {
            review = report;
            page = 0;
            notice = null;
        } else {
            notice = "mcfriend.report.required";
        }
        screen.rebuildPanel();
    }

    void back() {
        if (review == null || pending != null) screen.closeToParent();
        else {
            review = null;
            screen.rebuildPanel();
        }
    }

    private void publish() {
        if (pending != null || review == null) return;
        BugReport confirmed = review;
        pending = CompletableFuture.supplyAsync(() -> service.send(confirmed))
            .exceptionally(error -> ReportClient.FAILED);
        screen.rebuildPanel();
    }

    void tick() {
        if (pending == null || !pending.isDone()) return;
        issue = pending.join();
        pending = null;
        review = null;
        if (issue < 0) notice = issue == ReportClient.LIMITED ? "mcfriend.report.limited" : "mcfriend.report.failed";
        screen.rebuildPanel();
    }
}
