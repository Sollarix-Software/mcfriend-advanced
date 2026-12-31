package net.donila.friend.task;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.LivingSocial;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.task.PastimeRules.Game;
import net.donila.friend.task.PastimeRules.Team;
import net.donila.friend.task.PlayWorld.Actor;
import net.donila.friend.wheel.WheelShow;

/** Server-owned lobby and round. The clock advances once, regardless of the number of companions. */
final class PastimeRound {
    final Game game;
    final Actor host;
    final BoryaEntity hostCat;
    private final Map<UUID, Actor> members = new LinkedHashMap<>();
    private final PlayWorld.Arena arena;
    private final long created;
    private boolean running;
    private Actor keeper;
    private boolean pending;
    private boolean catSeeks;
    private Team teams = Team.SOLO;
    private int age;
    private Actor seeker;
    private int lastTag;
    private int[] notes = new int[0];
    private int turn;
    private int show;
    private int next;
    private int echoDeadline;
    private boolean closed;

    private PastimeRound(BoryaEntity cat, Actor person, Game game) {
        this.game = game;
        this.host = person;
        this.hostCat = cat;
        this.arena = new PlayWorld.Arena(cat);
        this.created = ErrandWorld.time(cat);
    }

    static boolean open(BoryaEntity cat, Actor player, Game game, boolean catSeeks) {
        PastimeRound round = new PastimeRound(cat, player, game);
        round.catSeeks = catSeeks;
        if (!round.add(player)) return false;
        UUID owner = cat.ownerId().orElse(null);
        if (owner != null && !owner.equals(player.id)) {
            round.keeper = PlayWorld.find(cat, owner);
            round.pending = true;
            player.tell("Нужно согласие хозяина");
            if (round.keeper == null || !Pastimes.invite(round, round.keeper)) {
                round.finish(false);
                return false;
            }
            cat.fish().angling.invited = round.created + 200;
            return true;
        }
        if (!round.add(new Actor(cat))) { round.finish(false); return false; }
        return round.inviteOrStart();
    }

    /** A local game has no lobby. Wait only when someone can actually join. */
    private boolean inviteOrStart() {
        boolean invited = false;
        if (members.size() < game.capacity) {
            for (Actor guest : PlayWorld.guests(hostCat)) {
                if (keeper == null || !keeper.id.equals(guest.id)) invited |= Pastimes.invite(this, guest);
            }
        }
        if (!invited) {
            if (start(Team.SOLO)) return true;
            finish(false);
            return false;
        }
        hostCat.fish().angling.invited = ErrandWorld.time(hostCat) + 200;
        announce("Сбор участников");
        host.tell("Открой R и выбери «Начать игру»");
        return true;
    }

    boolean present(Actor actor) {
        return actor.active(hostCat) && arena.inside(actor);
    }

    boolean needsOwner(UUID id) { return pending && keeper.id.equals(id); }
    boolean canPair() { return members.size() + 2 <= game.capacity; }
    void decline(UUID id) { if (needsOwner(id)) finish(false); }

    private boolean add(Actor actor) {
        if (members.size() >= game.capacity || !Pastimes.join(this, actor.id)) return false;
        actor.joined = ErrandWorld.time(hostCat);
        members.put(actor.id, actor);
        if (actor.cat != null) {
            // Different companions often share the default name. Keep the scorecard unambiguous.
            Actor owner = members.get(actor.cat.ownerId().orElse(null));
            if (owner == null && keeper != null && actor.cat.ownedById(keeper.id)) owner = keeper;
            if (owner != null) actor.ownerName = owner.name();
            actor.cat.cancelMeeting();
        }
        return true;
    }

