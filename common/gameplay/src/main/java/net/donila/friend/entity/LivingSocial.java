package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.SocialLife.Contact;
import net.donila.friend.entity.SocialLife.Memory;
import net.donila.friend.entity.SocialLife.Trait;
import net.donila.friend.meter.Meters;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Language;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Pastimes;
import net.donila.friend.task.Sleep;
import net.donila.friend.wheel.WheelShow.Answer;

/** The player initiating an interaction is not necessarily the owner of the companion. */
public final class LivingSocial {
    private static final String[] TRAITS = {
        "Храбрый", "Осторожный", "Любопытный", "Ленивый", "Обжора", "Коллекционер", "Заботливый",
        "Проказник", "Домосед", "Авантюрист", "Рыболюб", "Обидчивый", "Общительный", "Стеснительный", "Любит состязания"
    };
    private static final String[] LEVELS = {"Недоверие", "Незнакомец", "Знакомый", "Приятель", "Друг", "Близкий друг"};
    private static final String[] FAVOURITES = {"minecraft:cooked_salmon", "minecraft:cooked_cod", "minecraft:chicken", "minecraft:bread"};
    private static final String[] FOODS = {"Жареный лосось", "Жареная треска", "Курятина", "Хлеб"};
    private static final int[] MILESTONES = {10, 50, 100, 365};
    static final String[] DREAMS = {
        "Снилось, что все сундуки заговорили. Один просил больше не класть в него камни.",
        "Я поймал рыбу больше нашего дома. Даже жалко было просыпаться!",
        "Мы опять жили в нашем первом доме. Даже дождь был такой же.",
        "Я спрятался так хорошо, что утром сам себя не нашёл.",
        "Мне снилась хозяйка. Хотел рассказать ей про тебя, но проснулся.",
        "Я звал тебя в темноте, а ты не отвечал. Можно я побуду рядом?",
        "Мне снилось, что мы с другом летали над лесом!"
    };

    private LivingSocial() {}

    static String tr(UUID viewer, String line) { return Language.translate(PlayerLanguage.code(viewer), line); }
    static void tell(SocialWorld w, String line) { w.tell(tr(w.id(), line)); }

    private static SocialLife story(BoryaEntity who) {
        SocialLife life = who.life.story;
        if (life.traits[0] == null) life.start(CompanionWorld.id(who), SocialWorld.day(who));
        return life;
    }

    public static boolean has(BoryaEntity who, Trait trait) {
        return who.life.story.has(trait);
    }

    public static void defended(BoryaEntity who, UUID player) {
        if (!who.serverSide() || who.life.nextProtection > who.behaviorTime()) return;
        who.life.nextProtection = who.behaviorTime() + 200;
        record(who, player, "protect", "");
        who.earReaction(EarStyle.JOY, 45);
    }

    static void received(BoryaEntity who, UUID from, String item) {
        if (who.serverSide()) record(who, from, FAVOURITES[story(who).favourite].equals(item) ? "feed" : "gift", "");
    }

    public static void record(BoryaEntity who, UUID actor, String event, String detail) {
        if (!who.serverSide()) return;
        SocialLife life = story(who);
        long now = who.behaviorTime();
        long today = SocialWorld.day(who);
        if (actor != null) {
            Contact c = life.contact(actor);
            if (c == null) life.remember(now, "meet", SocialWorld.name(who, actor), actor,
                SocialWorld.dimension(who), SocialWorld.position(who));
            life.encounter(actor, SocialWorld.name(who, actor), false, now);
            life.change(actor, event, now);
        }
        switch (event) {
            case "greeting": case "talk": case "pet": return;
            case "hit": case "attack":
                life.lastScare = now;
                life.practice(Trait.TIMID, today);
                return;
            case "feed": life.practice(Trait.HUNGRY, today); break;
            case "comfort": case "rescue": life.practice(Trait.CARING, today); break;
            case "game": life.practice(Trait.PLAYFUL, today); break;
            case "win": life.practice(Trait.COMPETITIVE, today); break;
            case "protect": life.practice(Trait.BRAVE, today); break;
            case "fish":
                life.practice(Trait.ANGLER, today);
                if (!life.remembers("first_fish")) event = "first_fish";
                break;
            case "room": life.practice(Trait.HOMEBODY, today); break;
            case "travel": life.practice(Trait.EXPLORER, today); break;
            default: break;
        }
        life.remember(now, event, detail, actor, SocialWorld.dimension(who), SocialWorld.position(who));
    }

