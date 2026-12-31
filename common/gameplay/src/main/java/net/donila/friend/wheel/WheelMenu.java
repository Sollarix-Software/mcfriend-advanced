package net.donila.friend.wheel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipRules;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.wheel.Wheel.Session;
import net.donila.friend.wheel.WheelShow.Answer;
import java.util.WeakHashMap;
import net.donila.friend.entity.Appearance;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.entity.LivingSocial;
import net.donila.friend.task.Pastimes;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.glow.ActiveSearch;
import net.donila.friend.glow.SearchPlayer;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.OwnMine;

/** Builds the list and rechecks the same rules on selection. Old wire ids and folders remain valid. */
final class WheelMenu extends WheelRules {
    private static final WeakHashMap<Object, UUID> selected = new WeakHashMap<>();

    private WheelMenu() {}

    private static BoryaEntity nearbyTarget(Session s) {
        BoryaEntity target = s.pointed();
        return target == null ? Wheel.nearest2(s.player) : target;
    }

    /** H on a visitor's target opens a private snapshot, without opening the remote camera. */
    static boolean guestProfile(Session s) {
        if (!active(s)) return false;
        BoryaEntity target = nearbyTarget(s);
        if (target == null || SharedAccess.orders(target, s.owner) || !nearby(s, target)
                || Pastimes.hidden(target, s.player) || target.perished() || target.inFaint()) return false;
        net.donila.friend.platform.CompanionTag source = new net.donila.friend.platform.CompanionTag();
        LivingSocial.profile(target, s.owner, source);
        net.donila.friend.platform.CompanionTag guest = new net.donila.friend.platform.CompanionTag();
        guest.putString("Guest", target.getName().getString());
        List<String> friends = source.strings("Friends");
        guest.putStrings("Friends", friends.isEmpty()
            ? java.util.Collections.singletonList("R · " + PlayerLanguage.tr(s.player, "Познакомиться")) : friends);
        guest.putStrings("Memories", source.strings("Memories"));
        Platform.get().sendToPlayer(s.player, new net.donila.friend.okno.SpeechHistoryPacket(guest.value()));
        return true;
    }

    static BoryaEntity select(Session s) {
        // A guest may have no companion of their own in this dimension. During hide-and-seek
        // even the choice of portrait and menu must not disclose what the player is aiming at.
        BoryaEntity round = Pastimes.roundTarget(s.owner);
        if (round != null && !s.sameWorld(round)) round = null;
        BoryaEntity target = Pastimes.hidden(round, s.player) ? round : nearbyTarget(s);
        if (round != null && (target == null || target.perished())) target = round;
        selected.remove(s.player);
        if (target != null) selected.put(s.player, Wheel.uuid(target));
        return target;
    }

    private static boolean active(Session s) {
        return s.player.isAlive() && !s.player.isSpectator();
    }

    static BoryaEntity take(Session s) {
        BoryaEntity target = takeTarget(s);
        if (target == null || !target.allowsControl(s.player) || gameOnly(s, target)) return null;
        return SharedAccess.orders(target, s.owner) || target.tasks().craftingOrder().recoverable(s.owner)
            ? target : null;
    }

    private static boolean nearby(Session s, BoryaEntity who) {
        return s.sameWorld(who) && s.distanceSquared(who) <= HAND * HAND && s.visible(who);
    }

    /** A live invitation or round grants only its own controls, never remote visitor actions. */
    private static boolean gameOnly(Session s, BoryaEntity who) {
        return Pastimes.hidden(who, s.player) || Pastimes.roundTarget(s.owner) == who
            && !SharedAccess.orders(who, s.owner) && !nearby(s, who);
    }

    private static boolean selectable(Session s, BoryaEntity who) {
        return who.isAlive() && s.sameWorld(who)
            && (who.allowsControl(s.player) || nearby(s, who) || Pastimes.roundTarget(s.owner) == who);
    }

    private static BoryaEntity takeTarget(Session s) {
        UUID id = selected.remove(s.player);
        if (id == null || !active(s)) return null;
        BoryaEntity target = s.find(id);
        if (target == null || !selectable(s, target)
                || s.distanceSquared(target) > BORYA_FAR * BORYA_FAR) return null;
        return target;
    }