    boolean accept(Actor actor, BoryaEntity cat) {
        if (running || closed || !present(actor) || !actor.near(hostCat, 16)
                || members.size() + (cat == null ? 1 : 2) > game.capacity) return false;
        if (pending) {
            if (!needsOwner(actor.id) || !hostCat.ownedById(actor.id) || !Pastimes.free(hostCat)
                    || cat != null && cat != hostCat || !add(new Actor(hostCat))) return false;
            if (cat != null && !add(actor)) { finish(false); return false; }
            pending = false;
            return inviteOrStart();
        }
        if (cat != null && (!actor.near(cat, 8) || !present(new Actor(cat)))) return false;
        if (!add(actor)) return false;
        if (cat != null && !add(new Actor(cat))) {
            members.remove(actor.id);
            Pastimes.leave(this, actor.id);
            return false;
        }
        if (members.size() >= game.capacity) Pastimes.clearInvites(this);
        announce("Сбор участников");
        return true;
    }

    void options(UUID actor, List<WheelShow.Answer> out) {
        if (!running && !pending && host.id.equals(actor)) {
            String role = game == Game.HIDE ? " · " + Pastimes.tr(actor, catSeeks ? "Пусть Боря ищет" : "Я ищу") : "";
            option(out, "start", Pastimes.tr(actor, "Начать игру"), role + " " + members.size() + "/" + game.capacity);
            if (game == Game.HIDE) option(out, "hide", catSeeks ? "Я ищу" : "Пусть Боря ищет", "");
            if (game.teams()) {
                if (validTeams(Team.SPECIES)) option(out, "species", "Игроки против спутников", "");
                if (validTeams(Team.PAIRS)) option(out, "pairs", "Соревнование пар", "");
            }
        }
        if (running && game == Game.ECHO) option(out, "note", "Повторить звук", "");
        option(out, "leave", "Выйти из игры", "");
    }

    private void option(List<WheelShow.Answer> out, String id, String label, String suffix) {
        out.add(new WheelShow.Answer("fun_" + id, label + suffix, true, "", "Развлечения"));
    }

    boolean choose(UUID actor, String id) {
        if (!members.containsKey(actor) || closed) return false;
        if ("fun_leave".equals(id)) { remove(actor); return true; }
        if (running) {
            if (game != Game.ECHO || !"fun_note".equals(id)) return false;
            Actor member = members.get(actor);
            return tap(member, arena.aim(member));
        }
        if (pending || !actor.equals(host.id)) return false;
        if ("fun_hide".equals(id) && game == Game.HIDE) {
            catSeeks = !catSeeks;
            return start(Team.SOLO);
        }
        if ("fun_start".equals(id)) return start(Team.SOLO);
        if (!game.teams()) return false;
        if ("fun_pairs".equals(id)) return start(Team.PAIRS);
        if ("fun_species".equals(id)) return start(Team.SPECIES);
        return false;
    }

    private boolean validTeams(Team mode) {
        int people = 0, cats = 0, pairs = 0;
        for (Actor member : members.values()) {
            if (member.cat == null) people++;
            else {
                cats++;
                if (members.containsKey(member.cat.ownerId().orElse(null))) pairs++;
            }
        }
        return PastimeRules.valid(mode, people, cats, pairs);
    }

