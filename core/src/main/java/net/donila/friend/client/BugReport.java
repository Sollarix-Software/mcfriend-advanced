package net.donila.friend.client;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Snapshot of the public fields. Local marks, game state and settings are deliberately unavailable here. */
final class BugReport {
    static final int WHAT_LIMIT = 2000;
    static final int EXPECTED_LIMIT = 500;
    static final int STEPS_LIMIT = 1000;
    static final String ISSUES = "https://github.com/Sollarix-Software/mcfriend-advanced/issues/";

    final String target, version, side, what, expected, steps;

    BugReport(String target, String version, String side, String what, String expected, String steps) {
        this.target = target;
        this.version = version;
        this.side = side;
        this.what = what.trim();
        this.expected = expected.trim();
        this.steps = steps.trim();
    }

    boolean complete() {
        return filled(what, WHAT_LIMIT) && filled(expected, EXPECTED_LIMIT) && filled(steps, STEPS_LIMIT);
    }

    String contextKey() {
        switch (side) {
            case "singleplayer": return "mcfriend.report.singleplayer";
            case "server": return "mcfriend.report.server";
            default: return "mcfriend.report.menu";
        }
    }

    private static boolean filled(String text, int limit) {
        return text.length() <= limit && text.codePoints().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c));
    }

    String text() {
        return "### Версия и загрузчик\n" + target + "\n\n### Версия мода\n" + version + "\n\n### Где\n" + side
            + "\n\n### Что произошло\n" + what + "\n\n### Что ожидалось\n" + expected + "\n\n### Как повторить\n" + steps;
    }

    byte[] form() {
        if (!complete()) throw new IllegalStateException("Incomplete report");
        return ("public=yes&target=" + encode(target) + "&mod_version=" + encode(version) + "&side=" + encode(side)
            + "&what=" + encode(what) + "&expected=" + encode(expected) + "&steps=" + encode(steps))
            .getBytes(StandardCharsets.US_ASCII);
    }

    private static String encode(String text) {
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
