package net.donila.friend.debug;

import net.donila.friend.platform.PositionText;

import java.io.BufferedWriter;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Trick;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;


public abstract class ActionTimeline {
    static final ActionLogFiles<WasBefore, Position> LOG = new ActionLogFiles<>();
    private static final int PULSE = 100;
    private static final float SHIVER = 0.3F;
    private static final double STEP2 = 0.02;
    private static final int ON_PREP_MOVE = 10;
    private static final boolean IN_DETAIL = true;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    static final boolean OFF = !Boolean.getBoolean("mcfriend.actionlog");
    private static final int LONG_SEARCH = 10;
    private static final DateTimeFormatter CLOCK_MS = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    ActionTimeline() {
    }

    public static void forget(int entityId, boolean client) {
        LOG.forget(entityId, client);
    }

    public static void close(boolean client) {
        LOG.close(client);
    }

    public static boolean writer3() {
        return !OFF && !LOG.server.failed;
    }

    static String fromWhere(String where) {
        return where != null && !where.isEmpty() ? "   ← " + where : "";
    }

    public static void tick(BoryaEntity who) {
        if (!OFF && !LOG.server.failed && !ActionLog.client(who) && !ActionLog.replay(who)) {
            WasBefore was = LOG.previous.computeIfAbsent(ActionLog.id(who), id -> new WasBefore());
            long now2 = ActionLog.now(who);
            if (was.tick0 < 0L) {
                was.tick0 = now2;
                was.where = new Position(who.getX(), who.getY(), who.getZ());
                was.turns = ActionLog.head(who);
                was.body = ActionLog.body(who);
                was.tilt = ActionLog.pitch(who);
                was.pulse = now2;
                writer2(who, was, now2, "НАЧАЛО", "Боря в " + where(who));
            }

            String task2 = who.tasks().now();
            if (!task2.equals(was.task2)) {
                was.task2 = task2;
                writer2(who, was, now2, "ДЕЛО", task2 + fromWhere(who.tasks().fromWhere()));
            }

            Object goals2 = who.eyes().who2() != null ? who.eyes().who2() : who.eyes().point();
            boolean eye3 = who.eyes().eye3();
            if (goals2 != was.goals2 || eye3 != was.eye3) {
                was.goals2 = goals2;
                was.eye3 = eye3;
                writer2(who, was, now2, "ВЗГЛЯД", ActionLog.gaze(who, goals2, eye3) + fromWhere(who.eyes().fromWhereGaze()));
            }

            Object guards = who.eyes().guards();
            String whySo = guards != null ? "" : who.enemy().whySoNotGuards(who);
            if (guards != was.guards || !whySo.equals(was.whySo)) {
                was.guards = guards;
                was.whySo = whySo;
                writer2(who, was, now2, "СЛЕДИТ", guards != null ? ActionLog.track(who, who.eyes().guards()) : "никого" + (whySo.isEmpty() ? "" : " — " + whySo));
            }

            boolean head = who.eyes().leadHead2();
            if (head != was.head) {
                was.head = head;
                writer2(who, was, now2, "ГОЛОВА", head ? "пошла" : "встала");
            }

            int faceSkin = Math.abs(who.eyes().face().trick());
            if (faceSkin != was.faceSkin) {
                was.faceSkin = faceSkin;
                writer2(who, was, now2, "ЛИЦО", nameFaceSkin(faceSkin) + (faceSkin == 0 ? "" : fromWhere(who.eyes().fromWhereFaceSkin())));
            }

            Lines.Phrase phrase = who.bubble().phraseNow();
            if (phrase != null && phrase != was.phrase) {
                writer2(who, was, now2, "ГОВОРИТ", "«" + phrase.text() + "»" + fromWhere(who.bubble().fromWhere()));
            }

            was.phrase = phrase;
            was.say = who.bubble().say();
            Position where = new Position(who.getX(), who.getY(), who.getZ());
            boolean go2 = where.distanceToSqr(was.where) > 4.0E-4;
            was.where = where;
            if (go2 != was.go2) {
                was.go2 = go2;
                writer2(who, was, now2, go2 ? "ИДЁТ" : "СТОИТ", "");
            }

            boolean shield = who.shieldLifts();
            boolean hold2 = who.isBlocking();
            if (shield != was.shield) {
                was.shield = shield;
                if (shield) {
                    was.shieldWith = now2;
                    writer2(who, was, now2, "ЩИТ", "поднял" + fromWhere(who.shieldWhere()));
                } else {
                    was.shieldLowerItIn = now2;
                    writer2(who, was, now2, "ЩИТ", "опустил, был поднят " + (now2 - was.shieldWith) + " тиков" + fromWhere(who.shieldWhere()));
                }
            }

            if (hold2 != was.hold2) {
                was.hold2 = hold2;
                if (hold2) {
                    writer2(who, was, now2, "ЩИТ", "держит: поднят " + (now2 - was.shieldWith) + " тиков");
                }
            }

            boolean search2 = who.searchRoad();
            if (search2 && !was.search2) {
                was.search2 = true;
                was.searchWith = now2;
                was.longName = false;
            } else if (search2 && !was.longName && now2 - was.searchWith >= 10L) {
                was.longName = true;
                writer2(who, was, now2, "ДОРОГА", "ищет уже " + (now2 - was.searchWith) + " тиков, стоит" + ActionLog.to(who.goalsMove()));
            } else if (!search2 && was.search2) {
                was.search2 = false;
                if (was.longName && !who.getRoute().isEmpty()) {
                    writer2(who, was, now2, "ДОРОГА", "нашёл за " + (now2 - was.searchWith) + " тиков" + ActionLog.to(who.goalsMove()));
                }
            }

            Weather.Summary weather = who.weather().now2();
            if (was.weather == null || !weather.thatSame(was.weather)) {
                was.weather = weather;
                writer2(who, was, now2, "ПОГОДА", weather.word());
            }

            float turns = ActionLog.head(who);
            float body = ActionLog.body(who);
            float tilt = ActionLog.pitch(who);
            float dTurns = ActionLog.wrap(turns - was.turns);
            float dBody = ActionLog.wrap(body - was.body);
            float dTilt = tilt - was.tilt;
            boolean moved = Math.abs(dTurns) > 0.3F || Math.abs(dBody) > 0.3F || Math.abs(dTilt) > 0.3F;
            if (go2) {
                writer2(who, was, now2, "ТИК", tick(who, turns, dTurns, body, dBody, tilt, dTilt, where, was.whereTick));
            } else if (moved) {
                writer2(
                    who,
                    was,
                    now2,
                    "ПОВОРОТ",
                    String.format(Locale.ROOT, "голова %.1f (%+.1f) тело %.1f (%+.1f) наклон %.1f (%+.1f)", turns, dTurns, body, dBody, tilt, dTilt)
                );
            }

            was.whereTick = where;
            was.turns = turns;
            was.body = body;
            was.tilt = tilt;
            if (now2 - was.pulse >= 100L) {
                was.pulse = now2;
                writer2(who, was, now2, "ПУЛЬС", String.format(Locale.ROOT, "голова %.1f тело %.1f наклон %.1f · %s", turns, body, tilt, where(who)));
            }

            if ((now2 - was.tick0) % 20L == 0L) {
                LOG.server.flush();
            }
        }
    }

