package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.Language;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.task.PastimeRules.Game;

/** Server-side entry points. Opening someone else's wheel never grants control of their companion. */
public final class Pastimes {
    private static final String PLAY = "Развлечения";
    private static final String FISH = "Рыбалка";
    private static final String[] SPECIES = {"Треска", "Лосось", "Иглобрюх", "Тропическая рыба"};
    private static final Map<UUID, PastimeRound> ROUNDS = new HashMap<>();
    private static final Map<UUID, FishingTrip> TRIPS = new HashMap<>();
    private static final Map<UUID, PastimeRound> INVITES = new HashMap<>();

    private Pastimes() {}

    public static void register() {
        Platform.get().events().serverTickEnd(server -> tick());
        Platform.get().events().playerDisconnect((player, server) -> {
            UUID id = ErrandWorld.id(player);
            PastimeRound pending = INVITES.remove(id);
            if (pending != null) pending.decline(id);
            PastimeRound round = ROUNDS.get(id);
            if (round != null) round.remove(id);
            for (FishingTrip trip : new ArrayList<>(TRIPS.values())) {
                if (trip.owner.id.equals(id)) trip.stop();
            }
        });
        Platform.get().events().serverStopped(server -> {
            TRIPS.clear();
            ROUNDS.clear();
            INVITES.clear();
        });
    }

    static void tick() {
        if (!ROUNDS.isEmpty()) {
            for (PastimeRound round : new LinkedHashSet<>(ROUNDS.values())) round.tick();
        }
        if (!TRIPS.isEmpty()) {
            for (FishingTrip trip : new ArrayList<>(TRIPS.values())) {
                if (!trip.valid()) trip.stop();
            }
        }
    }

    static String tr(UUID viewer, String text) {
        return Language.translate(PlayerLanguage.code(viewer), text);
    }

    public static String stats(BoryaEntity who, UUID viewer) {
        Angling a = who.fish().angling;
        int tier = a.level();
        return tr(viewer, FISH) + " · " + (tier == 0 ? a.lessons + "/3" : tr(viewer, PastimeRules.SKILLS[tier - 1]))
            + " · " + tr(viewer, "Улов") + " " + a.catches + " · " + tr(viewer, "Сокровища") + " " + a.treasure
            + " · " + tr(viewer, "Победы") + " " + a.wins
            + (a.favorite() < 0 ? "" : " · " + tr(viewer, SPECIES[a.favorite()]));
    }

    private static String unsafe(BoryaEntity who) {
        if (who.inFaint()) return "Боря в обмороке";
        if (who.isSleeping()) return "Боря спит";
        if (who.angry()) return "Боря злится";
        if (Tiredness.tired(who)) return "Боря устал";
        if (who.meters().value("сытость") <= 2.0) return "Боря голоден";
        if (who.ordered() || ErrandWorld.riding(who)) return "Боря занят";
        if (!ErrandWorld.active(who) || who.perished() || who.fleeing() || who.getsOut()
                || who.enemy().alert() || who.hurtTime > 0 || ErrandWorld.wet(who)) return "Сейчас опасно";
        return "";
    }

    static boolean safe(BoryaEntity who) { return unsafe(who).isEmpty(); }

    private static String unavailable(BoryaEntity who) {
        String reason = unsafe(who);
        if (!reason.isEmpty()) return reason;
        if (busy(who) || who.tasks().queue.busy(who)
                || !who.tasks().withoutDoes() && !(who.tasks().current() instanceof LeisureTask)) return "Боря занят";
        return "";
    }

    static boolean free(BoryaEntity who) { return unavailable(who).isEmpty(); }

    /** Participants may be on opposite edges of the arena, outside normal visitor range. */
    public static BoryaEntity roundTarget(UUID actor) {
        PastimeRound round = ROUNDS.get(actor);
        if (round == null) round = INVITES.get(actor);
        return round == null ? null : round.hostCat;
    }

    static boolean busy(BoryaEntity who) {
        UUID id = ErrandWorld.id(who);
        return TRIPS.containsKey(id) || ROUNDS.containsKey(id);
    }

    public static boolean maySendFishing(BoryaEntity who) { return who.fish().angling.level() >= 6; }

    /** The hand-light module shares the non-inventory offhand display with fishing. */
    public static boolean casting(BoryaEntity who) {
        UUID id = ErrandWorld.id(who);
        FishingTrip trip = TRIPS.get(id);
        if (trip != null) return trip.displaying();
        PastimeRound round = ROUNDS.get(id);
        return round != null && round.casting(id);
    }

