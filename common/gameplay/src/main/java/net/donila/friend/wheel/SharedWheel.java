package net.donila.friend.wheel;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.wheel.WheelShow.Answer;

/** The wheel sends player IDs, never a name parsed back from a translated label. */
final class SharedWheel {
    private static final String FOLDER = WheelRules.HOME_FOLDER + "/Доверенные игроки";
    private SharedWheel() {}

    static void options(Wheel.Session session, BoryaEntity who, List<Answer> options) {
        if (!who.sharedCompanion()) return;
        if (SharedAccess.pending(who, session.owner) && session.sameWorld(who)
                && session.distanceSquared(who) <= WheelRules.HAND * WheelRules.HAND && session.visible(who)) {
            options.add(new Answer("access_accept", "Принять права хозяина", true, ""));
            options.add(new Answer("access_decline", "Отклонить передачу", true, ""));
        }
        if (!SharedAccess.manager(who, session.owner)) return;
        Map<UUID, String> trusted = SharedAccess.trusted(who);
        Map<UUID, String> online = session.players();
        for (Map.Entry<UUID, String> entry : trusted.entrySet()) {
            UUID id = entry.getKey();
            String name = online.getOrDefault(id, entry.getValue());
            options.add(new Answer("access_revoke_" + id, name, true, "", FOLDER + "/Отозвать доступ"));
        }
        for (Map.Entry<UUID, String> entry : online.entrySet()) {
            UUID id = entry.getKey();
            if (session.owner.equals(id)) continue;
            if (!trusted.containsKey(id)) {
                options.add(new Answer("access_trust_" + id, entry.getValue(), true, "", FOLDER + "/Добавить"));
            }
            options.add(new Answer("access_invite_" + id, entry.getValue(), true, "", FOLDER + "/Передать права"));
        }
        if (trusted.isEmpty() && online.size() < 2) {
            options.add(new Answer("access_empty", "Других игроков нет", false, "", FOLDER));
        }
    }

    /** Called only after WheelMenu found the exact option in the current permissions snapshot. */
    static boolean choose(Wheel.Session session, BoryaEntity who, String id) {
        String[] parts = id.split("_", 3);
        UUID target = parts.length == 3 ? UUID.fromString(parts[2]) : null;
        String action = parts[1];
        String name = target == null ? "" : session.players().get(target);
        if (!SharedAccess.update(who, session.owner, action, target, name)) return false;
        if ("invite".equals(action)) {
            session.tell(target, "Вам предлагают стать хозяином Бори. Откройте колесо рядом с ним в течение минуты.");
            session.message(PlayerLanguage.tr(session.player, "Предложение отправлено"));
        } else {
            session.message(PlayerLanguage.tr(session.player, "Права Бори обновлены"));
        }
        return true;
    }
}