    /** All participants see one result. Each companion keeps its own version and relationships. */
    public static void played(BoryaEntity who, List<UUID> players, List<BoryaEntity> companions,
                              String title, String winners, boolean won, boolean tournament) {
        if (players.isEmpty()) return;
        SocialLife life = story(who);
        long now = who.behaviorTime();
        for (UUID id : players) {
            if (life.contact(id) == null) record(who, id, "meet", SocialWorld.name(who, id));
            Contact player = life.encounter(id, SocialWorld.name(who, id), false, now);
            int before = player.points();
            life.change(id, "game", now);
            // The daily cap on friendship also limits the trust gained in repeated rounds.
            if (player.points() > before) who.relations().response(id, 0.5, false, now);
        }
        for (BoryaEntity other : companions) {
            if (other == who) continue;
            UUID id = CompanionWorld.id(other);
            life.encounter(id, other.getName().getString(), true, now);
            life.change(id, "game", now);
        }
        life.practice(won ? Trait.COMPETITIVE : Trait.PLAYFUL, SocialWorld.day(who));
        String type = tournament && !life.remembers("first_tournament") ? "first_tournament" : won ? "win" : "game";
        if (!life.remember(now, type, title, players.get(0), SocialWorld.dimension(who), SocialWorld.position(who))) return;
        Memory result = life.album.get(life.album.size() - 1);
        for (UUID id : players) result.include(id);
        result.winners = SocialLife.shortText(winners, 128);
    }

    private static String recall(Memory m) {
        switch (m.event) {
            case "meet": return "Вот тогда мы и познакомились.";
            case "room": return "У меня появилась своя комната!";
            case "move": return "А помнишь мою старую комнату?";
            case "gift": return "Помню твой подарок. Я так обрадовался!";
            case "feed": return "Тогда меня угостили любимой едой.";
            case "rescue": return "Мне было страшно. Спасибо, что спас меня.";
            case "comfort": return "А потом стало тепло. Ты был рядом.";
            case "game": return "Как мы тогда играли! Ещё разок?";
            case "treasure": return "Сокровища";
            case "lesson": return "Ученик";
            case "visit": return "В гостях…";
            case "overnight": return "Ночёвка в гостях";
            case "first_tournament": case "win": return "Я помню, кто победил. Повторим?";
            case "first_fish": return "Моя первая рыба! Я чуть удочку не уронил.";
            case "fish": return "Тут хорошо клевало. Вернёмся на рыбалку?";
            case "first_home": return "Наш первый дом. Столько всего с тех пор случилось!";
            case "first_night": return "Первую ночь мы пережили вместе.";
            case "first_diamond": return "Свой первый алмаз я всё-таки нашёл!";
            case "travel": return "Мы тогда побывали в другом мире.";
            case "anniversary": return "Сколько дней мы уже вместе!";
            case "meeting": return "Мы встретились и сразу затеяли игру.";
            case "reunion": return "Наконец-то я снова увидел друга!";
            case "peace": return "Мы помирились.";
            case "protect": return "Спасибо, что прикрыл меня!";
            case "nightmare": return DREAMS[5];
            case "loss": return "Куда делся мой подарок?";
            default: return "Этот день я запомнил.";
        }
    }

    private static String bond(BoryaEntity who, UUID viewer, UUID id, Contact contact) {
        int level = contact.level();
        if (!contact.companion && who.relations().knows(id)) {
            // Trust governs the way a player is addressed. Shared history has a separate, longer scale.
            int trust = who.relations().trust(id).level();
            level = trust < 2 ? 0 : trust == 2 ? Math.min(3, Math.max(2, level)) : trust + 1;
        }
        return tr(viewer, LEVELS[level]) + "  " + contact.points() + "/100";
    }