    static boolean fromWindow(Session s, WheelPick choice) {
        // A remote wheel grants one tracking toggle, never a remote task or crafting order.
        String action = WheelExtras.action(choice);
        if (selected.containsKey(s.player) && active(s) && ("пассив".equals(action) || "актив".equals(action))) {
            UUID id = selected.remove(s.player);
            BoryaEntity target = id == null ? BoryaWindowServer.whose(s.player) : s.find(id);
            if (target == null ? !ActiveSearch.watching(s.owner)
                    : !SharedAccess.orders(target, s.owner) || Pastimes.hidden(target, s.player)) return false;
            return ActiveSearch.choose(new SearchPlayer(s.player), action);
        }
        BoryaEntity target = takeTarget(s);
        if (target == null) {
            s.nearby();
            return false;
        }
        boolean refresh = "fun_refresh".equals(action);
        if (!refresh && !choose(s, choice, target)) return false;
        if (refresh || action.startsWith("fun_new_")) {
            WheelShow lobby = lobby(s, target);
            if (lobby != null) Platform.get().sendToPlayer(s.player, lobby);
            else if (refresh) return false;
        }
        return true;
    }

    /** Keep the selected companion for the next pick, even if the player turns around. */
    static WheelShow lobby(Session s, BoryaEntity target) {
        List<Answer> options = new ArrayList<>();
        Pastimes.options(target, s.player, options);
        if (options.stream().noneMatch(o -> "fun_start".equals(o.id()))) return null;
        List<Answer> buttons = new ArrayList<>();
        for (Answer option : options) {
            buttons.add(new Answer(option.id(), option.text(), option.may(), option.whySo()));
        }
        buttons.add(new Answer("fun_refresh", "Обновить состав", true, ""));
        // Suppress the portrait and tracking controls on this game-only menu.
        buttons.add(new Answer("visitor_menu", "-1", false, ""));
        selected.put(s.player, Wheel.uuid(target));
        return new WheelShow(PlayerLanguage.tr(s.player, "Сбор участников"), buttons, Long.MIN_VALUE);
    }

    static boolean ownsHome(BoryaEntity borya, UUID owner) {
        return SharedAccess.orders(borya, owner);
    }

    private static Answer skills(Session s) {
        int points = BranchPoints.spendableTotal();
        String text = points > 0 ? String.format(Locale.ROOT, PlayerLanguage.tr(s.player, "Навыки (+%d)"), points)
            : PlayerLanguage.tr(s.player, "Навыки");
        return new Answer("навыки", text, true, "");
    }

    static void open(Session s, WheelAsk request) {
        WheelShow menu = show(s, request);
        if (menu != null) Platform.get().sendToPlayer(s.player, menu);
    }

    static WheelShow show(Session s, WheelAsk request) {
        BoryaEntity borya = select(s);
        try (WorldSkills.Scope scope = borya == null ? WorldSkills.activate(s.player) : WorldSkills.activate(borya)) {
            List<Answer> options;
            long target = Long.MIN_VALUE;
            if (borya == null) {
                borya = BoryaWindowServer.whose(s.player);
                if (borya == null && !ActiveSearch.watching(s.owner)) {
                    s.message(PlayerLanguage.tr(s.player, "Бори в этом мире нет"));
                    return null;
                }
                selected.put(s.player, null);
                options = new ArrayList<>();
                if (borya != null && SharedAccess.manager(borya, s.owner)) options.add(skills(s));
            } else if (gameOnly(s, borya)) {
                options = answers(s, borya);
            } else {
                s.look(request.look());
                options = answers(s, borya);
                if (Wheel.CLASSIC && SharedAccess.manager(borya, s.owner)) options.add(skills(s));
                if (s.bed != null) target = s.bed.asLong();
                if (!borya.perished() && SharedAccess.manager(borya, s.owner) && request.look() != Long.MIN_VALUE) {
                    Answer storage = net.donila.friend.box.HomeStorage.action(s.player, borya.home().home(), s.target);
                    if (storage != null) {
                        options.add(storage);
                        borya.tasks().storageVisit.actions(options, s.player, borya, s.target);
                        target = request.look();
                    }
                }
            }
            if (borya != null && !SharedAccess.orders(borya, s.owner)) {
                options.removeIf(o -> "навыки".equals(o.id()));
                if (options.isEmpty()) options.add(new Answer("visitor_near", "Подойди к нему", false, ""));
                int entity = nearby(s, borya) && !Pastimes.hidden(borya, s.player) ? Wheel.entityId(borya) : -1;
                options.add(new Answer("visitor_menu", Integer.toString(entity), false, ""));
            } else if (borya != null && Pastimes.hidden(borya, s.player)) {
                options.add(new Answer("visitor_menu", "", false, ""));
            }
            String name = borya == null ? PlayerLanguage.tr(s.player, "Боря") : borya.getName().getString();
            return new WheelShow(name, options, target);
        }
    }

