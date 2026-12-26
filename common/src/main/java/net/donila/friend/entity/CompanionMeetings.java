package net.donila.friend.entity;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.mind.Settings;
import net.donila.friend.task.Spots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A short scene between idle companions. The regular task remains in place while the scene runs. */
public final class CompanionMeetings {
    private static final int RANGE = 10;
    private static final int COOLDOWN_TICKS = 1200;
    private static final int GREETING_TICKS = 65;
    private static final int SCENE_TICKS = 174;
    private long next;
    private long nextSearch;
    private long nextVisitor;
    private int nextGame;
    private Scene scene;

    public boolean tick(BoryaEntity who) {
        long time = who.level().getGameTime();
        if (scene != null) {
            if (!scene.valid()) {
                scene.finish();
                return false;
            }
            if (scene.first == who) scene.play(time);
            return scene != null;
        }
        if (who.ownerId().isEmpty() || who.isNoAi() || time < next || time < nextSearch || !who.onGround() || !enabled()) return false;
        nextSearch = time + 5;
        if (!ready(who)) return false;
        BoryaEntity partner = null;
        double best = RANGE * RANGE;
        for (BoryaEntity other : who.level().getEntitiesOfClass(BoryaEntity.class, who.getBoundingBox().inflate(RANGE))) {
            if (other == who || other.meetings.scene != null || other.meetings.next > time
                    || !other.onGround() || !ready(other) || other.bubble().say() || !who.hasLineOfSight(other)) continue;
            double distance = who.distanceToSqr(other);
            if (distance < best) {
                best = distance;
                partner = other;
            }
        }
        if (who.bubble().say()) return false;
        if (partner == null) {
            nextSearch = time + 20;
            if (time < nextVisitor) return false;
            Player visitor = who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), RANGE,
                entity -> entity instanceof Player player && eligible(player) && !who.isOwnedBy(player) && who.hasLineOfSight(player));
            if (visitor != null) {
                nextVisitor = time + COOLDOWN_TICKS;
                who.startGesture(BoryaGesture.WAVE);
                who.bubble().say2("О, привет! Ты к нам в гости?", "спокойно", this);
            } else {
                nextSearch = time + 40;
            }
            return false;
        }
        next = time + COOLDOWN_TICKS;
        Scene meeting = new Scene(who, partner, time, Game.values()[nextGame++ % Game.values().length]);
        scene = meeting;
        partner.meetings.scene = meeting;
        partner.meetings.next = time + COOLDOWN_TICKS;
        who.startGesture(BoryaGesture.WAVE);
        partner.startGesture(BoryaGesture.WAVE);
        who.bubble().say2("Привет, поиграем?", "спокойно", this);
        partner.bubble().say2("Давай, только недолго.", "спокойно", partner.meetings);
        return true;
    }

    void cancel() {
        if (scene != null) scene.finish();
    }

    private static boolean enabled() {
        return Settings.get().companionMeetings;
    }

    private static boolean eligible(Player player) {
        return player != null && player.isAlive() && !player.isSpectator();
    }

    private static boolean ready(BoryaEntity who) {
        Player owner = who.ownerId().map(who.level()::getPlayerByUUID).orElse(null);
        try (var scope = net.donila.friend.skills.WorldSkills.activate(who)) {
            return !who.isNoAi() && ownedAndNear(who, owner) && who.freeForMeeting();
        }
    }

    private static boolean ownedAndNear(BoryaEntity who, Player owner) {
        return eligible(owner) && who.distanceToSqr(owner) <= 24 * 24;
    }

    private enum Game { DANCE, TAG, HIDE }

    private record Scene(BoryaEntity first, BoryaEntity second, long start, Game game) {
        boolean valid() {
            return first.level() == second.level() && !first.isRemoved() && !second.isRemoved()
                && first.distanceToSqr(second) <= 20 * 20 && ready(first) && ready(second) && enabled();
        }

        void play(long now) {
            long elapsed = now - start;
            if (elapsed >= SCENE_TICKS) {
                finish();
                return;
            }
            if (elapsed == GREETING_TICKS) {
                first.bubble().fallSilent();
                first.bubble().say2(switch (game) {
                    case DANCE -> "Смотри, какой танец!";
                    case TAG -> "Догоняй!";
                    case HIDE -> "Я спрячусь, а ты ищи!";
                }, "спокойно", first.meetings);
            }
            if (elapsed < GREETING_TICKS || (elapsed - GREETING_TICKS) % 20 != 0) return;
            switch (game) {
                case DANCE -> {
                    first.startGesture(BoryaGesture.DANCE);
                    second.startGesture(BoryaGesture.DANCE);
                }
                case TAG -> {
                    boolean switchRoles = elapsed >= GREETING_TICKS + 40;
                    BoryaEntity runner = switchRoles ? second : first;
                    BoryaEntity chaser = switchRoles ? first : second;
                    move(runner, runner.blockPosition(), 3, 5);
                    move(chaser, runner.blockPosition(), 1, 2);
                }
                case HIDE -> {
                    if (elapsed == GREETING_TICKS) {
                        ServerLevel level = (ServerLevel)first.level();
                        BlockPos hidingPlace = Spots.near(level, Spots.of(level), first.blockPosition(),
                            4, 7, 1, 1, first.blockPosition(), first.getBbHeight(), pos ->
                                level.clip(new ClipContext(second.getEyePosition(), Vec3.atBottomCenterOf(pos).add(0, first.getEyeHeight(), 0),
                                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, second)).getType() == HitResult.Type.BLOCK);
                        if (hidingPlace != null) first.sendTo(hidingPlace);
                        else move(first, first.blockPosition(), 4, 7);
                    }
                    if (elapsed >= GREETING_TICKS + 40) move(second, first.blockPosition(), 1, 2);
                }
            }
        }

        void finish() {
            first.meetings.scene = null;
            second.meetings.scene = null;
            first.stop();
            second.stop();
            if (first.bubble().my(first.meetings)) first.bubble().fallSilent();
            if (second.bubble().my(second.meetings)) second.bubble().fallSilent();
        }
    }

    private static void move(BoryaEntity who, BlockPos center, int inner, int outer) {
        ServerLevel level = (ServerLevel)who.level();
        BlockPos target = Spots.near(level, Spots.of(level), center, inner, outer, 1, 1, who.blockPosition(), who.getBbHeight());
        if (target != null && level.isLoaded(target) && level.getFluidState(target).isEmpty()) who.sendTo(target);
    }
}