    private static String tick(BoryaEntity who, float head, float dHead, float body, float dBody, float tilt, float dTilt, Position where, Position wasThere) {
        StringBuilder with = new StringBuilder(
            String.format(
                Locale.ROOT,
                "голова %.1f (%+.1f) наклон %.1f (%+.1f) тело %.1f (%+.1f) ход %.1f",
                ActionLog.wrap(head),
                dHead,
                tilt,
                dTilt,
                ActionLog.wrap(body),
                dBody,
                ActionLog.wrap(ActionLog.yaw(who))
            )
        );
        if (wasThere != null) {
            double dx = where.x - wasThere.x;
            double dz = where.z - wasThere.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            with.append(
                d > 0.005
                    ? String.format(
                        Locale.ROOT,
                        " | сдвиг %.0f° %.3f бл, вверх %+.2f",
                        ActionLog.wrap((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0)),
                        d,
                        where.y - wasThere.y
                    )
                    : " | на месте"
            );
        }

        with.append(ActionLog.grounded(who) ? ", земля" : ", воздух");
        Position goals2 = ActionLog.goal(who);
        if (goals2 != null) {
            Position eye2 = new Position(who.getX(), who.getEyeY(), who.getZ());
            double dx = goals2.x - eye2.x;
            double dy = goals2.y - eye2.y;
            double dz = goals2.z - eye2.z;
            double gor = Math.sqrt(dx * dx + dz * dz);
            float aside = ActionLog.wrap((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0) - head);
            float down = (float)(-Math.toDegrees(Math.atan2(dy, gor))) - tilt;
            String past = who.eyes().resultPast();
            with.append(
                String.format(
                    Locale.ROOT,
                    " | глаза: %s%s, %.1f бл, от головы вбок %+.0f°, %s %.0f°",
                    who.eyes().resultWhose(),
                    past.isEmpty() ? "" : " (" + past + ")",
                    Math.sqrt(dx * dx + dy * dy + dz * dz),
                    aside,
                    down >= 0.0F ? "вниз" : "вверх",
                    Math.abs(down)
                )
            );
        } else {
            with.append(" | глаза: никуда");
        }

        Route route = who.getRoute();
        if (!route.isEmpty()) {
            int move2 = who.moveRoute();
            with.append(String.format(Locale.ROOT, " | маршрут %d/%d", move2, route.size()));
            if (move2 >= 0 && move2 < route.size()) {
                Move m = route.move(move2);
                with.append(' ').append(m.kind()).append(" → ").append(PositionText.format(m.to()));
            }
        }

        if (who.inJump()) {
            with.append(" | прыжок, в воздухе ").append(who.tickAir()).append(" т");
        }

        if (who.run()) {
            with.append(" | бегом");
        }

        return with.toString();
    }

