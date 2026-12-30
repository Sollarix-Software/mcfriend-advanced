package net.donila.friend.client;

import java.net.HttpURLConnection;
import java.net.URL;

public final class ReportAcceptance {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static int post(String url, BugReport report) throws Exception {
        return ReportClient.post((HttpURLConnection)new URL(url).openConnection(), report);
    }

    public static void main(String[] args) throws Exception {
        String base = args[0];
        ReportClient relay = ReportClient.fromBuild();
        check(relay.endpoint != null && relay.endpoint.getHost().equals("reports.example.org"), "build configuration");
        for (String url : new String[] {"", base + "/v1/reports", "https://token@private.example/v1/reports",
                "https://a.example/v1/reports?key=1", "https://a.example/v1/reports#note", "https://a.example/"}) {
            check(new ReportClient(relay.target, url).endpoint == null, "unsafe endpoint");
        }
        BugReport report = new BugReport(relay.target, "1.1.0-rc.2-dev+test", "server",
            "  Боря & + = 100% 🐈  ", "Поставит блок", "Попросить строить");
        check(report.complete() && report.text().contains("### Как повторить\nПопросить строить"), "draft");
        check(!new BugReport("t", "1", "menu", "a", "b", "\u00a0 ").complete(), "empty field");
        check(!new BugReport("t", "1", "menu", "a", new String(new char[501]).replace('\0', 'x'), "b").complete(),
            "limit");
        check(post(base + "/v1/reports", report) == 74, "create");
        check(post(base + "/v1/reports", report) == 74, "duplicate");
        check(post(base + "/redirect", report) == ReportClient.FAILED, "no redirects");
        check(post(base + "/bogus", report) == ReportClient.FAILED, "not an issue number");
        check(post(base + "/limited", report) == ReportClient.LIMITED, "rate limit");
    }
}
