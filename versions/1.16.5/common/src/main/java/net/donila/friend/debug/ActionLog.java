package net.donila.friend.debug;
import net.donila.friend.shim.ServerValues;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class ActionLog extends ActionTimeline {
    private ActionLog() {}

    static boolean client(BoryaEntity who) { return who.getEntityWorld().isClient; }
    static boolean replay(BoryaEntity who) { return who.getScoreboardTags().contains("mcfriend_povtor"); }
    static long now(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    static int id(BoryaEntity who) { return who.getEntityId(); }
    static int age(BoryaEntity who) { return who.age; }
    static float head(BoryaEntity who) { return who.getHeadYaw(); }
    static float yaw(BoryaEntity who) { return who.yaw; }
    static float body(BoryaEntity who) { return who.bodyYaw; }
    static float pitch(BoryaEntity who) { return who.getPitch(0.0F); }
    static boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    static float wrap(float value) { return MathHelper.wrapDegrees(value); }
    static Position goal(BoryaEntity who) {
        Vec3d point = who.eyes().resultGoals();
        return point == null ? null : new Position(point.x, point.y, point.z);
    }

    public static void alongHim(BoryaEntity who, DamageSource fromWhere, float was, boolean shield, int shieldTick2, boolean hold2, boolean inShield, double pushed) {
        String hit;
        WasBefore b;
        WasBefore was2 = b = OFF || LOG.server.failed ? null : LOG.previous.get(who.getEntityId());
        if (b == null) {
            return;
        }
        long now2 = who.getEntityWorld().getTime();
        Entity who2 = fromWhere.getAttacker();
        Entity than = fromWhere.getSource();
        String name = than != null && than != who2 ? than.getName().getString() + (String)(who2 != null ? " от " + who2.getName().getString() : "") : who2.getName().getString();
        String string = hit = inShield ? "в щит, урона нет" : String.format(Locale.ROOT, "урон %.1f, здоровье %.1f → %.1f", Float.valueOf(was - who.getHealth()), Float.valueOf(was), Float.valueOf(who.getHealth()));
        Object shield2 = shield ? "щит поднят " + shieldTick2 + " тиков, " + (hold2 ? "держит" : "ещё не держит") : (b.shieldLowerItIn >= 0L && now2 - b.shieldLowerItIn <= 40L ? "щит опущен " + (now2 - b.shieldLowerItIn) + " тиков назад" + ActionLog.fromWhere(who.shieldWhere()) : (who.getOffHandStack().getItem() == Items.SHIELD ? "щит в руке, опущен" : "щита в руке нет"));
        Vec3d point = fromWhere.getPosition();
        String sides = "";
        if (point != null) {
            float thereTo = (float)Math.toDegrees(Math.atan2(point.z - who.getZ(), point.x - who.getX())) - 90.0f;
            float aside = MathHelper.wrapDegrees((float)(thereTo - who.getHeadYaw()));
            sides = String.format(Locale.ROOT, " · %s, вбок %+.0f° от головы%s", Math.abs(aside) < 90.0f ? "спереди" : (Math.abs(aside) < 135.0f ? "сбоку" : "сзади"), Float.valueOf(aside), who2 != null ? String.format(Locale.ROOT, ", %s в %.1f бл", who2.getName().getString(), Float.valueOf(who2.distanceTo((Entity)who))) : "");
        }
        ActionLog.writer2(who, b, now2, "ПО НЕМУ", name + " · " + hit + String.format(Locale.ROOT, ", толчок %.2f", pushed) + " · " + (String)shield2 + sides);
    }

    public static void roadNo(BoryaEntity who, BlockPos whereTo) {
        WasBefore b;
        WasBefore was = b = OFF || LOG.server.failed ? null : LOG.previous.get(who.getEntityId());
        if (b == null) {
            return;
        }
        long now2 = who.getEntityWorld().getTime();
        ActionLog.writer2(who, b, now2, "ДОРОГА", "нет" + ActionLog.to(whereTo) + (String)(b.search2 ? ", искал " + (now2 - b.searchWith) + " тиков" : ""));
    }

    public static void bounce(BoryaEntity who, Entity offFrom, BlockPos whereTo) {
        String string;
        WasBefore b;
        WasBefore was = b = OFF || LOG.server.failed ? null : LOG.previous.get(who.getEntityId());
        if (b == null) {
            return;
        }
        if (offFrom instanceof CreeperEntity) {
            CreeperEntity creeper = (CreeperEntity)offFrom;
            string = String.format(Locale.ROOT, ", раздут %.2f%s", Float.valueOf(ServerValues.fuse(creeper)), creeper.getFuseSpeed() > 0 || creeper.isIgnited() ? ", шипит" : "");
        } else {
            string = "";
        }
        String swollen = string;
        ActionLog.writer2(who, b, who.getEntityWorld().getTime(), "ОТСКОК", String.format(Locale.ROOT, "от %s в %.1f бл%s: бегом%s", offFrom.getName().getString(), Float.valueOf(offFrom.distanceTo((Entity)who)), swollen, ActionLog.to(whereTo)));
    }

    public static void aside(BoryaEntity who, Entity arrow2, int pulled, String whereTo) {
        WasBefore b;
        WasBefore was = b = OFF || LOG.server.failed ? null : LOG.previous.get(who.getEntityId());
        if (b == null) {
            return;
        }
        ActionLog.writer2(who, b, who.getEntityWorld().getTime(), "ВБОК", String.format(Locale.ROOT, "от %s в %.1f бл, натягивает %d тиков: %s", arrow2.getName().getString(), Float.valueOf(arrow2.distanceTo((Entity)who)), pulled, whereTo));
    }

    static String to(BlockPos whereTo) {
        return whereTo == null ? "" : " до " + whereTo.getX() + " " + whereTo.getY() + " " + whereTo.getZ();
    }

    public static void beat2(BoryaEntity who, Entity whomGen, boolean landed, float was, float became, boolean inJump) {
        WasBefore b;
        WasBefore was2 = b = OFF || LOG.server.failed ? null : LOG.previous.get(who.getEntityId());
        if (b == null) {
            return;
        }
        String than = who.getMainHandStack().isEmpty() ? "кулаком" : who.getMainHandStack().getName().getString();
        ActionLog.writer2(who, b, who.getEntityWorld().getTime(), "БЬЁТ", whomGen.getName().getString() + " · " + than + (inJump ? " · в прыжке" : "") + " · " + (landed ? String.format(Locale.ROOT, "здоровье %.1f → %.1f", Float.valueOf(was), Float.valueOf(became)) : "не прошёл"));
    }

    static String gaze(BoryaEntity who, Object goals2, boolean eye3) {
        String object;
        Vec3d vec3d;
        if (goals2 == null) {
            return "никуда — прямо перед собой";
        }
        if (goals2 instanceof Entity) {
            Entity who2 = (Entity)goals2;
            vec3d = new Vec3d(who2.getX(), who2.getEyeY(), who2.getZ());
        } else {
            vec3d = (Vec3d)goals2;
        }
        Vec3d point = vec3d;
        Vec3d eye2 = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        double dx = point.x - eye2.x;
        double dy = point.y - eye2.y;
        double dz = point.z - eye2.z;
        double asideFar = Math.sqrt(dx * dx + dz * dz);
        float thereTo = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float aside = MathHelper.wrapDegrees((float)(thereTo - who.getHeadYaw()));
        float up = (float)Math.toDegrees(Math.atan2(dy, asideFar)) + who.getPitch(0.0f);
        if (goals2 instanceof Entity) {
            Entity who2 = (Entity)goals2;
            object = "на " + who2.getName().getString();
        } else {
            object = String.format(Locale.ROOT, "в точку %.1f %.1f %.1f", point.x, point.y, point.z);
        }
        String what = object;
        return String.format(Locale.ROOT, "%s — вбок %+.0f°, %s %.0f°, %.1f бл · %s", what, Float.valueOf(aside), up >= 0.0f ? "вверх" : "вниз", Float.valueOf(Math.abs(up)), Math.sqrt(asideFar * asideFar + dy * dy), eye3 ? "одними глазами" : "с головой");
    }

    static String track(BoryaEntity who, Entity whomGen) {
        String gaze = ActionLog.gaze(who, whomGen, false);
        return gaze.substring(0, gaze.lastIndexOf(" · "));
    }

}
