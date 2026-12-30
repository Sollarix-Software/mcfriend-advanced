package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** Leads a player to their base, retraces crumbs and digs a walkable exit if needed.
 * P is a block position, V an exact position, W a server world, U a player and D a direction. */
public abstract class HomeEscort<P, V, W, U, D> implements Task {
    public static final int RANK = 14;
    private static final double ARRIVAL_DISTANCE = 8.0;
    private static final double ARRIVAL_HEIGHT = 8.0;
    private static final double WAIT_ABOVE = 10.5;
    private static final double WAIT_BELOW = 7.5;
    private static final double CAUGHT_UP_ABOVE = 6.5;
    private static final double CAUGHT_UP_BELOW = 5.0;
    private static final double LOST_DISTANCE = 48.0;
    private static final int LOST_TICKS = 200;
    // Вернулся к делу (убегал от злого, дрался), а игрок остался дальше этого — Боря сам идёт к нему
    private static final double RETURN_DISTANCE = 24.0;
    private static final int STUCK_TICKS = 80;
    private static final int CALL_INTERVAL = 180;
    // Лестница наверх: на одну ступень (копать + подложить пол + шагнуть) и отдельно на сам шаг
    private static final int STAIR_STEP_TICKS = 600;
    private static final int STAIR_WALK_TICKS = 80;
    // Запасной путь — ходок сам ищет выход наверх; столько тиков без сдвига на 2 бл — и бросаем
    private static final int WALKER_UP_TICKS = 600;
    private static final int WALKER_UP_TRIES = 3;
    // Настоящая земля бывает выше высоты рельефа по генератору (почва, дюны); выше этого запаса лестницу не тянем
    private static final int GROUND_ABOVE_TERRAIN = 4;

    private static final String[] START_ABOVE = new String[]{
        "Пошли, я знаю дорогу к дому! Держись за мной.",
        "За мной, выведу нас домой!",
        "Погнали домой, я поведу."
    };
    private static final String[] START_BELOW = new String[]{
        "Так, надо выбраться наверх, а там к дому. Иди за мной!",
        "Держись рядом, сейчас выведу нас из пещеры домой.",
        "Пошли наверх, я попробую вывести нас домой!"
    };
    private static final String[] CALLING = new String[]{
        "Эй, не отставай! Я тут.",
        "Подожду тебя, давай сюда!",
        "Не теряйся, иди за мной!",
        "Я тут, идём дальше!"
    };
    private static final String[] STARTED_DIGGING = new String[]{
        "Тут тупик… Сейчас прокопаю нам выход наверх, держись за мной!",
        "Прохода нет, но кирка есть — прокопаю нам лестницу наверх!",
        "Закопались знатно… Ладно, сейчас пробью нам выход наверх!"
    };
    private static final String[] GOT_OUT = new String[]{
        "Фух, выбрались наверх! Теперь идём к дому.",
        "Вот и небо! Пошли дальше к дому.",
        "Выбрались! Дальше уже просто — к дому."
    };
    private static final String[] RETURNING = new String[]{
        "Ой, далеко я от тебя убежал… Иду обратно!",
        "Погоди, сейчас вернусь за тобой!",
        "Я тебя не бросил! Иду к тебе, дальше вместе."
    };
    private static final String[] ARRIVED = new String[]{
        "Пришли! Вот и дом.",
        "Довёл! Дома всё-таки лучше.",
        "Всё, мы дома!"
    };

    private int trip = -1;
    private boolean wait2;
    private boolean diggingExit;
    private boolean wasUnderground;
    private int stationaryTicks;
    private int distantTicks;
    private int progressTicks;
    private int calledAt = -1000;
    private V progressPoint;
    private P currentCrumb;
    private final Set<P> passedCrumbs = new HashSet<>();
    // Прямая лестница наверх, по которой пройдёт и игрок: ступень на 1 бл выше и на 1 бл вбок
    private D stairSide;
    private P stairFrom;
    private P stairStep;
    private int stairSteps;
    private int stairTicks;
    private int stairWalkTicks;
    private final Set<D> stairBanned = new HashSet<>();
    // Колонки (x, z), где он копал выход: их земля открыта им самим, по ним уровень земли не судим
    private final Set<P> dugColumns = new HashSet<>();
    private boolean walkerUp;
    private int walkerUpTries;
    // Идёт назад к игроку, от которого сам убежал; returnTicks — сколько тиков не подходит к нему ближе
    private boolean returning;
    private P returnTarget;
    private double returnClosest;
    private int returnTicks;

