package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.skills.SkillTiers;


public final class SkillsPanel {
    private static boolean on;

    private SkillsPanel() {
    }

    public static void register() {
        on = Platform.get().isDevelopment();
    }

    public static void routes(HttpServer server) {
        if (on) {
            server.createContext("/navyki", SkillsPanel::page);
            server.createContext("/navyki/data", SkillsPanel::data);
            server.createContext("/navyki/set", SkillsPanel::setDown2);
            server.createContext("/povyshenie", SkillsPanel::pagePromotion);
            server.createContext("/povyshenie/data", SkillsPanel::dataPromotion);
            server.createContext("/povyshenie/up", SkillsPanel::raise);
        }
    }

    public static void address(int port, List<String> net) {
        if (on) {
            String code = WeatherPanel.codeWindow();
            StringBuilder file = new StringBuilder("Окно ступеней навыков. Код: " + code + "\n\n");
            String here = "http://127.0.0.1:" + port + "/navyki";
            McFriend.LOGGER.info("Навыки, окно ступеней на этом компьютере: {}", here);
            file.append("На этом компьютере: ").append(here).append('\n');

            for (String host : net) {
                String there2 = "http://" + host + ":" + port + "/navyki?k=" + code;
                McFriend.LOGGER.info("Навыки, окно ступеней с телефона (тот же вайфай): {}", there2);
                file.append("С телефона (тот же вайфай): ").append(there2).append('\n');
            }

            written2("окно-навыков.txt", file.toString());
            StringBuilder файл2 = new StringBuilder("Окно повышения навыков. Код: " + code + "\n\n");
            String здесь2 = "http://127.0.0.1:" + port + "/povyshenie";
            McFriend.LOGGER.info("Навыки, окно повышения на этом компьютере: {}", здесь2);
            файл2.append("На этом компьютере: ").append(здесь2).append('\n');

            for (String host : net) {
                String there2 = "http://" + host + ":" + port + "/povyshenie?k=" + code;
                McFriend.LOGGER.info("Навыки, окно повышения с телефона (тот же вайфай): {}", there2);
                файл2.append("С телефона (тот же вайфай): ").append(there2).append('\n');
            }

            written2("окно-повышения.txt", файл2.toString());
        }
    }

    private static void written2(String name, String text) {
        try {
            Path path = Platform.get().gameDir().resolve("mcfriend").resolve(name);
            Files.createDirectories(path.getParent());
            Files.writeString(path, text, StandardCharsets.UTF_8);
        } catch (IOException trouble) {
            McFriend.LOGGER.warn("Навыки: не записал {} — {}", name, trouble.getMessage());
        }
    }

    private static boolean own(HttpExchange обмен) {
        InetAddress fromWhere = обмен.getRemoteAddress().getAddress();
        if (fromWhere != null && fromWhere.isLoopbackAddress()) {
            return true;
        }

        String request = обмен.getRequestURI().getRawQuery();
        return request != null && request.matches("(.*&)?k=" + WeatherPanel.codeWindow() + "(&.*)?");
    }