    /** Serialize only the viewer's slice. The client never receives hidden records or world coordinates. */
    public static void profile(BoryaEntity who, UUID viewer, CompanionTag snapshot) {
        SocialLife life = story(who);
        boolean owner = SharedAccess.manager(who, viewer);
        List<String> info = new ArrayList<>();
        for (int i = 0; i < life.traits.length; i++) {
            info.add((i < 2 ? "◆ " : "◇ ") + tr(viewer, TRAITS[life.traits[i].ordinal()]));
        }
        info.add(tr(viewer, "Любимая еда") + " · " + (life.remembers("feed") ? tr(viewer, FOODS[life.favourite]) : "???"));
        info.add(tr(viewer, "Уют") + " · " + who.life.room.comfort + "/5");
        if (life.remembers("nightmare")) info.add(tr(viewer, "Иногда мне страшно в темноте."));
        info.add(Pastimes.stats(who, viewer));
        snapshot.putStrings("Character", info);
        List<String> friends = new ArrayList<>();
        for (Map.Entry<UUID, Contact> e : life.contacts.entrySet()) {
            Contact contact = e.getValue();
            if (owner || e.getKey().equals(viewer)) {
                friends.add((contact.companion ? "◆ " : "") + contact.name + " · " + bond(who, viewer, e.getKey(), contact));
            }
        }
        snapshot.putStrings("Friends", friends);
        List<String> main = new ArrayList<>(), pinned = new ArrayList<>();
        for (int i = life.album.size() - 1; i >= 0; i--) {
            Memory m = life.album.get(i);
            if (!m.visible(viewer, owner)) continue;
            String detail = !m.detail.isEmpty() && (m.event.equals("meeting") || m.event.equals("reunion")
                || m.event.equals("anniversary") || m.event.equals("meet")) ? " · " + m.detail : "";
            if (m.event.equals("game") || m.event.equals("win") || m.event.equals("first_tournament")) {
                detail = " · " + tr(viewer, m.detail);
                if (!m.winners.isEmpty()) detail += " · " + tr(viewer, "Победитель") + " — " + m.winners;
            }
            (m.pinned ? pinned : main).add((m.pinned ? "★ " : "") + tr(viewer, "День") + " "
                + (1 + m.time / SocialLife.DAY) + detail + " — " + tr(viewer, recall(m)));
        }
        pinned.addAll(main);
        snapshot.putStrings("Memories", pinned);
    }

    private static void option(List<Answer> options, UUID id, String key, String title, String folder) {
        options.add(new Answer("life_" + key, tr(id, title), true, "", folder));
    }

    public static void options(BoryaEntity who, Object player, List<Answer> choices) {
        SocialWorld w = new SocialWorld(who, player);
        if (!w.close(6) || who.inFaint() || who.perished()) return;
        UUID viewer = w.id();
        String social = tr(viewer, "Общение…");
        boolean manager = SharedAccess.manager(who, viewer);
        SocialLife life = story(who);
        if (who.isSleeping()) {
            option(choices, viewer, "pet", "Погладить", social);
            option(choices, viewer, "sit", "Посидеть рядом", social);
            if (life.dream == 5 && !life.soothed) option(choices, viewer, "comfort", "Успокоить", social);
            if (manager) option(choices, viewer, "wake", "Тихо разбудить", social);
            return;
        }
        Contact c = life.contact(viewer);
        option(choices, viewer, "talk", c == null ? "Познакомиться" : "Поговорить", social);
        option(choices, viewer, "pet", "Погладить", social);
        option(choices, viewer, "gift", "Подарить предмет", social);
        if (w.edible()) option(choices, viewer, "feed", "Угостить", social);
        if (c != null) {
            option(choices, viewer, "bond", "Как мы ладим?", social);
            if (c.points() < 0 || who.relations().avoids(viewer)) option(choices, viewer, "peace", "Извиниться", social);
        }
        if (life.dreamDay >= 0 && (manager || viewer.equals(life.dreamFriend))) {
            option(choices, viewer, "dream", "Что тебе снилось?", social);
        }
        String stories = social + "/" + tr(viewer, "Давай вспомним…");
        int shown = 0;
        for (int i = life.album.size() - 1; i >= 0 && shown < 6; --i) {
            Memory m = life.album.get(i);
            if (!m.visible(viewer, manager)) continue;
            String day = tr(viewer, "День") + " " + (1 + m.time / SocialLife.DAY);
            option(choices, viewer, "recall_" + m.id, day + " · " + tr(viewer, recall(m)), stories);
            if (manager) option(choices, viewer, "pin_" + m.id, (m.pinned ? "★ " : "☆ ") + day
                + " · " + tr(viewer, recall(m)), social + "/" + tr(viewer, "Закрепить в альбоме"));
            shown++;
        }
        if (!manager) return;
        CompanionVisits.options(who, player, choices);
        String room = net.donila.friend.wheel.WheelRules.HOME_FOLDER + "/" + tr(viewer, "Комната…");
        option(choices, viewer, "room", "Это твоя комната", room);
        option(choices, viewer, "chest", "Твой личный сундук", room);
        option(choices, viewer, "decor", "Украшай из этого сундука", room);
        option(choices, viewer, "decor_off", "Хватит украшать", room);
    }

