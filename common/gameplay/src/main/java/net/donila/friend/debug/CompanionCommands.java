package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.IntUnaryOperator;
import net.donila.friend.entity.BoryaEntity;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import net.donila.friend.entity.CompanionAi;
import net.donila.friend.entity.Companions;
import net.minecraft.server.MinecraftServer;

/** Version-independent command actions and placement grammar. */
final class CompanionCommands {
    static final boolean FOR_KIDS = BoryaCommand.class.getClassLoader().getResource("mcfriend-dlya-rebyat.txt") != null;
    private CompanionCommands() {}

    static boolean canManageAi(boolean dedicated, boolean player, boolean operator, boolean host) {
        return dedicated || !player ? operator : host;
    }

    static String setAi(MinecraftServer server, boolean enabled) {
        CompanionAi.setEnabled(server, enabled);
        return enabled ? "mcfriend.companion.ai_enabled" : "mcfriend.companion.ai_disabled";
    }

    static boolean assign(MinecraftServer server, UUID owner) {
        return owner != null && Companions.assignLegacy(server, owner);
    }

    interface Summon<S> {
        int run(CommandContext<S> context, boolean distance, Where where, boolean helmet) throws CommandSyntaxException;
    }

    static <S> RequiredArgumentBuilder<S, ?> placements(RequiredArgumentBuilder<S, ?> entity,
            RequiredArgumentBuilder<S, ?> blocks, Summon<S> summon) {
        options(entity, false, summon);
        options(blocks, true, summon);
        return entity.then(position("home", false, Where.HOME, summon)).then(blocks);
    }

    private static <S> void options(RequiredArgumentBuilder<S, ?> node, boolean distance, Summon<S> summon) {
        node.executes(c -> summon.run(c, distance, Where.BEFORE, false))
            .then(LiteralArgumentBuilder.<S>literal("helmet").executes(c -> summon.run(c, distance, Where.BEFORE, true)))
            .then(position("behind", distance, Where.BEHIND_US, summon))
            .then(position("away", distance, Where.OFF_FROM_YOU_DAT, summon))
            .then(position("behind_you", distance, Where.BEHIND_BY_YOU, summon))
            .then(position("near", distance, Where.BY_YOU_DAT, summon));
    }

    private static <S> LiteralArgumentBuilder<S> position(String word, boolean distance, Where where, Summon<S> summon) {
        return LiteralArgumentBuilder.<S>literal(word).executes(c -> summon.run(c, distance, where, false))
            .then(LiteralArgumentBuilder.<S>literal("helmet").executes(c -> summon.run(c, distance, where, true)));
    }

    enum Where {
        BEFORE("перед Борей", 20),
        BEHIND_US("за спиной у Бори", 20),
        OFF_FROM_YOU_DAT("за Борей, с дальней от тебя стороны", 10),
        BEHIND_BY_YOU("у тебя за спиной", 10),
        BY_YOU_DAT("рядом с тобой", 3),
        HOME("в доме Бори", 0);

        final String word;
        final int far;

        Where(String word, int far) {
            this.word = word;
            this.far = far;
        }

        boolean offFromYouDat() {
            return this == BEHIND_BY_YOU || this == BY_YOU_DAT;
        }
    }

    static <W> int wake(Iterable<W> worlds, Function<W, Iterable<?>> companions, Predicate<BoryaEntity> control) {
        int count = 0;
        for (W world : worlds) {
            for (Object entity : companions.apply(world)) {
                BoryaEntity borya = (BoryaEntity)entity;
                if (borya.perished() && (borya.sharedCompanion() || control.test(borya))) {
                    borya.wakeUp();
                    count++;
                }
            }
        }
        return count;
    }

    static String wakeResult(int count) {
        return count == 0 ? "Боря и так в сознании" : "Боря очнулся";
    }

    static BoryaEntity nearest(Iterable<?> companions, Predicate<BoryaEntity> control, ToDoubleFunction<BoryaEntity> distance) {
        BoryaEntity closest = null;
        for (Object entity : companions) {
            BoryaEntity candidate = (BoryaEntity)entity;
            if (!candidate.sharedCompanion() && !control.test(candidate)) continue;
            if (closest == null || distance.applyAsDouble(candidate) < distance.applyAsDouble(closest)) closest = candidate;
        }
        return closest;
    }

    static String cannotSummon(BoryaEntity borya, Where where) {
        if (borya == null) return "Бори в этом мире нет";
        return where == Where.HOME && borya.home().home() == null ? "У Бори нет дома" : null;
    }

    static String noSpace(Where where) {
        return where == Where.HOME ? "В доме Бори негде встать" : "Там негде встать: поверни Борю или поставь ближе";
    }

    static String placed(Where where, double dx, double dz, boolean helmet, Function<String, String> tr) {
        long distance = Math.round(Math.hypot(dx, dz));
        return (where == Where.HOME ? ", " : ", " + distance + tr.apply(" бл. ")) + tr.apply(where.word)
            + (helmet ? tr.apply(", в шлеме") : "");
    }

    interface Angle { float next(); }
    interface Ground<P> { P at(float course, int distance); }

    static <P> P outside(Where where, int block, double dx, double dz, float yaw, float playerYaw,
                         Angle angle, IntUnaryOperator random, Ground<P> ground, Predicate<P> clear) {
        float course;
        switch (where) {
            case BEHIND_US: course = yaw + 180.0F; break;
            case OFF_FROM_YOU_DAT: course = Math.hypot(dx, dz) < 0.5
                ? yaw
                : (float)Math.toDegrees(Math.atan2(-dx, dz)); break;
            case BEHIND_BY_YOU: course = playerYaw + 180.0F; break;
            case BY_YOU_DAT: course = angle.next() * 360.0F; break;
            default: course = yaw; break;
        }
        int scatter = Math.min(3, block / 3);

        for (int timeN = 0; timeN < 24; timeN++) {
            float corner2 = where == Where.BY_YOU_DAT ? angle.next() * 360.0F : course + (angle.next() * 2.0F - 1.0F) * 30.0F;
            int far = Math.max(1, block + random.applyAsInt(2 * scatter + 1) - scatter);
            P feet = ground.at(corner2, far);
            if (feet != null && clear.test(feet)) {
                return feet;
            }
        }

        for (int far = block - 1; far >= Math.max(1, (block + 1) / 2); far--) {
            P feet = ground.at(course, far);
            if (feet != null && clear.test(feet)) {
                return feet;
            }
        }

        return null;
    }

    static boolean clear(double x, double z, double bx, double bz, double px, double pz) {
        return Math.hypot(x - bx, z - bz) >= 1.5 && Math.hypot(x - px, z - pz) >= 1.5;
    }

    static <P> P home(Iterable<P> places, double bx, double bz, ToDoubleFunction<P> x, ToDoubleFunction<P> z,
                      Predicate<P> ground, IntUnaryOperator random) {
        List<P> valid = new ArrayList<>();
        for (P p : places) {
            if (Math.hypot(x.applyAsDouble(p) + 0.5 - bx, z.applyAsDouble(p) + 0.5 - bz) >= 1.5 && ground.test(p)) valid.add(p);
        }
        return valid.isEmpty() ? null : valid.get(random.applyAsInt(valid.size()));
    }
}
