/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import net.minecraft.entity.damage.DamageSource;
import net.donila.friend.platform.Platform;
import net.minecraft.text.TranslatableText;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Gear;
import net.donila.friend.task.Confidence;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

public final class Fight extends BattleMoves<MobEntity, BlockPos, LivingEntity, PersistentProjectileEntity, ItemStack> {
    @Override Set<String> marks(BoryaEntity who, MobEntity m) { return Confidence.RULES.mark2(who, m); }
    @Override boolean targetsPlayer(MobEntity m) { return Threat.onPrepWhomGen(m) instanceof PlayerEntity; }
    @Override boolean close(MobEntity m) { return Confidence.RULES.close(m); }
    @Override boolean strongGolem(MobEntity m) { return golemWhole(m); }
    @Override boolean hasAttack(MobEntity m) { return m.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) != null; }
    @Override int scatter(BoryaEntity who) { return who.getEntityWorld().random.nextInt(41); }
    @Override LivingEntity nearby(BoryaEntity who) { return who.nearbyOwner(32.0); }
    @Override LivingEntity self(BoryaEntity who) { return who; }
    @Override boolean targetable(LivingEntity you) { return you.isAlive(); }
    @Override boolean living(LivingEntity target) { return target.isAlive(); }
    @Override double ownerDistance(BoryaEntity who, LivingEntity you) { return who.distanceTo(you); }
    @Override LivingEntity currentTarget(MobEntity m) { return m.getTarget(); }
    @Override void aim(MobEntity m, LivingEntity target) { m.setTarget(target); }
    @Override List<MobEntity> hostiles(BoryaEntity who) { return who.enemy().angry2(); }
    @Override BlockPos position(MobEntity m) { return m.getBlockPos(); }
    @Override boolean ranged(MobEntity m) { return Enemies.arrow2(m); }
    @Override boolean threatens(BoryaEntity who, MobEntity m) { return onPrepBorya2(who, m); }
    @Override boolean hasCrossbow(MobEntity m) { return crossbow(m); }
    @Override boolean loaded(MobEntity m) { return charged(m); }
    @Override boolean drawing(MobEntity m) { return m.isUsingItem() && m.getActiveItem().getItem() == Items.BOW; }
    @Override int drawTime(MobEntity m) { return m.getItemUseTime(); }
    @Override boolean obstructed(BoryaEntity who, MobEntity m) { return onPrepLine(who, m); }
    @Override double squared(BlockPos from, BlockPos to) { return from.getSquaredDistance(to); }
    @Override void send(BoryaEntity who, BlockPos to) { who.sendTo(to); }
    @Override boolean safeLeap(BoryaEntity who, MobEntity m, int delay) { return willManage(who, (CreeperEntity) m, delay); }
    @Override boolean overhead(BoryaEntity who) {
        BlockPos up = who.getBlockPos().up(2);
        return Terrain.passable(who.getEntityWorld(), up) && Terrain.passable(who.getEntityWorld(), up.up());
    }
    @Override void launch(BoryaEntity who) {
        who.setSprinting(false);
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
        who.getJumpControl().setActive();
        this.jumpOnPrep = who.getBlockPos();
    }
    @Override boolean descending(BoryaEntity who) { return who.getVelocity().y < 0.0; }
    @Override void returnAfterJump(BoryaEntity who, MobEntity m) { Fear.backInJump(who, m, jumpOnPrep); }
    @Override double x(MobEntity m) { return m.getX(); }
    @Override double z(MobEntity m) { return m.getZ(); }
    @Override BlockPos cell(double x, double y, double z) { return new BlockPos(x, y, z); }
    @Override boolean faceToward(BoryaEntity who, MobEntity m, BlockPos to) { return Fear.faceSkinToward(who, m, to); }
    @Override float yaw(double z, double x) { return (float)(MathHelper.atan2(z, x) * 180.0F / (float)Math.PI) - 90.0F; }
    @Override void describe(BoryaEntity who, MobEntity m, int tick, String text) { ActionLog.aside(who, m, tick, text); }
    @Override void stepUp(BoryaEntity who) { who.setSprinting(false); who.getJumpControl().setActive(); }
    @Override double walkingSpeed(BoryaEntity who) { return who.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED); }
    @Override void sidestep(BoryaEntity who, float faceSkin, float AHEAD, double scale) {
        who.yaw = faceSkin;
        who.setBodyYaw(faceSkin);
        who.move(AHEAD, this.asideSides, scale);
    }
    @Override boolean graze(BoryaEntity who, MobEntity m, float corner2) {
        m.yaw = corner2;
        m.setHeadYaw(corner2);
        m.setBodyYaw(corner2);
        m.swingHand(Hand.MAIN_HAND);
        return m.tryAttack((Entity)who);
    }

    private BlockPos jumpOnPrep = BlockPos.ORIGIN;

    @Override UUID id(MobEntity m) { return m.getUuid(); }
    @Override String group(MobEntity m) { return Enemies.group(m); }
    @Override String mobName(MobEntity m) { return m.getName().getString(); }
    @Override Set<String> about(MobEntity m) { return Enemies.aboutIt(m); }
    @Override boolean alive(MobEntity m) { return m.isAlive(); }
    @Override float health(MobEntity m) { return m.getHealth(); }
    @Override boolean hissing(MobEntity m) { return Enemies.hisses(m); }
    @Override boolean canEscape(BoryaEntity who, MobEntity m) { return willManage(who, (CreeperEntity) m); }
    @Override LivingEntity target(MobEntity m) { return Threat.onPrepWhomGen(m); }
    @Override double strength(BoryaEntity who, MobEntity m) { return Confidence.RULES.strength(who, m); }
    @Override double sum(BoryaEntity who, MobEntity m) { return Confidence.RULES.sum(who, m); }
    @Override float hunting(BoryaEntity who, MobEntity m) { return strengthHunt(who, m); }
    @Override void face(BoryaEntity who, MobEntity m) { Fear.body(who, m); }
    @Override void guard(BoryaEntity who, MobEntity m) { who.eyes().guards2(m); }
    @Override void notice(BoryaEntity who, MobEntity m) { who.enemy().noticed(m); }
    @Override void focus(BoryaEntity who, MobEntity m) {
        who.eyes().look2(m);
        who.enemy().guards2(m);
    }
    @Override void drawSword(BoryaEntity who, MobEntity m) { who.gear().tookOutSword(who, m); }
    @Override void returnSword(BoryaEntity who, MobEntity m) { who.gear().returnSword(who, m); }
    @Override void stopUse(BoryaEntity who) { who.clearActiveItem(); }

    public static boolean waitBlast(Entity who2, long whenName) {
        return recentBlast(who2 == null ? null : who2.getUuid(), whenName);
    }

    public static void register() {
        Platform.get().events().livingDamaged((who2, fromWhere, base, howMany, block) -> {
            if (who2 instanceof MobEntity && fromWhere.getAttacker() instanceof PlayerEntity) {
                playerDamaged(who2.getUuid(), howMany);
                if (howMany > 0 && who2 instanceof net.minecraft.entity.mob.Monster
                        && ((MobEntity)who2).getTarget() instanceof BoryaEntity) {
                    net.donila.friend.entity.LivingSocial.defended((BoryaEntity)((MobEntity)who2).getTarget(),
                        fromWhere.getAttacker().getUuid());
                }
            }
        });
        Platform.get().events().livingDeath((who2, fromWhere) -> {
            if (who2 instanceof MobEntity) victory(who2.getUuid(), new Victim((MobEntity)who2));
        });
    }

    static final class Victim {
        final MobEntity mob;
        Victim(MobEntity mob) { this.mob = mob; }
        boolean golem() { return mob instanceof IronGolemEntity; }
    }

    static void celebrate(BoryaEntity who) {
        ServerWorld world3 = (ServerWorld) who.getEntityWorld();
        world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
    }

    static Iterable<? extends PlayerEntity> audience(BoryaEntity who) {
        return ((ServerWorld) who.getEntityWorld()).getPlayers();
    }

    static void announce(PlayerEntity player, int levelN) {
        player.sendMessage((Text)new TranslatableText((String)"mcfriend.fight.level", (Object[])new Object[]{levelN}), true);
        player.playSound(SoundEvents.BLOCK_GLASS_STEP, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.playSound((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 0.8f, 1.0f);
        player.sendMessage((Text)new TranslatableText((String)"mcfriend.fight.level_chat", (Object[])new Object[]{levelN, new TranslatableText((String)"key.mcfriend.skills")}).formatted(Formatting.GREEN), false);
    }

    static boolean onPrepHimOnTheWayThere(BoryaEntity who) {
        return who.enemy().immediateThreat(who) || who.hurtTime > 0 && who.getAttacker() instanceof Monster;
    }

    static boolean disabled(BoryaEntity who) {
        return who.getScoreboardTags().contains(WITHOUT_BRAWL);
    }

    static boolean willTake(BoryaEntity who, MobEntity m) {
        return who.enemy().mayEngage(who, m);
    }

    @Override
    protected long gameTime(BoryaEntity who) { return who.getEntityWorld().getTime(); }

    @Override
    protected boolean valid(BoryaEntity who, MobEntity mob) {
        return mob.isAlive() && mob.getEntityWorld() == who.getEntityWorld();
    }

    @Override
    protected double distance(BoryaEntity who, MobEntity mob) { return mob.distanceTo(who); }

    @Override
    protected boolean engaged(MobEntity mob) { return Threat.onPrepWhomGen(mob) != null; }

    @Override
    protected boolean visible(BoryaEntity who, MobEntity mob) { return who.enemy().saw2(mob); }

    @Override
    protected MobEntity threat(BoryaEntity who) { return who.enemy().aim(who); }

    @Override
    protected MobEntity ownerTarget(BoryaEntity who) {
        return who.enemy().protectOwner(who, beat);
    }

    static float strengthHunt(BoryaEntity who, MobEntity m) {
        double sum = Confidence.RULES.sum(who, m);
        return huntingPower(sum, () -> Confidence.RULES.stock(who, Confidence.RULES.arrowOnAccount(who, m), m));
    }

    @Override
    boolean grounded(BoryaEntity who) { return who.isOnGround(); }

    @Override
    boolean lineOfSight(BoryaEntity who, MobEntity m) { return who.canSee(m); }

    @Override
    boolean creeper(MobEntity m) { return m instanceof CreeperEntity; }

    @Override
    void stepBack(BoryaEntity who, MobEntity m) { Fear.stepBack(who, m); }

    @Override
    void putAwayBow(BoryaEntity who, MobEntity m) {
        if (who.isUsingItem() && who.getActiveItem().getItem() == Items.BOW) who.clearActiveItem();
        who.gear().byTakeBow(who, m);
    }

    @Override
    void draw(BoryaEntity who) { who.setCurrentHand(Hand.MAIN_HAND); }

    BlockPos destination(BoryaEntity who) { return who.goalsMove(); }
    BlockPos feet(BoryaEntity who) { return who.getBlockPos(); }
    BlockPos retreat(BoryaEntity who, MobEntity mob, double radius) { return Foe.awayOffFrom(who, mob, radius, 0); }
    BlockPos surface(BoryaEntity who, int x, int z) {
        return new BlockPos(x, who.getEntityWorld().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }
    void sendRetreat(BoryaEntity who, BlockPos to) { who.WalkTo(to); }
    void logBounce(BoryaEntity who, MobEntity mob, BlockPos to) { ActionLog.bounce(who, mob, to); }
    int blockY(BlockPos pos) { return pos.getY(); }
    double sine(float angle) { return MathHelper.sin(angle); }
    double cosine(float angle) { return MathHelper.cos(angle); }
    BlockPos ground(BoryaEntity who, int x, int z) {
        return Spots.ground(who.getEntityWorld(), x, z, feetY(who), 2, 1, who.getHeight());
    }
    boolean burning(BoryaEntity who, BlockPos pos) {
        return Terrain.burning(who.getEntityWorld(), pos) || Terrain.burning(who.getEntityWorld(), pos.down());
    }
    boolean mobile(MobEntity mob) { return !mob.isAiDisabled(); }
    double vx(MobEntity mob) { return mob.getX() - mob.prevX; }
    double vz(MobEntity mob) { return mob.getZ() - mob.prevZ; }
    double movementSpeed(MobEntity mob) { return mob.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED); }
    boolean intersects(BoryaEntity who, MobEntity mob, double dx, double dz, double margin) {
        return mob.getBoundingBox().offset(dx, 0.0, dz).expand(margin, 0.0, margin).intersects(who.getBoundingBox());
    }
    boolean using(MobEntity mob) { return mob.isUsingItem(); }
    List<PersistentProjectileEntity> projectiles(BoryaEntity who, double range, java.util.function.Predicate<PersistentProjectileEntity> filter) {
        return who.getEntityWorld().getEntitiesByClass(PersistentProjectileEntity.class, who.getBoundingBox().expand(range), filter);
    }
    MobEntity shooter(PersistentProjectileEntity arrow) {
        Entity owner = arrow.getOwner();
        return owner instanceof MobEntity ? (MobEntity)owner : null;
    }
    boolean angry(MobEntity mob) { return Enemies.angry(mob); }
    boolean flying(BoryaEntity who, PersistentProjectileEntity arrow) {
        Vec3d speed = arrow.getVelocity();
        return incoming(speed.lengthSquared(), speed.dotProduct(torso(who).subtract(arrow.getPos())));
    }
    UUID arrowId(PersistentProjectileEntity arrow) { return arrow.getUuid(); }
    boolean arrowAlive(PersistentProjectileEntity arrow) { return arrow.isAlive(); }
    double torsoDistance(BoryaEntity who, PersistentProjectileEntity arrow) { return arrow.getPos().distanceTo(torso(who)); }
    boolean mentionMiss(BoryaEntity who) { return who.getEntityWorld().random.nextInt(RARELY) == 0; }

    static boolean crossbow(MobEntity m) {
        return m.getMainHandStack().getItem() instanceof CrossbowItem || m.getOffHandStack().getItem() instanceof CrossbowItem;
    }

    static boolean charged(MobEntity m) {
        return CrossbowItem.isCharged((ItemStack)m.getMainHandStack()) || CrossbowItem.isCharged((ItemStack)m.getOffHandStack());
    }

    private static boolean onPrepBorya2(BoryaEntity who, MobEntity m) {
        return Threat.onPrepWhomGen(m) == who;
    }

    private static Vec3d torso(BoryaEntity who) {
        return who.getPos().add(0.0, who.getHeight() * 0.5, 0.0);
    }

    static int feetY(BoryaEntity who) { return who.getBlockPos().getY(); }
    static int escapeGround(BoryaEntity who, int x, int z, int y) {
        BlockPos ground = Spots.ground(who.getEntityWorld(), x, z, y, 3, 4, who.getHeight());
        return ground == null ? Integer.MIN_VALUE : ground.getY();
    }

    static boolean willManage(BoryaEntity who, CreeperEntity creeper) {
        return willManage(who, creeper, 0);
    }

    private static boolean willManage(BoryaEntity who, CreeperEntity creeper, int delay) {
        return !inPit(who, creeper) && hasTimeToEscape(who.distanceTo(creeper), ServerValues.fuse(creeper), delay);
    }

    static boolean inPit(BoryaEntity who, MobEntity mob) {
        return inPit(who, mob.getX(), mob.getZ());
    }

    private static boolean onPrepLine(BoryaEntity who, MobEntity m) {
        Vec3d offFrom = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        Vec3d to = new Vec3d(m.getX(), m.getEyeY(), m.getZ());
        return CombatSession.<LivingEntity, PlayerEntity>blockedShot(who.getEntityWorld().getPlayers(), PlayerEntity::isSpectator,
            () -> who.getEntityWorld().getEntitiesByClass(LivingEntity.class, new Box(offFrom, to).expand(1.0),
                toward -> bystander(toward, who, m, toward.isAlive(), toward instanceof PlayerEntity,
                    () -> toward instanceof MobEntity && Enemies.angry((MobEntity)toward))),
            entity -> bothers(entity, offFrom, to));
    }

    private static boolean bothers(LivingEntity who2, Vec3d offFrom, Vec3d to) {
        Box circle = who2.getBoundingBox().expand(0.5);
        return circle.contains(offFrom) || circle.raycast(offFrom, to).isPresent();
    }

    ItemStack held(BoryaEntity who) { return who.getMainHandStack(); }
    boolean unarmed(BoryaEntity who) { return who.getMainHandStack().isEmpty(); }
    PersistentProjectileEntity createArrow(BoryaEntity who, ItemStack bow) {
        PersistentProjectileEntity arrow = ProjectileUtil.createArrowProjectile(who, new ItemStack(Items.ARROW), 1.0F);
        arrow.pickupType = Gear.endless(bow) ? PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY : PersistentProjectileEntity.PickupPermission.ALLOWED;
        return arrow;
    }
    void placeArrow(PersistentProjectileEntity arrow, double x, double y, double z) { arrow.refreshPositionAfterTeleport(x, y, z); }
    double arrowX(PersistentProjectileEntity arrow) { return arrow.getX(); }
    double arrowY(PersistentProjectileEntity arrow) { return arrow.getY(); }
    double arrowZ(PersistentProjectileEntity arrow) { return arrow.getZ(); }
    double aimHeight(MobEntity mob) { return mob.getBodyY(0.3333); }
    void shoot(PersistentProjectileEntity arrow, double dx, double dy, double dz, float speed, float scatter) {
        arrow.setVelocity(dx, dy, dz, speed, scatter);
    }
    void release(BoryaEntity who, PersistentProjectileEntity arrow, ItemStack bow) {
        who.playSound(SoundEvents.ENTITY_ARROW_SHOOT, 1.0F, 1.0F / (who.getEntityWorld().random.nextFloat() * 0.4F + 0.8F));
        who.getEntityWorld().spawnEntity(arrow);
        Gear.minusArrow(who, bow);
    }
    void wear(BoryaEntity who, ItemStack weapon) { weapon.damage(1, who.getEntityWorld().random, null); }
    void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }
    boolean sword(ItemStack weapon) { return Gear.tierSword(weapon) > 0; }
    float swordDamage(ItemStack weapon, MobEntity mob) { return Gear.damage(weapon, mob); }
    boolean strike(BoryaEntity who, MobEntity m, float damage) {
        return m.damage(DamageSource.mob(who), damage);
    }
    void logStrike(BoryaEntity who, MobEntity mob, boolean hit, float previous, boolean inJump) {
        ActionLog.beat2(who, mob, hit, previous, mob.getHealth(), inJump);
    }
    boolean player(LivingEntity entity) { return entity instanceof PlayerEntity; }
    void resumeAnger(MobEntity mob, LivingEntity previous) {
        golemOnPrepYouDat(mob, (PlayerEntity)previous);
    }
    void knockBack(BoryaEntity who, MobEntity m, float damage, double power) {
        m.takeKnockback((float)power, who.getX() - m.getX(), who.getZ() - m.getZ());
    }
    void impact(BoryaEntity who, MobEntity m, boolean sword, boolean inJump) {
        who.onAttacking(m);
        if (inJump && who.getEntityWorld() instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)who.getEntityWorld();
            world3.getChunkManager().sendToOtherNearbyPlayers(who, new EntityAnimationS2CPacket(m, 4));
            who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.0F);
        } else {
            who.playSound(sword ? SoundEvents.ENTITY_PLAYER_ATTACK_STRONG : SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
        }
    }
    List<MobEntity> inReach(BoryaEntity who, MobEntity primary, double horizontal, double vertical,
                    java.util.function.Predicate<MobEntity> filter) {
        return who.getEntityWorld().getEntitiesByClass(MobEntity.class,
            primary.getBoundingBox().expand(horizontal, vertical, horizontal), filter);
    }
    double distanceSquared(BoryaEntity who, MobEntity mob) { return who.squaredDistanceTo(mob); }
    void sweepEffect(BoryaEntity who, double dx, double dz) {
        if (who.getEntityWorld() instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)who.getEntityWorld();
            who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.0F);
            world3.spawnParticles(ParticleTypes.SWEEP_ATTACK, who.getX() + dx, who.getBodyY(0.5),
                who.getZ() + dz, 0, dx, 0.0, dz, 0.0);
        }
    }
    boolean allowedInBattle(BoryaEntity who, MobEntity mob) { return Foe.mayInBrawl(who, mob); }
    boolean manageable(BoryaEntity who, MobEntity mob) { return Confidence.RULES.canManage(who, mob); }
    boolean dangerous(MobEntity target) { return IntegrationWorld.dangerous(target); }
    MobEntity attacker(BoryaEntity who) {
        LivingEntity hit = who.getAttacker();
        return hit instanceof MobEntity ? (MobEntity)hit : null;
    }

    static boolean climbing(BoryaEntity who) { return who.isClimbing(); }
    static boolean onFloor(BoryaEntity who) { return who.isOnGround(); }
    static double verticalSpeed(BoryaEntity who) { return who.getVelocity().y; }

    static boolean golemWhole(MobEntity m) {
        return m instanceof IronGolemEntity && strongEnough(m.getHealth(), m.getMaxHealth());
    }

    private static void golemOnPrepYouDat(MobEntity m, PlayerEntity wasThereOnPrep) {
        m.setAttacker((LivingEntity)wasThereOnPrep);
        if (m instanceof Angerable) {
            Angerable angry = (Angerable)m;
            angry.setAngryAt(wasThereOnPrep.getUuid());
        }
        m.setTarget((LivingEntity)wasThereOnPrep);
    }
}

