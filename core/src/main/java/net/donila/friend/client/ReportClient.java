package net.donila.friend.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Properties;

/** The address comes from the build, never from a multiplayer server or a resource pack. */
final class ReportClient {
    static final int FAILED = -1;
    static final int LIMITED = -2;
    private static final int CONNECT_MS = 5000;
    private static final int READ_MS = 15000;
    final String target;
    final URI endpoint;

    ReportClient(String target, String url) {
        this.target = target;
        URI uri = URI.create(url);
        endpoint = "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getRawUserInfo() == null
            && uri.getRawQuery() == null && uri.getRawFragment() == null && "/v1/reports".equals(uri.getRawPath())
            ? uri : null;
    }

    static ReportClient fromBuild() {
        Properties build = new Properties();
        try (InputStream input = ReportClient.class.getResourceAsStream("/mcfriend-report.properties")) {
            if (input != null) build.load(input);
            return new ReportClient(build.getProperty("target", "?"), build.getProperty("url", ""));
        } catch (IOException | IllegalArgumentException error) {
            return new ReportClient("?", "");
        }
    }

    int send(BugReport report) {
        if (endpoint == null || !report.complete()) return FAILED;
        try {
            return post((HttpURLConnection)endpoint.toURL().openConnection(), report);
        } catch (IOException e) {
            return FAILED;
        }
    }

    static int post(HttpURLConnection connection, BugReport report) throws IOException {
        try {
            byte[] data = report.form();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(CONNECT_MS);
            connection.setReadTimeout(READ_MS);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            connection.setRequestProperty("X-McFriend-Report", "1");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(data.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(data);
            }
            int status = connection.getResponseCode();
            if (status == 429) return LIMITED;
            if (status != 201 && status != 200) return FAILED;
            // Accept only an issue number. The relay cannot supply a link or text for the client to display.
            try (InputStream input = connection.getInputStream()) {
                int number = 0;
                for (int digit; (digit = input.read()) != -1;) {
                    if (digit < '0' || digit > '9' || number > 99999999 || (number == 0 && digit == '0')) return FAILED;
                    number = number * 10 + digit - '0';
                }
                return number > 0 ? number : FAILED;
            }
        } finally {
            connection.disconnect();
        }
    }
}