    static boolean choose(Session s, WheelPick choice, BoryaEntity borya) {
        if (borya == null) return false;
        try (WorldSkills.Scope scope = WorldSkills.activate(borya)) {
            if (!active(s) || !selectable(s, borya)) return false;
            String id = WheelExtras.action(choice);
            if (gameOnly(s, borya) && !id.startsWith("fun_")) return false;
            if (id.startsWith("storage_") || id.startsWith("stock_")) {
                if (!SharedAccess.manager(borya, s.owner) || borya.perished() || choice.bed() == Long.MIN_VALUE) return false;
                s.target(choice.bed());
                return id.startsWith("stock_")
                    ? borya.tasks().storageVisit.choose(s.player, borya, s.target, id)
                    : net.donila.friend.box.HomeStorage.choose(s.player, borya.home().home(), s.target, id);
            }
            s.look(choice.bed());
            Answer option = answers(s, borya).stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
            if (Wheel.FINISH.equals(id)) {
                if (option == null || !option.may()) return false;
                if (Wheel.CLASSIC) borya.cancelMeeting();
                return active(s) && borya.ownMine().finish(borya, s.owner);
            }
            if (option == null || !option.may()) {
                if (!Wheel.CLASSIC && option != null && id.startsWith(IN_MINE) && Wheel.canOrderMine(s.player, borya)) {
                    s.message(PlayerLanguage.tr(s.player, option.whySo()));
                    return true;
                }
                McFriend.LOGGER.info("Боря: колесо — «{}» уже нельзя", id);
                return false;
            }
            if (id.startsWith("access_")) return SharedWheel.choose(s, borya, id);
            if (id.startsWith("life_")) return LivingSocial.choose(borya, s.player, id);
            if (id.startsWith("fun_")) return Pastimes.choose(borya, s.player, id);
            if (id.startsWith("queue_")) return OrderQueue.choose(s, borya, id);
            borya.cancelMeeting();
            if (Wheel.REVIVE.equals(id)) return s.revive(borya);
            if (id.startsWith("kitchen_")) return WheelExtras.chooseKitchen(s.player, borya, id);
            if ("lootr_cancel".equals(id) || "lootr_collect".equals(id)) return WheelExtras.chooseLoot(s.player, borya, id);
            if (s.recovery(id)) return s.chooseRecovery(borya, id);
            if ("pingwheel_ore_yes".equals(id) || "pingwheel_ore_no".equals(id)) {
                s.answerOre(borya, "pingwheel_ore_yes".equals(id));
                return true;
            }
            return WheelActions.perform(s, borya, option);
        }
    }

