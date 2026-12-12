package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class LeadHome implements Task {
    public static final int RANK = 14;
    private static final double ARRIVAL_DISTANCE = 8.0;
    private static final double ARRIVAL_HEIGHT = 8.0;
    private static final double WAIT_ABOVE = 10.5;
    private static final double WAIT_BELOW = 7.5;
    private static final double CAUGHT_UP_ABOVE = 6.5;
    private static final double CAUGHT_UP_BELOW = 5.0;
    private static final double LOST_DISTANCE = 48.0;
    private static final int LOST_TICKS = 200;
    private static final int STUCK_TICKS = 80;
    private static final int CALL_INTERVAL = 180;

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
    private Vec3 progressPoint;
    private BlockPos currentCrumb;
    private final Set<BlockPos> passedCrumbs = new HashSet<>();

    @Override
    public String name() {
        return "ведёт домой";
    }

    @Override
    public String doing() {
        if (this.wait2) {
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
        this.trip = -1;
        this.wait2 = false;
        this.diggingExit = false;
        this.stationaryTicks = 0;
        this.distantTicks = 0;
        this.progressTicks = 0;
        this.calledAt = who.tickCount - 80;
        this.progressPoint = who.position();
        this.currentCrumb = null;
        this.passedCrumbs.clear();
        this.wasUnderground = !WalkerEntity.choice(who.level(), who.blockPosition());

        if (who.level() instanceof ServerLevel world3) {
            ServerPlayer player = this.player(who, world3);
            if (player != null) {
                who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            }
        }

        if (who.firstTimeGuidingHome()) {
            String[] remarks = this.wasUnderground ? START_BELOW : START_ABOVE;
            who.bubble().say2(remarks[who.getRandom().nextInt(remarks.length)]);
        }

        this.moveAround(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel world3)) {
            return;
        }

        HomeMemory.Home home = homeTarget(who);
        if (home == null) {
            who.bubble().say2("Ой, а я не помню, где наш дом… Покажи мне его сначала.");
            who.cancelGuideHome();
            return;
        }

        ServerPlayer player = this.player(who, world3);
        if (player == null || !player.isAlive() || player.isSpectator()) {
            who.cancelGuideHome();
            return;
        }

        // Проверка прихода домой
        double homeDistanceXZ = Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
        double homeDistanceY = Math.abs(who.getY() - home.lower());
        if (homeDistanceXZ <= ARRIVAL_DISTANCE && homeDistanceY <= ARRIVAL_HEIGHT && who.distanceTo(player) <= 18.0) {
            who.stop();
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            who.bubble().say2(ARRIVED[who.getRandom().nextInt(ARRIVED.length)]);
            McFriend.LOGGER.info("Боря: довёл игрока до дома ({}, {})", (int)home.x(), (int)home.z());
            who.cancelGuideHome();
            return;
        }

        double distanceToPlayer = who.distanceTo(player);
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

        boolean underGround = !WalkerEntity.choice(world3, who.blockPosition());

        // Если были под землёй и выбрались на поверхность!
        if (this.wasUnderground && !underGround) {
            this.wasUnderground = false;
            boolean wasDigging = this.diggingExit;
            this.diggingExit = false;
            this.currentCrumb = null;
            this.stationaryTicks = 0;
            this.progressTicks = 0;
            this.progressPoint = who.position();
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
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (who.tickCount - this.calledAt >= CALL_INTERVAL && !who.bubble().say()) {
                this.calledAt = who.tickCount;
                who.bubble().say2(CALLING[who.getRandom().nextInt(CALLING.length)]);
            }
            return;
        }

        if (this.wait2) {
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (distanceToPlayer <= catchUpThreshold) {
                this.wait2 = false;
                this.stationaryTicks = 0;
                this.progressTicks = 0;
                this.progressPoint = who.position();
                this.moveAround(who);
            } else if (who.tickCount - this.calledAt >= CALL_INTERVAL * 2 && !who.bubble().say()) {
                this.calledAt = who.tickCount;
                who.bubble().say2(CALLING[who.getRandom().nextInt(CALLING.length)]);
            }
            return;
        }

        // Дошли до текущей крошки — отмечаем пройденной и берём следующую
        if (this.currentCrumb != null && who.blockPosition().distSqr(this.currentCrumb) <= 9.0) {
            this.passedCrumbs.add(this.currentCrumb);
            this.currentCrumb = null;
            this.stationaryTicks = 0;
            this.progressTicks = 0;
            this.progressPoint = who.position();
            this.moveAround(who);
            return;
        }

        // Отслеживаем прогресс движения
        if (this.progressPoint == null || who.position().distanceToSqr(this.progressPoint) >= 4.0) {
            this.progressPoint = who.position();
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
                this.stationaryTicks = 0;
                this.progressTicks = 0;
                this.progressPoint = who.position();
                who.bubble().say2(STARTED_DIGGING[who.getRandom().nextInt(STARTED_DIGGING.length)]);
                McFriend.LOGGER.info("Боря: ведёт домой — под землёй тупик, начинаю копать выход наверх из {}", who.blockPosition().toShortString());
                this.moveAround(who);
            } else {
                who.stop();
                who.getLookControl().setLookAt(player, 30.0F, 30.0F);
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
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            who.bubble().say2("Ой, кирка кончилась… Дальше прокопаться не смогу, дай другую кирку!");
            who.cancelGuideHome();
            return;
        }

        // Перепланировка, если остановился
        if (this.stationaryTicks >= 40) {
            this.stationaryTicks = 0;
            this.moveAround(who);
        }
    }

    private void moveAround(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel world3)) {
            return;
        }

        HomeMemory.Home home = homeTarget(who);
        if (home == null) {
            return;
        }

        boolean underGround = !WalkerEntity.choice(world3, who.blockPosition());
        if (underGround) {
            if (this.diggingExit) {
                who.onFoot(false);
                who.hurry(false);
                who.swimming(true);
                who.building3(true);
                who.choiceUp();
                this.trip = who.trip();
                return;
            }

            // Сначала пробуем идти по крошкам вверх без копания
            BlockPos crumbs = this.chooseUpperCrumb(who);
            if (crumbs != null) {
                this.currentCrumb = crumbs;
                who.onFoot(true);
                who.hurry(false);
                who.swimming(true);
                who.building3(true);
                who.sendTo(crumbs);
                this.trip = who.trip();
                return;
            }

            // Иначе идём к дому пешком (WalkerEntity сам поищет открытый выход наверх через Surface)
            who.onFoot(true);
            who.hurry(false);
            who.swimming(true);
            who.building3(true);
            who.sendTo(homePoint(world3, home));
            this.trip = who.trip();
            return;
        }

        // На поверхности ведём прямо к дому
        who.onFoot(false);
        who.hurry(true);
        who.swimming(true);
        who.building3(true);
        who.sendTo(homePoint(world3, home));
        this.trip = who.trip();
    }

    private BlockPos chooseUpperCrumb(BoryaEntity who) {
        List<BlockPos> crumbs2 = who.pathCrumbs();
        if (crumbs2.isEmpty()) {
            return null;
        }

        BlockPos ya = who.blockPosition();
        BlockPos best = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (BlockPos toward : crumbs2) {
            if (this.passedCrumbs.contains(toward)) {
                continue;
            }
            double d3 = Math.sqrt(ya.distSqr(toward));
            if (d3 < 3.5 || d3 > 24.0) {
                continue;
            }
            int dy = toward.getY() - ya.getY();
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

    private ServerPlayer player(BoryaEntity who, ServerLevel world3) {
        UUID whomGen = who.guidedHomePlayer();
        if (whomGen == null) {
            return null;
        }
        return world3.getPlayerByUUID(whomGen) instanceof ServerPlayer sp ? sp : null;
    }

    public static HomeMemory.Home homeTarget(BoryaEntity who) {
        HomeMemory.Home primary = who.home().primaryHome();
        return primary != null ? primary : who.home().temporaryHome();
    }

    private static BlockPos homePoint(ServerLevel world3, HomeMemory.Home home) {
        int x = (int)Math.floor(home.x());
        int z = (int)Math.floor(home.z());
        int y = home.lower();
        if (y <= world3.getMinBuildHeight() + 1) {
            y = world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        return new BlockPos(x, y, z);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.onFoot(false);
        this.trip = -1;
        this.wait2 = false;
        this.diggingExit = false;
        this.currentCrumb = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.guidingHome();
    }
}
