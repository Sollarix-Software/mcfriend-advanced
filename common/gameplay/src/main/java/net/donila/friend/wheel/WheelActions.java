package net.donila.friend.wheel;

import net.donila.friend.platform.PositionText;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Wood;
import net.donila.friend.task.OreForYou;
import net.donila.friend.task.OwnMine;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;


/** Commands are dispatched only after the current server menu has authorised the action. */
final class WheelActions extends WheelRules {
    private WheelActions() {}

    static boolean perform(Wheel.Session session, BoryaEntity borya, WheelShow.Answer answer) {
        switch (answer.id()) {
            case "friendship_apology":
            case "извиниться":
                return net.donila.friend.skills.FriendshipMind.apologize(borya, session.player);
            case "иди":
                if (borya.mine().cannotBehindByYou() && !OpenSkills.mine()) {
                    borya.said().forgets(Lines.MINE_NOT_USEFUL);
                    borya.grumbling2(Lines.MINE_NOT_USEFUL, Set.of(), session.player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а ты в шахте и навыка шахты нет: не полезу");
                    return true;
                }

                if (borya.angry()) {
                    borya.angryRefusal(borya.hurtTo());
                    session.angry = borya.angryBehindWall()
                        ? Lines.WALLED_ANGRY
                        : (
                            borya.angryBehindMines()
                                ? Lines.MINES_ANGRY
                                : (borya.angryBehindFurnace() ? Lines.FURNACE_ANGRY : (borya.angryBehindWater() ? Lines.WATER_ANGRY : Lines.ANGRY))
                        );
                    borya.said().forgets(session.angry);
                    borya.grumbling2(session.angry, Set.of(), session.player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а он злится: не пойду");
                    return true;
                }

                if (Tiredness.rested(borya) && Sleep.existsWhereLieDown(borya)) {
                    borya.tired().refusalBehindMe(true);
                    borya.said().forgets(Lines.NOT_I_WILL_GO);
                    Remark.say2(borya, Lines.NOT_I_WILL_GO, null);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а сил нет: не пойду, пока не отдохну");
                    return true;
                }

                if (borya.ownMine().inTrip()) {
                    OwnMine.Expedition trip = borya.ownMine().trip();
                    if (!session.owner.equals(trip.whose)) return false;
                    trip.behindMe = true;
                    if (trip.throwName.isEmpty()) {
                        trip.throwName = "за мной";
                    }

                    borya.answer2(Lines.GO_BEHIND_BY_YOU, session.player);
                    McFriend.LOGGER
                        .info(
                            "Боря: колесо — «Иди за мной» посреди похода в шахту: поднимусь, отдам, что накопал, и пойду ({} из {})",
                            trip.all2(),
                            trip.norm
                        );
                    return true;
                }

                Request r2 = borya.firewood();
                if (r2 != null && r2.oneself) {
                    Wood.oneselfThrow(borya);
                } else if (r2 != null && (r2.go2() || r2.step2 == Request.Step.AT_MET)) {
                    r2.behindMe = true;
                    r2.notEarly = -1L;
                    if (r2.step2 == Request.Step.AT_MET) {
                        r2.step2 = Request.Step.FROM_GIVE;
                    }

                    if (r2.throwName.isEmpty() || "топор".equals(r2.throwName)) {
                        r2.throwName = "за мной";
                    }

                    borya.mine().calledOver(borya);
                    borya.answer2(Lines.GO_BEHIND_BY_YOU, session.player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди дров: отдам, что успел, и пойду ({}/{})", r2.chopped, r2.howMany);
                    return true;
                }

                if (borya.foundFood() != null) {
                    borya.foundFoodCalledOver2();
                    borya.mine().calledOver(borya);
                    borya.answer2(Lines.GO_BEHIND_BY_YOU, session.player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди «Найди еды»: отдам, что добыл, и пойду");
                    return true;
                }

                borya.cancelGuideHome();
                borya.otherWorld().follow(borya, session.owner);
                borya.mine().calledOver(borya);
                Remark.say2(borya, borya.bed().carry2() ? Lines.CARRY_A_YOU_CALLED : Lines.GO_BEHIND_BY_YOU, null);
                break;
            case "домой":
                borya.cancelGuideHome();
                borya.flip("ходить за мной", false);
                borya.stockBlock().release();
                borya.home2();
                if (borya.angry()) {
                    borya.said().forgets(Lines.HOME_ANGRY);
                    borya.grumbling2(Lines.HOME_ANGRY, Set.of(), session.player);
                } else if (Tiredness.rested(borya)) {
                    borya.answer2(Lines.HOME_WITHOUT_STRENGTH, session.player);
                } else {
                    borya.answer2(Lines.HOME_GO, session.player);
                }

                McFriend.LOGGER.info("Боря: колесо — «Иди домой»");
                break;
            case "не_ходи":
                borya.cancelGuideHome();
                borya.flip("ходить за мной", false);
                borya.stockBlock().release();
                break;
            case "вести_домой":
                borya.flip("ходить за мной", false);
                borya.stockBlock().release();
                borya.leadHome(session.player);
                McFriend.LOGGER.info("Боря: колесо — «Выведи нас домой»");
                break;
            case "хватит_вести":
                borya.cancelGuideHome();
                session.stopped(borya);
                McFriend.LOGGER.info("Боря: колесо — «Хватит вести»");
                break;
            case "кровать":
                borya.home().enablePoint(session.bed);
                boolean newName = !session.bed.equals(borya.bed().where());
                borya.bed().assigned2(borya, session.bed);
                if (newName) {
                    Remark.say2(borya, Lines.NEW_BED, null, Set.of("колесом"));
                }
                break;
            case "наш_дом":
                if (!Wheel.assignHome(session.player, borya)) {
                    return false;
                }
                break;
            case "дом_да":
                borya.home().answerQuestion(borya, true, session.now);
                break;
            case "дом_времянка":
                borya.home().answerQuestion(borya, false, session.now);
                break;
            case "разбудить":
                Sleep.wokeHim(borya, session.player);
                break;
            case "провожу":
            case "не_провожу":
                borya.answerConduct(answer.id());
                break;
            case "шахта_пошли":
                borya.mine().answer(borya, true);
                break;
            case "шахта_нет":
                borya.mine().answer(borya, false);
                break;
            case "отдай_руду":
                OreForYou.pressed(borya, session.player);
                break;
            case HELP_BED:
                borya.tasks().queue.farm(session.owner);
                borya.askedBed(1200);
                McFriend.LOGGER.info("Боря: колесо — «Поработай на грядках»");
                return true;
            case HELP_BEAST:
                borya.tasks().queue.farm(session.owner);
                borya.askedBeast(1200);
                McFriend.LOGGER.info("Боря: колесо — «Покорми зверей»");
                return true;
            case "в_шахту":
            case "в_шахту:все":
                return Wheel.inMineBegan(session.player, borya, OwnMine.Goal.ALL);
            case "в_шахту_верх":
            case "в_шахту:верх":
                return Wheel.inMineBegan(session.player, borya, OwnMine.Goal.TOP);
            case "в_шахту_алмазы":
            case "в_шахту:алмазы":
                return Wheel.inMineBegan(session.player, borya, OwnMine.Goal.DIAMOND);
            case "шахта_факелы_дам":
                borya.ownMine().answerTorchRequest(borya, session.player, true);
                return true;
            case "шахта_факелы_нет":
                borya.ownMine().answerTorchRequest(borya, session.player, false);
                return true;
            case "дерево":
                return firewoodBegan(session, borya, 0);
            case "еды":
                return foodBegan(session, borya);
            case "дрова_хватит":
                borya.firewood().throwName = "хватит";
                break;
            case "дрова_не_надо":
                borya.firewood().throwName = "не надо";
                borya.helpNotMust(Chops.series2(session.owner));
                break;
            case "снаряжение_пока":
                borya.gear().forNowSo(borya, session.player);
                break;
            case "еда_нет":
                borya.hunger().answerNo(session.player);
                break;
            case "верстак_покажу":
                borya.stockTree().answer2("покажу");
                break;
            case "верстак_где_хочешь":
                borya.stockTree().answer2("где хочешь");
                break;
            case "это_тебе":
                borya.throwName2().thisYouDat(session.player, borya);
                break;
            case "дрова_руками":
                borya.firewood().answer = "руками";
                break;
            case "дрова_можно":
                borya.firewood().answer = "можно";
                break;
            case "дрова_нельзя":
                borya.firewood().answer = "нельзя";
                break;
            case "дрова_отдай":
                borya.firewood().answer = "отдай";
                break;
            case "дрова_пусть":
                borya.firewood().answer = "пусть";
                break;
            default:
                if (answer.id().startsWith("дерево:")) {
                    return firewoodBegan(session, borya, Integer.parseInt(answer.id().substring("дерево".length() + 1)));
                }

                return false;
        }

        McFriend.LOGGER.info("Боря: колесо — «{}»", answer.text());
        return true;
    }

    private static boolean firewoodBegan(Wheel.Session session, BoryaEntity borya, int choice) {
        if (borya.walled() != null) {
            return true;
        }

        Request r2 = borya.firewood();
        if (r2 != null && r2.go2() && !r2.oneself) {
            r2.alreadySay = true;
            borya.answer2(r2.help ? Lines.FIREWOOD_ALREADY_HELP : Lines.FIREWOOD_ALREADY, session.player);
            return true;
        }

        if (Foe.nearbyDangerous(borya)) {
            borya.answer2(Lines.FIGHT_DANGEROUS, session.player, Foe.toneRefusal(borya));
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а рядом злой: сейчас опасно");
            return true;
        }

        if (borya.angry()) {
            borya.angryRefusal(borya.hurtTo());
            borya.grumbling2(
                borya.angryBehindWall()
                    ? Lines.WALLED_FIREWOOD_ANGRY
                    : (
                        borya.angryBehindMines()
                            ? Lines.MINES_FIREWOOD_ANGRY
                            : (borya.angryBehindFurnace() ? Lines.FURNACE_FIREWOOD_ANGRY : (borya.angryBehindWater() ? Lines.WATER_FIREWOOD_ANGRY : Lines.FIREWOOD_ANGRY))
                    ),
                Set.of(),
                session.player
            );
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а он злится: не пойду");
            return true;
        }

        if (Tiredness.tired(borya)) {
            borya.answer2(Lines.FIREWOOD_WITHOUT_STRENGTH, session.player);
            borya.firewoodRefusal("устал");
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а сил нет: пока не отдохнёт, кнопка серая");
            return true;
        }

        if (Wood.rain(session.level, borya)) {
            borya.answer2(Lines.FIREWOOD_RAIN, session.player);
            borya.firewoodRefusal("дождь");
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а на улице дождь: до конца дождя кнопка серая");
            return true;
        }

        boolean oldInChest = r2 != null && r2.step2 == Request.Step.REPORT && r2.inChest > 0;
        Request newName;
        if (r2 != null && r2.oneself) {
            newName = r2;
            Wood.oneselfIntoYours(borya, r2, session.player, choice);
        } else {
            newName = new Request(session.owner, session.position);
            newName.choice = choice;
        }

        newName.behindMe = borya.switched("ходить за мной");
        if (newName.behindMe) {
            borya.flip("ходить за мной", false);
        }

        borya.firewood(newName);
        if (oldInChest) {
            borya.answer2(Lines.FIREWOOD_STILL_A_IN_CHEST, session.player);
        } else if (!Wood.willAskedAxe(borya) && (session.day() || !borya.answer2(Lines.FIREWOOD_NIGHTS, session.player))) {
            borya.answer2(Lines.FIREWOOD_GO, session.player);
        }

        McFriend.LOGGER.info("Боря: колесо — «Добудь дерева»{}", choice > 0 ? " (" + choice + ")" : "");
        return true;
    }

    private static boolean foodBegan(Wheel.Session session, BoryaEntity borya) {
        if (borya.walled() != null) {
            return true;
        }

        if (borya.angry()) {
            borya.angryRefusal(borya.hurtTo());
            borya.grumbling2(
                borya.angryBehindWall()
                    ? Lines.FOUND_ANGRY_WALL
                    : (
                        borya.angryBehindMines()
                            ? Lines.FOUND_ANGRY_MINES
                            : (borya.angryBehindFurnace() ? Lines.FOUND_ANGRY_FURNACE : (borya.angryBehindWater() ? Lines.FOUND_ANGRY_WATER : Lines.FOUND_ANGRY_HIT))
                    ),
                Set.of(),
                session.player
            );
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а он злится: не пойду");
            return true;
        }

        if (Wood.rain(session.level, borya)) {
            borya.answer2(Lines.FOUND_RAIN, session.player, Set.of("охота"));
            borya.foodRefusal("дождь");
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а на улице дождь: не пойду, до конца дождя кнопка серая");
            return true;
        }

        if (Tiredness.tired(borya)) {
            borya.answer2(Lines.FOUND_TIRED, session.player, Set.of("охота"));
            borya.foodRefusal("устал");
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а сил нет: пока не отдохнёт, кнопка серая");
            return true;
        }

        boolean behindMe = borya.switched("ходить за мной");
        if (behindMe) {
            borya.flip("ходить за мной", false);
        }

        borya.foundFood(session.owner, session.now, behindMe);
        borya.answer2(Lines.FOUND_GO, session.player, Set.of("охота"));
        McFriend.LOGGER.info("Боря: колесо — «Найди еды»");
        return true;
    }

    static void firewood(Wheel.Session session, BoryaEntity borya, List<WheelShow.Answer> answer, String wait) {
        Request r2 = borya.firewood();
        if (r2 != null && r2.go2() && !r2.oneself) {
            answer.add(
                new WheelShow.Answer(
                    "дерево",
                    "Добудь дерева",
                    !r2.alreadySay && wait.isEmpty(),
                    r2.alreadySay ? "Отстань от Бори, он и так уже это делает" : wait,
                    session.orders
                )
            );
            answer.add(r2.help ? new WheelShow.Answer("дрова_не_надо", "Не надо", true, "") : new WheelShow.Answer("дрова_хватит", "Хватит", true, ""));
            if ("топор".equals(r2.question)) {
                answer.add(new WheelShow.Answer("дрова_руками", "Руби руками", true, ""));
            }

            if ("твоё".equals(r2.question)) {
                answer.add(new WheelShow.Answer("дрова_можно", "Можно рубить", true, ""));
                answer.add(new WheelShow.Answer("дрова_нельзя", "Не трогай", true, ""));
            }

            Wheel.inMine(session.player, borya, answer, conduct(borya), wait);
            household(borya, answer, conduct(borya), wait);
        } else {
            String refusal = borya.firewoodRefusal();
            String conduct = conduct(borya);
            String cannot = !Wheel.early(borya, 0).isEmpty()
                ? Wheel.early(borya, 0)
                : (
                    !conduct.isEmpty()
                        ? conduct
                        : (
                            borya.mine().deeper(borya)
                                ? "Мы глубоко в шахте"
                                : (
                                    borya.mine().locked()
                                        ? "Сначала выйдите из шахты"
                                        : (
                                            borya.walled() != null
                                                ? "Боря замурован"
                                                : (
                                                    borya.inFaint()
                                                        ? "Боря в обмороке"
                                                        : (
                                                            borya.isSleeping()
                                                                ? "Боря спит"
                                                                : (
                                                                    borya.angry() && borya.angryRefusal()
                                                                        ? "Боря злится"
                                                                        : (
                                                                            "дождь".equals(refusal)
                                                                                ? "Идёт дождь"
                                                                                : ("устал".equals(refusal) ? "Боря устал" : wait)
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                );
            int tier = Axes.tierBy(borya);
            if (cannot.isEmpty() && tier >= 4) {
                for (int howMany : tier >= 5 ? new int[]{16, 32, 64, 128} : new int[]{16, 32, 64}) {
                    answer.add(new WheelShow.Answer("дерево:" + howMany, String.valueOf(howMany), true, "", session.orders + "/Добудь дерева"));
                }

                answer.add(food2(borya, conduct, wait));
                Wheel.inMine(session.player, borya, answer, conduct, wait);
                household(borya, answer, conduct, wait);
            } else {
                answer.add(new WheelShow.Answer("дерево", "Добудь дерева", cannot.isEmpty(), cannot, session.orders));
                answer.add(food2(borya, conduct, wait));
                Wheel.inMine(session.player, borya, answer, conduct, wait);
                household(borya, answer, conduct, wait);
            }
        }
    }

    public static void inMineIWillGo(BoryaEntity borya, UUID whose, long now2, OwnMine.Goal goals2) {
        boolean behindMe = borya.switched("ходить за мной");
        if (behindMe) {
            borya.flip("ходить за мной", false);
        }

        OwnMine sh = borya.ownMine();
        if (sh.exists()) {
            double to = Math.hypot(sh.entrance().getX() + 0.5 - borya.getX(), sh.entrance().getZ() + 0.5 - borya.getZ());
            if (to > 200.0) {
                McFriend.LOGGER.info("Боря: своя шахта осталась далеко ({} бл, вход {}): выкопаю новую", (int)to, PositionText.format(sh.entrance()));
                sh.forgets();
            }
        }

        int norm = OwnMine.norm(MineProgress.levelN(), MineProgress.LAST);
        sh.began2(whose, now2, norm, behindMe, goals2);
        McFriend.LOGGER.info("Боря: колесо — «Сходи в шахту» ({}): норма {} блоков руды, своя шахта {}", goals2, norm, sh.exists() ? "есть" : "ещё не выкопана");
    }
}