    static List<Answer> answers(Session s, BoryaEntity borya) {
        List<Answer> options = new ArrayList<>();
        if (!active(s)) return options;
        if (gameOnly(s, borya)) {
            Pastimes.options(borya, s.player, options);
            return options;
        }
        boolean manager = SharedAccess.manager(borya, s.owner);
        boolean orders = SharedAccess.orders(borya, s.owner);
        if (!borya.perished()) {
            if (orders || nearby(s, borya)) {
                LivingSocial.options(borya, s.player, options);
                Pastimes.options(borya, s.player, options);
            }
            SharedWheel.options(s, borya, options);
        }
        if (!orders) {
            if (borya.perished() && borya.sharedCompanion()) revive(s, borya, options);
            if (!borya.perished() && SharedAccess.unclaimed(borya) && table(s)) {
                String reason = Wheel.wait(borya);
                options.add(new Answer("наш_дом", "Это наш дом", reason.isEmpty(), reason, HOME_FOLDER));
            }
            if (borya.sharedCompanion() && borya.tasks().craftingOrder().recoverable(s.owner)) crafting(s, borya, options);
            return options;
        }
        if (borya.perished() && !Wheel.CLASSIC) {
            revive(s, borya, options);
            return options;
        }
        String wait = Wheel.wait(borya);
        if (Wheel.CLASSIC) {
            guide(s, borya, options, wait);
        } else {
            Answer cooking = WheelExtras.cooking(s.player, borya);
            if (cooking != null) options.add(cooking);
            crafting(s, borya, options);
            Answer loot = WheelExtras.loot(s.player, borya);
            if (loot != null) options.add(loot);
        }
        follow(s, borya, options, wait);
        if (Wheel.CLASSIC) ore(borya, options, wait);
        apology(s, borya, options);
        if (Wheel.CLASSIC) {
            if (!borya.perished() && active(s)) crafting(s, borya, options);
        } else {
            guide(s, borya, options, wait);
            expedition(s, borya, options);
            ore(borya, options, wait);
        }
        if (borya.perished()) revive(s, borya, options);
        else if (borya.isSleeping()) {
            String reason = s.player.distanceTo(borya) > WOKE_HIM_NEARBY ? "Подойди к нему" : wait;
            options.add(new Answer(WOKE_HIM, "Разбудить Борю", reason.isEmpty(), reason, Wheel.INTERACTION));
        }
        if (manager) house(s, borya, options, wait);
        if (manager && !Wheel.CLASSIC) options.add(skills(s));
        responses(s, borya, options, wait);
        WheelActions.firewood(s, borya, options, wait);
        if (Wheel.CLASSIC) expedition(s, borya, options);
        s.recoveryOptions(borya, options);
        if (Wheel.CLASSIC && borya.guidingHome() && !s.owner.equals(borya.guidedHomePlayer())) {
            options.removeIf(o -> GO.equals(o.id()) || HOME2.equals(o.id()) || NOT_MOVE.equals(o.id()));
        }
        if (borya.ownMine().inTrip()
                && (!active(s) || !s.owner.equals(borya.ownMine().trip().whose))) {
            options.removeIf(o -> GO.equals(o.id()));
        }
        OrderQueue.options(s, borya, options);
        return options;
    }

    private static String revival(Session s, BoryaEntity borya) {
        String blocked = WheelExtras.recoveryBlock(s.player);
        if (!blocked.isEmpty()) return blocked;
        String reason = "";
        if (s.player.distanceTo(borya) > (Wheel.CLASSIC ? 4.0 : 4.5)) reason = "Подойди к нему";
        else if (!WheelExtras.creative(s.player) && s.player.getHealth() <= 2.0F)
            reason = Wheel.CLASSIC ? "Не хватает здоровья" : "Нужно больше 1 сердца";
        return !Wheel.CLASSIC && !reason.isEmpty() ? PlayerLanguage.tr(s.player, reason) : reason;
    }

    private static void revive(Session s, BoryaEntity borya, List<Answer> options) {
        String reason = revival(s, borya);
        options.add(new Answer(Wheel.REVIVE, "Воскресить", reason.isEmpty(), reason));
    }

    private static void crafting(Session s, BoryaEntity borya, List<Answer> options) {
        boolean near = s.distanceSquared(borya) <= 64 && !s.player.isSpectator();
        options.add(new Answer("crafting_order", "Заказ на изготовление", near, near ? "" : "Подойди к нему", Wheel.CLASSIC ? "" : Wheel.ASKED));
    }