    private boolean start(Team mode) {
        if (!validTeams(mode)) { host.tell("Нужно две полные команды"); return false; }
        if ((game == Game.FISH || game == Game.HUNT) && !SharedAccess.orders(hostCat, host.id)) return false;
        for (Actor m : members.values()) {
            if (!present(m) || m.cat != null && !Pastimes.safe(m.cat)) return false;
        }
        if (game == Game.SNOW && !arena.snow(host)) { host.tell("Нужен снег или снежки"); return false; }
        if (game == Game.HUNT && !arena.hidePrize(hostCat)) { host.tell("Нужен цветок в мешке и безопасное место"); return false; }
        if (game == Game.ECHO && !arena.notes()) {
            host.tell(IntegrationWorld.legacy() ? "Поставь рядом три нотных блока" : "Поставь рядом три блока аметиста или нотных блока");
            return false;
        }
        if (game == Game.FISH) {
            for (Actor m : members.values()) {
                if (m.cat == null) continue;
                Actor owner = members.get(m.cat.ownerId().orElse(host.id));
                if (owner == null || m.cat.fish().angling.level() < 1) {
                    host.tell("Сначала научи спутника рыбачить");
                    return false;
                }
                // A second companion may have a different bag capacity than the host's.
                try (WorldSkills.Scope ignored = WorldSkills.activate(m.cat)) {
                    m.trip = FishingTrip.request(m.cat, owner, "tournament");
                }
                if (m.trip == null) return false;
            }
        }
        teams = mode;
        int index = 0;
        for (Actor m : members.values()) {
            m.group = teams == Team.SPECIES ? (m.cat == null ? 0 : 1) : index++;
        }
        if (teams == Team.PAIRS) {
            for (Actor m : members.values()) if (m.cat != null) m.group = members.get(m.cat.ownerId().get()).group;
        }
        running = true;
        Pastimes.clearInvites(this);
        announce("Начали!");
        seeker = catSeeks ? members.get(ErrandWorld.id(hostCat)) : host;
        if (game == Game.TAG || game == Game.HIDE) {
            for (Actor m : members.values()) if (m.cat == null) m.message(m.tr("Водит") + " " + seeker.name());
        }
        if (game == Game.HIDE) {
            for (Actor member : members.values()) member.tracking(true);
            announce("Десять секунд на прятки");
        }
        if (game == Game.ECHO) newSequence();
        return true;
    }

    boolean casting(UUID id) {
        Actor member = members.get(id);
        return member != null && member.trip != null && member.trip.displaying();
    }

    boolean hiding() { return running && game == Game.HIDE; }

    void catchFish(UUID id, int points) {
        if (!running || game != Game.FISH || closed) return;
        Actor member = members.get(id);
        if (member != null) member.score += points;
    }

    boolean hit(UUID shooter, UUID target) {
        if (!running || game != Game.SNOW || closed) return false;
        Actor a = members.get(shooter), b = members.get(target);
        if (a == null || b == null) return false;
        if (a.group != b.group) {
            a.score++;
            if (PastimeRules.best(totals()) >= 5) finish(true);
            else results();
        }
        return true;
    }

    private void announce(String key) {
        for (Actor m : members.values()) {
            if (m.cat == null) m.message(m.tr(game.title) + " · " + m.tr(key) + (running ? "" : " " + members.size() + "/" + game.capacity));
        }
    }

    void tick() {
        if (closed) return;
        if (keeper != null && (!keeper.active(hostCat) || !arena.inside(keeper))
                || !ErrandWorld.active(hostCat) || !host.active(hostCat) || !running && ErrandWorld.time(hostCat) - created >= 600) {
            finish(false);
            return;
        }
        for (Actor m : new ArrayList<>(members.values())) {
            if (!m.active(hostCat) || !arena.inside(m)) { remove(m.id); if (closed) return; continue; }
            if (m.cat == null) continue;
            if (!Pastimes.safe(m.cat)) { finish(false); return; }
            if (!(m.cat.tasks().current() instanceof LeisureTask)) {
                if (ErrandWorld.time(hostCat) - m.joined > 40) { finish(false); return; }
                // A social scene can be selected before the scheduler claims the new game.
                m.cat.cancelMeeting();
            }
        }
        if (!running) return;
        if ((game == Game.FISH || game == Game.HUNT) && !SharedAccess.orders(hostCat, host.id)) {
            finish(false);
            return;
        }
        if (++age > game.duration) { finish(true); return; }
        if (age % 600 == 0) results();
        switch (game) {
            case FISH:
                for (Actor m : members.values()) {
                    if (m.trip != null) {
                        try (WorldSkills.Scope ignored = WorldSkills.activate(m.cat)) { m.trip.cast(this); }
                    }
                }
                break;
            case HIDE: hide(); break;
            case TAG: tag(); break;
            case SNOW: snow(); break;
            case STARE: stare(); break;
            case HUNT: hunt(); break;
            case ECHO: echo(); break;
            default: break;
        }
    }

