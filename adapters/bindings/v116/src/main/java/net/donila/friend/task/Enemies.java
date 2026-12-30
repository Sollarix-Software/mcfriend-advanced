/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Confidence;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class Enemies extends ThreatWatch<Entity, MobEntity, PlayerEntity, Vec3d, BlockPos> {
    @Override boolean server(BoryaEntity who) { return !who.getEntityWorld().isClient; }
    @Override long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    @Override int age(BoryaEntity who) { return who.age; }
    @Override UUID id(MobEntity m) { return m.getUuid(); }
    @Override boolean alive(MobEntity m) { return m.isAlive(); }
    @Override boolean dead(MobEntity m) { return m.isDead(); }
    @Override boolean hidden(MobEntity m) { return m.isInvisible(); }
    @Override boolean removed(MobEntity m) { return m.removed; }
    @Override boolean sameWorld(BoryaEntity who, MobEntity m) { return m.getEntityWorld() == who.getEntityWorld(); }
    @Override boolean fusing(MobEntity m) { return hisses(m); }
    @Override boolean ranged(MobEntity m) { return arrow2(m); }
    @Override double weaponRange(MobEntity m) { return beatTo(m); }
    @Override Object target(MobEntity m) { return Threat.onPrepWhomGen(m); }
    @Override boolean canSee(MobEntity m, BoryaEntity who) { return m.canSee(who); }
    @Override boolean visible(BoryaEntity who, MobEntity m) { return Sights.sawParts2(who, m); }
    @Override boolean ahead(BoryaEntity who, MobEntity m) { return Sights.sawPartsAhead(who, m); }
    @Override double squared(MobEntity m, BoryaEntity who) { return m.squaredDistanceTo(who); }
    @Override double distance(MobEntity m, BoryaEntity who) { return m.distanceTo(who); }
    @Override boolean hasVoice(MobEntity m) { return m instanceof Voice; }
    @Override long sound(MobEntity m) { return ((Voice)m).mcfriendSounded(); }
    @Override Vec3d eye(MobEntity m) { return new Vec3d(m.getX(), m.getEyeY(), m.getZ()); }
    @Override Vec3d position(MobEntity m) { return m.getPos(); }
    @Override double x(Vec3d position) { return position.x; }
    @Override double z(Vec3d position) { return position.z; }
    @Override List<MobEntity> scan(BoryaEntity who) { return who.getEntityWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(SEARCH), m -> angry(m) && m.squaredDistanceTo(who) <= SEARCH * SEARCH); }
    @Override MobEntity attacker(BoryaEntity who) {
        LivingEntity last = who.getAttacker();
        return recentAttacker(last instanceof MobEntity ? (MobEntity)last : null, who.age - who.getLastAttackedTime(), Enemies::angry);
    }

    public static BoryaEntity nearestBorya(MobEntity mob, TargetPredicate condition, Box area, double x, double y, double z) {
        List<BoryaEntity> candidates = mob.getEntityWorld().getEntitiesByClass(BoryaEntity.class, area,
            borya -> Foe.hidBehind(borya) == null);
        try {
            return (BoryaEntity) mob.getEntityWorld().getClosestEntity(candidates, condition, mob, x, y, z);
        } catch (ClassCastException incompatiblePlayerSelector) {
            if (!playerSelectorMismatch(incompatiblePlayerSelector, PlayerEntity.class,
                    net.minecraft.server.network.ServerPlayerEntity.class)) throw incompatiblePlayerSelector;
            return null;
        }
    }

    public static boolean nearestOther(MobEntity mob, LivingEntity goals2, TargetPredicate condition) {
        double x = mob.getX(), y = mob.getEyeY(), z = mob.getZ();
        return alternative(goals2, goals2 instanceof PlayerEntity,
            () -> mob.getEntityWorld().getClosestPlayer(condition, mob, x, y, z),
            () -> {
                double far = mob.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE);
                return nearestBorya(mob, condition, mob.getBoundingBox().expand(far, 4.0, far), x, y, z);
            },
            target -> target.squaredDistanceTo(x, y, z));
    }

    public static boolean angry(MobEntity m) {
        return hostileNow(ErrandWorld.active(m), () -> m.getScoreboardTags().contains("mcfriend_povtor"),
            () -> Threat.threat(m), m instanceof Monster,
            () -> m instanceof Angerable && !((Angerable)m).hasAngerTime());
    }

    static boolean notHostileNow(MobEntity m) {
        return calmSpider(m instanceof SpiderEntity, () -> Threat.onPrepWhomGen(m) == null, () -> m.getBrightnessAtEyes());
    }

    public static String group(MobEntity m) {
        if (m instanceof ZombieEntity) {
            return ZOMBIE;
        }
        if (m instanceof AbstractSkeletonEntity) {
            return SKELETON;
        }
        if (m instanceof SpiderEntity) {
            return SPIDER;
        }
        if (m instanceof CreeperEntity) {
            return CREEPER;
        }
        if (m instanceof WitchEntity) {
            return WITCH;
        }
        if (m instanceof RaiderEntity && !(m instanceof RavagerEntity)) {
            return RAIDER;
        }
        if (m instanceof SlimeEntity) {
            return SLIME;
        }
        if (m instanceof EndermanEntity) {
            return ENDERMAN;
        }
        if (m instanceof PhantomEntity) {
            return PHANTOM;
        }
        return m instanceof Monster ? "" : BEAST;
    }

    public static Set<String> aboutIt(MobEntity m) {
        if (m == null) return java.util.Collections.emptySet();
        String detail = null;
        if (m instanceof PillagerEntity) detail = CROSSBOW;
        else if (m instanceof VindicatorEntity) detail = AXE;
        else if (m.getType() == EntityType.ZOMBIE || m.getType() == EntityType.ZOMBIE_VILLAGER) detail = GREEN;
        else if (m instanceof DrownedEntity) detail = DROWNED;
        else if (m instanceof EvokerEntity) detail = EVOKER;
        return tags(group(m), detail, m.getMainHandStack().getItem() == Items.TRIDENT);
    }

    public static boolean hisses(MobEntity m) {
        CreeperEntity creeper;
        return m instanceof CreeperEntity && (creeper = (CreeperEntity)m).isAlive() && (creeper.getFuseSpeed() > 0 || creeper.isIgnited());
    }

    public static boolean arrow2(MobEntity m) {
        return armed(m instanceof RangedAttackMob, m instanceof WitchEntity,
            () -> weapon(m.getMainHandStack().getItem()), () -> weapon(m.getOffHandStack().getItem()));
    }

    private static boolean weapon(Item what) {
        return what instanceof RangedWeaponItem || what instanceof TridentItem;
    }

    static double beatTo(MobEntity m) {
        Item in = m.getMainHandStack().getItem();
        return attackRange(in instanceof BowItem, in instanceof CrossbowItem);
    }

    double height(MobEntity mob) { return mob.getY(); }
    boolean playerSees(PlayerEntity you, MobEntity mob) { return you.canSee(mob); }
    boolean sameDimension(MobEntity mob, Entity entity) { return mob.getEntityWorld() == entity.getEntityWorld(); }
    double distanceFrom(MobEntity mob, Entity entity) { return mob.distanceTo(entity); }
    BlockPos feet(MobEntity mob) { return mob.getBlockPos(); }
    double playerSquared(MobEntity mob, PlayerEntity you) { return mob.squaredDistanceTo(you); }
    PlayerEntity owner(BoryaEntity who, double radius) { return who.nearbyOwner(radius); }
    PlayerEntity asPlayer(Object target) { return target instanceof PlayerEntity ? (PlayerEntity)target : null; }
    UUID playerId(PlayerEntity player) { return ErrandWorld.id(player); }
    boolean activePlayer(BoryaEntity who, PlayerEntity player) { return ErrandWorld.activePlayer(who, player); }
    double playerRange(BoryaEntity who, PlayerEntity player) { return who.distanceTo(player); }
    boolean closeRange(MobEntity mob) { return Confidence.RULES.close(mob); }
    int attackAge(PlayerEntity you) { return you.age - you.getLastAttackTime(); }
    MobEntity lastAttacked(PlayerEntity you) {
        LivingEntity victim = you.getAttacking();
        return victim instanceof MobEntity ? (MobEntity)victim : null;
    }
    boolean behind(PlayerEntity you, MobEntity mob) { return behindUs(you, mob); }
    boolean seesPlayer(MobEntity mob, PlayerEntity you) { return mob.canSee(you); }
    boolean engaged(BoryaEntity who, MobEntity mob) { return Fight.beat2(who, mob); }
    boolean hostile(MobEntity mob) { return angry(mob); }
    boolean aheadPlayer(BoryaEntity who, PlayerEntity you) { return Sights.sawPartsAhead(who, you); }
    boolean manageable(BoryaEntity who, MobEntity mob) { return Confidence.RULES.canManage(who, mob); }
    String species(MobEntity mob) { return mob.getType().getName().getString(); }
    void afterBrawl(BoryaEntity who, PlayerEntity you) { who.afterBrawl(you); }
    boolean turns(BoryaEntity who, MobEntity mob) { return Foe.turns(who, mob); }
    Set<String> details(MobEntity mob) { return aboutIt(mob); }
    void flinch(BoryaEntity who, MobEntity mob) { who.eyes().flinch(eye(mob), 2); }
    boolean visiblePlayer(BoryaEntity who, PlayerEntity you) { return Sights.sawParts2(who, you); }
    void guard(BoryaEntity who, Entity entity) { who.eyes().guards2(entity); }
    String name(MobEntity mob) { return mob.getName().getString(); }

    static boolean behindUs(PlayerEntity you, MobEntity m) {
        Vec3d gaze = you.getRotationVec(1.0F);
        return behindPlayer(gaze.x, gaze.z, m.getX() - you.getX(), m.getZ() - you.getZ());
    }

    public static interface Voice {
        public long mcfriendSounded();
    }

    public static interface Goal {
        public boolean mcfriendOnPrepPlayer();

        public TargetPredicate mcfriendCondition();
    }
}