    private static void apology(Session s, BoryaEntity borya, List<Answer> options) {
        if (Wheel.CLASSIC && (borya.perished() || borya.inFaint())) return;
        if (borya.refusesHelp(s.player) && FriendshipProgress.learned(FriendshipRules.QUICK_RECONCILE)
                && FriendshipOwner.isOwner(borya, s.player)) {
            boolean ready = !Wheel.CLASSIC || s.now >= borya.friendshipState().apologyUntil;
            options.add(new Answer(Wheel.APOLOGY, "Извиниться", ready, ready ? "" : "Подожди немного", Wheel.INTERACTION));
        }
    }

    private static void guide(Session s, BoryaEntity borya, List<Answer> options, String wait) {
        if (Wheel.CLASSIC && (!active(s) || !s.sameWorld(borya))) return;
        if (borya.guidingHome()) {
            if (!Wheel.CLASSIC || s.owner.equals(borya.guidedHomePlayer())) options.add(new Answer("хватит_вести", "Хватит вести", true, ""));
            return;
        }
        if (Wheel.CLASSIC) {
            if (borya.home().home() == null || !ownsHome(borya, s.owner)) return;
            boolean ready = !borya.perished() && !borya.inFaint() && !borya.isSleeping() && borya.walled() == null
                && !borya.ordered() && !borya.mine().locked() && s.distanceSquared(borya) <= 64 && !borya.refusesHelp(s.player) && wait.isEmpty();
            options.add(new Answer("вести_домой", "Выведи нас домой", ready, ready ? "" : s.distanceSquared(borya) > 64 ? "Подойди к нему" : "Сейчас не могу"));
        } else {
            HomeMemory.Home home = s.destination(borya);
            if (home == null || Math.hypot(s.player.getX() - home.x(), s.player.getZ() - home.z()) <= 16.0 && s.onSurface()) return;
            String reason = immobile(borya, wait);
            options.add(new Answer("вести_домой", "Выведи нас домой", reason.isEmpty(), reason, Wheel.INTERACTION));
        }
    }

    private static String immobile(BoryaEntity borya, String fallback) {
        if (borya.walled() != null) return "Боря замурован";
        if (borya.inFaint()) return "Боря в обмороке";
        return borya.isSleeping() ? "Боря спит" : fallback;
    }

    private static void follow(Session s, BoryaEntity borya, List<Answer> options, String wait) {
        if (borya.switched("ходить за мной")) {
            boolean far = borya.behindMeFar();
            String reason = borya.mine().locked() ? MINE_LOCKED : far ? immobile(borya, wait) : wait;
            options.add(new Answer(far ? HOME2 : NOT_MOVE, far ? "Иди домой" : "Можешь не ходить за мной", reason.isEmpty(), reason, Wheel.INTERACTION));
        } else if (!Appearance.firstBottom(s.level)) {
            boolean tired = Tiredness.rested(borya) && borya.tired().refusalBehindMe() && Sleep.existsWhereLieDown(borya);
            boolean angry = borya.angry() && borya.angryRefusal();
            String reason = immobile(borya, angry ? "Боря злится" : tired ? "Боря без сил"
                : borya.conduct() == BoryaEntity.SeeOff.CONDUCT ? "Боря и так рядом" : wait);
            options.add(new Answer(GO, "Иди за мной", reason.isEmpty(), reason, Wheel.INTERACTION));
        }
    }

    private static void ore(BoryaEntity borya, List<Answer> options, String wait) {
        if (Pickaxe.can() && borya.mine().locked()) {
            String reason = borya.inFaint() ? "Боря в обмороке" : borya.isSleeping() ? "Боря спит"
                : borya.pickaxe().own2(borya).isEmpty() ? "У Бори нет руды" : wait;
            options.add(new Answer(GIVING_ORE, "Отдай мне руду", reason.isEmpty(), reason, Wheel.INTERACTION));
        }
    }

    private static void expedition(Session s, BoryaEntity borya, List<Answer> options) {
        OwnMine expedition = borya.ownMine();
        if (Wheel.CLASSIC) torches(s, expedition, options);
        String status = s.status(expedition);
        if (!status.isEmpty()) options.add(new Answer("mine_status", status, false, ""));
        if (active(s) && expedition.canFinish(s.owner)) {
            options.add(new Answer(Wheel.FINISH, "Закончить вылазку", true, "", Wheel.CLASSIC ? Wheel.ASKED : ""));
        }
        if (!Wheel.CLASSIC) torches(s, expedition, options);
    }

