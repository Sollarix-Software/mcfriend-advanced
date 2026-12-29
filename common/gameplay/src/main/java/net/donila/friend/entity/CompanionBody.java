package net.donila.friend.entity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.DoublePredicate;
import java.util.function.Supplier;

import net.donila.friend.skills.WorldSkills;
import net.donila.friend.task.OwnMine;

/** Body orientation, rain avoidance and the order of the native and companion ticks. */
final class CompanionBody {
    private CompanionBody() {}

    static Map<String, Boolean> defaults(CompanionState who) {
        who.helpNotMust = -2;
        who.firewoodRefusal = who.foodRefusal = "";
        who.yourDeaths = -1;
        who.aimedWhen = who.brokeWhen = -1;
        who.standsOnPrepSoundTo = -1073741824;
        who.swimmingTo = who.circleNearestTick = Long.MIN_VALUE;
        who.upWaitWith = -1;
        Map<String, Boolean> settings = new LinkedHashMap<>();
        settings.put(CompanionState.BEHIND_ME, false);
        settings.put(CompanionState.FROM_CHEST, false);
        settings.put(CompanionState.LLM, false);
        return settings;
    }

    interface Rotation { float clamp(float current, float target, float bound); }

    static final class Head {
        private int steady;
        private float last;
        float body, head;

        void tick(double dx, double dz, float yaw, float bodyYaw, float headYaw, float limit,
                  boolean occupied, boolean inspecting, Rotation rotation) {
            body = bodyYaw;
            head = headYaw;
            if (dx * dx + dz * dz > 2.5000003E-7F) {
                body = yaw;
                last = head = rotation.clamp(head, body, limit);
                steady = 0;
            } else if (!occupied) {
                if (inspecting || Math.abs(head - last) > 15F) {
                    body = rotation.clamp(body, head, inspecting ? limit - 10 : limit);
                    steady = 0;
                    last = head;
                } else if (++steady > 10) {
                    float progress = Math.min(1, (steady - 10) / 10F);
                    body = rotation.clamp(body, head, limit * (1 - progress));
                }
            }
        }
    }

    static float boatHead(float previous, float hull, float limit) {
        float offset = (previous - hull) % 360F;
        if (offset >= 180F) offset -= 360;
        if (offset < -180F) offset += 360;
        return hull + Math.max(-limit, Math.min(limit, offset));
    }

    static void crouch(CompanionState who, boolean requested, Runnable remember) {
        if (requested && !who.crouch) remember.run();
        who.crouch = requested;
    }

    static boolean crouching(CompanionState who, boolean remembered, DoubleSupplier squared) {
        if (who.sneaks || who.building22.crouch()) return true;
        if (who.crouch && remembered && squared.getAsDouble() > CompanionState.SHIFT * CompanionState.SHIFT)
            who.crouch = false;
        return who.crouch;
    }

    interface Rain { boolean at(double x, double y, double z); }
    interface Vector<V> { V create(double x, double y, double z); }
    interface Slide { void apply(boolean horizontalX, boolean horizontalZ); }

    static boolean crossesRain(double x, double y, double z, double dx, double dy, double dz, Rain rain) {
        int count = Math.max(1, (int)Math.ceil(Math.max(Math.abs(dx), Math.abs(dz)) * 4));
        for (int step = 1; step <= count; step++) {
            double progress = (double)step / count;
            if (rain.at(x + dx * progress, y + dy * progress, z + dz * progress)) return true;
        }
        return false;
    }

    static boolean shelter(BoryaEntity who, boolean raining, boolean riding, boolean allowReturn,
                           BooleanSupplier exposed) {
        if (who.clientWorld() || !raining || riding || who.fleeing() || who.getsOut()) return false;
        if (allowReturn) {
            OwnMine.Expedition trip = who.ownMine.trip();
            if ((trip != null && trip.step2 == OwnMine.Step.UP) || who.guidingHome()) return false;
        }
        return !exposed.getAsBoolean();
    }

    static <V> V movement(V motion, boolean self, double dx, double dy, double dz, BooleanSupplier sheltered,
                          Rain enters, Slide slide, Vector<V> vector) {
        if (!self || dx == 0 && dz == 0 || !sheltered.getAsBoolean() || !enters.at(dx, dy, dz)) return motion;
        boolean x = dx != 0 && !enters.at(dx, dy, 0);
        boolean z = !x && dz != 0 && !enters.at(0, dy, dz);
        slide.apply(x, z);
        return vector.create(x ? dx : 0, dy, z ? dz : 0);
    }

