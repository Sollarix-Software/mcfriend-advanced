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
    private static final double ДОШЛИ_ДАЛЬ = 8.0;
    private static final double ДОШЛИ_Y = 8.0;
    private static final double ЖДАТЬ_НАВЕРХУ = 10.5;
    private static final double ЖДАТЬ_ПОД_ЗЕМЛЁЙ = 7.5;
    private static final double ДОГНАЛ_НАВЕРХУ = 6.5;
    private static final double ДОГНАЛ_ПОД_ЗЕМЛЁЙ = 5.0;
    private static final double ПОТЕРЯЛ_ДАЛЬ = 48.0;
    private static final int ПОТЕРЯЛ_ТИКОВ = 200;
    private static final int ЗАСТРЯЛ_ТИКОВ = 80;
    private static final int ЗВАТЬ_РАЗ_В = 180;

    private static final String[] СТАРТ_НАВЕРХУ = new String[]{
        "Пошли, я знаю дорогу к дому! Держись за мной.",
        "За мной, выведу нас домой!",
        "Погнали домой, я поведу."
    };
    private static final String[] СТАРТ_ПОД_ЗЕМЛЁЙ = new String[]{
        "Так, надо выбраться наверх, а там к дому. Иди за мной!",
        "Держись рядом, сейчас выведу нас из пещеры домой.",
        "Пошли наверх, я попробую вывести нас домой!"
    };
    private static final String[] ЗОВЁТ = new String[]{
        "Эй, не отставай! Я тут.",
        "Подожду тебя, давай сюда!",
        "Не теряйся, иди за мной!",
        "Я тут, идём дальше!"
    };
    private static final String[] НАЧАЛ_КОПАТЬ = new String[]{
        "Тут тупик… Сейчас прокопаю нам выход наверх, держись за мной!",
        "Прохода нет, но кирка есть — прокопаю нам лестницу наверх!",
        "Закопались знатно… Ладно, сейчас пробью нам выход наверх!"
    };
    private static final String[] ВЫБРАЛИСЬ = new String[]{
        "Фух, выбрались наверх! Теперь идём к дому.",
        "Вот и небо! Пошли дальше к дому.",
        "Выбрались! Дальше уже просто — к дому."
    };
    private static final String[] ПРИШЛИ = new String[]{
        "Пришли! Вот и дом.",
        "Довёл! Дома всё-таки лучше.",
        "Всё, мы дома!"
    };

    private int trip = -1;
    private boolean wait2;
    private boolean копаетВыход;
    private boolean былПодЗемлёй;
    private int стоитТиков;
    private int далекоТиков;
    private int прогрессТиков;
    private int звалВ = -1000;
    private Vec3 прогрессТочка;
    private BlockPos текущаяКрошка;
    private final Set<BlockPos> пройденныеКрошки = new HashSet<>();

    @Override
    public String name() {
        return "ведёт домой";
    }

    @Override
    public String doing() {
        if (this.wait2) {
            return "ждёт тебя по пути домой";
        } else if (this.копаетВыход) {
            return "прокапывает выход наверх";
        } else {
            return this.былПодЗемлёй ? "ищет выход наверх" : "ведёт тебя домой";
        }
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.ведётДомой()
            && !who.isSleeping()
            && !who.inFaint()
            && !who.perished()
            && !who.ordered();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.wait2 = false;
        this.копаетВыход = false;
        this.стоитТиков = 0;
        this.далекоТиков = 0;
        this.прогрессТиков = 0;
        this.звалВ = who.tickCount - 80;
        this.прогрессТочка = who.position();
        this.текущаяКрошка = null;
        this.пройденныеКрошки.clear();
        this.былПодЗемлёй = !WalkerEntity.choice(who.level(), who.blockPosition());

        if (who.level() instanceof ServerLevel world3) {
            ServerPlayer player = this.player(who, world3);
            if (player != null) {
                who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            }
        }

        if (who.ведётДомойПервыйРаз()) {
            String[] фразы = this.былПодЗемлёй ? СТАРТ_ПОД_ЗЕМЛЁЙ : СТАРТ_НАВЕРХУ;
            who.bubble().say2(фразы[who.getRandom().nextInt(фразы.length)]);
        }

        this.двигаться(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel world3)) {
            return;
        }

        HomeMemory.Home home = цельДома(who);
        if (home == null) {
            who.bubble().say2("Ой, а я не помню, где наш дом… Покажи мне его сначала.");
            who.отменитьВестиДомой();
            return;
        }

        ServerPlayer player = this.player(who, world3);
        if (player == null || !player.isAlive() || player.isSpectator()) {
            who.отменитьВестиДомой();
            return;
        }

        // Проверка прихода домой
        double доДомаXZ = Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
        double доДомаY = Math.abs(who.getY() - home.lower());
        if (доДомаXZ <= ДОШЛИ_ДАЛЬ && доДомаY <= ДОШЛИ_Y && who.distanceTo(player) <= 18.0) {
            who.stop();
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            who.bubble().say2(ПРИШЛИ[who.getRandom().nextInt(ПРИШЛИ.length)]);
            McFriend.LOGGER.info("Боря: довёл игрока до дома ({}, {})", (int)home.x(), (int)home.z());
            who.отменитьВестиДомой();
            return;
        }

        double доИгрока = who.distanceTo(player);
        if (доИгрока > ПОТЕРЯЛ_ДАЛЬ) {
            if (++this.далекоТиков >= ПОТЕРЯЛ_ТИКОВ) {
                who.bubble().say2("Ты где-то далеко отстал… Позовёшь, когда будешь готов.");
                McFriend.LOGGER.info("Боря: отменил «Выведи нас домой» — игрок отстал дальше {} бл", (int)ПОТЕРЯЛ_ДАЛЬ);
                who.отменитьВестиДомой();
                return;
            }
        } else {
            this.далекоТиков = 0;
        }

        boolean underGround = !WalkerEntity.choice(world3, who.blockPosition());

        // Если были под землёй и выбрались на поверхность!
        if (this.былПодЗемлёй && !underGround) {
            this.былПодЗемлёй = false;
            boolean копал = this.копаетВыход;
            this.копаетВыход = false;
            this.текущаяКрошка = null;
            this.стоитТиков = 0;
            this.прогрессТиков = 0;
            this.прогрессТочка = who.position();
            if (копал) {
                who.bubble().say2(ВЫБРАЛИСЬ[who.getRandom().nextInt(ВЫБРАЛИСЬ.length)]);
            }
            if (!this.wait2) {
                this.двигаться(who);
            }
        } else if (underGround) {
            this.былПодЗемлёй = true;
        }

        // Ждать игрока, если он отстал
        double порогЖдать = (underGround || this.копаетВыход) ? ЖДАТЬ_ПОД_ЗЕМЛЁЙ : ЖДАТЬ_НАВЕРХУ;
        double порогДогнал = (underGround || this.копаетВыход) ? ДОГНАЛ_ПОД_ЗЕМЛЁЙ : ДОГНАЛ_НАВЕРХУ;

        if (!this.wait2 && доИгрока > порогЖдать) {
            this.wait2 = true;
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (who.tickCount - this.звалВ >= ЗВАТЬ_РАЗ_В && !who.bubble().say()) {
                this.звалВ = who.tickCount;
                who.bubble().say2(ЗОВЁТ[who.getRandom().nextInt(ЗОВЁТ.length)]);
            }
            return;
        }

        if (this.wait2) {
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            if (доИгрока <= порогДогнал) {
                this.wait2 = false;
                this.стоитТиков = 0;
                this.прогрессТиков = 0;
                this.прогрессТочка = who.position();
                this.двигаться(who);
            } else if (who.tickCount - this.звалВ >= ЗВАТЬ_РАЗ_В * 2 && !who.bubble().say()) {
                this.звалВ = who.tickCount;
                who.bubble().say2(ЗОВЁТ[who.getRandom().nextInt(ЗОВЁТ.length)]);
            }
            return;
        }

        // Дошли до текущей крошки — отмечаем пройденной и берём следующую
        if (this.текущаяКрошка != null && who.blockPosition().distSqr(this.текущаяКрошка) <= 9.0) {
            this.пройденныеКрошки.add(this.текущаяКрошка);
            this.текущаяКрошка = null;
            this.стоитТиков = 0;
            this.прогрессТиков = 0;
            this.прогрессТочка = who.position();
            this.двигаться(who);
            return;
        }

        // Отслеживаем прогресс движения
        if (this.прогрессТочка == null || who.position().distanceToSqr(this.прогрессТочка) >= 4.0) {
            this.прогрессТочка = who.position();
            this.прогрессТиков = 0;
        } else {
            this.прогрессТиков++;
        }

        boolean go2 = who.trip() == this.trip && who.goalsMove() != null;
        if (go2) {
            this.стоитТиков = 0;
        } else {
            this.стоитТиков++;
        }

        // Под землёй без копания: если застряли или нет пути — пробуем копать выход наверх!
        if (underGround && !this.копаетВыход && (this.стоитТиков >= 35 || this.прогрессТиков >= ЗАСТРЯЛ_ТИКОВ)) {
            if (this.текущаяКрошка != null) {
                this.пройденныеКрошки.add(this.текущаяКрошка);
                this.текущаяКрошка = null;
            }

            if (Pickaxe.can() && who.existsPickaxe()) {
                this.копаетВыход = true;
                this.стоитТиков = 0;
                this.прогрессТиков = 0;
                this.прогрессТочка = who.position();
                who.bubble().say2(НАЧАЛ_КОПАТЬ[who.getRandom().nextInt(НАЧАЛ_КОПАТЬ.length)]);
                McFriend.LOGGER.info("Боря: ведёт домой — под землёй тупик, начинаю копать выход наверх из {}", who.blockPosition().toShortString());
                this.двигаться(who);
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
                who.отменитьВестиДомой();
            }
            return;
        }

        // Если копали выход, но кирка сломалась/пропала
        if (this.копаетВыход && (!Pickaxe.can() || !who.existsPickaxe())) {
            this.копаетВыход = false;
            who.stop();
            who.getLookControl().setLookAt(player, 30.0F, 30.0F);
            who.bubble().say2("Ой, кирка кончилась… Дальше прокопаться не смогу, дай другую кирку!");
            who.отменитьВестиДомой();
            return;
        }

        // Перепланировка, если остановился
        if (this.стоитТиков >= 40) {
            this.стоитТиков = 0;
            this.двигаться(who);
        }
    }

    private void двигаться(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel world3)) {
            return;
        }

        HomeMemory.Home home = цельДома(who);
        if (home == null) {
            return;
        }

        boolean underGround = !WalkerEntity.choice(world3, who.blockPosition());
        if (underGround) {
            if (this.копаетВыход) {
                who.onFoot(false);
                who.hurry(false);
                who.swimming(true);
                who.building3(true);
                who.choiceUp();
                this.trip = who.trip();
                return;
            }

            // Сначала пробуем идти по крошкам вверх без копания
            BlockPos crumbs = this.выбратьКрошкуВверх(who);
            if (crumbs != null) {
                this.текущаяКрошка = crumbs;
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
            who.sendTo(точкаДома(world3, home));
            this.trip = who.trip();
            return;
        }

        // На поверхности ведём прямо к дому
        who.onFoot(false);
        who.hurry(true);
        who.swimming(true);
        who.building3(true);
        who.sendTo(точкаДома(world3, home));
        this.trip = who.trip();
    }

    private BlockPos выбратьКрошкуВверх(BoryaEntity who) {
        List<BlockPos> crumbs2 = who.крошкиПути();
        if (crumbs2.isEmpty()) {
            return null;
        }

        BlockPos ya = who.blockPosition();
        BlockPos best = null;
        double лучшийСчёт = Double.NEGATIVE_INFINITY;

        for (BlockPos toward : crumbs2) {
            if (this.пройденныеКрошки.contains(toward)) {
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
            if (tally > лучшийСчёт) {
                лучшийСчёт = tally;
                best = toward;
            }
        }

        return best;
    }

    private ServerPlayer player(BoryaEntity who, ServerLevel world3) {
        UUID whomGen = who.когоВедётДомой();
        if (whomGen == null) {
            return null;
        }
        return world3.getPlayerByUUID(whomGen) instanceof ServerPlayer sp ? sp : null;
    }

    public static HomeMemory.Home цельДома(BoryaEntity who) {
        HomeMemory.Home главный = who.home().главныйДом();
        return главный != null ? главный : who.home().времянка();
    }

    private static BlockPos точкаДома(ServerLevel world3, HomeMemory.Home home) {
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
        this.копаетВыход = false;
        this.текущаяКрошка = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.ведётДомой();
    }
}