    public static boolean choose(BoryaEntity who, Object player, String id) {
        SocialWorld w = new SocialWorld(who, player);
        if (!w.close(6) || who.inFaint() || who.perished()) return false;
        UUID actor = w.id();
        SocialLife life = story(who);
        Contact c = life.contact(actor);
        boolean manager = SharedAccess.manager(who, actor);
        long now = who.behaviorTime();
        if (id.startsWith("life_visit")) return CompanionVisits.choose(who, player, id);
        if (id.startsWith("life_pin_") || id.startsWith("life_recall_")) {
            for (Memory m : life.album) {
                if (id.equals("life_pin_" + m.id) && manager) {
                    tell(w, life.pin(m.id) ? "Альбом обновлён." : "Сначала открепи другую запись.");
                    return true;
                }
                if (id.equals("life_recall_" + m.id) && m.visible(actor, manager)) {
                    tell(w, recall(m));
                    return true;
                }
            }
            return false;
        }
        switch (id) {
            case "life_room": case "life_chest": case "life_decor": case "life_decor_off":
                if (!manager || who.isSleeping()) return false;
                tell(w, who.life.room.action(w, id));
                return true;
            case "life_wake":
                return manager && who.isSleeping() && (CompanionVisits.wake(who) || Sleep.wokeHim(who, w.player));
            case "life_dream":
                if (life.dreamDay < 0 || !manager && !actor.equals(life.dreamFriend)) return false;
                tell(w, life.soothed ? "А потом стало тепло. Ты был рядом." : DREAMS[life.dream]);
                return true;
            case "life_bond":
                if (c == null) return false;
                w.tell(bond(who, actor, actor, c));
                return true;
            case "life_peace":
                if (c == null || now < c.nextPet || (c.points() >= 0 && !who.relations().avoids(actor))) return false;
                c.nextPet = now + 1200;
                who.relations().apologized(actor);
                record(who, actor, "peace", "");
                tell(w, "Ладно. Давай мириться.");
                return true;
            case "life_pet": case "life_sit": case "life_comfort":
                if ((c != null && now < c.nextPet) || who.getTarget() != null) return false;
                boolean calm = who.isSleeping() && life.dream == 5 && !life.soothed;
                if (calm) {
                    life.soothed = true;
                    life.dreamFriend = actor;
                }
                record(who, actor, calm ? "comfort" : "pet", "");
                life.contact(actor).nextPet = now + 40;
                if (!who.isSleeping()) attention(who, actor, now);
                who.earReaction(EarStyle.PET, 40);
                tell(w, calm ? "Уже лучше…" : "Мур-р-р…");
                return true;
            case "life_gift": case "life_feed":
                if (who.isSleeping() || w.handEmpty() || who.getTarget() != null) return false;
                String held = w.held();
                boolean feed = id.equals("life_feed");
                if (feed) {
                    if (!w.edible() || who.meters().value(Meters.SATIETY) >= 10) {
                        tell(w, "Я уже сыт.");
                        return true;
                    }
                    who.meters().set(Meters.SATIETY, who.meters().value(Meters.SATIETY) + w.restores());
                } else if (!who.life.room.storeGift(w) && !w.offer()) {
                    tell(w, "В мешке нет места.");
                    return true;
                }
                who.relations().gift(actor, w.edible(), now);
                w.consume();
                received(who, actor, held);
                who.earReaction(EarStyle.JOY, 45);
                who.startGesture(BoryaGesture.CHEER);
                tell(w, held.equals(FAVOURITES[life.favourite]) ? "Как ты угадал? Это же моё любимое!" : "Спасибо за подарок!");
                return true;
            case "life_talk":
                if (who.isSleeping() || (c != null && now < c.nextTalk)) return false;
                boolean returning = c != null && now - c.seen >= SocialLife.DAY * 5;
                who.relations().see(actor, now);
                who.relations().greeted(actor);
                record(who, actor, "talk", "");
                life.contact(actor).nextTalk = now + 40;
                who.startGesture(BoryaGesture.WAVE);
                if (c == null) tell(w, life.has(Trait.SHY) ? "Привет… Ты к нам в гости?" : "Привет! Давай знакомиться!");
                else if (who.keepsDistance(actor)) tell(w, "Давай сегодня без твоих шуточек.");
                else if (returning) tell(w, "Ты вернулся! Я уже соскучился.");
                else if (who.relations().friend(actor)) tell(w, "Рад тебя видеть! Сыграем ещё?");
                else if (c.level() >= 2 && !c.name.isEmpty()) w.tell(c.name + "! " + tr(actor, trLine(life, now)));
                else tell(w, trLine(life, now));
                return true;
            default: return false;
        }
    }

