package net.donila.friend.neoforge;

import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** No linkage to The Broken Script classes or access to its world data. */
final class BrokenScriptModule implements FriendModule {
    private static final String ID = "thebrokenscript";
    private final Map<BoryaEntity, Long> nextReaction = new WeakHashMap<>();

    static void register() {
        FriendModules.define(ID + ".remarks", "true");
        FriendModules.define(ID + ".retreat", "true");
        FriendModules.register(ID, ID, BrokenScriptModule::new);
    }

    @Override public String id() { return ID; }

    @Override public void tick(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel level) || who.tickCount % 20 != 0
                || who.inFaint() || who.isSleeping() || who.isPassenger() || who.perished()) return;
        var threats = level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(16),
                e -> e.isAlive() && ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace())
                        && who.hasLineOfSight(e));
        if (threats.isEmpty()) return;
        var player = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                        && who.allowsControl(p) && who.distanceToSqr(p) <= 24 * 24)
                .min(Comparator.comparingDouble(p -> who.distanceToSqr(p))).orElse(null);
        long now = level.getGameTime();
        if (now >= nextReaction.getOrDefault(who, 0L)) {
            nextReaction.put(who, now + 300);
            who.eyes().antic(5, 2.0F);
            if (player != null && FriendModules.option(ID + ".remarks", true)) {
                who.answer2(McFriend.id("broken_script_warning"), player);
            }
        }
        if (!FriendModules.option(ID + ".retreat", true) || who.ordered() || who.inJump()) return;
        var goal = who.goalsMove();
        if (goal != null && threats.stream().anyMatch(e -> e.distanceToSqr(Vec3.atCenterOf(goal)) < 36)) {
            who.stop();
        }
        if (player == null || who.distanceToSqr(player) <= 9 || !who.hasLineOfSight(player)) return;
        Vec3 toward = player.position().subtract(who.position());
        for (var threat : threats) {
            double t = threat.position().subtract(who.position()).dot(toward) / toward.lengthSqr();
            Vec3 closest = who.position().add(toward.scale(Math.clamp(t, 0.0, 1.0)));
            if (threat.distanceToSqr(closest) < 16 || threat.distanceToSqr(player) < 36) return;
        }
        if (!player.blockPosition().equals(who.goalsMove())) who.sendTo(player.blockPosition());
    }
}