    private static void torches(Session s, OwnMine expedition, List<Answer> options) {
        if (!s.owner.equals(expedition.torchRequester())) return;
        boolean has = s.torches();
        options.add(new Answer("шахта_факелы_дам", "Держи факелы", has, has ? "" : "У тебя нет факелов"));
        options.add(new Answer("шахта_факелы_нет", "Нет факелов", true, ""));
    }

    private static void house(Session s, BoryaEntity borya, List<Answer> options, String wait) {
        if (s.bed != null) {
            HomeMemory.Home home = borya.home().home();
            boolean near = !Wheel.CLASSIC && home != null && Math.hypot(s.bed.getX() + 0.5 - home.x(), s.bed.getZ() + 0.5 - home.z()) <= 28.0;
            String reason = home == null ? "Дома нет" : !BoryaBed.inHome(home, s.bed) && !near ? "Кровать не в доме"
                : net.donila.friend.entity.RoomClaims.reservedBed(borya, s.bed.asLong()) ? "Здесь уже живёт мой друг."
                : s.bed.equals(borya.bed().where()) ? "Она и так его" : wait;
            options.add(new Answer(BED, "Это твоя кровать", reason.isEmpty(), reason, Wheel.CLASSIC ? "" : HOME_FOLDER));
        }
        if (borya.perished() || homeQuestion(borya, options, s.now) || !table(s)) return;
        HomeMemory.Home home = borya.home().primaryHome();
        if (home == null || !BoryaBed.inHome(home, s.table) || !BoryaBed.inHome(home, s.position)
                || s.bed != null && !BoryaBed.inHome(home, s.bed)) {
            options.add(new Answer("наш_дом", "Это наш дом", wait.isEmpty(), wait, HOME_FOLDER));
        }
    }

    private static void responses(Session s, BoryaEntity borya, List<Answer> options, String wait) {
        if (s.oreOffer(borya)) {
            options.add(new Answer("pingwheel_ore_yes", PlayerLanguage.tr(s.player, "Пойдём к руде"), true, ""));
            options.add(new Answer("pingwheel_ore_no", PlayerLanguage.tr(s.player, "Пропустим руду"), true, ""));
        }
        String iWillGo = borya.home().home() != null ? "Провожу" : "Пошли";
        if (borya.mine().waitAnswer()) {
            options.add(new Answer(MINE_I_WILL_GO, "Пошли", true, ""));
            options.add(new Answer(MINE_NO, "Нет", true, ""));
        }
        if (borya.conduct() == BoryaEntity.SeeOff.ASKED) {
            options.add(new Answer(CONDUCT, iWillGo, true, ""));
            options.add(new Answer(NOT_CONDUCT, "Нет", true, ""));
        } else if (Foe.inBurrow(borya) && s.night() && s.player.distanceTo(borya) <= 6.0) {
            options.add(new Answer(CONDUCT, iWillGo, wait.isEmpty(), wait));
        }
        if (borya.gear().wait2()) {
            options.add(new Answer(FOR_NOW_SO, borya.gear().waitArmor() ? "Пока так" : "Пока кулаками", true, ""));
        }
        if (borya.hunger().waitAnswer()) {
            options.add(new Answer(FOOD_NO, "Нет", true, ""));
        }
        if (borya.stockTree().waitYourAnswer()) {
            options.add(new Answer(CRAFTING_TABLE_SHOW, "Сейчас покажу", true, ""));
            options.add(new Answer(CRAFTING_TABLE_WHERE_WANTED, "Ставь где хочешь", true, ""));
        }
        if (borya.throwName2().trashNearby(s.player, borya)) {
            options.add(new Answer(THIS_YOU_DAT, "Это тебе", wait.isEmpty(), wait, Wheel.INTERACTION));
        }
    }