    private static void attention(BoryaEntity who, UUID actor, long now) {
        if (!who.ownerId().isPresent() || who.ownedById(actor) || !net.donila.friend.mind.Settings.get().companionMeetings) return;
        CompanionLife state = who.life;
        state.strokes = actor.equals(state.lastVisitor) && now - state.lastPet <= 200 ? state.strokes + 1 : 1;
        state.lastVisitor = actor;
        state.lastPet = now;
        if (state.strokes != 3) return;
        for (BoryaEntity other : MeetingWorld.nearby(who, 8)) {
            if (!other.ownedById(actor) || !other.freeForMeeting() || now < other.life.nextJealous) continue;
            SocialWorld w = SocialWorld.visit(other, actor);
            if (!w.close(8)) return;
            other.life.nextJealous = now + SocialLife.DAY;
            other.earReaction(EarStyle.SAD, 60);
            MeetingWorld.move(other, who, 1, 2);
            tell(w, "Я вообще-то тоже здесь…");
            return;
        }
    }

    /** Share the per-player greeting window with ordinary greetings, including on busy servers. */
    static boolean greetVisitor(BoryaEntity who, UUID id, long now) {
        if (id.equals(SharedAccess.owner(who)) || who.keepsDistance(id)) return false;
        SocialLife life = story(who);
        Contact c = life.contact(id);
        if (c == null ? !life.has(Trait.OUTGOING)
                : now - c.seen < SocialLife.DAY || !who.relations().friend(id)) return false;
        SocialWorld guest = SocialWorld.visit(who, id);
        if (!guest.close(6)) return false;
        String line = c == null ? "Привет! Давай знакомиться!" : now - c.seen >= 5 * SocialLife.DAY
            ? "Ты вернулся! Я уже соскучился." : "Рад тебя видеть! Сыграем ещё?";
        guest.tell((c == null ? "" : c.name + "! ") + tr(id, line));
        return true;
    }

    private static String trLine(SocialLife life, long now) {
        if (life.has(Trait.ANGLER)) return "Может, сходим к озеру?";
        if (life.has(Trait.LAZY) || life.has(Trait.HOMEBODY)) return "Давай хоть сегодня побудем дома.";
        if (life.has(Trait.PLAYFUL) || life.has(Trait.COMPETITIVE)) return "Давай сыграем! Я сегодня точно выиграю.";
        if (life.has(Trait.HUNGRY)) return "А обед уже скоро?";
        if (life.has(Trait.TIMID) || now - life.lastScare < 1200) return "Можно я побуду рядом?";
        if (life.has(Trait.CARING)) return "Ты сегодня ел? У меня есть чем поделиться.";
        return "Что будем исследовать сегодня?";
    }

    static String meeting(BoryaEntity who, BoryaEntity other, String fallback) {
        SocialLife life = story(who);
        UUID id = CompanionWorld.id(other);
        long now = who.behaviorTime();
        Contact old = life.contact(id);
        boolean first = old == null;
        boolean reunion = !first && old.level() == 5 && now - old.seen >= SocialLife.DAY * 20;
        String name = other.getName().getString();
        Contact c = life.encounter(id, name, true, now);
        life.change(id, "meeting", now);
        life.practice(Trait.OUTGOING, SocialWorld.day(who));
        life.remember(now, reunion ? "reunion" : "meeting", name, who.ownerId().orElse(null),
            SocialWorld.dimension(who), SocialWorld.position(who));
        who.earReaction(first ? EarStyle.INTEREST : EarStyle.JOY, 45);
        if (reunion) return name + "! Как же я соскучился!";
        if (first) return fallback;
        if (c.level() >= 4) return name + "! Я так рад тебя видеть!";
        if (life.has(Trait.COMPETITIVE)) return "Давай реванш!";
        if (life.has(Trait.LAZY)) return "Может, лучше полежим?";
        return fallback;
    }