    private static String nameFaceSkin(int faceSkin) {
        return Trick.name(faceSkin);
    }

    private static String where(BoryaEntity who) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", who.getX(), who.getY(), who.getZ());
    }

    public static void tickClient(BoryaEntity who) {
        if (!OFF && !LOG.client.failed && ActionLog.client(who)) {
            float head = ActionLog.head(who);
            float body = ActionLog.body(who);
            float tilt = ActionLog.pitch(who);
            float[] was = LOG.angles.put(ActionLog.id(who), new float[]{head, body, tilt});
            Position where = new Position(who.getX(), who.getY(), who.getZ());
            Position wasThere = LOG.positions.put(ActionLog.id(who), where);
            if (was != null && wasThere != null) {
                float dB = ActionLog.wrap(head - was[0]);
                float dTr = ActionLog.wrap(body - was[1]);
                float dN = tilt - was[2];
                double dx = where.x - wasThere.x;
                double dz = where.z - wasThere.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (!(Math.abs(dB) <= 0.3F) || !(Math.abs(dTr) <= 0.3F) || !(Math.abs(dN) <= 0.3F) || !(d <= 0.02)) {
                    BufferedWriter whereTo = LOG.client.writer();
                    if (whereTo != null) {
                        Eyes eye2 = who.eyes();

                        try {
                            whereTo.write(
                                String.format(
                                    Locale.ROOT,
                                    "%s т=%-7d КЛИЕНТ голова %.1f (%+.1f) наклон %.1f (%+.1f) тело %.1f (%+.1f) | %s | зрачки Л %+.2f %+.2f П %+.2f %+.2f%n",
                                    LocalTime.now().format(CLOCK_MS),
                                    ActionLog.age(who),
                                    ActionLog.wrap(head),
                                    dB,
                                    tilt,
                                    dN,
                                    ActionLog.wrap(body),
                                    dTr,
                                    d > 0.005
                                        ? String.format(
                                            Locale.ROOT, "сдвиг %.0f° %.3f бл", ActionLog.wrap((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0)), d
                                        )
                                        : "на месте",
                                    eye2.pupilH(true),
                                    eye2.pupilBy(true),
                                    eye2.pupilH(false),
                                    eye2.pupilBy(false)
                                )
                            );
                            LOG.client.lineWritten();
                        } catch (IOException trouble) {
                            LOG.client.fail(trouble);
                        }
                    }
                }
            }
        }
    }

    static void writer2(BoryaEntity who, WasBefore was, long now2, String what, String IN_DETAIL) {
        BufferedWriter whereTo = LOG.server.writer();
        if (whereTo != null) {
            try {
                whereTo.write(
                    String.format(
                        Locale.ROOT,
                        "%s т=%-7d %s%-8s %s%n",
                        LocalTime.now().format(CLOCK),
                        now2 - was.tick0,
                        LOG.previous.size() > 1 ? "#" + ActionLog.id(who) + " " : "",
                        what,
                        IN_DETAIL
                    )
                );
            } catch (IOException trouble) {
                LOG.server.fail(trouble);
            }
        }
    }

    static final class WasBefore {
        long tick0 = -1L;
        String task2 = "";
        Object goals2;
        boolean eye3;
        Object guards;
        String whySo = "";
        boolean head;
        int faceSkin;
        boolean say;
        Lines.Phrase phrase;
        boolean go2;
        float turns;
        float body;
        float tilt;
        Position where;
        long pulse;
        Weather.Summary weather;
        boolean shield;
        boolean hold2;
        long shieldWith = -1L;
        long shieldLowerItIn = -1L;
        boolean search2;
        long searchWith;
        boolean longName;
        Position whereTick;
    }

    static final class Position {
        final double x, y, z;
        Position(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        double distanceToSqr(Position other) {
            double dx = x - other.x, dy = y - other.y, dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }
    }
}