    private static void page(HttpExchange обмен) throws IOException {
        String path = обмен.getRequestURI().getPath();
        if (!"/navyki".equals(path) && !"/navyki/".equals(path)) {
            fromGive(обмен, 404, "text/plain; charset=utf-8", "нет такого");
        } else if (!own(обмен)) {
            fromGive(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…");
        } else {
            try (InputStream in = SkillsPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/navyki.html")) {
                if (in == null) {
                    fromGive(обмен, 404, "text/plain; charset=utf-8", "navyki.html не нашлась");
                    return;
                }

                fromGive(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
            }
        }
    }

    private static void data(HttpExchange обмен) throws IOException {
        if (!own(обмен)) {
            fromGive(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            StringBuilder json = new StringBuilder("{");

            for (int i = 0; i < SkillTiers.BRANCH.length; i++) {
                String in = SkillTiers.BRANCH[i];
                json.append(i == 0 ? "" : ",").append('"').append(in).append("\":").append(SkillTiers.tier(in));
            }

            fromGive(обмен, 200, "application/json; charset=utf-8", json.append('}').toString());
        }
    }

    private static void setDown2(HttpExchange обмен) throws IOException {
        if (!own(обмен)) {
            fromGive(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            String request = обмен.getRequestURI().getRawQuery();
            String branch = "";
            int n = 0;

            for (String pair : request == null ? new String[0] : request.split("&")) {
                if (pair.startsWith("branch=")) {
                    branch = pair.substring(7);
                } else if (pair.startsWith("n=")) {
                    try {
                        n = Integer.parseInt(pair.substring(2));
                    } catch (NumberFormatException NOT) {
                        n = 0;
                    }
                }
            }

            if (n >= 1 && n <= 5 && ("all".equals(branch) || SkillTiers.exists(branch))) {
                for (String in : SkillTiers.BRANCH) {
                    if ("all".equals(branch) || in.equals(branch)) {
                        SkillTiers.setDown2(in, n);
                    }
                }

                fromGive(обмен, 200, "text/plain; charset=utf-8", "ок");
            } else {
                fromGive(обмен, 400, "text/plain; charset=utf-8", "не понял: ветка и ступень 1–5");
            }
        }
    }

    private static void pagePromotion(HttpExchange обмен) throws IOException {
        String path = обмен.getRequestURI().getPath();
        if (!"/povyshenie".equals(path) && !"/povyshenie/".equals(path)) {
            fromGive(обмен, 404, "text/plain; charset=utf-8", "нет такого");
        } else if (!own(обмен)) {
            fromGive(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…");
        } else {
            try (InputStream in = SkillsPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/povyshenie.html")) {
                if (in == null) {
                    fromGive(обмен, 404, "text/plain; charset=utf-8", "povyshenie.html не нашлась");
                    return;
                }

                fromGive(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
            }
        }
    }

    private static void dataPromotion(HttpExchange обмен) throws IOException {
        if (!own(обмен)) {
            fromGive(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            StringBuilder json = new StringBuilder("{");

            for (int i = 0; i < SkillTiers.BRANCH.length; i++) {
                String in = SkillTiers.BRANCH[i];
                json.append(i == 0 ? "" : ",")
                    .append('"')
                    .append(in)
                    .append("\":[")
                    .append(SkillTiers.tier(in))
                    .append(',')
                    .append(SkillTiers.show2(in))
                    .append(']');
            }

            fromGive(обмен, 200, "application/json; charset=utf-8", json.append('}').toString());
        }
    }

    private static void raise(HttpExchange обмен) throws IOException {
        if (!own(обмен)) {
            fromGive(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            String request = обмен.getRequestURI().getRawQuery();
            String branch = "";

            for (String pair : request == null ? new String[0] : request.split("&")) {
                if (pair.startsWith("branch=")) {
                    branch = pair.substring(7);
                }
            }

            if (!"all".equals(branch) && !SkillTiers.exists(branch)) {
                fromGive(обмен, 400, "text/plain; charset=utf-8", "не понял ветку");
            } else {
                int grow = 0;

                for (String in : SkillTiers.BRANCH) {
                    if (("all".equals(branch) || in.equals(branch)) && SkillTiers.raise(in)) {
                        grow++;
                    }
                }

                fromGive(обмен, 200, "text/plain; charset=utf-8", grow > 0 ? "ок" : "уже пятая");
            }
        }
    }

    private static void fromGive(HttpExchange обмен, int status, String type, String body) throws IOException {
        fromGive(обмен, status, type, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void fromGive(HttpExchange обмен, int status, String type, byte[] body) throws IOException {
        обмен.getResponseHeaders().add("Content-Type", type);
        обмен.getResponseHeaders().add("Cache-Control", "no-store");
        обмен.sendResponseHeaders(status, body.length);

        try (OutputStream out = обмен.getResponseBody()) {
            out.write(body);
        }
    }
}
