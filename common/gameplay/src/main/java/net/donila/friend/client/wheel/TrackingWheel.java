package net.donila.friend.client.wheel;

import java.util.List;
import net.donila.friend.client.glow.PointerHud;
import net.donila.friend.wheel.WheelShow;

final class TrackingWheel {
    private TrackingWheel() {}

    static void add(List<WheelShow.Answer> answers) {
        answers.removeIf(answer -> {
            String id = answer.id();
            return "подсветить".equals(id) || "указать".equals(id) || "пассив".equals(id) || "актив".equals(id);
        });
        answers.removeIf(answer -> "impostor".equals(answer.id()));
        if (net.donila.friend.module.impostor.ImpostorModule.view() != null) {
            answers.add(new WheelShow.Answer("impostor", net.donila.friend.client.ImpostorScreen.label(), true, "", ""));
        }
        boolean hasAction = answers.stream().anyMatch(a -> a.folder().startsWith("Действие…"));
        String searchFolder = hasAction ? "Действие…/Отслеживание…" : "Отслеживание";
        answers.add(new WheelShow.Answer(
            "пассив",
            trackingLabel("пассив", PointerHud.passiveOn()),
            true,
            "",
            searchFolder
        ));
        answers.add(new WheelShow.Answer(
            "актив",
            trackingLabel("актив", PointerHud.searching()),
            true,
            "",
            searchFolder
        ));
    }

    private static String trackingLabel(String id, boolean on) {
        if ("пассив".equals(id)) {
            return on ? "Пассивное отслеживание · вкл" : "Пассивное отслеживание";
        }
        return on ? "Активный поиск · вкл" : "Активный поиск";
    }

    private static boolean trackingToggle(WheelShow.Answer answer) {
        return "пассив".equals(answer.id()) || "актив".equals(answer.id());
    }

    static String shownText(WheelShow.Answer answer) {
        if ("пассив".equals(answer.id())) {
            return trackingLabel("пассив", PointerHud.passiveOn());
        }
        if ("актив".equals(answer.id())) {
            return trackingLabel("актив", PointerHud.searching());
        }
        return answer.text();
    }

    static String widest(WheelShow.Answer answer) {
        return trackingToggle(answer) ? trackingLabel(answer.id(), true) : answer.text();
    }
}
