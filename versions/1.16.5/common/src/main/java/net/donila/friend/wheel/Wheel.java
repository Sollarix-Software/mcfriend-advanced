/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wheel;
import net.donila.friend.platform.Platform;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.LiteralText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Appearance;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.OreForYou;
import net.donila.friend.task.OwnMine;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.donila.friend.net.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public final class Wheel {
    private static final java.util.Map<ServerPlayerEntity, java.util.UUID> selected = new java.util.WeakHashMap<>();

    static BoryaEntity selectForWindow(ServerPlayerEntity player) {
        BoryaEntity borya = Wheel.nearest2(player);
        selected.remove(player);
        if (borya != null) selected.put(player, borya.getUuid());
        return borya;
    }

    public static BoryaEntity takeSelection(ServerPlayerEntity player) {
        java.util.UUID target = selected.remove(player);
        if (target == null || !player.isAlive() || player.isSpectator()) return null;
        Entity entity = player.getServerWorld().getEntity(target);
        if (!(entity instanceof BoryaEntity) || !entity.isAlive() || entity.squaredDistanceTo(player) > 16384.0) return null;
        return (BoryaEntity) entity;
    }

    public static boolean chooseFromWindow(ServerPlayerEntity player, WheelPick choice) {
        BoryaEntity target = takeSelection(player);
        if (target == null) {
            player.sendMessage(new net.minecraft.text.TranslatableText("mcfriend.order.nearby"), true);
            return false;
        }
        return choice(player, choice, target);
    }

    public static final String GO = "иди";
    public static final String NOT_MOVE = "не_ходи";
    public static final String HOME2 = "домой";
    public static final String BED = "кровать";
    public static final String WOKE_HIM = "разбудить";
    public static final String TREE = "дерево";
    public static final String FOOD = "еды";
    public static final String HELP_BED = "грядки";
    public static final String HELP_BEAST = "звери";
    public static final String CONDUCT = "провожу";
    public static final String NOT_CONDUCT = "не_провожу";
    public static final String MINE_I_WILL_GO = "шахта_пошли";
    public static final String MINE_NO = "шахта_нет";
    public static final String GIVING_ORE = "отдай_руду";
    public static final String IN_MINE = "в_шахту";
    public static final String ASKED = "Попросить…";
    public static final double WOKE_HIM_NEARBY = 4.0;
    public static final double BORYA_FAR = 128.0;
    public static final double HAND = 6.0;
    static final String SHOW_PLACE = "Сначала покажи место";
    public static final String CRAFTING_TABLE_SHOW = "верстак_покажу";
    public static final String CRAFTING_TABLE_WHERE_WANTED = "верстак_где_хочешь";
    public static final String FOR_NOW_SO = "снаряжение_пока";
    public static final String FOOD_NO = "еда_нет";
    public static final String THIS_YOU_DAT = "это_тебе";
    public static final String GRIP = "дрова_хватит";
    public static final String HAND2 = "дрова_руками";
    public static final String MAY = "дрова_можно";
    public static final String CANNOT = "дрова_нельзя";
    public static final String GIVING = "дрова_отдай";
    public static final String LET = "дрова_пусть";
    public static final String NOT_MUST = "дрова_не_надо";
    static final String IN_MINE_ALREADY = "Боря и так уже это делает";
    static final String IN_MINE_AFTER_RAIN = "Пойдёт после дождя";
    static final String IN_MINE_WOUNDED = "Боря ранен";
    static final String FOOD_ALREADY = "Боря и так уже это делает";
    private static final String CONDUCT_ANSWER = "Сначала ответь Боре";
    static final String MINE_LOCKED = "Сначала выйдите из шахты";
    static final String FAR_OFF_FROM_HOME = "Сначала вернитесь к дому";
    static final long REQUEST_WORD_AFTER = 3600L;
    static final String[] REQUEST_WORD_EARLY = new String[]{"Сначала сам хоть что-нибудь сделай", "Только пришёл, а уже просишь?", "Пару минут поиграй сам", "Начни сам, просьбы подождут", "Боря пока посмотрит, как ты сам", "Ты тут главный, вот и начни", "Руки есть? Вот и начни", "Сначала покажи, как ты умеешь", "Сначала докажи, что ты не лентяй", "Хоть пару минут без просьб", "Сначала ты, потом Боря"};
    public static boolean firstMinuteOnPrepWall;
    private static final boolean ON_PREP_WALL;
    static final String DEEPER_IN_MINE = "Мы глубоко в шахте";

    private Wheel() {
    }

    public static BoryaEntity nearest2(ServerPlayerEntity player) {
        return (BoryaEntity)player.getServerWorld().getEntitiesByType(ModEntities.BORYA, b -> b.isAlive() && b.squaredDistanceTo((Entity)player) <= 16384.0).stream().min(Comparator.comparingDouble(arg_0 -> ((ServerPlayerEntity)player).squaredDistanceTo(arg_0))).orElse(null);
    }

    public static BlockPos bed(ServerPlayerEntity player, long look) {
        if (look == Long.MIN_VALUE) {
            return null;
        }
        BlockPos where = BlockPos.fromLong((long)look);
        ServerWorld world3 = player.getServerWorld();
        if (!world3.canSetBlock(where) || new Vec3d(player.getX(), player.getEyeY(), player.getZ()).distanceTo(Vec3d.ofCenter(where)) > 6.0) {
            return null;
        }
        BlockState s = world3.getBlockState(where);
        if (!(s.getBlock() instanceof BedBlock)) {
            return null;
        }
        return s.get((Property)BedBlock.PART) == BedPart.HEAD ? where : where.offset((Direction)s.get((Property)BedBlock.FACING));
    }

    public static List<WheelShow.Answer> answer(ServerPlayerEntity player, BoryaEntity borya, BlockPos bed) {
        String iWillGo;
        ArrayList<WheelShow.Answer> answer = new ArrayList<WheelShow.Answer>();
        String wait = Wheel.wait(borya);
        if (player.isAlive() && !player.isSpectator() && borya.getEntityWorld() == player.getEntityWorld()) {
            if (borya.guidingHome()) {
                if (player.getUuid().equals(borya.guidedHomePlayer())) {
                    answer.add(new WheelShow.Answer("хватит_вести", "Хватит вести", true, ""));
                }
            } else if (borya.home().home() != null && (borya.home().home().whose() == null
                    || player.getUuid().equals(borya.home().home().whose()))) {
                boolean ready = !borya.perished() && !borya.inFaint() && !borya.isSleeping()
                    && borya.walled() == null && !borya.ordered() && !borya.mine().locked()
                    && player.squaredDistanceTo(borya) <= 64 && !borya.refusesHelp(player) && wait.isEmpty();
                answer.add(new WheelShow.Answer("вести_домой", "Выведи нас домой", ready,
                    ready ? "" : player.squaredDistanceTo(borya) > 64 ? "Подойди к нему" : "Сейчас не могу"));
            }
        }
        if (borya.switched("ходить за мной")) {
            boolean locked = borya.mine().locked();
            boolean far = borya.behindMeFar();
            if (far) {
                boolean sleep = borya.isSleeping();
                boolean FAINT = borya.inFaint();
                boolean WALLED = borya.walled() != null;
                answer.add(new WheelShow.Answer(HOME2, "Иди домой", !locked && !sleep && !FAINT && !WALLED && wait.isEmpty(), locked ? MINE_LOCKED : (WALLED ? "Боря замурован" : (FAINT ? "Боря в обмороке" : (sleep ? "Боря спит" : wait)))));
            } else {
                answer.add(new WheelShow.Answer(NOT_MOVE, "Можешь не ходить за мной", !locked && wait.isEmpty(), locked ? MINE_LOCKED : wait));
            }
        } else if (!Appearance.firstBottom(borya.getEntityWorld())) {
            boolean sleep = borya.isSleeping();
            boolean FAINT = borya.inFaint();
            boolean refused = Tiredness.rested(borya) && borya.tired().refusalBehindMe() && Sleep.existsWhereLieDown(borya);
            boolean angry = borya.angry() && borya.angryRefusal();
            boolean conduct = borya.conduct() == BoryaEntity.SeeOff.CONDUCT;
            boolean asked3 = !wait.isEmpty();
            boolean WALLED = borya.walled() != null;
            answer.add(new WheelShow.Answer(GO, "Иди за мной", !sleep && !FAINT && !refused && !angry && !conduct && !asked3 && !WALLED, WALLED ? "Боря замурован" : (FAINT ? "Боря в обмороке" : (sleep ? "Боря спит" : (angry ? "Боря злится" : (refused ? "Боря без сил" : (conduct ? "Боря и так рядом" : wait)))))));
        }
        if (Pickaxe.can() && borya.mine().locked()) {
            boolean exists = !borya.pickaxe().own2(borya).isEmpty();
            boolean sleep = borya.isSleeping();
            boolean FAINT = borya.inFaint();
            answer.add(new WheelShow.Answer(GIVING_ORE, "Отдай мне руду", exists && !sleep && !FAINT && wait.isEmpty(), FAINT ? "Боря в обмороке" : (sleep ? "Боря спит" : (!exists ? "У Бори нет руды" : wait))));
        }
        if (net.donila.friend.skills.FriendshipProgress.learned(net.donila.friend.skills.FriendshipRules.QUICK_RECONCILE)
                && borya.refusesHelp(player) && net.donila.friend.skills.FriendshipOwner.isOwner(borya, player)
                && !borya.perished() && !borya.inFaint()) {
            boolean ready = borya.getEntityWorld().getTime() >= borya.friendshipState().apologyUntil;
            answer.add(new WheelShow.Answer("friendship_apology", "Извиниться", ready, ready ? "" : "Подожди немного"));
        }
        if (!borya.perished() && !player.isSpectator() && player.isAlive()) {
            boolean near = player.squaredDistanceTo(borya) <= 64;
            answer.add(new WheelShow.Answer("crafting_order", "Заказ на изготовление", near, near ? "" : "Подойди к нему"));
        }
        if (borya.perished()) {
            String cannot = player.distanceTo(borya) > 4.0 ? "Подойди к нему"
                : !player.isCreative() && player.getHealth() <= 2.0F ? "Не хватает здоровья" : "";
            answer.add(new WheelShow.Answer("воскресить", "Воскресить", cannot.isEmpty(), cannot));
        } else if (borya.isSleeping()) {
            String cannot = (double)player.distanceTo((Entity)borya) > 4.0 ? "Подойди к нему" : wait;
            answer.add(new WheelShow.Answer(WOKE_HIM, "Разбудить Борю", cannot.isEmpty(), cannot));
        }
        if (bed != null) {
            HomeMemory.Home home = borya.home().home();
            String cannot = "";
            cannot = home == null ? "Дома нет" : (!BoryaBed.inHome(home, bed) ? "Кровать не в доме" : (bed.equals(borya.bed().where()) ? "Она и так его" : wait));
            answer.add(new WheelShow.Answer(BED, "Это твоя кровать", cannot.isEmpty(), cannot));
        }
        String string = iWillGo = borya.home().home() != null ? "Провожу" : "Пошли";
        if (borya.mine().waitAnswer()) {
            answer.add(new WheelShow.Answer(MINE_I_WILL_GO, "Пошли", true, ""));
            answer.add(new WheelShow.Answer(MINE_NO, "Нет", true, ""));
        }
        if (borya.conduct() == BoryaEntity.SeeOff.ASKED) {
            answer.add(new WheelShow.Answer(CONDUCT, iWillGo, true, ""));
            answer.add(new WheelShow.Answer(NOT_CONDUCT, "Нет", true, ""));
        } else if (Foe.inBurrow(borya) && player.getEntityWorld().isNight() && (double)player.distanceTo((Entity)borya) <= 6.0) {
            answer.add(new WheelShow.Answer(CONDUCT, iWillGo, wait.isEmpty(), wait));
        }
        if (borya.gear().wait2()) {
            answer.add(new WheelShow.Answer(FOR_NOW_SO, borya.gear().waitArmor() ? "Пока так" : "Пока кулаками", true, ""));
        }
        if (borya.hunger().waitAnswer()) {
            answer.add(new WheelShow.Answer(FOOD_NO, "Нет", true, ""));
        }
        if (borya.stockTree().waitYourAnswer()) {
            answer.add(new WheelShow.Answer(CRAFTING_TABLE_SHOW, "Сейчас покажу", true, ""));
            answer.add(new WheelShow.Answer(CRAFTING_TABLE_WHERE_WANTED, "Ставь где хочешь", true, ""));
        }
        if (borya.throwName2().trashNearby((PlayerEntity)player, borya)) {
            answer.add(new WheelShow.Answer(THIS_YOU_DAT, "Это тебе", wait.isEmpty(), wait));
        }
        Wheel.firewood(player, borya, answer, wait);
        String miningStatus = borya.ownMine().wheelStatus();
        if (!miningStatus.isEmpty()) {
            answer.add(new WheelShow.Answer("mine_status", miningStatus, false, ""));
        }
        if (player.isAlive() && !player.isSpectator() && borya.ownMine().canFinish(player.getUuid())) {
            answer.add(new WheelShow.Answer("шахта_закончить", "Закончить вылазку", true, "", ASKED));
        }
        if (borya.guidingHome() && !player.getUuid().equals(borya.guidedHomePlayer())) {
            answer.removeIf(option -> GO.equals(option.id()) || HOME2.equals(option.id()) || NOT_MOVE.equals(option.id()));
        }
        if (borya.ownMine().inTrip() && (!player.isAlive() || player.isSpectator()
                || !player.getUuid().equals(borya.ownMine().trip().whose))) {
            answer.removeIf(option -> GO.equals(option.id()));
        }
        return answer;
    }

    static String wait(BoryaEntity borya) {
        return Wheel.waitAnswer(borya) ? CONDUCT_ANSWER : (borya.stockTree().showWait() ? SHOW_PLACE : "");
    }

    public static boolean waitAnswer(BoryaEntity borya) {
        Request r2 = borya.firewood();
        return borya.conduct() == BoryaEntity.SeeOff.ASKED || r2 != null && !r2.question.isEmpty() && r2.answer.isEmpty() || borya.gear().wait2() || borya.hunger().waitAnswer() || borya.mine().waitAnswer() || borya.stockTree().waitYourAnswer();
    }

    private static void firewood(ServerPlayerEntity player, BoryaEntity borya, List<WheelShow.Answer> answer, String wait) {
        Request r2 = borya.firewood();
        if (r2 != null && r2.go2() && !r2.oneself) {
            answer.add(new WheelShow.Answer(TREE, "Добудь дерева", !r2.alreadySay && wait.isEmpty(), r2.alreadySay ? "Отстань от Бори, он и так уже это делает" : wait, ASKED));
            answer.add(r2.help ? new WheelShow.Answer(NOT_MUST, "Не надо", true, "") : new WheelShow.Answer(GRIP, "Хватит", true, ""));
            if ("топор".equals(r2.question)) {
                answer.add(new WheelShow.Answer(HAND2, "Руби руками", true, ""));
            }
            if ("твоё".equals(r2.question)) {
                answer.add(new WheelShow.Answer(MAY, "Можно рубить", true, ""));
                answer.add(new WheelShow.Answer(CANNOT, "Не трогай", true, ""));
            }
            Wheel.inMine(player, borya, answer, Wheel.conduct(borya), wait);
            Wheel.household(borya, answer, Wheel.conduct(borya), wait);
            return;
        }
        if (r2 != null && "сундук".equals(r2.question)) {
            answer.add(new WheelShow.Answer(GIVING, "Отдай", true, ""));
            answer.add(new WheelShow.Answer(LET, "Пусть лежит", true, ""));
        }
        String refusal = borya.firewoodRefusal();
        String conduct = Wheel.conduct(borya);
        String cannot = !Wheel.early(borya, 0).isEmpty() ? Wheel.early(borya, 0) : (!conduct.isEmpty() ? conduct : (borya.mine().deeper(borya) ? DEEPER_IN_MINE : (borya.mine().locked() ? MINE_LOCKED : (borya.walled() != null ? "Боря замурован" : (borya.inFaint() ? "Боря в обмороке" : (borya.isSleeping() ? "Боря спит" : (borya.angry() && borya.angryRefusal() ? "Боря злится" : ("дождь".equals(refusal) ? "Идёт дождь" : ("устал".equals(refusal) ? "Боря устал" : wait)))))))));
        int tier = Axes.tierBy(borya);
        if (cannot.isEmpty() && tier >= 4) {
            int[] nArray;
            if (tier >= 5) {
                int[] nArray2 = new int[4];
                nArray2[0] = 16;
                nArray2[1] = 32;
                nArray2[2] = 64;
                nArray = nArray2;
                nArray2[3] = 128;
            } else {
                int[] nArray3 = new int[3];
                nArray3[0] = 16;
                nArray3[1] = 32;
                nArray = nArray3;
                nArray3[2] = 64;
            }
            for (int howMany : nArray) {
                answer.add(new WheelShow.Answer("дерево:" + howMany, String.valueOf(howMany), true, "", "Попросить…/Добудь дерева"));
            }
            answer.add(Wheel.food2(borya, conduct, wait));
            Wheel.inMine(player, borya, answer, conduct, wait);
            Wheel.household(borya, answer, conduct, wait);
            return;
        }
        answer.add(new WheelShow.Answer(TREE, "Добудь дерева", cannot.isEmpty(), cannot, ASKED));
        answer.add(Wheel.food2(borya, conduct, wait));
        Wheel.inMine(player, borya, answer, conduct, wait);
        Wheel.household(borya, answer, conduct, wait);
    }

    private static void household(BoryaEntity borya, List<WheelShow.Answer> answer, String conduct, String wait) {
        String occupied = !conduct.isEmpty()
            ? conduct
            : (borya.walled() != null
                ? "Боря замурован"
                : (borya.inFaint()
                    ? "Боря в обмороке"
                    : (borya.isSleeping()
                        ? "Боря спит"
                        : (borya.angry() && borya.angryRefusal() ? "Боря злится" : wait))));
        String cannotGardenBeds = !OpenSkills.garden() ? "Открой навык «Грядки»" : occupied;
        String cannotBeast = !OpenSkills.husbandry() ? "Открой навык «Звери»" : occupied;
        answer.add(new WheelShow.Answer(HELP_BED, "Поработай на грядках", cannotGardenBeds.isEmpty(), cannotGardenBeds, ASKED));
        answer.add(new WheelShow.Answer(HELP_BEAST, "Покорми зверей", cannotBeast.isEmpty(), cannotBeast, ASKED));
    }

    private static void inMine(ServerPlayerEntity player, BoryaEntity borya, List<WheelShow.Answer> answer, String conduct, String wait) {
        String cannot;
        if (!canOrderMine(player, borya) || !MineProgress.take("сам") || borya.ownMine().inTrip() || borya.ownMine().waitRain()) {
            return;
        }
        String string = cannot = !conduct.isEmpty() ? conduct : Wheel.inMineCannot(borya);
        if (cannot.isEmpty()) {
            cannot = borya.ownMine().waitRain() ? IN_MINE_AFTER_RAIN : wait;
        }
        for (OwnMine.Goal goal : OwnMine.Goal.values()) {
            String id = goal == OwnMine.Goal.ALL ? IN_MINE : goal == OwnMine.Goal.TOP ? "в_шахту_верх" : "в_шахту_алмазы";
            String reason = cannot.isEmpty() ? OwnMine.missing(borya, goal) : cannot;
            answer.add(new WheelShow.Answer(id, goal.label, reason.isEmpty(), reason, ASKED));
        }
    }

    public static boolean canOrderMine(PlayerEntity player, BoryaEntity borya) {
        if (!player.isAlive() || player.isSpectator() || player.getEntityWorld() != borya.getEntityWorld()) return false;
        return borya.home().home() == null || borya.home().home().whose() == null
            || player.getUuid().equals(borya.home().home().whose());
    }

    public static String inMineCannot(BoryaEntity borya) {
        String conduct = Wheel.conduct(borya);
        return !conduct.isEmpty() ? conduct : (borya.mine().locked() ? MINE_LOCKED : (borya.walled() != null ? "Боря замурован" : (borya.inFaint() ? "Боря в обмороке" : (borya.isSleeping() ? "Боря спит" : (borya.angry() ? "Боря злится" : (borya.ownMine().inTrip() ? "Боря и так уже это делает" : (!borya.existsPickaxe() ? "У Бори нет кирки" : (Tiredness.tired(borya) ? "Боря устал" : (borya.getHealth() <= borya.getMaxHealth() / 2.0f ? IN_MINE_WOUNDED : "")))))))));
    }

    private static boolean inMineBegan(ServerPlayerEntity player, BoryaEntity borya, OwnMine.Goal goal) {
        if (!canOrderMine(player, borya)) return false;
        ServerWorld world3 = player.getServerWorld();
        if (Wood.rain(world3, borya)) {
            borya.ownMine().afterRain(player.getUuid(), world3.getTime(), goal);
            borya.answer2(Lines.SELF_IN_MINE_AFTER_RAIN, (PlayerEntity)player);
            McFriend.LOGGER.info("Боря: колесо — «Сходи в шахту» в дождь: подожду и пойду сам, когда кончится");
            return true;
        }
        if (!OwnMine.provision(borya, goal)) return false;
        Wheel.inMineIWillGo(borya, player.getUuid(), world3.getTime(), goal);
        borya.answer2(Lines.SELF_IN_MINE_GO, (PlayerEntity)player);
        return true;
    }

    public static void inMineIWillGo(BoryaEntity borya, UUID whose, long now2, OwnMine.Goal goal) {
        double to;
        OwnMine sh;
        boolean behindMe = borya.switched("ходить за мной");
        if (behindMe) {
            borya.flip("ходить за мной", false);
        }
        if ((sh = borya.ownMine()).exists() && (to = Math.hypot((double)sh.entrance().getX() + 0.5 - borya.getX(), (double)sh.entrance().getZ() + 0.5 - borya.getZ())) > 200.0) {
            McFriend.LOGGER.info("Боря: своя шахта осталась далеко ({} бл, вход {}): выкопаю новую", ((int)to), sh.entrance().toShortString());
            sh.forgets();
        }
        int norm = OwnMine.norm(MineProgress.levelN(), MineProgress.LAST);
        sh.began2(whose, now2, norm, behindMe, goal);
        McFriend.LOGGER.info("Боря: колесо — «Сходи в шахту»: норма {} блоков руды, своя шахта {}", norm, (sh.exists() ? "есть" : "ещё не выкопана"));
    }

    private static WheelShow.Answer food2(BoryaEntity borya, String conduct, String wait) {
        String cannot = !Wheel.early(borya, 1).isEmpty() ? Wheel.early(borya, 1) : (!conduct.isEmpty() ? conduct : (borya.mine().deeper(borya) ? DEEPER_IN_MINE : (borya.mine().locked() ? MINE_LOCKED : (borya.walled() != null ? "Боря замурован" : (borya.inFaint() ? "Боря в обмороке" : (borya.isSleeping() ? "Боря спит" : (borya.angry() && borya.angryRefusal() ? "Боря злится" : ("дождь".equals(borya.foodRefusal()) ? "Идёт дождь" : ("устал".equals(borya.foodRefusal()) ? "Боря устал" : (borya.foundFood() != null ? "Боря и так уже это делает" : wait))))))))));
        return new WheelShow.Answer(FOOD, "Найди еды", cannot.isEmpty(), cannot, ASKED);
    }

    private static String conduct(BoryaEntity borya) {
        return borya.conduct() == BoryaEntity.SeeOff.ASKED || borya.mine().waitAnswer() ? CONDUCT_ANSWER : (borya.conduct() == BoryaEntity.SeeOff.CONDUCT ? "Сначала проводи Борю" : "");
    }

    static String early(BoryaEntity borya, int which) {
        ServerWorld world3;
        World world;
        if (ON_PREP_WALL && !firstMinuteOnPrepWall || !((world = borya.getEntityWorld()) instanceof ServerWorld) || (world3 = (ServerWorld)world).getTime() >= 3600L) {
            return "";
        }
        return Wheel.signature(world3.getSeed(), which);
    }

    public static String signature(long GRAIN, int which) {
        return REQUEST_WORD_EARLY[Math.floorMod(Long.hashCode(GRAIN) + which, REQUEST_WORD_EARLY.length)];
    }

    private static boolean firewoodBegan(ServerPlayerEntity player, BoryaEntity borya, int choice) {
        Request newName;
        boolean oldInChest;
        if (borya.walled() != null) {
            return true;
        }
        Request r2 = borya.firewood();
        if (r2 != null && r2.go2() && !r2.oneself) {
            r2.alreadySay = true;
            borya.answer2(r2.help ? Lines.FIREWOOD_ALREADY_HELP : Lines.FIREWOOD_ALREADY, (PlayerEntity)player);
            return true;
        }
        if (Foe.nearbyDangerous(borya)) {
            borya.answer2(Lines.FIGHT_DANGEROUS, (PlayerEntity)player, Foe.toneRefusal(borya));
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а рядом злой: сейчас опасно");
            return true;
        }
        if (borya.angry()) {
            borya.angryRefusal(borya.hurtTo());
            borya.grumbling2(borya.angryBehindWall() ? Lines.WALLED_FIREWOOD_ANGRY : (borya.angryBehindMines() ? Lines.MINES_FIREWOOD_ANGRY : (borya.angryBehindFurnace() ? Lines.FURNACE_FIREWOOD_ANGRY : (borya.angryBehindWater() ? Lines.WATER_FIREWOOD_ANGRY : Lines.FIREWOOD_ANGRY))), Set.of(), (PlayerEntity)player);
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а он злится: не пойду");
            return true;
        }
        if (Tiredness.tired(borya)) {
            borya.answer2(Lines.FIREWOOD_WITHOUT_STRENGTH, (PlayerEntity)player);
            borya.firewoodRefusal("устал");
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а сил нет: пока не отдохнёт, кнопка серая");
            return true;
        }
        ServerWorld world3 = player.getServerWorld();
        if (Wood.rain(world3, borya)) {
            borya.answer2(Lines.FIREWOOD_RAIN, (PlayerEntity)player);
            borya.firewoodRefusal("дождь");
            McFriend.LOGGER.info("Боря: колесо — «Добудь дерева», а на улице дождь: до конца дождя кнопка серая");
            return true;
        }
        boolean bl = oldInChest = r2 != null && r2.step2 == Request.Step.REPORT && r2.inChest > 0;
        if (r2 != null && r2.oneself) {
            newName = r2;
            Wood.oneselfIntoYours(borya, r2, player, choice);
        } else {
            newName = new Request(player.getUuid(), player.getBlockPos());
            newName.choice = choice;
        }
        newName.behindMe = borya.switched("ходить за мной");
        if (newName.behindMe) {
            borya.flip("ходить за мной", false);
        }
        borya.firewood(newName);
        if (oldInChest) {
            borya.answer2(Lines.FIREWOOD_STILL_A_IN_CHEST, (PlayerEntity)player);
        } else if (!(Wood.willAskedAxe(borya) || !world3.isDay() && borya.answer2(Lines.FIREWOOD_NIGHTS, (PlayerEntity)player))) {
            borya.answer2(Lines.FIREWOOD_GO, (PlayerEntity)player);
        }
        McFriend.LOGGER.info("Боря: колесо — «Добудь дерева»{}", choice > 0 ? " (" + choice + ")" : "");
        return true;
    }

    private static boolean foodBegan(ServerPlayerEntity player, BoryaEntity borya) {
        if (borya.walled() != null) {
            return true;
        }
        if (borya.angry()) {
            borya.angryRefusal(borya.hurtTo());
            borya.grumbling2(borya.angryBehindWall() ? Lines.FOUND_ANGRY_WALL : (borya.angryBehindMines() ? Lines.FOUND_ANGRY_MINES : (borya.angryBehindFurnace() ? Lines.FOUND_ANGRY_FURNACE : (borya.angryBehindWater() ? Lines.FOUND_ANGRY_WATER : Lines.FOUND_ANGRY_HIT))), Set.of(), (PlayerEntity)player);
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а он злится: не пойду");
            return true;
        }
        ServerWorld world3 = player.getServerWorld();
        if (Wood.rain(world3, borya)) {
            borya.answer2(Lines.FOUND_RAIN, (PlayerEntity)player, Set.of("охота"));
            borya.foodRefusal("дождь");
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а на улице дождь: не пойду, до конца дождя кнопка серая");
            return true;
        }
        if (Tiredness.tired(borya)) {
            borya.answer2(Lines.FOUND_TIRED, (PlayerEntity)player, Set.of("охота"));
            borya.foodRefusal("устал");
            McFriend.LOGGER.info("Боря: колесо — «Найди еды», а сил нет: пока не отдохнёт, кнопка серая");
            return true;
        }
        boolean behindMe = borya.switched("ходить за мной");
        if (behindMe) {
            borya.flip("ходить за мной", false);
        }
        borya.foundFood(player.getUuid(), world3.getTime(), behindMe);
        borya.answer2(Lines.FOUND_GO, (PlayerEntity)player, Set.of("охота"));
        McFriend.LOGGER.info("Боря: колесо — «Найди еды»");
        return true;
    }

    public static void opens2(ServerPlayerEntity player, WheelAsk requestWord) {
        BoryaEntity borya = selectForWindow(player);
        if (borya == null) {
            player.sendMessage((Text)new LiteralText(PlayerLanguage.tr(player, "Бори рядом нет")), true);
            return;
        }
        BlockPos bed = Wheel.bed(player, requestWord.look());
        Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)new WheelShow(borya.getName().getString(), Wheel.answer(player, borya, bed), bed == null ? Long.MIN_VALUE : bed.asLong()));
    }

    public static boolean choice(ServerPlayerEntity player, WheelPick choice) {
        return choice(player, choice, nearest2(player));
    }

    private static boolean choice(ServerPlayerEntity player, WheelPick choice, BoryaEntity borya) {
        if (borya == null) {
            return false;
        }
        BlockPos bed = choice.bed() == Long.MIN_VALUE ? null : Wheel.bed(player, choice.bed());
        WheelShow.Answer answer = Wheel.answer(player, borya, bed).stream().filter(o -> o.id().equals(choice.id())).findFirst().orElse(null);
        if (answer == null || !answer.may()) {
            McFriend.LOGGER.info("Боря: колесо — «{}» уже нельзя", choice.id());
            return false;
        }
        switch (answer.id()) {
            case "иди": {
                if (borya.mine().cannotBehindByYou() && !OpenSkills.mine()) {
                    borya.said().forgets(Lines.MINE_NOT_USEFUL);
                    borya.grumbling2(Lines.MINE_NOT_USEFUL, Set.of(), (PlayerEntity)player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной», а ты в шахте и навыка шахты нет: не полезу");
                    return true;
                }
                if (borya.angry()) {
                    borya.angryRefusal(borya.hurtTo());
                    Identifier ANGRY = borya.angryBehindWall() ? Lines.WALLED_ANGRY : (borya.angryBehindMines() ? Lines.MINES_ANGRY : (borya.angryBehindFurnace() ? Lines.FURNACE_ANGRY : (borya.angryBehindWater() ? Lines.WATER_ANGRY : Lines.ANGRY)));
                    borya.said().forgets(ANGRY);
                    borya.grumbling2(ANGRY, Set.of(), (PlayerEntity)player);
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
                    if (!player.getUuid().equals(trip.whose)) return false;
                    trip.behindMe = true;
                    if (trip.throwName.isEmpty()) {
                        trip.throwName = "за мной";
                    }
                    borya.answer2(Lines.GO_BEHIND_BY_YOU, (PlayerEntity)player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди похода в шахту: поднимусь, отдам, что накопал, и пойду ({} из {})", trip.all2(), trip.norm);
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
                    borya.answer2(Lines.GO_BEHIND_BY_YOU, (PlayerEntity)player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди дров: отдам, что успел, и пойду ({}/{})", r2.chopped, r2.howMany);
                    return true;
                }
                if (borya.foundFood() != null) {
                    borya.foundFoodCalledOver2();
                    borya.mine().calledOver(borya);
                    borya.answer2(Lines.GO_BEHIND_BY_YOU, (PlayerEntity)player);
                    McFriend.LOGGER.info("Боря: колесо — «Иди за мной» посреди «Найди еды»: отдам, что добыл, и пойду");
                    return true;
                }
                borya.cancelGuideHome();
                borya.otherWorld().follow(borya, player.getUuid());
                borya.mine().calledOver(borya);
                Remark.say2(borya, borya.bed().carry2() ? Lines.CARRY_A_YOU_CALLED : Lines.GO_BEHIND_BY_YOU, null);
                break;
            }
            case "вести_домой": {
                borya.flip("ходить за мной", false);
                borya.stockBlock().release();
                borya.leadHome(player);
                break;
            }
            case "хватит_вести": {
                borya.cancelGuideHome();
                break;
            }
            case "домой": {
                borya.cancelGuideHome();
                borya.flip("ходить за мной", false);
                borya.stockBlock().release();
                borya.home2();
                if (borya.angry()) {
                    borya.said().forgets(Lines.HOME_ANGRY);
                    borya.grumbling2(Lines.HOME_ANGRY, Set.of(), (PlayerEntity)player);
                } else if (Tiredness.rested(borya)) {
                    borya.answer2(Lines.HOME_WITHOUT_STRENGTH, (PlayerEntity)player);
                } else {
                    borya.answer2(Lines.HOME_GO, (PlayerEntity)player);
                }
                McFriend.LOGGER.info("Боря: колесо — «Иди домой»");
                break;
            }
            case "не_ходи": {
                borya.cancelGuideHome();
                borya.flip("ходить за мной", false);
                borya.stockBlock().release();
                break;
            }
            case "кровать": {
                boolean newName = !bed.equals(borya.bed().where());
                borya.bed().assigned2(borya, bed);
                if (!newName) break;
                Remark.say2(borya, Lines.NEW_BED, null, Set.of("колесом"));
                break;
            }
            case "friendship_apology":
                return net.donila.friend.skills.FriendshipMind.apologize(borya, player);
            case "воскресить": {
                return borya.revive(player);
            }
            case "разбудить": {
                Sleep.wokeHim(borya, (PlayerEntity)player);
                break;
            }
            case "провожу": 
            case "не_провожу": {
                borya.answerConduct(answer.id());
                break;
            }
            case "шахта_пошли": {
                borya.mine().answer(borya, true);
                break;
            }
            case "шахта_нет": {
                borya.mine().answer(borya, false);
                break;
            }
            case "отдай_руду": {
                OreForYou.pressed(borya, (PlayerEntity)player);
                break;
            }
            case HELP_BED: {
                borya.askedBed(1200);
                McFriend.LOGGER.info("Боря: колесо — «Поработай на грядках»");
                return true;
            }
            case HELP_BEAST: {
                borya.askedBeast(1200);
                McFriend.LOGGER.info("Боря: колесо — «Покорми зверей»");
                return true;
            }
            case "шахта_закончить":
                return player.isAlive() && !player.isSpectator() && borya.ownMine().finish(player.getUuid());
            case "в_шахту_верх":
                return Wheel.inMineBegan(player, borya, OwnMine.Goal.TOP);
            case "в_шахту_алмазы":
                return Wheel.inMineBegan(player, borya, OwnMine.Goal.DIAMOND);
            case "в_шахту": {
                return Wheel.inMineBegan(player, borya, OwnMine.Goal.ALL);
            }
            case "дерево": {
                return Wheel.firewoodBegan(player, borya, 0);
            }
            case "еды": {
                return Wheel.foodBegan(player, borya);
            }
            case "дрова_хватит": {
                borya.firewood().throwName = "хватит";
                break;
            }
            case "дрова_не_надо": {
                borya.firewood().throwName = "не надо";
                borya.helpNotMust(Chops.series2(player.getUuid()));
                break;
            }
            case "снаряжение_пока": {
                borya.gear().forNowSo(borya, (PlayerEntity)player);
                break;
            }
            case "еда_нет": {
                borya.hunger().answerNo((PlayerEntity)player);
                break;
            }
            case "верстак_покажу": {
                borya.stockTree().answer2("покажу");
                break;
            }
            case "верстак_где_хочешь": {
                borya.stockTree().answer2("где хочешь");
                break;
            }
            case "это_тебе": {
                borya.throwName2().thisYouDat((PlayerEntity)player, borya);
                break;
            }
            case "дрова_руками": {
                borya.firewood().answer = "руками";
                break;
            }
            case "дрова_можно": {
                borya.firewood().answer = "можно";
                break;
            }
            case "дрова_нельзя": {
                borya.firewood().answer = "нельзя";
                break;
            }
            case "дрова_отдай": {
                borya.firewood().answer = "отдай";
                break;
            }
            case "дрова_пусть": {
                borya.firewood().answer = "пусть";
                break;
            }
            default: {
                if (answer.id().startsWith("дерево:")) {
                    return Wheel.firewoodBegan(player, borya, Integer.parseInt(answer.id().substring(TREE.length() + 1)));
                }
                return false;
            }
        }
        McFriend.LOGGER.info("Боря: колесо — «{}»", answer.text());
        return true;
    }

    static {
        ON_PREP_WALL = System.getProperty("fabric-api.gametest") != null;
    }
}

