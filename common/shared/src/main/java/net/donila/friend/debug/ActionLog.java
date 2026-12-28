package net.donila.friend.debug;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class ActionLog extends ActionTimeline {
    private ActionLog() {}

    static boolean client(BoryaEntity who) { return who.level().isClientSide; }
    static boolean replay(BoryaEntity who) { return who.getTags().contains("mcfriend_povtor"); }
    static long now(BoryaEntity who) { return who.level().getGameTime(); }
    static int id(BoryaEntity who) { return who.getId(); }
    static int age(BoryaEntity who) { return who.tickCount; }
    static float head(BoryaEntity who) { return who.getYHeadRot(); }
    static float yaw(BoryaEntity who) { return who.getYRot(); }
    static float body(BoryaEntity who) { return who.yBodyRot; }
    static float pitch(BoryaEntity who) { return who.getXRot(); }
    static boolean grounded(BoryaEntity who) { return who.onGround(); }
    static float wrap(float value) { return Mth.wrapDegrees(value); }
    static Position goal(BoryaEntity who) {
        Vec3 point = who.eyes().resultGoals();
        return point == null ? null : new Position(point.x, point.y, point.z);
    }

    public static void alongHim(BoryaEntity who, DamageSource fromWhere, float was, boolean shield, int shieldTick2, boolean hold2, boolean inShield, double pushed) {
        ActionLog.WasBefore b = !OFF && !LOG.server.failed ? LOG.previous.get(who.getId()) : null;
        if (b != null) {
            long now2 = who.level().getGameTime();
            Entity who2 = fromWhere.getEntity();
            Entity than = fromWhere.getDirectEntity();
            String name = than != null && than != who2
                ? than.getName().getString() + (who2 != null ? " от " + who2.getName().getString() : "")
                : who2.getName().getString();
            String hit = inShield
                ? "в щит, урона нет"
                : String.format(Locale.ROOT, "урон %.1f, здоровье %.1f → %.1f", was - who.getHealth(), was, who.getHealth());
            String shield2;
            if (shield) {
                shield2 = "щит поднят " + shieldTick2 + " тиков, " + (hold2 ? "держит" : "ещё не держит");
            } else if (b.shieldLowerItIn >= 0L && now2 - b.shieldLowerItIn <= 40L) {
                shield2 = "щит опущен " + (now2 - b.shieldLowerItIn) + " тиков назад" + fromWhere(who.shieldWhere());
            } else {
                shield2 = who.getOffhandItem().is(Items.SHIELD) ? "щит в руке, опущен" : "щита в руке нет";
            }

            Vec3 point = fromWhere.getSourcePosition();
            String sides = "";
            if (point != null) {
                float thereTo = (float)Math.toDegrees(Math.atan2(point.z - who.getZ(), point.x - who.getX())) - 90.0F;
                float aside = Mth.wrapDegrees(thereTo - who.getYHeadRot());
                sides = String.format(
                    Locale.ROOT,
                    " · %s, вбок %+.0f° от головы%s",
                    Math.abs(aside) < 90.0F ? "спереди" : (Math.abs(aside) < 135.0F ? "сбоку" : "сзади"),
                    aside,
                    who2 != null ? String.format(Locale.ROOT, ", %s в %.1f бл", who2.getName().getString(), who2.distanceTo(who)) : ""
                );
            }

            writer2(who, b, now2, "ПО НЕМУ", name + " · " + hit + String.format(Locale.ROOT, ", толчок %.2f", pushed) + " · " + shield2 + sides);
        }
    }

    public static void roadNo(BoryaEntity who, BlockPos whereTo) {
        ActionLog.WasBefore b = !OFF && !LOG.server.failed ? LOG.previous.get(who.getId()) : null;
        if (b != null) {
            long now2 = who.level().getGameTime();
            writer2(who, b, now2, "ДОРОГА", "нет" + to(whereTo) + (b.search2 ? ", искал " + (now2 - b.searchWith) + " тиков" : ""));
        }
    }

    public static void bounce(BoryaEntity who, Entity offFrom, BlockPos whereTo) {
        ActionLog.WasBefore b = !OFF && !LOG.server.failed ? LOG.previous.get(who.getId()) : null;
        if (b != null) {
            String swollen = offFrom instanceof Creeper creeper
                ? String.format(
                    Locale.ROOT, ", раздут %.2f%s", creeper.getSwelling(1.0F), creeper.getSwellDir() <= 0 && !creeper.isIgnited() ? "" : ", шипит"
                )
                : "";
            writer2(
                who,
                b,
                who.level().getGameTime(),
                "ОТСКОК",
                String.format(Locale.ROOT, "от %s в %.1f бл%s: бегом%s", offFrom.getName().getString(), offFrom.distanceTo(who), swollen, to(whereTo))
            );
        }
    }

    public static void aside(BoryaEntity who, Entity arrow2, int pulled, String whereTo) {
        ActionLog.WasBefore b = !OFF && !LOG.server.failed ? LOG.previous.get(who.getId()) : null;
        if (b != null) {
            writer2(
                who,
                b,
                who.level().getGameTime(),
                "ВБОК",
                String.format(Locale.ROOT, "от %s в %.1f бл, натягивает %d тиков: %s", arrow2.getName().getString(), arrow2.distanceTo(who), pulled, whereTo)
            );
        }
    }

    static String to(BlockPos whereTo) {
        return whereTo == null ? "" : " до " + whereTo.getX() + " " + whereTo.getY() + " " + whereTo.getZ();
    }

    public static void beat2(BoryaEntity who, Entity whomGen, boolean landed, float was, float became, boolean inJump) {
        ActionLog.WasBefore b = !OFF && !LOG.server.failed ? LOG.previous.get(who.getId()) : null;
        if (b != null) {
            String than = who.getMainHandItem().isEmpty() ? "кулаком" : who.getMainHandItem().getHoverName().getString();
            writer2(
                who,
                b,
                who.level().getGameTime(),
                "БЬЁТ",
                whomGen.getName().getString()
                    + " · "
                    + than
                    + (inJump ? " · в прыжке" : "")
                    + " · "
                    + (landed ? String.format(Locale.ROOT, "здоровье %.1f → %.1f", was, became) : "не прошёл")
            );
        }
    }

    static String gaze(BoryaEntity who, Object goals2, boolean eye3) {
        if (goals2 == null) {
            return "никуда — прямо перед собой";
        }

        Vec3 point = goals2 instanceof Entity who2 ? who2.getEyePosition() : (Vec3)goals2;
        Vec3 eye2 = who.getEyePosition();
        double dx = point.x - eye2.x;
        double dy = point.y - eye2.y;
        double dz = point.z - eye2.z;
        double asideFar = Math.sqrt(dx * dx + dz * dz);
        float thereTo = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float aside = Mth.wrapDegrees(thereTo - who.getYHeadRot());
        float up = (float)Math.toDegrees(Math.atan2(dy, asideFar)) + who.getXRot();
        String what = goals2 instanceof Entity who2
            ? "на " + who2.getName().getString()
            : String.format(Locale.ROOT, "в точку %.1f %.1f %.1f", point.x, point.y, point.z);
        return String.format(
            Locale.ROOT,
            "%s — вбок %+.0f°, %s %.0f°, %.1f бл · %s",
            what,
            aside,
            up >= 0.0F ? "вверх" : "вниз",
            Math.abs(up),
            Math.sqrt(asideFar * asideFar + dy * dy),
            eye3 ? "одними глазами" : "с головой"
        );
    }

    static String track(BoryaEntity who, Entity whomGen) {
        String gaze = gaze(who, whomGen, false);
        return gaze.substring(0, gaze.lastIndexOf(" · "));
    }

}