    private void hide() {
        if (age < 200) {
            if (age == 2) for (Actor m : members.values()) if (m != seeker && m.cat != null) m.escape(arena, seeker, true);
            return;
        }
        if (age == 200) announce("Начали!");
        if (seeker.cat != null && age % 30 == 0) {
            Actor target = null;
            for (Actor other : members.values()) {
                if (other != seeker && !other.found && seeker.sees(other)
                        && (target == null || seeker.distance(other) < seeker.distance(target))) target = other;
            }
            if (target != null) seeker.follow(target);
            else if (age % 90 == 0) arena.explore(seeker.cat);
        }
        int left = 0;
        for (Actor m : members.values()) {
            if (m == seeker || m.found) continue;
            if (seeker.distance(m) < 4 && (seeker.cat == null ? seeker.looking(m) : seeker.sees(m))) {
                m.found = true;
                seeker.score++;
                host.message(m.name() + " ✓");
            } else {
                left++;
                if (age % 600 == 0) host.message(m.name() + " · " + (int)seeker.distance(m) + " m");
            }
        }
        if (left == 0) finish(true);
    }

    private void tag() {
        for (Actor m : members.values()) if (m != seeker) m.score++;
        if (age != 2 && age % 10 != 0) return;
        Actor target = closest(seeker);
        if (target == null) return;
        if (age - lastTag > 40 && seeker.distance(target) < 1.8 && seeker.sees(target)) {
            lastTag = age;
            seeker = target;
            for (Actor m : members.values()) m.message(m.tr("Водит") + " " + seeker.name());
        } else {
            if (seeker.cat != null) seeker.follow(target);
            if (age == 2 || age % 40 == 0) {
                for (Actor m : members.values()) if (m != seeker && m.cat != null) m.escape(arena, seeker, false);
            }
        }
    }

    private Actor closest(Actor from) {
        Actor best = null;
        for (Actor m : members.values()) {
            if (from.group == m.group) continue;
            if (best == null || from.distance(m) < from.distance(best)) best = m;
        }
        return best;
    }

    private void snow() {
        if (age % 40 != 0) return;
        for (Actor m : members.values()) {
            if (m.cat == null) continue;
            Actor target = closest(m);
            if (target == null) continue;
            if (m.distance(target) > 15 || !m.sees(target)) m.follow(target);
            else { m.shoot(target); m.escape(arena, target, false); }
        }
    }

    private void stare() {
        Actor cat = members.get(ErrandWorld.id(hostCat));
        host.lookAtMe(hostCat);
        if (age < 60) return;
        if (!host.looking(cat)) { cat.score++; finish(true); }
        else if (age == 60) next = 120 + IdleWorld.random(hostCat).nextInt(460);
        else if (age >= next) { cat.escape(arena, host, false); host.score++; finish(true); }
        else if (age % 50 == 0) hostCat.eyes().antic(9, 1.0F);
    }

    private void hunt() {
        for (Actor m : members.values()) {
            if (m.cat != null) continue;
            double distance = arena.distance(m);
            if (distance < 1.6 && arena.award(hostCat, m)) {
                m.score++; finish(true); return;
            }
            if (age % 80 == 0) m.tell(distance < 4 ? "Горячо!" : distance < 8 ? "Теплее!" : "Холодно…");
        }
    }

    private void newSequence() {
        notes = new int[PastimeRules.sequenceLength(turn)];
        for (int i = 0; i < notes.length; i++) notes[i] = IdleWorld.random(hostCat).nextInt(3);
        show = 0;
        next = age + 20;
        echoDeadline = next + 20 * notes.length + 400;
        for (Actor m : members.values()) m.progress = 0;
    }