    public static UUID angler(BoryaEntity who) {
        FishingTrip trip = TRIPS.get(ErrandWorld.id(who));
        return trip == null ? null : trip.owner.id;
    }

    public static void cancel(BoryaEntity who) {
        UUID id = ErrandWorld.id(who);
        FishingTrip trip = TRIPS.remove(id);
        if (trip != null) trip.release();
        PastimeRound round = ROUNDS.get(id);
        if (round != null) round.remove(id);
    }

    public static boolean hidden(BoryaEntity who, Object player) {
        if (ROUNDS.isEmpty() || who == null) return false;
        PastimeRound round = ROUNDS.get(ErrandWorld.id(who));
        return round != null && round.hiding() && ROUNDS.get(PlayWorld.id(player)) == round;
    }

    static boolean join(PastimeRound round, UUID id) {
        return ROUNDS.putIfAbsent(id, round) == null;
    }

    static void leave(PastimeRound round, UUID id) { ROUNDS.remove(id, round); }
    static void clearInvites(PastimeRound round) { INVITES.values().removeIf(value -> value == round); }

    static boolean invite(PastimeRound round, PlayWorld.Actor player) {
        if (ROUNDS.containsKey(player.id) || INVITES.putIfAbsent(player.id, round) != null) return false;
        player.message(round.host.name() + " · " + player.tr(round.game.title) + " · R → " + player.tr(PLAY));
        return true;
    }

    /** Called only when a vanilla hook produces loot. Dropping/picking up stacks never scores. */
    public static void caught(Object player, String item) {
        if (player == null || TRIPS.isEmpty() && ROUNDS.isEmpty()) return;
        UUID actor = PlayWorld.id(player);
        int points = PastimeRules.points(item);
        PastimeRound round = ROUNDS.get(actor);
        if (round != null) round.catchFish(actor, points);
        if (points > 0 && points < 5) {
            for (FishingTrip trip : new ArrayList<>(TRIPS.values())) {
                if (trip.owner.id.equals(actor)) trip.lesson();
            }
        }
    }

    public static boolean snowHit(Object shooter, Object target) {
        if (shooter == null || target == null) return false;
        UUID attacker = PlayWorld.id(shooter), victim = PlayWorld.id(target);
        PastimeRound round = ROUNDS.get(attacker);
        if (round != null && ROUNDS.get(victim) == round && round.hit(attacker, victim)) return true;
        // A stray companion projectile must not provoke unrelated mobs, even after the timer expires.
        return shooter instanceof BoryaEntity;
    }

    private static void option(List<WheelShow.Answer> out, String id, String label, String folder) {
        out.add(new WheelShow.Answer("fun_" + id, label, true, "", folder));
    }

    public static void options(BoryaEntity who, Object player, List<WheelShow.Answer> out) {
        PlayWorld.Actor viewer = new PlayWorld.Actor(player);
        UUID actor = viewer.id;
        PastimeRound round = ROUNDS.get(actor);
        if (round != null) {
            if (round.present(viewer)) round.options(actor, out);
            return;
        }
        PastimeRound invite = INVITES.get(actor);
        if (invite != null) {
            if (viewer.active(invite.hostCat)) {
                if (viewer.near(invite.hostCat, 16)) {
                    option(out, "accept", invite.needsOwner(actor) ? "Разрешить спутнику играть" : "Принять приглашение", PLAY);
                    if (who.ownedById(actor) && viewer.near(who, 8) && invite.canPair() && free(who)) {
                        option(out, "pair", "Вместе со спутником", PLAY);
                    }
                }
                option(out, "decline", "Отклонить приглашение", PLAY);
            }
            return;
        }
        if (!PlayWorld.near(who, player, 32)) return;
        if (ROUNDS.containsKey(ErrandWorld.id(who)) && SharedAccess.manager(who, actor)) {
            option(out, "abort", "Остановить игру", PLAY);
            return;
        }
        UUID angler = angler(who);
        if (angler != null) {
            if (angler.equals(actor) || SharedAccess.manager(who, actor)) option(out, "fish_stop", "Закончить рыбалку", FISH);
            return;
        }
        if (!PlayWorld.near(who, player, 8)) return;
        if (SharedAccess.orders(who, actor)) {
            int tier = who.fish().angling.level();
            option(out, "skills", "Навыки рыбалки", FISH);
            if (tier == 0) option(out, "fish_teach", "Научить рыбачить", FISH);
            else option(out, "fish_together", "Рыбачить вместе", FISH);
            if (tier >= 6) {
                option(out, "fish_ten", "Налови десять рыб", FISH);
                option(out, "fish_sunset", "Рыбачь до заката", FISH);
                if (!who.fish().angling.water.isEmpty()) option(out, "fish_lake", "Вернись к озеру", FISH);
            }
            if (tier >= 8) option(out, "fish_cook", "Приготовь улов", FISH);
        }
        String reason = unavailable(who);
        if (reason.isEmpty() && ErrandWorld.time(who) < who.fish().angling.invited) reason = "Подожди немного";
        for (Game game : Game.values()) {
            if (!canHost(game, who, actor)) continue;
            if (game == Game.HIDE) {
                String folder = PLAY + "/" + game.title;
                out.add(new WheelShow.Answer("fun_new_HIDE", "Я ищу", reason.isEmpty(), reason, folder));
                out.add(new WheelShow.Answer("fun_new_seek", "Пусть Боря ищет", reason.isEmpty(), reason, folder));
            } else {
                out.add(new WheelShow.Answer("fun_new_" + game.name(), game.title, reason.isEmpty(), reason, PLAY));
            }
        }
    }