    static void tick(BoryaEntity who, Runnable advanceSkills, Runnable checkWorld, BooleanSupplier removed,
                     Runnable vanilla, Runnable breakage, BooleanSupplier primary, Runnable elsewhere,
                     Consumer<RuntimeException> recover, DoubleSupplier head) {
        try (WorldSkills.Scope scope = WorldSkills.activate(who)) {
            if (who.ownerId().isPresent() && who.serverSide()) advanceSkills.run();
            try {
                if (!who.clientWorld()) checkWorld.run();
                if (who.clientWorld() || !removed.getAsBoolean()) {
                    vanilla.run();
                    breakage.run();
                    if (!who.serverSide() || primary.getAsBoolean()) CompanionTick.update(who);
                    else elsewhere.run();
                }
            } catch (RuntimeException failure) {
                if (recover == null) throw failure;
                recover.accept(failure);
            }
            who.headBeforeBoatPosition = (float)head.getAsDouble();
        }
    }

    static <T> boolean handLight(T previous, T light, java.util.function.Function<T, Object> item,
                                java.util.function.Predicate<T> empty, Consumer<T> set) {
        if (item.apply(previous) == item.apply(light)) return false;
        set.accept(light);
        return empty.test(previous) && !empty.test(light);
    }

    static <T> T held(boolean offhand, T equipped, boolean empty, BoryaEntity who, Supplier<T> light) {
        return offhand && empty && who.clientWorld() && who.isAlive() ? light.get() : equipped;
    }

    static int rotationSpeed(BoryaEntity who, IntSupplier vanilla) {
        return who.eyes() != null && who.eyes().placesHead() ? who.eyes().getHeadRotSpeed() : vanilla.getAsInt();
    }

    static boolean collision(BoryaEntity who, BooleanSupplier vanilla) {
        return !who.cramped() && vanilla.getAsBoolean();
    }

    static void push(BoryaEntity who, Runnable vanilla) {
        if (!who.cramped()) vanilla.run();
    }

    static void inspect(BoryaEntity who, Runnable show) {
        who.inspectsTo = who.walkAge() + 2;
        if (!who.inspects()) show.run();
    }

    static void hunt(float current, float next, Consumer<Float> set) {
        if (Math.abs(current - next) >= 0.02F) set.accept(next);
    }

    static String scarf(int index) {
        String[] scarves = CompanionState.SCARVES;
        return index >= 0 && index < scarves.length ? scarves[index] : "";
    }

    static void preview(BoryaEntity who, Runnable show) {
        if (who.clientWorld()) show.run();
    }

    static void style(BoryaEntity who, String name, IntUnaryOperator random, IntConsumer coat,
                      Consumer<String> rename, Runnable skin) {
        if (who.looks.acceptName(who.hasCustomName(), who.coat())) coat.accept(random.applyAsInt(16));
        rename.accept(name.isEmpty() ? null : name);
        skin.run();
    }

    static boolean showLight(BoryaEntity who, BooleanSupplier empty) {
        return who.clientWorld() && !empty.getAsBoolean();
    }

    static boolean cramped(BooleanSupplier narrow, BooleanSupplier underground, DoublePredicate near) {
        return narrow.getAsBoolean() && underground.getAsBoolean() && near.test(CompanionState.UNDER_GROUND_TOWARD_YOU_DAT);
    }

    static double ridingOffset(boolean boat, DoubleSupplier vanilla) {
        return boat ? -0.35 : vanilla.getAsDouble();
    }

    static boolean snap(BoryaEntity who, DoubleSupplier distanceSquared) {
        return snap(who.clientWorld(), distanceSquared);
    }

    static boolean snap(boolean client, DoubleSupplier distanceSquared) {
        double threshold = CompanionState.JUMP_WITHOUT_FLIGHT;
        return client && distanceSquared.getAsDouble() > threshold * threshold;
    }

    static void vein(BoryaEntity who, float seconds, Consumer<Float> hold, IntConsumer pulse) {
        if (who.clientWorld()) return;
        hold.accept(Math.max(1.2F, seconds));
        pulse.accept(who.veinNumber() + 1);
    }

    static void expressions(BoryaEntity who, boolean clearLook, boolean cramped,
                            Consumer<Boolean> looks, Consumer<Boolean> tight) {
        if (clearLook && who.inspects()) looks.accept(false);
        if (cramped != who.cramped()) tight.accept(cramped);
    }
}