    private void echo() {
        if (show < notes.length) {
            if (age >= next) { arena.chime(notes[show++]); next = age + 20; }
            return;
        }
        for (Actor m : members.values()) {
            if (m.cat != null || m.progress < 0 || m.progress == notes.length) continue;
            if (!m.swung()) continue;
            int aimed = arena.aim(m);
            if (aimed >= 0) tap(m, aimed);
        }
        boolean all = true;
        for (Actor m : members.values()) {
            if (m.cat == null && m.progress >= 0 && m.progress < notes.length) all = false;
        }
        if (all || age >= echoDeadline) {
            if (++turn >= 5) finish(true);
            else newSequence();
        }
    }

    private boolean tap(Actor member, int point) {
        if (point < 0 || show < notes.length || member.progress < 0 || member.progress >= notes.length
                || age < member.lastTap + 6) return false;
        member.lastTap = age;
        if (PastimeRules.correct(notes, member.progress, point)) {
            member.score++; member.progress++; arena.chime(point);
        } else {
            member.progress = -1;
            member.tell("Попробуй ещё раз в следующем раунде");
        }
        return true;
    }

    private int[] totals() {
        int[] scores = new int[members.size()], groups = new int[scores.length];
        int i = 0;
        for (Actor member : members.values()) {
            scores[i] = game == Game.HIDE && !member.found && member != seeker ? members.size() : member.score;
            groups[i++] = member.group;
        }
        return PastimeRules.totals(scores, groups);
    }

    private void results() {
        int[] totals = totals();
        for (Actor viewer : members.values()) {
            if (viewer.cat != null) continue;
            int i = 0;
            StringBuilder board = new StringBuilder(viewer.tr(game.title));
            for (Actor m : members.values()) {
                int points = totals[i++];
                board.append(" · ").append(m.name()).append(" ").append(game == Game.TAG ? points / 20 : points);
            }
            viewer.message(board.toString());
        }
    }

    void remove(UUID id) {
        Actor m = members.get(id);
        if (m == null || closed) return;
        if (m == host || m.cat == hostCat || teams == Team.PAIRS) { finish(false); return; }
        members.remove(id);
        release(m);
        if (m.cat == null) {
            for (Actor c : new ArrayList<>(members.values())) {
                if (c.cat != null && c.cat.ownedById(id)) remove(c.id);
            }
        }
        if (seeker == m) seeker = host;
        if (!validTeams(teams)) finish(false);
    }

    private void release(Actor actor) {
        Pastimes.leave(this, actor.id);
        if (hiding()) actor.tracking(false);
        if (actor.trip != null) actor.trip.clearDisplay();
        if (actor.cat != null) actor.cat.stop();
    }

    private void finish(boolean scored) {
        if (closed) return;
        closed = true;
        Pastimes.clearInvites(this);
        for (Actor m : members.values()) release(m);
        if (!scored) { announce("Игра отменена"); return; }
        results();
        int[] scores = totals();
        int best = PastimeRules.best(scores);
        List<UUID> players = new ArrayList<>();
        List<BoryaEntity> companions = new ArrayList<>();
        List<String> winners = new ArrayList<>();
        int i = 0;
        for (Actor m : members.values()) {
            boolean won = scores[i++] == best && best > 0;
            if (won) {
                winners.add(m.name());
                for (Actor viewer : members.values()) viewer.message(viewer.tr("Победитель") + " · " + m.name());
                if (m.cat != null && game == Game.FISH) m.cat.fish().angling.wins++;
            }
            if (m.cat != null) companions.add(m.cat);
            else players.add(m.id);
        }
        i = 0;
        for (Actor m : members.values()) {
            boolean won = scores[i++] == best && best > 0;
            if (m.cat != null) LivingSocial.played(m.cat, players, companions, game.title,
                String.join(", ", winners), won, game == Game.FISH);
        }
    }
}