    static void mine(Session s, BoryaEntity borya, List<Answer> options, String conduct, String wait) {
        if (!Wheel.canOrderMine(s.player, borya) || !MineProgress.take("сам")) return;
        if (Wheel.CLASSIC && (borya.ownMine().inTrip() || borya.ownMine().preparing())) return;
        String reason = conduct.isEmpty() ? inMineCannot(borya) : conduct;
        if (reason.isEmpty()) reason = borya.ownMine().preparing() ? "Готовится к шахте" : wait;
        if (!Wheel.CLASSIC && !reason.isEmpty()) {
            options.add(new Answer(IN_MINE, "Сходи в шахту", false, reason, Wheel.ASKED));
            return;
        }
        String folder = Wheel.CLASSIC ? Wheel.ASKED : Wheel.ASKED + "/Сходи в шахту";
        options.add(new Answer(Wheel.CLASSIC ? IN_MINE : "в_шахту:все", "За разной рудой", reason.isEmpty(), reason, folder));
        String iron = reason;
        if (iron.isEmpty() && !OwnMine.hasIronMiningPick(borya)) iron = "Нужна каменная кирка или лучше";
        options.add(new Answer(Wheel.CLASSIC ? "в_шахту_верх" : "в_шахту:верх", "За углём и железом", iron.isEmpty(), iron, folder));
        if (reason.isEmpty()) {
            if (Pickaxe.tierPickaxe() < 3) reason = "Нужен навык железной кирки";
            else if (!OwnMine.hasDiamondMiningPick(borya) && !OwnMine.canCraftIronPickaxe(borya)) reason = "Нужна железная кирка или 3 слитка дома";
        }
        options.add(new Answer(Wheel.CLASSIC ? "в_шахту_алмазы" : "в_шахту:алмазы", "За алмазами", reason.isEmpty(), reason, folder));
    }

    private static boolean table(Session s) {
        double nearest = Double.MAX_VALUE;
        s.table = null;
        for (int z = -CRAFTING_TABLE_RADIUS; z <= CRAFTING_TABLE_RADIUS; z++) {
            for (int y = -4; y <= 6; y++) {
                for (int x = -CRAFTING_TABLE_RADIUS; x <= CRAFTING_TABLE_RADIUS; x++) {
                    int distance = x * x + y * y + z * z;
                    if (distance < nearest && s.tableAt(x, y, z)) nearest = distance;
                }
            }
        }
        return s.table != null;
    }

    static boolean assignHome(Session s, BoryaEntity borya) {
        if (!active(s) || !table(s)) return false;
        double cx = s.table.getX() + 0.5;
        double cz = s.table.getZ() + 0.5;
        List<HomeGuess.Score> nearby = HomeGuess.rate(s.level, s.table, 16, s.player);
        HomeGuess.Score withWalls = null;

        for (HomeGuess.Score o : nearby) {
            if (o.exists(HomeGuess.Clue.BOX)
                && o.tier().ordinal() >= HomeGuess.Tier.ALMOST_HOME.ordinal()
                && (HomeGuess.inside(o.zones(), cx, cz) || HomeGuess.inside(o.zones(), s.player.getX(), s.player.getZ()))) {
                withWalls = o;
                break;
            }
        }

        HomeMemory.Home newHome;
        if (withWalls != null) {
            newHome = new HomeMemory.Home(
                cx,
                cz,
                withWalls.zones().lower(),
                withWalls.zones().top(),
                HomeMemory.toFloats(withWalls.zones().x()),
                HomeMemory.toFloats(withWalls.zones().z()),
                HomeGuess.Tier.HOME,
                1.0,
                withWalls.exists(HomeGuess.Clue.SPENDS_NIGHT),
                s.now,
                s.owner
            );
        } else {
            newHome = HomeMemory.clusterArea(s.level, s.table, s.owner, s.now, HomeGuess.Tier.HOME, 1.0);
        }

        if (!SharedAccess.claim(borya, s.owner)) return false;
        borya.home().assignManually(borya, newHome, s.now);
        String[] remarks = withWalls != null ? HOME_RECOGNIZED : WALLLESS_HOME;
        borya.bubble().say2(remarks[borya.getRandom().nextInt(remarks.length)]);
        return true;
    }
}