    private static void sleep(BoryaEntity who, SocialLife life, long day, long now) {
        CompanionLife state = who.life;
        if (who.isSleeping()) {
            if (!state.asleep) {
                state.asleep = true;
                state.sleepingLine = false;
                if (day != life.dreamDay) {
                    int dream = life.has(Trait.ANGLER) ? 1 : life.has(Trait.HOMEBODY) ? 2
                        : life.has(Trait.PLAYFUL) ? 3 : who.getRandom().nextInt(5) == 0 ? 4 : 0;
                    if (!life.album.isEmpty()) {
                        Memory last = life.album.get(life.album.size() - 1);
                        switch (last.event) {
                            case "first_fish": case "fish": dream = 1; break;
                            case "move": case "room": dream = 2; break;
                            case "game": case "first_tournament": case "win": dream = 3; break;
                            case "meeting": case "visit": case "overnight": case "reunion": dream = 6; break;
                            default: break;
                        }
                    }
                    if (now - life.lastScare < SocialLife.DAY && now >= life.lastScare
                            && who.getRandom().nextInt(3 + state.room.comfort) == 0) dream = 5;
                    life.dream = dream;
                    life.dreamDay = day;
                    life.soothed = false;
                    life.dreamFriend = null;
                }
            }
            if (!state.sleepingLine && (life.dream == 5 || who.getRandom().nextInt(32) == 0)) {
                state.sleepingLine = true;
                who.earReaction(life.dream == 5 ? EarStyle.NIGHTMARE : EarStyle.PET, 60);
                SocialWorld owner = SocialWorld.visit(who, SharedAccess.owner(who));
                if (owner.close(8)) tell(owner, life.dream == 5 ? "Я здесь… Ты где?.." : "М-м-м… Ещё одну…");
            }
        } else if (state.asleep) {
            state.asleep = false;
            if (life.restedDay == life.dreamDay || life.dreamDay < 0) return;
            life.restedDay = life.dreamDay;
            UUID id = SharedAccess.owner(who);
            SocialWorld owner = SocialWorld.visit(who, id);
            if (life.dream == 5 && !life.soothed) {
                life.lastScare = now;
                who.earReaction(EarStyle.SAD, 60);
                record(who, id, "nightmare", "");
            } else {
                who.meters().set(Meters.ENERGY, who.meters().value(Meters.ENERGY) + 0.15 + state.room.comfort * 0.06);
            }
            if (owner.close(8)) {
                record(who, id, "first_night", "");
                if (life.dream == 5 || who.getRandom().nextInt(4) == 0)
                    tell(owner, life.soothed ? "А потом стало тепло. Ты был рядом." : DREAMS[life.dream]);
            }
        }
    }

    static void tick(BoryaEntity who) {
        CompanionVisits.tick(who);
        if (who.perished() || who.inFaint()) return;
        SocialLife life = story(who);
        long now = who.behaviorTime();
        long day = SocialWorld.day(who);
        sleep(who, life, day, now);
        if (who.isSleeping()) return;
        if (who.getTarget() != null || who.isOnFire()) life.lastScare = now;
        who.life.room.tick(who, now);
        if (now < who.life.nextVisit) return;
        who.life.nextVisit = now + 200;
        UUID ownerId = SharedAccess.owner(who);
        if (ownerId == null) return;
        SocialWorld w = SocialWorld.visit(who, ownerId);
        if (!w.close(16)) return;
        if (life.contact(ownerId) == null) record(who, ownerId, "meet", w.player.getName().getString());
        if (who.byHome() && who.home().primaryHome() != null && !life.remembers("first_home"))
            record(who, ownerId, "first_home", "");
        for (int anniversary : MILESTONES) {
            if (day - life.firstDay + 1 >= anniversary && life.lastMilestone < anniversary) {
                life.lastMilestone = anniversary;
                record(who, ownerId, "anniversary", String.valueOf(anniversary));
                w.tell("★ " + anniversary + " · " + tr(ownerId, "Сколько дней мы уже вместе!"));
            }
        }
        if (!who.freeForMeeting() || now < who.life.nextRecall || who.bubble().say()) return;
        if (who.life.room.comfort > 0 && who.byHome() && w.raining() && who.getRandom().nextInt(15) == 0) {
            tell(w, "Слышишь, как дождь стучит? Хорошо, что мы дома.");
            who.earReaction(EarStyle.INTEREST, 60);
            who.life.nextRecall = now + SocialLife.DAY;
            return;
        }
        for (int i = life.album.size() - 1; i >= 0; --i) {
            Memory m = life.album.get(i);
            if (now - m.time < SocialLife.DAY * 3 || !m.place.equals(SocialWorld.dimension(who))
                    || m.event.equals("first_home") || m.event.equals("meet") || w.distance(m.position) > 36) continue;
            if (who.getRandom().nextInt(24) == 0) {
                tell(w, recall(m));
                who.life.nextRecall = now + SocialLife.DAY;
            }
            break;
        }
    }
}