    private static boolean canHost(Game game, BoryaEntity who, UUID actor) {
        // Only a controller can stake a flower from the bag or wear out the rod.
        return game != Game.HUNT && game != Game.FISH || SharedAccess.orders(who, actor);
    }

    public static boolean choose(BoryaEntity who, Object player, String id) {
        if (!id.startsWith("fun_")) return false;
        PlayWorld.Actor actor = new PlayWorld.Actor(player);
        PastimeRound round = ROUNDS.get(actor.id);
        if (round != null) return round.present(actor) && round.choose(actor.id, id);
        if ("fun_abort".equals(id)) {
            if (!PlayWorld.near(who, player, 32) || !ROUNDS.containsKey(ErrandWorld.id(who))
                    || !SharedAccess.manager(who, actor.id)) return false;
            cancel(who);
            return true;
        }
        PastimeRound invitation = INVITES.get(actor.id);
        if (invitation != null) {
            if (!actor.active(invitation.hostCat)) return false;
            if ("fun_decline".equals(id)) {
                INVITES.remove(actor.id);
                invitation.decline(actor.id);
                return true;
            }
            boolean pair = "fun_pair".equals(id);
            if (!pair && !"fun_accept".equals(id)) return false;
            if (pair && (!who.ownedById(actor.id) || !PlayWorld.near(who, player, 8) || !free(who))) return false;
            if (!invitation.accept(actor, pair ? who : null)) return false;
            INVITES.remove(actor.id);
            return true;
        }
        if (!PlayWorld.near(who, player, 32)) return false;
        if ("fun_fish_stop".equals(id)) {
            if (angler(who) == null || !actor.id.equals(angler(who)) && !SharedAccess.manager(who, actor.id)) return false;
            cancel(who);
            return true;
        }
        if (!PlayWorld.near(who, player, 8)) return false;
        if ("fun_skills".equals(id) && SharedAccess.orders(who, actor.id)) {
            actor.message(stats(who, actor.id));
            for (int i = 0; i < PastimeRules.SKILLS.length; i++) {
                String need = i == 0 ? "3 × " + actor.tr("Наблюдение") : String.valueOf(PastimeRules.requirement(i + 1));
                actor.message((who.fish().angling.level() > i ? "✓ " : "◇ ") + actor.tr(PastimeRules.SKILLS[i]) + " · " + need);
            }
            return true;
        }
        if (!free(who)) return false;
        if (id.startsWith("fun_fish_") && SharedAccess.orders(who, actor.id)) {
            FishingTrip trip = FishingTrip.request(who, actor, id);
            if (trip == null) return false;
            TRIPS.put(ErrandWorld.id(who), trip);
            who.cancelMeeting();
            return true;
        }
        if (ErrandWorld.time(who) >= who.fish().angling.invited) {
            if ("fun_new_seek".equals(id)) return PastimeRound.open(who, actor, Game.HIDE, true);
            for (Game game : Game.values()) {
                if (id.equals("fun_new_" + game.name()) && canHost(game, who, actor.id)) return PastimeRound.open(who, actor, game, false);
            }
        }
        return false;
    }

    static void play(BoryaEntity who) {
        FishingTrip trip = TRIPS.get(ErrandWorld.id(who));
        if (trip != null) trip.tick();
    }
}