    @Override
    public String name() {
        return "ведёт домой";
    }

    @Override
    public String doing() {
        if (this.returning) {
            return "возвращается к тебе";
        } else if (this.wait2) {
            return "ждёт тебя по пути домой";
        } else if (this.diggingExit) {
            return "прокапывает выход наверх";
        } else {
            return this.wasUnderground ? "ищет выход наверх" : "ведёт тебя домой";
        }
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.guidingHome()
            && !who.isSleeping()
            && !who.inFaint()
            && !who.perished()
            && !who.ordered();
    }

    @Override
    public void begin(BoryaEntity who) {
        // Новый приказ — с нуля. После перерыва (бой, «застрял — выбирается») выход копаем дальше:
        // иначе небо над своей же ямой сошло бы за выход, и Боря ушёл бы к дому без игрока
        boolean fresh = who.firstTimeGuidingHome();
        this.trip = -1;
        this.wait2 = false;
        this.diggingExit = !fresh && this.diggingExit;
        this.stationaryTicks = 0;
        this.distantTicks = 0;
        this.progressTicks = 0;
        this.calledAt = age(who) - 80;
        this.progressPoint = position(who);
        this.currentCrumb = null;
        this.passedCrumbs.clear();
        this.resetStairs();
        this.walkerUpTries = 0;
        this.wasUnderground = this.underGround(server(who), who);
        this.diggingExit = this.diggingExit && this.wasUnderground;
        this.returning = false;
        this.returnTarget = null;

        W world3 = server(who);
        U player = world3 == null ? null : this.player(who, world3);
        if (player != null) {
            look(who, player);
        }

        if (fresh) {
            String[] remarks = this.wasUnderground ? START_BELOW : START_ABOVE;
            who.bubble().say2(remarks[who.getRandom().nextInt(remarks.length)]);
        }

        // После перерыва (убегал от злого, дрался) игрок мог остаться далеко позади. Отстал тут не игрок, а сам Боря:
        // он идёт назад к игроку, а не ждёт на месте, пока приказ не отменится как «игрок отстал»
        if (!fresh && player != null && distance(who, player) > RETURN_DISTANCE) {
            this.returning = true;
            this.returnClosest = distance(who, player);
            this.returnTicks = 0;
            McFriend.LOGGER.info("Боря: ведёт домой — игрок остался в {} бл позади, иду к нему", (int)this.returnClosest);
            who.bubble().say2(RETURNING[who.getRandom().nextInt(RETURNING.length)]);
            this.goBack(who, player);
            return;
        }

        this.moveAround(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        W world3 = server(who);
        if (world3 == null) {
            return;
        }

        HomeMemory.Home home = homeTarget(who);
        if (home == null) {
            who.bubble().say2("Ой, а я не помню, где наш дом… Покажи мне его сначала.");
            who.cancelGuideHome();
            return;
        }

        U player = this.player(who, world3);
        if (player == null || !canGuide(who, player, home)) {
            who.cancelGuideHome();
            return;
        }

        // Проверка прихода домой
        double homeDistanceXZ = Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
        double homeDistanceY = Math.abs(who.getY() - home.lower());
        if (homeDistanceXZ <= ARRIVAL_DISTANCE && homeDistanceY <= ARRIVAL_HEIGHT && distance(who, player) <= 18.0) {
            who.stop();
            look(who, player);
            who.bubble().say2(ARRIVED[who.getRandom().nextInt(ARRIVED.length)]);
            McFriend.LOGGER.info("Боря: довёл игрока до дома ({}, {})", (int)home.x(), (int)home.z());
            who.cancelGuideHome();
            return;
        }

        double distanceToPlayer = distance(who, player);
        if (this.returning && this.walksBack(who, player, distanceToPlayer)) {
            return;
        }

        if (distanceToPlayer > LOST_DISTANCE) {
            if (++this.distantTicks >= LOST_TICKS) {
                who.bubble().say2("Ты где-то далеко отстал… Позовёшь, когда будешь готов.");
                McFriend.LOGGER.info("Боря: отменил «Выведи нас домой» — игрок отстал дальше {} бл", (int)LOST_DISTANCE);
                who.cancelGuideHome();
                return;
            }
        } else {
            this.distantTicks = 0;
        }

        boolean underGround = this.underGround(world3, who);

        // Если были под землёй и выбрались на поверхность!
        if (this.wasUnderground && !underGround) {
            this.wasUnderground = false;
            boolean wasDigging = this.diggingExit;
            this.diggingExit = false;
            this.resetStairs();
            this.currentCrumb = null;
            this.stationaryTicks = 0;
            this.progressTicks = 0;
            this.progressPoint = position(who);
            if (wasDigging) {
                who.bubble().say2(GOT_OUT[who.getRandom().nextInt(GOT_OUT.length)]);
            }
            if (!this.wait2) {
                this.moveAround(who);
            }
        } else if (underGround) {
            this.wasUnderground = true;
        }

        // Ждать игрока, если он отстал
        double waitThreshold = (underGround || this.diggingExit) ? WAIT_BELOW : WAIT_ABOVE;
        double catchUpThreshold = (underGround || this.diggingExit) ? CAUGHT_UP_BELOW : CAUGHT_UP_ABOVE;

        if (!this.wait2 && distanceToPlayer > waitThreshold) {
            this.wait2 = true;
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            look(who, player);
            if (age(who) - this.calledAt >= CALL_INTERVAL && !who.bubble().say()) {
                this.calledAt = age(who);
                who.bubble().say2(CALLING[who.getRandom().nextInt(CALLING.length)]);
            }
            return;
        }

        if (this.wait2) {
            look(who, player);
            if (distanceToPlayer <= catchUpThreshold) {
                this.wait2 = false;
                this.stationaryTicks = 0;
                this.progressTicks = 0;
                this.progressPoint = position(who);
                this.moveAround(who);
            } else if (age(who) - this.calledAt >= CALL_INTERVAL * 2 && !who.bubble().say()) {
                this.calledAt = age(who);
                who.bubble().say2(CALLING[who.getRandom().nextInt(CALLING.length)]);
            }
            return;
        }

        // Дошли до текущей крошки — отмечаем пройденной и берём следующую
        if (this.currentCrumb != null && squared(feet(who), this.currentCrumb) <= 9.0) {
            this.passedCrumbs.add(this.currentCrumb);
            this.currentCrumb = null;
            this.stationaryTicks = 0;
            this.progressTicks = 0;
            this.progressPoint = position(who);
            this.moveAround(who);
            return;
        }

        // Отслеживаем прогресс движения
        if (this.progressPoint == null || progressSquared(who, this.progressPoint) >= 4.0) {
            this.progressPoint = position(who);
            this.progressTicks = 0;
        } else {
            this.progressTicks++;
        }

        boolean go2 = who.trip() == this.trip && who.goalsMove() != null;
        if (go2) {
            this.stationaryTicks = 0;
        } else {
            this.stationaryTicks++;
        }

        // Под землёй без копания: если застряли или нет пути — пробуем копать выход наверх!
        if (underGround && !this.diggingExit && (this.stationaryTicks >= 35 || this.progressTicks >= STUCK_TICKS)) {
            if (this.currentCrumb != null) {
                this.passedCrumbs.add(this.currentCrumb);
                this.currentCrumb = null;
            }

            if (Pickaxe.can() && who.existsPickaxe()) {
                this.diggingExit = true;
                this.dugColumns.clear();
                this.resetStairs();
                this.stationaryTicks = 0;
                this.progressTicks = 0;
                this.progressPoint = position(who);
                who.bubble().say2(STARTED_DIGGING[who.getRandom().nextInt(STARTED_DIGGING.length)]);
                McFriend.LOGGER.info("Боря: ведёт домой — под землёй тупик, начинаю копать выход наверх из {}", describe(feet(who)));
                this.moveAround(who);
            } else {
                who.stop();
                look(who, player);
                if (!Pickaxe.can()) {
                    who.bubble().say2("Тут не пройти, а копать выход я ещё не умею… Прокачай мне навык кирки, тогда смогу пробить дорогу наверх.");
                } else {
                    who.bubble().say2("Дальше тупик, а кирки у меня нет… Дай мне кирку — тогда прокопаю нам выход наверх!");
                }
                McFriend.LOGGER.info(
                    "Боря: ведёт домой — под землёй тупик, а копать нельзя (умеет={}, кирка={})",
                    Pickaxe.can(),
                    who.existsPickaxe()
                );
                who.cancelGuideHome();
            }
            return;
        }

        // Если копали выход, но кирка сломалась/пропала
        if (this.diggingExit && (!Pickaxe.can() || !who.existsPickaxe())) {
            this.diggingExit = false;
            who.stop();
            look(who, player);
            who.bubble().say2("Ой, кирка кончилась… Дальше прокопаться не смогу, дай другую кирку!");
            who.cancelGuideHome();
            return;
        }

        // Копаем выход наверх сами, лестницей: ходок тут только шагает на готовую ступень.
        // Его перепланировка ниже не годится — пока у ходка есть цель, stationaryTicks не растёт.
        if (this.diggingExit) {
            this.digExit(who, world3, player);
            return;
        }

        // Перепланировка, если остановился
        if (this.stationaryTicks >= 40) {
            this.stationaryTicks = 0;
            this.moveAround(who);
        }
    }

    private void moveAround(BoryaEntity who) {
        W world3 = server(who);
        if (world3 == null) {
            return;
        }

        HomeMemory.Home home = homeTarget(who);
        if (home == null) {
            return;
        }

        boolean underGround = this.underGround(world3, who);
        if (underGround) {
            if (this.diggingExit) {
                // Лестницу копает digExit() каждый тик; после ожидания игрока продолжаем ту же ступень
                this.stairTicks = 0;
                this.stairWalkTicks = 0;
                if (this.walkerUp) {
                    this.sendWalkerUp(who);
                }
                return;
            }

            // Сначала пробуем идти по крошкам вверх без копания
            P crumbs = this.chooseUpperCrumb(who);
            if (crumbs != null) {
                this.currentCrumb = crumbs;
                who.onFoot(true);
                who.hurry(false);
                who.swimming(true);
                who.building3(true);
                send(who, crumbs);
                this.trip = who.trip();
                return;
            }

            // Иначе идём к дому пешком (WalkerEntity сам поищет открытый выход наверх через Surface)
            who.onFoot(true);
            who.hurry(false);
            who.swimming(true);
            who.building3(true);
            send(who, homePoint(world3, home));
            this.trip = who.trip();
            return;
        }

        // На поверхности ведём прямо к дому
        who.onFoot(false);
        who.hurry(true);
        who.swimming(true);
        who.building3(true);
        send(who, homePoint(world3, home));
        this.trip = who.trip();
    }

    // Идёт назад к игроку. true — этот тик занят возвращением; false — дальше как обычно (ждать, звать, отменить)
    private boolean walksBack(BoryaEntity who, U player, double distanceToPlayer) {
        if (distanceToPlayer <= CAUGHT_UP_ABOVE) {
            McFriend.LOGGER.info("Боря: ведёт домой — вернулся к игроку, ведём дальше");
            this.returning = false;
            this.returnTarget = null;
            this.wait2 = false;
            this.distantTicks = 0;
            this.stationaryTicks = 0;
            this.progressTicks = 0;
            this.progressPoint = position(who);
            this.moveAround(who);
            return true;
        }

        if (distanceToPlayer < this.returnClosest - 1.0) {
            this.returnClosest = distanceToPlayer;
            this.returnTicks = 0;
        } else if (++this.returnTicks >= LOST_TICKS) {
            McFriend.LOGGER.info("Боря: ведёт домой — к игроку не подойти ближе {} бл, жду его", (int)this.returnClosest);
            this.returning = false;
            this.returnTarget = null;
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            return false;
        }

        // Дорогу заново — раз в секунду, если ходок встал, или сразу, если игрок отошёл от прежней цели
        boolean walking = who.trip() == this.trip && who.goalsMove() != null;
        if (walking ? squared(this.returnTarget, playerFeet(player)) > 16.0 : age(who) % 20 == 0) {
            this.goBack(who, player);
        }
        return true;
    }

    private void goBack(BoryaEntity who, U player) {
        boolean underGround = this.underGround(server(who), who);
        who.onFoot(underGround);
        who.hurry(true);
        who.swimming(true);
        who.building3(true);
        this.returnTarget = playerFeet(player);
        send(who, this.returnTarget);
        this.trip = who.trip();
    }

    // Небо над головой — ещё не выход: из ямы глубже одной ступени под землёй (верх своей же лестницы,
    // колодец 1x1) игрок без своих блоков не вылезет. Поэтому прокопанную лестницу ведём до уровня земли.
    private boolean underGround(W world3, BoryaEntity who) {
        P feet = feet(who);
        if (!openSky(who, feet)) {
            return true;
        }
        if (!this.diggingExit || world3 == null) {
            return false;
        }

        // Уровень земли — по генератору, а если настоящая земля вокруг выше (почва, дюны) — по ней, но не выше запаса:
        // стройка игрока или ствол дерева рядом не должны тянуть лестницу без конца
        int terrain = terrain(world3, feet);
        int ground = Math.min(Math.max(terrain, this.groundAround(world3, feet)), terrain + GROUND_ABOVE_TERRAIN);
        return ground - height(feet) > 1;
    }

    // Где стоять на соседних колонках: самая низкая из тех, что он не копал (своя лестница позади открыта небу)
    private int groundAround(W world3, P feet) {
        int lowest = Integer.MAX_VALUE;
        for (D side : horizontal()) {
            P next = adjacent(feet, side);
            if (!this.dugColumns.contains(column(next))) {
                lowest = Math.min(lowest, surface(world3, next));
            }
        }
        return lowest == Integer.MAX_VALUE ? Integer.MIN_VALUE : lowest;
    }

    // Выход наверх для игрока: прямая лестница в камне, ступень на 1 бл выше и на 1 бл вбок.
    // Столб из блоков (choiceUp ходка) игроку без своих блоков не пройти, а поиск ходка
    // на десятки блоков вверх считается долго — поэтому копаем сами, по одной ступени.
    private void digExit(BoryaEntity who, W world3, U player) {
        if (this.walkerUp) {
            this.watchWalkerUp(who);
            return;
        }

        if (this.stairStep == null) {
            // Следующую ступень выбираем только стоя на земле: в прыжке клетка под ногами не та
            if (!grounded(who) || who.inJump()) {
                return;
            }

            String why = this.chooseStair(who, world3);
            if (why != null) {
                this.toWalkerUp(who, player, "лестницу наверх из " + describe(feet(who)) + " не прокопать: " + why);
                return;
            }
        }

        P track = this.stairStep;
        if (grounded(who) && feet(who).equals(track)) {
            this.stairSteps++;
            this.stairBanned.clear();
            this.stairStep = null;
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            return;
        }

        if (++this.stairTicks > STAIR_STEP_TICKS) {
            this.stairFailed(who, "не готова за " + STAIR_STEP_TICKS / 20 + " с");
            return;
        }

        for (P cell : stairCells(this.stairFrom, track)) {
            Cell state = inspect(who, world3, cell, false);
            if (state.problem != null) {
                this.stairFailed(who, state.problem + describe(cell));
                return;
            }

            if (state == Cell.DIG) {
                this.standStill(who);
                this.dugColumns.add(column(cell));
                dig(who, world3, cell);
                return;
            }
        }

        // Песок или гравий сверху ещё сыплется в ступень: ждём, пока ляжет, и докапываем — иначе засыплет на шаге
        if (falling(world3, track)) {
            this.standStill(who);
            return;
        }

        P floor2 = below(track);
        Floor floor = floor(world3, floor2);
        // A solid step can become waterlogged after planning and still support the walker.
        if (floor != Floor.SOLID && floor != Floor.WATERLOGGED) {
            if (floor != Floor.EMPTY) {
                this.stairFailed(who, "под ступенью не пол");
                return;
            }

            this.standStill(who);
            if (intersects(who, floor2)) {
                // Step clear of the block that will support the next stair.
                center(who, this.stairFrom);
                return;
            }

            if (!place(who, world3, floor2)) {
                this.stairFailed(who, "под ступень нечего подложить");
            }
            return;
        }

        // Ступень готова — шагаем на неё. Цель держим до прихода, заново не пересчитываем
        if (this.trip < 0 || who.trip() != this.trip || who.goalsMove() == null) {
            who.onFoot(true);
            who.hurry(false);
            who.swimming(true);
            who.building3(true);
            sendExact(who, track);
            this.trip = who.trip();
        }

        if (++this.stairWalkTicks > STAIR_WALK_TICKS) {
            this.stairFailed(who, "не шагнул на неё за " + STAIR_WALK_TICKS / 20 + " с");
        }
    }

    private String chooseStair(BoryaEntity who, W world3) {
        P there = feet(who);
        if (!there.equals(this.stairFrom)) {
            this.stairBanned.clear();
        }

        if (this.stairSide == null) {
            HomeMemory.Home home = homeTarget(who);
            if (home != null) {
                double dx = home.x() - who.getX();
                double dz = home.z() - who.getZ();
                this.stairSide = towardHome(dx, dz);
            } else {
                this.stairSide = facing(who);
            }
        }

        // Назад не поворачиваем: там своя же лестница, её пол стал бы чужим потолком
        List<D> orderly = directions(this.stairSide, this.stairSteps == 0);

        String why = "все стороны уже пробовал";
        for (D side : orderly) {
            if (this.stairBanned.contains(side)) {
                continue;
            }

            P track = step(there, side);
            String blocked = stairBlocked(who, world3, there, track);
            if (blocked == null) {
                if (this.stairFrom == null || side != this.stairSide) {
                    McFriend.LOGGER.info(
                        "Боря: ведёт домой — копаю прямую лестницу наверх от {} на {}, ступеней уже {}",
                        describe(there),
                        directionName(side),
                        this.stairSteps
                    );
                }
                this.stairSide = side;
                this.stairFrom = there;
                this.stairStep = track;
                this.stairTicks = 0;
                this.stairWalkTicks = 0;
                return null;
            }
            why = directionName(side) + ": " + blocked;
        }

        return why;
    }

    private String stairBlocked(BoryaEntity who, W world3, P from, P track) {
        if (tooHot(world3, track)) return "лава ближе трёх клеток";
        for (P cell : stairCells(from, track)) {
            Cell state = inspect(who, world3, cell, true);
            if (state.problem != null) return state.problem + describe(cell);
        }

        P floor2 = below(track);
        Floor floor = floor(world3, floor2);
        if (floor == Floor.WET || floor == Floor.WATERLOGGED) return "под ступенью вода или лава";
        if (floor != Floor.SOLID) {
            if (floor != Floor.EMPTY) return "под ступенью не пол";
            if (empty(world3, below(floor2))) {
                return "под ступенью проход, не закладываю";
            }
            if (Burrow.block(who) <= 0) {
                return "под ступень нечего подложить";
            }
        }

        return null;
    }

    private void stairFailed(BoryaEntity who, String why) {
        McFriend.LOGGER.info(
            "Боря: ведёт домой — ступень {} с {} не вышла: {}",
            describe(this.stairStep),
            describe(this.stairFrom),
            why
        );
        this.standStill(who);
        this.stairBanned.add(this.stairSide);
        this.stairStep = null;
        this.stairTicks = 0;
        this.stairWalkTicks = 0;
    }

    private void standStill(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
    }

    // Запасной путь: лестницу не прокопать — пусть ходок сам ищет выход наверх (столбом или как найдёт)
    private void toWalkerUp(BoryaEntity who, U player, String why) {
        this.standStill(who);
        if (++this.walkerUpTries > WALKER_UP_TRIES) {
            McFriend.LOGGER.info("Боря: отменил «Выведи нас домой» — {}, и ходок уже {} раз не вывел", why, WALKER_UP_TRIES);
            look(who, player);
            who.bubble().say2("Не выходит прокопать нам отсюда выход… Попробуй сам, а я за тобой.");
            who.cancelGuideHome();
            return;
        }

        McFriend.LOGGER.info("Боря: ведёт домой — {}; пусть ходок сам ищет выход наверх (попытка {})", why, this.walkerUpTries);
        this.walkerUp = true;
        this.progressTicks = 0;
        this.progressPoint = position(who);
        this.sendWalkerUp(who);
    }

    private void sendWalkerUp(BoryaEntity who) {
        who.onFoot(false);
        who.hurry(false);
        who.swimming(true);
        who.building3(true);
        who.choiceUp();
        this.trip = who.trip();
    }

    private void watchWalkerUp(BoryaEntity who) {
        // Пока ходок считает дорогу или топчется, цель у него есть — смотрим на сдвиг, а не на цель
        if (this.progressTicks >= WALKER_UP_TICKS) {
            McFriend.LOGGER.info(
                "Боря: ведёт домой — ходок за {} с не сдвинулся с {}, снова пробую лестницу",
                WALKER_UP_TICKS / 20,
                describe(feet(who))
            );
            this.standStill(who);
            this.walkerUp = false;
            this.resetStairs();
            this.progressTicks = 0;
            this.progressPoint = position(who);
            return;
        }

        if ((this.trip < 0 || who.trip() != this.trip || who.goalsMove() == null) && grounded(who)) {
            McFriend.LOGGER.info("Боря: ведёт домой — ходок бросил путь наверх в {}, снова пробую лестницу", describe(feet(who)));
            this.trip = -1;
            this.walkerUp = false;
            this.resetStairs();
        }
    }

    private void resetStairs() {
        this.stairSide = null;
        this.stairFrom = null;
        this.stairStep = null;
        this.stairSteps = 0;
        this.stairTicks = 0;
        this.stairWalkTicks = 0;
        this.stairBanned.clear();
        this.walkerUp = false;
    }

    private P chooseUpperCrumb(BoryaEntity who) {
        List<P> crumbs2 = crumbs(who);
        if (crumbs2.isEmpty()) {
            return null;
        }

        P ya = feet(who);
        P best = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (P toward : crumbs2) {
            if (this.passedCrumbs.contains(toward)) {
                continue;
            }
            double d3 = Math.sqrt(squared(ya, toward));
            if (d3 < 3.5 || d3 > 24.0) {
                continue;
            }
            int dy = height(toward) - height(ya);
            if (dy < 1) {
                continue;
            }
            double tally = dy * 3.0 - d3 * 0.5;
            if (tally > bestScore) {
                bestScore = tally;
                best = toward;
            }
        }

        return best;
    }

    public static HomeMemory.Home homeTarget(BoryaEntity who) {
        HomeMemory.Home primary = who.home().primaryHome();
        return primary != null ? primary : who.home().temporaryHome();
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.onFoot(false);
        this.trip = -1;
        this.wait2 = false;
        this.currentCrumb = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.guidingHome();
    }

    enum Cell {
        EMPTY(null), DIG(null), OCCUPIED("на блоке стоит игрок: "), WET("вода или лава в "),
        HARMFUL("опасное в "), PROTECTED("нельзя ломать ");
        final String problem;
        Cell(String problem) { this.problem = problem; }
    }

    enum Floor { SOLID, EMPTY, WET, WATERLOGGED, BLOCKED }

    abstract W server(BoryaEntity who);
    abstract U player(BoryaEntity who, W world3);
    abstract boolean canGuide(BoryaEntity who, U player, HomeMemory.Home home);
    abstract void look(BoryaEntity who, U player);
    abstract int age(BoryaEntity who);
    abstract double distance(BoryaEntity who, U player);
    abstract V position(BoryaEntity who);
    abstract double progressSquared(BoryaEntity who, V point);
    abstract boolean grounded(BoryaEntity who);
    abstract P feet(BoryaEntity who);
    abstract P playerFeet(U player);
    abstract List<P> crumbs(BoryaEntity who);
    abstract P homePoint(W world3, HomeMemory.Home home);
    abstract void send(BoryaEntity who, P target);
    abstract void sendExact(BoryaEntity who, P target);
    abstract double squared(P from, P to);
    abstract int height(P p);
    abstract String describe(P p);
    abstract P column(P p);
    abstract boolean openSky(BoryaEntity who, P p);
    abstract int terrain(W world3, P p);
    abstract int surface(W world3, P p);
    abstract Iterable<D> horizontal();
    abstract D facing(BoryaEntity who);
    abstract D towardHome(double dx, double dz);
    abstract String directionName(D side);
    abstract List<D> directions(D side, boolean allowReverse);
    abstract P adjacent(P from, D side);
    abstract P step(P from, D side);
    abstract P below(P p);
    abstract List<P> stairCells(P from, P track);
    abstract boolean tooHot(W world3, P track);
    abstract Cell inspect(BoryaEntity who, W world3, P cell, boolean planning);
    abstract Floor floor(W world3, P floor2);
    abstract boolean empty(W world3, P cell);
    abstract boolean falling(W world3, P track);
    abstract void dig(BoryaEntity who, W world3, P cell);
    abstract boolean place(BoryaEntity who, W world3, P cell);
    abstract boolean intersects(BoryaEntity who, P floor2);
    abstract void center(BoryaEntity who, P from);
}
