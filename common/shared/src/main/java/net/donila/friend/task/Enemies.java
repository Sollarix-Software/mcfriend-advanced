package net.donila.friend.task;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Enemies extends ThreatWatch<Entity, Mob, Player, Vec3, BlockPos> {
    @Override boolean server(BoryaEntity who) { return !who.level().isClientSide; }
    @Override long time(BoryaEntity who) { return who.level().getGameTime(); }
    @Override int age(BoryaEntity who) { return who.tickCount; }
    @Override UUID id(Mob m) { return m.getUUID(); }
    @Override boolean alive(Mob m) { return m.isAlive(); }
    @Override boolean dead(Mob m) { return m.isDeadOrDying(); }
    @Override boolean hidden(Mob m) { return m.isInvisible(); }
    @Override boolean removed(Mob m) { return m.isRemoved(); }
    @Override boolean sameWorld(BoryaEntity who, Mob m) { return m.level() == who.level(); }
    @Override boolean fusing(Mob m) { return hisses(m); }
    @Override boolean ranged(Mob m) { return arrow2(m); }
    @Override double weaponRange(Mob m) { return beatTo(m); }
    @Override Object target(Mob m) { return Threat.onPrepWhomGen(m); }
    @Override boolean canSee(Mob m, BoryaEntity who) { return m.hasLineOfSight(who); }
    @Override boolean visible(BoryaEntity who, Mob m) { return Sights.sawParts2(who, m); }
    @Override boolean ahead(BoryaEntity who, Mob m) { return Sights.sawPartsAhead(who, m); }
    @Override double squared(Mob m, BoryaEntity who) { return m.distanceToSqr(who); }
    @Override double distance(Mob m, BoryaEntity who) { return m.distanceTo(who); }
    @Override boolean hasVoice(Mob m) { return m instanceof Voice; }
    @Override long sound(Mob m) { return ((Voice)m).mcfriend$sounded(); }
    @Override Vec3 eye(Mob m) { return m.getEyePosition(); }
    @Override Vec3 position(Mob m) { return m.position(); }
    @Override double x(Vec3 position) { return position.x; }
    @Override double z(Vec3 position) { return position.z; }
    @Override List<Mob> scan(BoryaEntity who) { return who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(SEARCH), m -> angry(m) && m.distanceToSqr(who) <= SEARCH * SEARCH); }
    @Override Mob attacker(BoryaEntity who) {
        LivingEntity last = who.getLastHurtByMob();
        return recentAttacker(last instanceof Mob ? (Mob)last : null, who.tickCount - who.getLastHurtByMobTimestamp(), Enemies::angry);
    }

    public static BoryaEntity nearestBorya(Mob mob, TargetingConditions condition, AABB area, double x, double y, double z) {
        List<BoryaEntity> candidates = mob.level().getEntitiesOfClass(BoryaEntity.class, area,
            borya -> Foe.hidBehind(borya) == null);
        try {
            return (BoryaEntity) mob.level().getNearestEntity(candidates, condition, mob, x, y, z);
        } catch (ClassCastException incompatiblePlayerSelector) {
            if (!playerSelectorMismatch(incompatiblePlayerSelector, Player.class,
                    net.minecraft.server.level.ServerPlayer.class)) throw incompatiblePlayerSelector;
            return null;
        }
    }

    public static boolean nearestOther(Mob mob, LivingEntity goals2, TargetingConditions condition) {
        double x = mob.getX(), y = mob.getEyeY(), z = mob.getZ();
        return alternative(goals2, goals2 instanceof Player,
            () -> mob.level().getNearestPlayer(condition, mob, x, y, z),
            () -> {
                double far = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                return nearestBorya(mob, condition, mob.getBoundingBox().inflate(far, 4.0, far), x, y, z);
            },
            target -> target.distanceToSqr(x, y, z));
    }

    public static boolean angry(Mob m) {
        return hostileNow(ErrandWorld.active(m), () -> m.getTags().contains("mcfriend_povtor"),
            () -> Threat.threat(m), m instanceof Enemy,
            () -> m instanceof NeutralMob neutral && !neutral.isAngry());
    }

    static boolean notHostileNow(Mob m) {
        return calmSpider(m instanceof Spider, () -> Threat.onPrepWhomGen(m) == null, () -> m.getLightLevelDependentMagicValue());
    }

    public static String group(Mob m) {
        if (m instanceof Zombie) {
            return ZOMBIE;
        } else if (m instanceof AbstractSkeleton) {
            return SKELETON;
        } else if (m instanceof Spider) {
            return SPIDER;
        } else if (m instanceof Creeper) {
            return CREEPER;
        } else if (m instanceof Witch) {
            return WITCH;
        } else if (m instanceof Raider && !(m instanceof Ravager)) {
            return RAIDER;
        } else if (m instanceof Slime) {
            return SLIME;
        } else if (m instanceof EnderMan) {
            return ENDERMAN;
        } else if (m instanceof Phantom) {
            return PHANTOM;
        } else {
            return m instanceof Enemy ? "" : BEAST;
        }
    }

    public static Set<String> aboutIt(Mob m) {
        if (m == null) return java.util.Collections.emptySet();
        String detail = null;
        if (m instanceof Pillager) detail = CROSSBOW;
        else if (m instanceof Vindicator) detail = AXE;
        else if (m.getType() == EntityType.ZOMBIE || m.getType() == EntityType.ZOMBIE_VILLAGER) detail = GREEN;
        else if (m instanceof Drowned) detail = DROWNED;
        else if (m instanceof Evoker) detail = EVOKER;
        return tags(group(m), detail, m.getMainHandItem().is(Items.TRIDENT));
    }

    public static boolean hisses(Mob m) {
        return m instanceof Creeper creeper && creeper.isAlive() && (creeper.getSwellDir() > 0 || creeper.isIgnited());
    }

    public static boolean arrow2(Mob m) {
        return armed(m instanceof RangedAttackMob, m instanceof Witch,
            () -> weapon(m.getMainHandItem().getItem()), () -> weapon(m.getOffhandItem().getItem()));
    }

    private static boolean weapon(Item what) {
        return what instanceof ProjectileWeaponItem || what instanceof TridentItem;
    }

    static double beatTo(Mob m) {
        Item in = m.getMainHandItem().getItem();
        return attackRange(in instanceof BowItem, in instanceof CrossbowItem);
    }

    double height(Mob mob) { return mob.getY(); }
    boolean playerSees(Player you, Mob mob) { return you.hasLineOfSight(mob); }
    boolean sameDimension(Mob mob, Entity entity) { return mob.level() == entity.level(); }
    double distanceFrom(Mob mob, Entity entity) { return mob.distanceTo(entity); }
    BlockPos feet(Mob mob) { return mob.blockPosition(); }
    double playerSquared(Mob mob, Player you) { return mob.distanceToSqr(you); }
    Player owner(BoryaEntity who, double radius) { return who.nearbyOwner(radius); }
    Player asPlayer(Object target) { return target instanceof Player ? (Player)target : null; }
    UUID playerId(Player player) { return ErrandWorld.id(player); }
    boolean activePlayer(BoryaEntity who, Player player) { return ErrandWorld.activePlayer(who, player); }
    double playerRange(BoryaEntity who, Player player) { return who.distanceTo(player); }
    boolean closeRange(Mob mob) { return Confidence.RULES.close(mob); }
    int attackAge(Player you) { return you.tickCount - you.getLastHurtMobTimestamp(); }
    Mob lastAttacked(Player you) {
        LivingEntity victim = you.getLastHurtMob();
        return victim instanceof Mob ? (Mob)victim : null;
    }
    boolean behind(Player you, Mob mob) { return behindUs(you, mob); }
    boolean seesPlayer(Mob mob, Player you) { return mob.hasLineOfSight(you); }
    boolean engaged(BoryaEntity who, Mob mob) { return Fight.beat2(who, mob); }
    boolean hostile(Mob mob) { return angry(mob); }
    boolean aheadPlayer(BoryaEntity who, Player you) { return Sights.sawPartsAhead(who, you); }
    boolean manageable(BoryaEntity who, Mob mob) { return Confidence.RULES.canManage(who, mob); }
    String species(Mob mob) { return mob.getType().getDescription().getString(); }
    void afterBrawl(BoryaEntity who, Player you) { who.afterBrawl(you); }
    boolean turns(BoryaEntity who, Mob mob) { return Foe.turns(who, mob); }
    Set<String> details(Mob mob) { return aboutIt(mob); }
    void flinch(BoryaEntity who, Mob mob) { who.eyes().flinch(eye(mob), 2); }
    boolean visiblePlayer(BoryaEntity who, Player you) { return Sights.sawParts2(who, you); }
    void guard(BoryaEntity who, Entity entity) { who.eyes().guards2(entity); }
    String name(Mob mob) { return mob.getName().getString(); }

    static boolean behindUs(Player you, Mob m) {
        Vec3 gaze = you.getViewVector(1.0F);
        return behindPlayer(gaze.x, gaze.z, m.getX() - you.getX(), m.getZ() - you.getZ());
    }

    public interface Voice {
        long mcfriend$sounded();
    }

    public interface Goal {
        boolean mcfriend$onPrepPlayer();

        TargetingConditions mcfriend$condition();
    }
}
