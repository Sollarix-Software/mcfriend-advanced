package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Boom implements Task {
    static final int RANK = 51;
    static final double РЯДОМ = 6.0;
    static final int МОЛНИЯ_ЗАДЕРЖКА = 3;
    static final double ПРЫЖОК_ПРОЧЬ = 0.28;
    static final double ПРЫЖОК_ВВЕРХ = 0.32;
    static final double ПРЫЖОК_ДАЛЬ = 1.6;
    static final double ФИТИЛЬ_ДАЛЬ = 10.0;
    static final double ПОСТАВИЛ_ДАЛЬ = 8.0;
    static final double ПОСТАВИЛ_ОТОЙТИ = 4.5;
    static final double ПОДАЛЬШЕ = 15.0;
    static final double БЕЖАТЬ_ДО = 20.0;
    static final double ХОТЬ_ПОДАЛЬШЕ = 9.0;
    static final double ХОТЬ_ДО = 13.0;
    static final int ЗАМЕТИЛ = 2;
    static final int СЛЫШИТ_ФИТИЛЬ = 8;
    static final int СЛЫШИТ_ДИНАМИТ = 15;
    static final int ЩУРИТСЯ = 40;
    static final int ВЗДРОГНУТЬ = 12;
    static final int ПОВЕРНУТЬСЯ = 24;
    static final int ХРАБРИТСЯ_СМОТРИТ = 60;
    static final int ХРАБРИТСЯ_МОЛЧИТ = 20;
    static final int ПРЯЧЕТСЯ_СИДИТ = 600;
    static final double ПОДОШЁЛ = 3.5;
    static final int ПОСМОТРЕЛ = 15;
    static final int НА_ТЕБЯ_НЕ_ПОЗЖЕ = 40;
    static final int КРОВАТЬ_ДАЛЬ = 12;
    static final int РЕКА_ДАЛЬ = 16;
    static final int ПОСЛЕ_СМОТРИТ = 30;
    static final int КРИПЕР_СМОТРИТ = 60;
    static final int ДОВЕРНУТЬСЯ = 30;
    static final int БЕЖАТЬ_ТИКОВ = 120;
    static final int ДОСТОЯТЬ = 30;
    private static final int ПОПЫТОК = 24;
    private Boom.Ход ход = Boom.Ход.ГОТОВО;
    private ResourceLocation вид;
    private Vec3 где;
    private Lines.Фраза фраза;
    private String почему = "";
    private int кусок = -1;
    private int взгляд = 0;
    private int ждать;
    private int говорит;
    private boolean наТебя;
    private int trip = -1;
    private BlockPos кровать;
    private BlockPos укрытие;
    private Entity динамит;
    private BlockPos динамитБлок;
    private MinecartTNT placedCart;
    private long заметилВ;
    private Player поджёг;

    @Override
    public String name() {
        return "грохот";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public String doing() {
        return this.ход.словами;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        return who.уши().есть(сейчас, з -> грохнуло(з, сейчас) || нашФитиль(who, з) != null || (!who.isSleeping() && этоПоставленныйДинамит(who, з)))
            || найтиФитиль(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.сброс();
        long сейчас = who.level().getGameTime();
        Ears.Звук шипит = who.уши().взять(сейчас, з -> нашФитиль(who, з) != null);
        if (шипит != null) {
            Entity динамит = нашФитиль(who, шипит);
            if (динамит != null) {
                this.фитиль(who, динамит, владелец(динамит, шипит.кто()));
                return;
            }
        }

        Entity горит = найтиФитиль(who);
        if (горит != null) {
            this.фитиль(who, горит, владелец(горит, null));
            return;
        }

        Ears.Звук грохот = who.уши().взять(сейчас, з -> грохнуло(з, сейчас));
        if (грохот != null) {
            this.грохнуло(who, грохот.это(GameEvent.EXPLODE) ? Lines.ВЗРЫВ : Lines.МОЛНИЯ, грохот.где(), грохот.кто());
            return;
        }

        if (!who.isSleeping()) {
            Ears.Звук поставил = who.уши().взять(сейчас, з -> этоПоставленныйДинамит(who, з));
            if (поставил != null) {
                this.динамитаИспугался(who, поставил, поставил.кто() instanceof Player игрок ? игрок : null);
                return;
            }
        }

        this.ход = Boom.Ход.ГОТОВО;
    }

    @Override
    public void tick(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        if (this.динамит != null && this.динамит.isAlive()) {
            this.где = this.динамит.position();
        }

        switch (this.ход) {
            case ФИТИЛЬ_СЛЫШИТ:
            case ФИТИЛЬ_ЗА_СТЕНОЙ:
            case ФИТИЛЬ_ЗАМЕТИЛ:
            case ФИТИЛЬ_БЕЖИТ:
            case ФИТИЛЬ_ЖДЁТ:
                if (this.бах(who, сейчас)) {
                    return;
                }
                break;
            default:
                if (this.перехватитьФитиль(who, сейчас)) {
                    return;
                }
                this.ещёГрохнуло(who, сейчас);
        }

        switch (this.ход) {
            case ГОВОРИТ:
                this.говорит(who);
                break;
            case ХРАБРИТСЯ_СМОТРИТ:
                if (--this.ждать <= 0) {
                    Player ты = игрок(who);
                    if (ты != null) {
                        who.eyes().смотреть(ты);
                    }

                    this.ход = Boom.Ход.ХРАБРИТСЯ_К_ТЕБЕ;
                    this.ждать = 50;
                }
                break;
            case ХРАБРИТСЯ_К_ТЕБЕ:
                if (this.ждать > 20 && (who.eyes().наЦели() || this.ждать == 21)) {
                    this.ждать = 21;
                    who.eyes().выходка(10, 1.0F + this.фраза.прогон(0));
                    this.взгляд = 10;
                }

                if (--this.ждать <= 0) {
                    this.сказать(who, this.фраза, this.почему);
                }
                break;
            case ПРЯЧЕТСЯ_БЕЖИТ:
                if (!this.идёт(who) || --this.ждать <= 0) {
                    this.стать(who);
                    who.крадётся(true);
                    this.ход = Boom.Ход.ПРЯЧЕТСЯ_СИДИТ;
                    this.ждать = 600;
                }
                break;
            case ПРЯЧЕТСЯ_СИДИТ:
                Player ты = игрок(who);
                if (ты != null && ты.distanceTo(who) <= 3.5) {
                    who.eyes().смотреть(ты);
                    this.ход = Boom.Ход.ПРЯЧЕТСЯ_НАШЁЛ;
                    this.ждать = 45;
                    return;
                }

                if (--this.ждать <= 0) {
                    who.крадётся(false);
                    this.ход = Boom.Ход.ГОТОВО;
                }
                break;
            case ПРЯЧЕТСЯ_НАШЁЛ:
                if (this.ждать > 15 && (who.eyes().наЦели() || this.ждать == 16)) {
                    this.ждать = 16;
                }

                if (--this.ждать <= 0) {
                    who.крадётся(false);
                    this.досказать(who, Lines.СПРЯТАЛСЯ, "спрятался от молнии, а ты подошёл");
                }
                break;
            case К_КРОВАТИ:
                if (!this.идёт(who) || --this.ждать <= 0) {
                    this.стать(who);
                    who.eyes().смотреть(Vec3.atCenterOf(this.кровать), false);
                    who.eyes().выходка(3, 3.0F);
                    this.взгляд = 3;
                    this.ход = Boom.Ход.У_КРОВАТИ;
                    this.ждать = 30;
                }
                break;
            case У_КРОВАТИ:
                if (who.eyes().наЦели() || --this.ждать <= 0) {
                    this.досказать(who, Lines.КРОВАТЬ, "хотел спрятаться под кровать от молнии");
                }
                break;
            case ФИТИЛЬ_СЛЫШИТ:
                if (this.динамит == null || this.динамит.isRemoved()) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 30;
                    return;
                }

                if (срочноФитиль(who, this.динамит)) {
                    this.увидел(who);
                } else if (this.видит(who) || who.eyes().наЦели() || --this.ждать <= 0) {
                    this.заметил(who);
                }
                break;
            case ФИТИЛЬ_ЗА_СТЕНОЙ:
                if (this.динамит == null || this.динамит.isRemoved()) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 30;
                    return;
                }

                this.увидел(who);
                break;
            case ФИТИЛЬ_ЗАМЕТИЛ:
                if (this.динамит == null || this.динамит.isRemoved()) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 30;
                    return;
                }

                who.eyes().смотреть(this.где, false);
                if (срочноФитиль(who, this.динамит) || сейчас - this.заметилВ >= 2L) {
                    this.увидел(who);
                }
                break;
            case ФИТИЛЬ_БЕЖИТ:
                if (this.динамит == null || this.динамит.isRemoved()) {
                    if (this.идёт(who)) {
                        who.stop();
                    }

                    this.стать(who);
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 30;
                    return;
                }

                if (!this.идёт(who) || --this.ждать <= 0) {
                    this.стать(who);
                    this.ход = Boom.Ход.ФИТИЛЬ_ЖДЁТ;
                }
                break;
            case ФИТИЛЬ_ЖДЁТ:
                who.eyes().смотреть(this.где, false);
                if (this.динамит == null || this.динамит.isRemoved()) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 30;
                }
                break;
            case ДИНАМИТ_СЛЫШИТ:
                if (!this.placedTntExists(who)) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 15;
                    return;
                }

                who.eyes().смотреть(this.где, false);
                if (who.eyes().наЦели() || --this.ждать <= 0) {
                    this.увиделДинамит(who);
                }
                break;
            case ДИНАМИТ_ОТХОДИТ:
                if (!this.placedTntExists(who)) {
                    if (this.идёт(who)) {
                        who.stop();
                    }

                    this.стать(who);
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 15;
                    return;
                }

                if (!this.идёт(who) || --this.ждать <= 0) {
                    this.стать(who);
                    if (this.поджёг != null && this.поджёг.isAlive()) {
                        who.eyes().смотреть(this.поджёг);
                    } else {
                        who.eyes().смотреть(this.где, false);
                    }

                    this.ход = Boom.Ход.ДИНАМИТ_СМОТРИТ;
                    this.ждать = 40;
                }
                break;
            case ДИНАМИТ_СМОТРИТ:
                if (!this.placedTntExists(who)) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 15;
                    return;
                }

                this.говорит++;
                this.лицоПоКуску(who);
                if (!this.наТебя && this.фраза != null && this.фраза.тебе() && this.говорит >= 12) {
                    Player ктоПоставил = this.поджёг != null && this.поджёг.isAlive() ? this.поджёг : игрок(who);
                    if (ктоПоставил != null) {
                        who.eyes().смотреть(ктоПоставил);
                    }
                    this.наТебя = true;
                }

                if (!who.bubble().говорит() && --this.ждать <= 0) {
                    this.ход = Boom.Ход.ДОСТОЯТЬ;
                    this.ждать = 15;
                }
                break;
            case ПОСЛЕ_ВЗРЫВА:
                if (--this.ждать <= 0) {
                    if (this.поджёг != null && this.поджёг.isAlive()) {
                        who.eyes().смотреть(this.поджёг);
                    }

                    this.ход = Boom.Ход.ПОСЛЕ_К_ТЕБЕ;
                    this.ждать = 30;
                }
                break;
            case ПОСЛЕ_К_ТЕБЕ:
                if (who.eyes().наЦели() || --this.ждать <= 0) {
                    this.после(who, сейчас);
                }
                break;
            case КРИПЕР_РВАНУЛ:
                if (--this.ждать <= 0 || опасноРядом(who)) {
                    this.ход = Boom.Ход.ГОТОВО;
                }
                break;
            case ДОСТОЯТЬ:
                if (!who.isSleeping()) {
                    Ears.Звук поставил = who.уши().взять(сейчас, з -> этоПоставленныйДинамит(who, з));
                    if (поставил != null) {
                        this.динамитаИспугался(who, поставил, поставил.кто() instanceof Player игрок ? игрок : null);
                        return;
                    }
                }

                if (--this.ждать <= 0) {
                    this.ход = Boom.Ход.ГОТОВО;
                }
            case ГОТОВО:
        }
    }

    static boolean опасноРядом(BoryaEntity who) {
        Enemies враги = who.враги();
        Player ты = who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
        return враги.нацелился(who) != null || ты != null && враги.злыеУ(ты);
    }

    public static boolean смотритНаВзрыв(BoryaEntity who) {
        return who.tasks().current() instanceof Boom дело && дело.ход == Boom.Ход.КРИПЕР_РВАНУЛ
            ? true
            : who.уши().есть(who.level().getGameTime(), з -> з.это(GameEvent.EXPLODE));
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }

        who.удирает(false);
        who.безЛопаты(false);
        who.крадётся(false);
        who.eyes().отпустить();
        if (this.взгляд != 0) {
            who.eyes().погасить(this.взгляд);
        }

        this.сброс();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ход == Boom.Ход.ГОТОВО;
    }

    private void сброс() {
        this.ход = Boom.Ход.ГОТОВО;
        this.вид = null;
        this.где = null;
        this.фраза = null;
        this.почему = "";
        this.кусок = -1;
        this.взгляд = 0;
        this.ждать = 0;
        this.говорит = 0;
        this.наТебя = false;
        this.trip = -1;
        this.кровать = null;
        this.укрытие = null;
        this.динамит = null;
        this.динамитБлок = null;
        this.placedCart = null;
        this.поджёг = null;
    }

    private static boolean грохнуло(Ears.Звук з, long сейчас) {
        return з.это(GameEvent.EXPLODE) && !Fight.ждалВзрыва(з.кто(), з.когда()) || з.это(GameEvent.LIGHTNING_STRIKE) && сейчас - з.когда() >= 3L;
    }

    private void грохнуло(BoryaEntity who, ResourceLocation вид, Vec3 где, Entity кто) {
        long сейчас = who.level().getGameTime();
        this.вид = вид;
        this.где = где;
        Set<String> есть = this.обстановка(who, вид, где);
        boolean ждал = кто instanceof Creeper && who.враги().помнит(кто.getUUID());
        this.почему = (Lines.ВЗРЫВ.equals(вид) ? "рядом взорвалось" : "рядом ударила молния")
            + (ждал ? ", крипер, которого видел" : "")
            + (есть.contains("рядом") ? ", совсем близко" : "")
            + (есть.contains("видел") ? ", прямо перед глазами" : "");
        Lines.Фраза фраза = null;
        if (!ждал && who.said().можно(вид, сейчас)) {
            фраза = Lines.про(вид, who, who.met(), who.getRandom(), есть);
            if (фраза.пусто()) {
                фраза = null;
            }
        }

        this.вздрогнуть(who, где, фраза);
        if (Lines.МОЛНИЯ.equals(вид) && близко(who, где)) {
            this.отпрыгнуть(who, где);
        }

        if (фраза == null) {
            who.diary().write(сейчас, "вздрогнул", Lines.ВЗРЫВ.equals(вид) ? "от взрыва" : "от молнии", "", 1, this.name(), this.почему);
            who.eyes().смотреть(где, false);
            this.ход = ждал ? Boom.Ход.КРИПЕР_РВАНУЛ : Boom.Ход.ДОСТОЯТЬ;
            this.ждать = ждал ? 60 : 30;
            McFriend.LOGGER.info("Боря: грохот — {} — вздрогнул молча{}", вид.getPath(), ждал ? ", смотрю, где рванул крипер" : "");
        } else {
            who.said().сказал(вид, сейчас);
            who.met().встретил(вид);
            who.eyes().смотреть(где, false);
            if (фраза.храбрится()) {
                this.фраза = фраза;
                who.eyes().выходка(5, 3.0F);
                this.взгляд = 5;
                this.ход = Boom.Ход.ХРАБРИТСЯ_СМОТРИТ;
                this.ждать = 60;
            } else {
                this.сказать(who, фраза, this.почему);
            }
        }
    }

    private void вздрогнуть(BoryaEntity who, Vec3 где, Lines.Фраза фраза) {
        who.eyes().вздрогнуть(где, 12);
        who.eyes().выходка(5, 1.0F);
        this.взгляд = 5;
        boolean айВРеплике = фраза != null && !фраза.куски().isEmpty() && фраза.куски().get(0).пауза() == 0 && "урон".equals(фраза.куски().get(0).голос());
        if (!айВРеплике) {
            Sounds.ай(who);
        }
    }

    static void вздрогнутьВБою(BoryaEntity who, Vec3 где) {
        who.eyes().вздрогнуть(где, 12);
        who.eyes().выходка(5, 1.0F);
        Sounds.ай(who);
        who.diary().write(who.level().getGameTime(), "вздрогнул", "от взрыва", "", 1, "враг атакует", "рядом взорвалось, в бою");
    }

    private void отпрыгнуть(BoryaEntity who, Vec3 от) {
        if (who.onGround() && !who.isInWater() && !who.isInLava()) {
            double прочьX = who.getX() - от.x;
            double прочьZ = who.getZ() - от.z;
            double длина = Math.hypot(прочьX, прочьZ);
            if (длина < 0.01) {
                Vec3 взгляд = who.getViewVector(1.0F);
                прочьX = -взгляд.x;
                прочьZ = -взгляд.z;
                длина = Math.max(0.01, Math.hypot(прочьX, прочьZ));
            }

            прочьX /= длина;
            прочьZ /= длина;
            int x = Mth.floor(who.getX() + прочьX * 1.6);
            int z = Mth.floor(who.getZ() + прочьZ * 1.6);
            if (Spots.ground(who.level(), x, z, who.getBlockY(), 1, 1, who.getBbHeight()) == null) {
                McFriend.LOGGER.info("Боря: грохот — отпрыгнуть некуда");
            } else {
                who.setDeltaMovement(прочьX * 0.28, 0.32, прочьZ * 0.28);
                who.hasImpulse = true;
            }
        }
    }

    private void ещёГрохнуло(BoryaEntity who, long сейчас) {
        Ears.Звук ещё = who.уши().взять(сейчас, з -> грохнуло(з, сейчас));
        if (ещё != null) {
            who.eyes().вздрогнуть(ещё.где(), 12);
            Sounds.ай(who);
            if (!who.bubble().говорит()) {
                who.eyes().выходка(5, 1.0F);
                this.взгляд = 5;
            }

            if (ещё.это(GameEvent.LIGHTNING_STRIKE) && близко(who, ещё.где()) && this.стоит()) {
                this.отпрыгнуть(who, ещё.где());
            }
        }
    }

    private static boolean близко(BoryaEntity who, Vec3 где) {
        return who.position().distanceTo(где) <= 16.0;
    }

    private boolean стоит() {
        return switch (this.ход) {
            case ГОВОРИТ, ХРАБРИТСЯ_СМОТРИТ, ХРАБРИТСЯ_К_ТЕБЕ, У_КРОВАТИ, ПОСЛЕ_ВЗРЫВА, ПОСЛЕ_К_ТЕБЕ, КРИПЕР_РВАНУЛ, ДОСТОЯТЬ -> true;
            default -> false;
        };
    }

    private Set<String> обстановка(BoryaEntity who, ResourceLocation вид, Vec3 где) {
        Set<String> есть = new HashSet<>();
        if (who.position().distanceTo(где) <= 16.0) {
            есть.add("близко");
        }

        if (Lines.МОЛНИЯ.equals(вид)) {
            if (who.position().distanceTo(где) <= 6.0) {
                есть.add("рядом");
            }

            if (Sights.видитТочку(who, где)) {
                есть.add("видел");
            }
        }

        if (уРеки(who)) {
            есть.add("у реки");
        }

        this.кровать = кровать(who);
        есть.add(this.кровать != null ? "есть кровать" : "нет кровати");
        if (who.level() instanceof ServerLevel мир) {
            есть.add(Where.подКрышей(мир, who.blockPosition()) ? "под крышей" : "не под крышей");
        }

        if (Lines.МОЛНИЯ.equals(вид)) {
            this.укрытие = this.найтиУкрытие(who);
            if (this.укрытие != null) {
                есть.add("есть укрытие");
            }
        }

        return есть;
    }

    private static boolean уРеки(BoryaEntity who) {
        Level мир = who.level();
        MutableBlockPos клетка = new MutableBlockPos();

        for (int dx = -16; dx <= 16; dx += 2) {
            for (int dz = -16; dz <= 16; dz += 2) {
                int x = who.getBlockX() + dx;
                int z = who.getBlockZ() + dz;
                if (мир.hasChunk(x >> 4, z >> 4)) {
                    клетка.set(x, мир.getHeight(Types.WORLD_SURFACE, x, z) - 1, z);
                    if (мир.getFluidState(клетка).is(FluidTags.WATER) && мир.getBiome(клетка).is(BiomeTags.IS_RIVER)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static BlockPos кровать(BoryaEntity who) {
        BlockPos где = who.blockPosition();
        BlockPos ближняя = null;
        double ближе = Double.MAX_VALUE;

        for (BlockPos клетка : BlockPos.betweenClosed(где.offset(-12, -3, -12), где.offset(12, 3, 12))) {
            if (who.level().getBlockState(клетка).getBlock() instanceof BedBlock) {
                double даль = клетка.distSqr(где);
                if (даль < ближе) {
                    ближе = даль;
                    ближняя = клетка.immutable();
                }
            }
        }

        return ближняя;
    }

    private void сказать(BoryaEntity who, Lines.Фраза фраза, String почему) {
        long сейчас = who.level().getGameTime();
        this.фраза = фраза;
        this.кусок = -1;
        this.говорит = 0;
        this.наТебя = false;
        this.ход = Boom.Ход.ГОВОРИТ;
        who.bubble().сказать(фраза, this);
        this.лицоНаВсю(who, фраза, 0);
        who.diary().write(сейчас, фраза.тебе() ? "сказал игроку" : "сказал про грохот", "«" + фраза.текст() + "»", "", 1, this.name(), почему);
        McFriend.LOGGER.info("Боря: грохот — «{}» ({})", фраза.текст(), почему);
    }

    private void досказать(BoryaEntity who, ResourceLocation что, String почему) {
        long сейчас = who.level().getGameTime();
        Lines.Фраза фраза = Lines.про(что, who, who.met(), who.getRandom());
        if (фраза.пусто()) {
            this.ход = Boom.Ход.ДОСТОЯТЬ;
            this.ждать = 30;
        } else {
            who.said().сказал(что, сейчас);
            who.met().встретил(что);
            this.сказать(who, фраза, почему);
            this.фраза = new Lines.Фраза(фраза.куски(), фраза.взгляд(), фраза.голос());
        }
    }

    private void говорит(BoryaEntity who) {
        this.говорит++;
        this.лицоПоКуску(who);
        if (!this.наТебя && this.фраза.тебе() && this.поджёг == null && this.говорит >= 12 && (who.eyes().наЦели() || this.говорит >= 40)) {
            Player ты = игрок(who);
            if (ты != null) {
                who.eyes().смотреть(ты);
            }

            this.наТебя = true;
        }

        if (!who.bubble().говорит()) {
            if (this.фраза.прячется()) {
                this.прятаться(who);
            } else if (this.фраза.подКровать() && this.кровать != null) {
                this.кКровати(who);
            } else {
                this.ход = Boom.Ход.ДОСТОЯТЬ;
                this.ждать = 30;
            }
        }
    }

    private void лицоПоКуску(BoryaEntity who) {
        int сейчас = who.bubble().чья() == this ? who.bubble().кусок() : -1;
        if (this.фраза != null && сейчас >= 0 && сейчас != this.кусок) {
            this.кусок = сейчас;
            if (сейчас < this.фраза.куски().size() && this.фраза.куски().get(сейчас).моргнуть()) {
                who.eyes().моргнутьСейчас();
            }

            if (this.фраза.взглядКуска(сейчас) != this.взгляд) {
                this.лицоНаВсю(who, this.фраза, сейчас);
            }
        }
    }

    private void лицоНаВсю(BoryaEntity who, Lines.Фраза фраза, int с) {
        int лицо = фраза.взглядКуска(с);
        if (лицо == 0) {
            this.взгляд = лицо;
        } else {
            if (who.eyes().выходкаСейчас() == лицо) {
                who.eyes().продлить(лицо, фраза.держать(с));
            } else {
                who.eyes().выходка(лицо, фраза.держать(с));
            }

            this.взгляд = лицо;
        }
    }

    private void прятаться(BoryaEntity who) {
        BlockPos куда = this.найтиУкрытие(who);
        if (куда == null) {
            куда = this.укрытие;
        }

        this.ход = Boom.Ход.ПРЯЧЕТСЯ_БЕЖИТ;
        this.ждать = 120;
        if (куда == null) {
            this.trip = -1;
        } else {
            who.безЛопаты(true);
            who.удирает(true);
            who.eyes().отпустить();
            who.sendTo(куда);
            this.trip = who.trip();
        }
    }

    private BlockPos найтиУкрытие(BoryaEntity who) {
        Spots.Columns колонны = Spots.of(who.level());
        Player ты = игрок(who);
        if (ты == null) {
            return null;
        }

        double отТебя = Math.atan2(who.getZ() - ты.getZ(), who.getX() - ты.getX());

        for (int даль = 2; даль <= 10; даль++) {
            for (int шаг = 0; шаг < 24; шаг++) {
                double угол = отТебя + Math.toRadians(15.0 * ((шаг + 1) / 2) * (шаг % 2 == 0 ? 1 : -1));
                int x = Mth.floor(who.getX() + Math.cos(угол) * даль);
                int z = Mth.floor(who.getZ() + Math.sin(угол) * даль);
                if (колонны.loaded(x, z)) {
                    BlockPos клетка = Spots.ground(who.level(), x, z, who.getBlockY(), 3, 3, who.getBbHeight());
                    if (клетка != null && !Sights.видноОттуда(who, клетка, ты) && !подДождём(who, клетка)) {
                        return клетка;
                    }
                }
            }
        }

        return null;
    }

    private static boolean подДождём(BoryaEntity who, BlockPos клетка) {
        Level мир = who.level();
        return Weather.падает(мир, клетка) == Precipitation.RAIN || Weather.падает(мир, клетка.above()) == Precipitation.RAIN;
    }

    private void кКровати(BoryaEntity who) {
        this.ход = Boom.Ход.К_КРОВАТИ;
        this.ждать = 120;
        BlockPos рядом = null;

        for (Direction сторона : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos клетка = Spots.ground(
                who.level(),
                this.кровать.getX() + сторона.getStepX(),
                this.кровать.getZ() + сторона.getStepZ(),
                this.кровать.getY(),
                2,
                2,
                who.getBbHeight()
            );
            if (клетка != null) {
                рядом = клетка;
                break;
            }
        }

        if (рядом == null) {
            this.trip = -1;
        } else {
            who.удирает(true);
            who.sendTo(рядом);
            this.trip = who.trip();
        }
    }

    private static boolean активен(Entity кто) {
        return кто.isAlive() && (кто instanceof PrimedTnt || (кто instanceof MinecartTNT вагонетка && вагонетка.isPrimed()));
    }

    private static int фитильТиков(Entity кто) {
        if (кто instanceof PrimedTnt т) {
            return т.getFuse();
        }
        return кто instanceof MinecartTNT м ? м.getFuse() : 80;
    }

    private static boolean срочноФитиль(BoryaEntity who, Entity динамит) {
        return фитильТиков(динамит) <= 40 || динамит.distanceTo(who) <= 5.0;
    }

    private static Player владелец(Entity динамит, Entity изСобытия) {
        if (изСобытия instanceof Player игрок) {
            return игрок;
        }
        return динамит instanceof PrimedTnt т && т.getOwner() instanceof Player игрок ? игрок : null;
    }

    private static Entity нашФитиль(BoryaEntity who, Ears.Звук з) {
        if (!з.это(GameEvent.PRIME_FUSE)) {
            return null;
        }

        Player кто = з.кто() instanceof Player игрок ? игрок : null;
        Entity запасная = null;
        double ближе = Double.MAX_VALUE;
        for (Entity кандидат : who.level()
            .getEntities(who, new AABB(BlockPos.containing(з.где())).inflate(2.0), e -> активен(e) && e.distanceTo(who) <= ФИТИЛЬ_ДАЛЬ)) {
            if (кто != null && кандидат instanceof PrimedTnt т && т.getOwner() == кто) {
                return кандидат;
            }
            double d = кандидат.distanceToSqr(who);
            if (d < ближе) {
                ближе = d;
                запасная = кандидат;
            }
        }

        return запасная;
    }

    private static Entity найтиФитиль(BoryaEntity who) {
        Entity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (Entity кандидат : who.level()
            .getEntities(who, who.getBoundingBox().inflate(ФИТИЛЬ_ДАЛЬ), e -> активен(e) && e.distanceTo(who) <= ФИТИЛЬ_ДАЛЬ)) {
            double d = кандидат.distanceToSqr(who);
            if (d < ближе) {
                ближе = d;
                ближний = кандидат;
            }
        }

        return ближний;
    }

    private static boolean этоДинамит(BoryaEntity who, BlockPos где) {
        return где != null && who.level().getBlockState(где).is(Blocks.TNT);
    }

    private static boolean этоПоставленныйДинамит(BoryaEntity who, Ears.Звук з) {
        if (з.где().distanceTo(who.position()) > ПОСТАВИЛ_ДАЛЬ) {
            return false;
        }
        if (з.это(GameEvent.ENTITY_PLACE)) {
            return unlitCart(з.placedCart());
        }
        return з.это(GameEvent.BLOCK_PLACE) && этоДинамит(who, BlockPos.containing(з.где()));
    }

    private static boolean unlitCart(MinecartTNT cart) {
        return cart != null && cart.isAlive() && !cart.isPrimed();
    }

    private boolean placedTntExists(BoryaEntity who) {
        return this.placedCart != null ? unlitCart(this.placedCart) : этоДинамит(who, this.динамитБлок);
    }

    private boolean перехватитьФитиль(BoryaEntity who, long сейчас) {
        Ears.Звук шипит = who.уши().взять(сейчас, з -> нашФитиль(who, з) != null);
        Entity горит = шипит != null ? нашФитиль(who, шипит) : найтиФитиль(who);
        if (горит == null) {
            return false;
        }

        if (this.идёт(who)) {
            who.stop();
        }
        this.стать(who);
        this.динамитБлок = null;
        this.placedCart = null;
        this.фитиль(who, горит, владелец(горит, шипит != null ? шипит.кто() : null));
        return true;
    }

    private void динамитаИспугался(BoryaEntity who, Ears.Звук sound, Player кто) {
        this.placedCart = sound.placedCart();
        this.динамитБлок = this.placedCart == null ? BlockPos.containing(sound.где()) : null;
        this.поджёг = кто;
        this.где = this.placedCart != null ? this.placedCart.getBoundingBox().getCenter() : Vec3.atCenterOf(this.динамитБлок);
        this.вид = Lines.ДИНАМИТ_ПОСТАВИЛ;
        who.eyes().смотреть(this.где, false);
        who.eyes().выходка(8, 2.0F);
        this.взгляд = 8;
        if (Sights.видитТочку(who, this.где)) {
            this.увиделДинамит(who);
        } else {
            this.ход = Boom.Ход.ДИНАМИТ_СЛЫШИТ;
            this.ждать = СЛЫШИТ_ДИНАМИТ;
            McFriend.LOGGER.info("Боря: грохот — рядом поставили динамит, оборачиваюсь");
        }
    }

    private void увиделДинамит(BoryaEntity who) {
        if (!this.placedTntExists(who)) {
            this.ход = Boom.Ход.ДОСТОЯТЬ;
            this.ждать = 15;
            return;
        }

        long сейчас = who.level().getGameTime();
        this.почему = this.поджёг != null ? "игрок поставил динамит рядом со мной" : "рядом поставили динамит";
        who.eyes().вздрогнуть(this.где, 8);
        who.eyes().выходка(15, 3.0F);
        this.взгляд = 15;
        who.diary().write(сейчас, "заметил динамит", "рядом поставили динамит", "", 1, this.name(), this.почему);
        if (who.said().можно(Lines.ДИНАМИТ_ПОСТАВИЛ, сейчас)) {
            Lines.Фраза фраза = Lines.про(Lines.ДИНАМИТ_ПОСТАВИЛ, who, who.met(), who.getRandom());
            if (!фраза.пусто()) {
                who.said().сказал(Lines.ДИНАМИТ_ПОСТАВИЛ, сейчас);
                who.met().встретил(Lines.ДИНАМИТ_ПОСТАВИЛ);
                this.фраза = фраза;
                this.кусок = -1;
                this.говорит = 0;
                this.наТебя = false;
                who.bubble().сказать(фраза, this);
                this.лицоНаВсю(who, фраза, 0);
                who.diary().write(сейчас, фраза.тебе() ? "сказал игроку" : "сказал про грохот", "«" + фраза.текст() + "»", "", 1, this.name(), this.почему);
                McFriend.LOGGER.info("Боря: грохот — поставили динамит! «{}»", фраза.текст());
            }
        } else {
            Sounds.голосом(who, "ворчит");
        }

        if (who.position().distanceTo(this.где) <= ПОСТАВИЛ_ОТОЙТИ) {
            BlockPos куда = this.прочь(who, 5.0, 8.0);
            if (куда != null) {
                who.удирает(true);
                who.sendTo(куда);
                this.trip = who.trip();
                this.ход = Boom.Ход.ДИНАМИТ_ОТХОДИТ;
                this.ждать = 60;
                return;
            }
        }

        this.ход = Boom.Ход.ДИНАМИТ_СМОТРИТ;
        this.ждать = 50;
    }

    private void фитиль(BoryaEntity who, Entity динамит, Player поджёг) {
        this.динамит = динамит;
        this.поджёг = поджёг;
        this.где = динамит.position();
        this.вид = Lines.ФИТИЛЬ;
        if (this.видит(who) || срочноФитиль(who, динамит)) {
            this.заметил(who);
        } else {
            who.eyes().вздрогнуть(this.где, СЛЫШИТ_ФИТИЛЬ);
            who.eyes().смотреть(this.где, false);
            who.eyes().выходка(8, 2.5F);
            this.взгляд = 8;
            this.ход = Boom.Ход.ФИТИЛЬ_СЛЫШИТ;
            this.ждать = СЛЫШИТ_ФИТИЛЬ;
            McFriend.LOGGER.info("Боря: грохот — шипит за спиной, поворачиваюсь");
        }
    }

    private boolean видит(BoryaEntity who) {
        return this.динамит != null && this.динамит.isAlive() && Sights.видитЧасть(who, this.динамит);
    }

    private void заметил(BoryaEntity who) {
        who.eyes().смотреть(this.где, false);
        this.ход = Boom.Ход.ФИТИЛЬ_ЗАМЕТИЛ;
        this.заметилВ = who.level().getGameTime();
    }

    private void увидел(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        this.почему = this.поджёг != null ? "игрок поджёг динамит рядом со мной" : "рядом зашипел динамит";
        Sounds.ай(who);
        who.eyes().вздрогнуть(this.где, 6);
        who.eyes().выходка(5, 2.0F);
        this.взгляд = 5;
        who.diary().write(сейчас, this.поджёг != null ? "игрок поджёг динамит" : "заметил динамит", "увидел горящий динамит и убежал", "", 1, this.name(), this.почему);
        if (who.said().можно(Lines.ФИТИЛЬ, сейчас)) {
            Lines.Фраза крик = Lines.про(Lines.ФИТИЛЬ, who, who.met(), who.getRandom());
            if (!крик.пусто()) {
                who.said().сказал(Lines.ФИТИЛЬ, сейчас);
                who.met().встретил(Lines.ФИТИЛЬ);
                who.bubble().сказать(крик, this);
                this.лицоНаВсю(who, крик, 0);
                who.diary().write(сейчас, крик.тебе() ? "сказал игроку" : "сказал про грохот", "«" + крик.текст() + "»", "", 1, this.name(), this.почему);
                McFriend.LOGGER.info("Боря: грохот — динамит! «{}»", крик.текст());
            }
        }

        BlockPos куда = this.прочь(who);
        this.ждать = 120;
        if (куда == null) {
            McFriend.LOGGER.info("Боря: грохот — бежать от динамита некуда");
            this.ход = Boom.Ход.ФИТИЛЬ_ЖДЁТ;
        } else {
            who.безЛопаты(true);
            who.удирает(true);
            who.eyes().отпустить();
            who.sendTo(куда);
            this.trip = who.trip();
            this.ход = Boom.Ход.ФИТИЛЬ_БЕЖИТ;
        }
    }

    private BlockPos прочь(BoryaEntity who) {
        BlockPos куда = this.прочь(who, 15.0, 20.0);
        if (куда != null) {
            return куда;
        }
        куда = this.прочь(who, 9.0, 13.0);
        return куда != null ? куда : this.прочь(who, 5.0, 8.5);
    }

    private BlockPos прочь(BoryaEntity who, double отДинамита, double доДинамита) {
        RandomSource жребий = who.getRandom();
        Spots.Columns колонны = Spots.of(who.level());
        double прочьX = who.getX() - this.где.x;
        double прочьZ = who.getZ() - this.где.z;
        double прочь = Math.hypot(прочьX, прочьZ) < 0.01 ? жребий.nextDouble() * Math.PI * 2.0 : Math.atan2(прочьZ, прочьX);
        BlockPos лучшая = null;
        double лучше = 0.0;

        for (int попытка = 0; попытка < 24; попытка++) {
            double угол = прочь + (жребий.nextDouble() - 0.5) * Math.PI;
            double даль = отДинамита + жребий.nextDouble() * (доДинамита - отДинамита);
            int x = Mth.floor(this.где.x + Math.cos(угол) * даль);
            int z = Mth.floor(this.где.z + Math.sin(угол) * даль);
            if (колонны.loaded(x, z)) {
                BlockPos клетка = Spots.ground(who.level(), x, z, who.getBlockY(), 3, 3, who.getBbHeight());
                if (клетка != null) {
                    double оттуда = Vec3.atBottomCenterOf(клетка).distanceTo(this.где);
                    if (оттуда >= отДинамита) {
                        double путь = клетка.distToCenterSqr(who.position());
                        if (лучшая == null || путь < лучше) {
                            лучшая = клетка;
                            лучше = путь;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    private boolean бах(BoryaEntity who, long сейчас) {
        Ears.Звук бах = who.уши().взять(сейчас, з -> з.это(GameEvent.EXPLODE) && (з.где().distanceTo(this.где) < 5.0 || з.кто() == this.динамит));
        if (бах == null) {
            return false;
        }

        if (this.ход != Boom.Ход.ФИТИЛЬ_СЛЫШИТ && this.ход != Boom.Ход.ФИТИЛЬ_ЗА_СТЕНОЙ && this.ход != Boom.Ход.ФИТИЛЬ_ЗАМЕТИЛ) {
            if (this.идёт(who)) {
                who.stop();
            }

            this.стать(who);
            Sounds.ай(who);
            who.eyes().вздрогнуть(бах.где(), 12);
            who.eyes().выходка(5, 1.0F);
            who.eyes().смотреть(бах.где(), false);
            this.взгляд = 5;
            this.где = бах.где();
            this.ход = Boom.Ход.ПОСЛЕ_ВЗРЫВА;
            this.ждать = 30;
            return true;
        } else {
            this.динамит = null;
            this.поджёг = null;
            this.грохнуло(who, Lines.ВЗРЫВ, бах.где(), null);
            return true;
        }
    }

    private void после(BoryaEntity who, long сейчас) {
        ResourceLocation что = this.поджёг != null ? Lines.ПОСЛЕ_ФИТИЛЯ : Lines.ВЗРЫВ;
        String зачем = this.поджёг != null ? "игрок поджёг динамит рядом со мной" : "рядом взорвался динамит";
        if (!who.said().можно(что, сейчас)) {
            this.прищуриться(who);
        } else {
            Lines.Фраза фраза = Lines.про(что, who, who.met(), who.getRandom(), this.поджёг != null ? Set.of() : this.обстановка(who, что, this.где));
            if (фраза.пусто()) {
                this.прищуриться(who);
            } else {
                who.said().сказал(что, сейчас);
                who.met().встретил(что);
                this.сказать(who, фраза, зачем);
            }
        }
    }

    private void прищуриться(BoryaEntity who) {
        who.eyes().выходка(3, 2.0F);
        this.взгляд = 3;
        Sounds.голосом(who, "злой");
        this.ход = Boom.Ход.ДОСТОЯТЬ;
        this.ждать = 40;
        McFriend.LOGGER.info("Боря: грохот — молча щурится на тебя");
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void стать(BoryaEntity who) {
        this.trip = -1;
        who.удирает(false);
        who.безЛопаты(false);
    }

    static Player игрок(BoryaEntity who) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
    }

    public String ход() {
        return this.ход.name();
    }

    public Lines.Фраза фраза() {
        return this.фраза;
    }

    public ResourceLocation вид() {
        return this.вид;
    }

    static boolean горит(Entity кто) {
        return кто instanceof PrimedTnt динамит && динамит.isAlive();
    }

    private enum Ход {
        ГОВОРИТ("говорит"),
        ХРАБРИТСЯ_СМОТРИТ("смотрит на место взрыва"),
        ХРАБРИТСЯ_К_ТЕБЕ("храбрится"),
        ПРЯЧЕТСЯ_БЕЖИТ("бежит прятаться"),
        ПРЯЧЕТСЯ_СИДИТ("прячется"),
        ПРЯЧЕТСЯ_НАШЁЛ("его нашли — смотрит на тебя"),
        К_КРОВАТИ("бежит к кровати"),
        У_КРОВАТИ("смотрит на кровать"),
        ФИТИЛЬ_СЛЫШИТ("слышит шипение"),
        ФИТИЛЬ_ЗА_СТЕНОЙ("смотрит, что шипит"),
        ФИТИЛЬ_ЗАМЕТИЛ("заметил динамит"),
        ФИТИЛЬ_БЕЖИТ("бежит от динамита"),
        ФИТИЛЬ_ЖДЁТ("ждёт взрыва"),
        ДИНАМИТ_СЛЫШИТ("смотрит на динамит"),
        ДИНАМИТ_ОТХОДИТ("отходит от динамита"),
        ДИНАМИТ_СМОТРИТ("пялится на динамит"),
        ПОСЛЕ_ВЗРЫВА("смотрит на место взрыва"),
        ПОСЛЕ_К_ТЕБЕ("поворачивается к тебе"),
        КРИПЕР_РВАНУЛ("смотрит, где рванул крипер"),
        ДОСТОЯТЬ("стоит"),
        ГОТОВО("");

        final String словами;

        Ход(String словами) {
            this.словами = словами;
        }
    }
}
