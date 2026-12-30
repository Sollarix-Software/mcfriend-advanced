package net.donila.friend.task;

import net.donila.friend.platform.Platform;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Fight extends BattleMoves<Mob, BlockPos, LivingEntity, AbstractArrow, ItemStack> {
    @Override Set<String> marks(BoryaEntity who, Mob m) { return Confidence.RULES.mark2(who, m); }
    @Override boolean targetsPlayer(Mob m) { return Threat.onPrepWhomGen(m) instanceof Player; }
    @Override boolean close(Mob m) { return Confidence.RULES.close(m); }
    @Override boolean strongGolem(Mob m) { return golemWhole(m); }
    @Override boolean hasAttack(Mob m) { return m.getAttribute(Attributes.ATTACK_DAMAGE) != null; }
    @Override int scatter(BoryaEntity who) { return who.getRandom().nextInt(41); }
    @Override LivingEntity nearby(BoryaEntity who) { return who.nearbyOwner(32.0); }
    @Override LivingEntity self(BoryaEntity who) { return who; }
    @Override boolean targetable(LivingEntity you) { return you.canBeSeenAsEnemy(); }
    @Override boolean living(LivingEntity target) { return target.isAlive(); }
    @Override double ownerDistance(BoryaEntity who, LivingEntity you) { return who.distanceTo(you); }
    @Override LivingEntity currentTarget(Mob m) { return m.getTarget(); }
    @Override void aim(Mob m, LivingEntity target) { m.setTarget(target); }
    @Override List<Mob> hostiles(BoryaEntity who) { return who.enemy().angry2(); }
    @Override BlockPos position(Mob m) { return m.blockPosition(); }
    @Override boolean ranged(Mob m) { return Enemies.arrow2(m); }
    @Override boolean threatens(BoryaEntity who, Mob m) { return onPrepBorya2(who, m); }
    @Override boolean hasCrossbow(Mob m) { return crossbow(m); }
    @Override boolean loaded(Mob m) { return charged(m); }
    @Override boolean drawing(Mob m) { return m.isUsingItem() && m.getUseItem().is(Items.BOW); }
    @Override int drawTime(Mob m) { return m.getTicksUsingItem(); }
    @Override boolean obstructed(BoryaEntity who, Mob m) { return onPrepLine(who, m); }
    @Override double squared(BlockPos from, BlockPos to) { return from.distSqr(to); }
    @Override void send(BoryaEntity who, BlockPos to) { who.sendTo(to); }
    @Override boolean safeLeap(BoryaEntity who, Mob m, int delay) { return willManage(who, (Creeper) m, delay); }
    @Override boolean overhead(BoryaEntity who) {
        BlockPos above = who.blockPosition().above(2);
        return Terrain.passable(who.level(), above) && Terrain.passable(who.level(), above.above());
    }
    @Override void launch(BoryaEntity who) {
        who.setSprinting(false);
        who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0);
        who.getJumpControl().jump();
        this.jumpOnPrep = who.blockPosition();
    }
    @Override boolean descending(BoryaEntity who) { return who.getDeltaMovement().y < 0.0; }
    @Override void returnAfterJump(BoryaEntity who, Mob m) { Fear.backInJump(who, m, jumpOnPrep); }
    @Override double x(Mob m) { return m.getX(); }
    @Override double z(Mob m) { return m.getZ(); }
    @Override BlockPos cell(double x, double y, double z) { return BlockPos.containing(x, y, z); }
    @Override boolean faceToward(BoryaEntity who, Mob m, BlockPos to) { return Fear.faceSkinToward(who, m, to); }
    @Override float yaw(double z, double x) { return (float)(Mth.atan2(z, x) * 180.0F / (float)Math.PI) - 90.0F; }
    @Override void describe(BoryaEntity who, Mob m, int tick, String text) { ActionLog.aside(who, m, tick, text); }
    @Override void stepUp(BoryaEntity who) { who.setSprinting(false); who.getJumpControl().jump(); }
    @Override double walkingSpeed(BoryaEntity who) { return who.getAttributeValue(Attributes.MOVEMENT_SPEED); }
    @Override void sidestep(BoryaEntity who, float faceSkin, float AHEAD, double scale) {
        who.setYRot(faceSkin);
        who.setYBodyRot(faceSkin);
        who.move(AHEAD, this.asideSides, scale);
    }
    @Override boolean graze(BoryaEntity who, Mob m, float corner2) {
        m.setYRot(corner2);
        m.setYHeadRot(corner2);
        m.setYBodyRot(corner2);
        m.swing(InteractionHand.MAIN_HAND);
        return m.doHurtTarget(who);
    }

    private BlockPos jumpOnPrep = BlockPos.ZERO;

    @Override UUID id(Mob m) { return m.getUUID(); }
    @Override String group(Mob m) { return Enemies.group(m); }
    @Override String mobName(Mob m) { return m.getName().getString(); }
    @Override Set<String> about(Mob m) { return Enemies.aboutIt(m); }
    @Override boolean alive(Mob m) { return m.isAlive(); }
    @Override float health(Mob m) { return m.getHealth(); }
    @Override boolean hissing(Mob m) { return Enemies.hisses(m); }
    @Override boolean canEscape(BoryaEntity who, Mob m) { return willManage(who, (Creeper) m); }
    @Override LivingEntity target(Mob m) { return Threat.onPrepWhomGen(m); }
    @Override double strength(BoryaEntity who, Mob m) { return Confidence.RULES.strength(who, m); }
    @Override double sum(BoryaEntity who, Mob m) { return Confidence.RULES.sum(who, m); }
    @Override float hunting(BoryaEntity who, Mob m) { return strengthHunt(who, m); }
    @Override void face(BoryaEntity who, Mob m) { Fear.body(who, m); }
    @Override void guard(BoryaEntity who, Mob m) { who.eyes().guards2(m); }
    @Override void notice(BoryaEntity who, Mob m) { who.enemy().noticed(m); }
    @Override void focus(BoryaEntity who, Mob m) {
        who.eyes().look2(m);
        who.enemy().guards2(m);
    }
    @Override void drawSword(BoryaEntity who, Mob m) { who.gear().tookOutSword(who, m); }
    @Override void returnSword(BoryaEntity who, Mob m) { who.gear().returnSword(who, m); }
    @Override void stopUse(BoryaEntity who) { who.stopUsingItem(); }

    public static boolean waitBlast(Entity who2, long whenName) {
        return recentBlast(who2 == null ? null : who2.getUUID(), whenName);
    }

    public static void register() {
        Platform.get().events().livingDamaged((who2, fromWhere, base, howMany, block) -> {
            if (who2 instanceof Mob && fromWhere.getEntity() instanceof Player) {
                playerDamaged(who2.getUUID(), howMany);
                if (howMany > 0 && who2 instanceof net.minecraft.world.entity.monster.Enemy
                        && ((Mob)who2).getTarget() instanceof BoryaEntity) {
                    net.donila.friend.entity.LivingSocial.defended((BoryaEntity)((Mob)who2).getTarget(),
                        fromWhere.getEntity().getUUID());
                }
            }
        });
        Platform.get().events().livingDeath((who2, fromWhere) -> {
            if (who2 instanceof Mob) victory(who2.getUUID(), new Victim((Mob)who2));
        });
    }

    static final class Victim {
        final Mob mob;
        Victim(Mob mob) { this.mob = mob; }
        boolean golem() { return mob instanceof IronGolem; }
    }

    static void celebrate(BoryaEntity who) {
        ServerLevel world3 = (ServerLevel) who.level();
        world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
    }

    static Iterable<? extends Player> audience(BoryaEntity who) {
        return ((ServerLevel) who.level()).players();
    }

    static void announce(Player player, int levelN) {
        player.displayClientMessage(Component.translatable("mcfriend.fight.level", new Object[]{levelN}), true);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(
            Component.translatable("mcfriend.fight.level_chat", new Object[]{levelN, Component.keybind("key.mcfriend.skills")}).withStyle(ChatFormatting.GREEN),
            false
        );
    }

    static boolean onPrepHimOnTheWayThere(BoryaEntity who) {
        return who.enemy().immediateThreat(who) || who.hurtTime > 0 && who.getLastHurtByMob() instanceof Enemy;
    }

    static boolean disabled(BoryaEntity who) {
        return who.getTags().contains(WITHOUT_BRAWL);
    }

    static boolean willTake(BoryaEntity who, Mob m) {
        return who.enemy().mayEngage(who, m);
    }

    @Override
    protected long gameTime(BoryaEntity who) { return who.level().getGameTime(); }

    @Override
    protected boolean valid(BoryaEntity who, Mob mob) {
        return mob.isAlive() && mob.level() == who.level();
    }

    @Override
    protected double distance(BoryaEntity who, Mob mob) { return mob.distanceTo(who); }

    @Override
    protected boolean engaged(Mob mob) { return Threat.onPrepWhomGen(mob) != null; }

    @Override
    protected boolean visible(BoryaEntity who, Mob mob) { return who.enemy().saw2(mob); }

    @Override
    protected Mob threat(BoryaEntity who) { return who.enemy().aim(who); }

    @Override
    protected Mob ping(BoryaEntity who) {
        Mob mob = net.donila.friend.module.pingwheel.PingWheelModule.hostileTarget(who);
        return mob != null && willTake(who, mob) ? mob : null;
    }

    @Override
    protected Mob ownerTarget(BoryaEntity who) {
        return who.enemy().protectOwner(who, beat);
    }

    static float strengthHunt(BoryaEntity who, Mob m) {
        double sum = Confidence.RULES.sum(who, m);
        return huntingPower(sum, () -> Confidence.RULES.stock(who, Confidence.RULES.arrowOnAccount(who, m), m));
    }

    @Override
    boolean grounded(BoryaEntity who) { return who.onGround(); }

    @Override
    boolean lineOfSight(BoryaEntity who, Mob m) { return who.hasLineOfSight(m); }

    @Override
    boolean creeper(Mob m) { return m instanceof Creeper; }

    @Override
    void stepBack(BoryaEntity who, Mob m) { Fear.stepBack(who, m); }

    @Override
    void putAwayBow(BoryaEntity who, Mob m) {
        if (who.isUsingItem() && who.getUseItem().is(Items.BOW)) who.stopUsingItem();
        who.gear().byTakeBow(who, m);
    }

    @Override
    void draw(BoryaEntity who) { who.startUsingItem(InteractionHand.MAIN_HAND); }

    @Override
    boolean integratedAttack(BoryaEntity who, Mob m, long now) {
        return CombatIntegrations.avoidSwing(who) || CombatIntegrations.dodge(who, m) || TaczCombat.attack(who, m, now);
    }

    @Override
    double reach(BoryaEntity who, double base) { return CombatIntegrations.reach(who, base); }

    BlockPos destination(BoryaEntity who) { return who.goalsMove(); }
    BlockPos feet(BoryaEntity who) { return who.blockPosition(); }
    BlockPos retreat(BoryaEntity who, Mob mob, double radius) { return Foe.awayOffFrom(who, mob, radius, 0); }
    BlockPos surface(BoryaEntity who, int x, int z) {
        return new BlockPos(x, who.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }
    void sendRetreat(BoryaEntity who, BlockPos to) { who.sendTo(to); }
    void logBounce(BoryaEntity who, Mob mob, BlockPos to) { ActionLog.bounce(who, mob, to); }
    int blockY(BlockPos pos) { return pos.getY(); }
    double sine(float angle) { return Mth.sin(angle); }
    double cosine(float angle) { return Mth.cos(angle); }
    BlockPos ground(BoryaEntity who, int x, int z) {
        return Spots.ground(who.level(), x, z, feetY(who), 2, 1, who.getBbHeight());
    }
    boolean burning(BoryaEntity who, BlockPos pos) {
        return Terrain.burning(who.level(), pos) || Terrain.burning(who.level(), pos.below());
    }
    boolean mobile(Mob mob) { return !mob.isNoAi(); }
    double vx(Mob mob) { return mob.getX() - mob.xo; }
    double vz(Mob mob) { return mob.getZ() - mob.zo; }
    double movementSpeed(Mob mob) { return mob.getAttributeValue(Attributes.MOVEMENT_SPEED); }
    boolean intersects(BoryaEntity who, Mob mob, double dx, double dz, double margin) {
        return mob.getBoundingBox().move(dx, 0.0, dz).inflate(margin, 0.0, margin).intersects(who.getBoundingBox());
    }
    boolean using(Mob mob) { return mob.isUsingItem(); }
    List<AbstractArrow> projectiles(BoryaEntity who, double range, java.util.function.Predicate<AbstractArrow> filter) {
        return who.level().getEntitiesOfClass(AbstractArrow.class, who.getBoundingBox().inflate(range), filter);
    }
    Mob shooter(AbstractArrow arrow) {
        Entity owner = arrow.getOwner();
        return owner instanceof Mob ? (Mob)owner : null;
    }
    boolean angry(Mob mob) { return Enemies.angry(mob); }
    boolean flying(BoryaEntity who, AbstractArrow arrow) {
        Vec3 speed = arrow.getDeltaMovement();
        return incoming(speed.lengthSqr(), speed.dot(torso(who).subtract(arrow.position())));
    }
    UUID arrowId(AbstractArrow arrow) { return arrow.getUUID(); }
    boolean arrowAlive(AbstractArrow arrow) { return arrow.isAlive(); }
    double torsoDistance(BoryaEntity who, AbstractArrow arrow) { return arrow.position().distanceTo(torso(who)); }
    boolean mentionMiss(BoryaEntity who) { return who.getRandom().nextInt(RARELY) == 0; }

    static boolean crossbow(Mob m) {
        return m.getMainHandItem().getItem() instanceof CrossbowItem || m.getOffhandItem().getItem() instanceof CrossbowItem;
    }

    static boolean charged(Mob m) {
        return CrossbowItem.isCharged(m.getMainHandItem()) || CrossbowItem.isCharged(m.getOffhandItem());
    }

    private static boolean onPrepBorya2(BoryaEntity who, Mob m) {
        return Threat.onPrepWhomGen(m) == who;
    }

    private static Vec3 torso(BoryaEntity who) {
        return who.position().add(0.0, who.getBbHeight() * 0.5, 0.0);
    }

    static int feetY(BoryaEntity who) { return who.getBlockY(); }
    static int escapeGround(BoryaEntity who, int x, int z, int y) {
        BlockPos ground = Spots.ground(who.level(), x, z, y, 3, 4, who.getBbHeight());
        return ground == null ? Integer.MIN_VALUE : ground.getY();
    }

    static boolean willManage(BoryaEntity who, Creeper creeper) {
        return willManage(who, creeper, 0);
    }

    private static boolean willManage(BoryaEntity who, Creeper creeper, int delay) {
        return !inPit(who, creeper) && hasTimeToEscape(who.distanceTo(creeper), creeper.getSwelling(1.0F), delay);
    }

    static boolean inPit(BoryaEntity who, Mob mob) {
        return inPit(who, mob.getX(), mob.getZ());
    }

    private static boolean onPrepLine(BoryaEntity who, Mob m) {
        Vec3 offFrom = who.getEyePosition();
        Vec3 to = m.getEyePosition();

        return CombatSession.<LivingEntity, Player>blockedShot(who.level().players(), Player::isSpectator,
            () -> who.level().getEntitiesOfClass(LivingEntity.class, new AABB(offFrom, to).inflate(1.0),
                toward -> bystander(toward, who, m, toward.isAlive(), toward instanceof Player,
                    () -> toward instanceof Mob && Enemies.angry((Mob)toward))),
            entity -> bothers(entity, offFrom, to));
    }

    private static boolean bothers(LivingEntity who2, Vec3 offFrom, Vec3 to) {
        AABB circle = who2.getBoundingBox().inflate(0.5);
        return circle.contains(offFrom) || circle.clip(offFrom, to).isPresent();
    }

    ItemStack held(BoryaEntity who) { return who.getMainHandItem(); }
    boolean unarmed(BoryaEntity who) { return who.getMainHandItem().isEmpty(); }
    AbstractArrow createArrow(BoryaEntity who, ItemStack bow) {
        AbstractArrow arrow = CombatItems.arrow(who, bow, new ItemStack(Items.ARROW), 1.0F);
        arrow.pickup = Gear.endless(bow) ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
        return arrow;
    }
    void placeArrow(AbstractArrow arrow, double x, double y, double z) { arrow.moveTo(x, y, z); }
    double arrowX(AbstractArrow arrow) { return arrow.getX(); }
    double arrowY(AbstractArrow arrow) { return arrow.getY(); }
    double arrowZ(AbstractArrow arrow) { return arrow.getZ(); }
    double aimHeight(Mob mob) { return mob.getY(0.3333); }
    void shoot(AbstractArrow arrow, double dx, double dy, double dz, float speed, float scatter) {
        arrow.shoot(dx, dy, dz, speed, scatter);
    }
    void release(BoryaEntity who, AbstractArrow arrow, ItemStack bow) {
        who.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (who.getRandom().nextFloat() * 0.4F + 0.8F));
        who.level().addFreshEntity(arrow);
        Gear.minusArrow(who, bow);
    }
    void wear(BoryaEntity who, ItemStack weapon) { net.donila.friend.platform.GameCompat.wearMainHand(weapon, who); }
    void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }
    boolean sword(ItemStack weapon) { return Gear.tierSword(weapon) > 0; }
    float swordDamage(ItemStack weapon, Mob mob) { return Gear.damage(weapon, mob); }
    boolean strike(BoryaEntity who, Mob m, float damage) {
        return m.hurt(who.damageSources().mobAttack(who), damage);
    }
    void logStrike(BoryaEntity who, Mob mob, boolean hit, float previous, boolean inJump) {
        ActionLog.beat2(who, mob, hit, previous, mob.getHealth(), inJump);
    }
    boolean player(LivingEntity entity) { return entity instanceof Player; }
    void resumeAnger(Mob mob, LivingEntity previous) {
        golemOnPrepYouDat(mob, (Player)previous);
    }
    void knockBack(BoryaEntity who, Mob m, float damage, double power) {
        m.knockback(power, who.getX() - m.getX(), who.getZ() - m.getZ());
    }
    void impact(BoryaEntity who, Mob m, boolean sword, boolean inJump) {
        who.setLastHurtMob(m);
        if (inJump && who.level() instanceof ServerLevel world3) {
            world3.getChunkSource().broadcast(who, new ClientboundAnimatePacket(m, 4));
            who.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.0F);
        } else {
            who.playSound(sword ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
        }
    }
    List<Mob> inReach(BoryaEntity who, Mob primary, double horizontal, double vertical,
                    java.util.function.Predicate<Mob> filter) {
        return who.level().getEntitiesOfClass(Mob.class,
            primary.getBoundingBox().inflate(horizontal, vertical, horizontal), filter);
    }
    double distanceSquared(BoryaEntity who, Mob mob) { return who.distanceToSqr(mob); }
    void sweepEffect(BoryaEntity who, double dx, double dz) {
        if (who.level() instanceof ServerLevel world3) {
            who.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.0F);
            world3.sendParticles(ParticleTypes.SWEEP_ATTACK, who.getX() + dx, who.getY(0.5),
                who.getZ() + dz, 0, dx, 0.0, dz, 0.0);
        }
    }
    boolean allowedInBattle(BoryaEntity who, Mob mob) { return Foe.mayInBrawl(who, mob); }
    boolean manageable(BoryaEntity who, Mob mob) { return Confidence.RULES.canManage(who, mob); }
    boolean dangerous(Mob target) { return IntegrationWorld.dangerous(target); }
    Mob attacker(BoryaEntity who) {
        LivingEntity hit = who.getLastHurtByMob();
        return hit instanceof Mob ? (Mob)hit : null;
    }

    static boolean climbing(BoryaEntity who) { return who.onClimbable(); }
    static boolean onFloor(BoryaEntity who) { return who.onGround(); }
    static double verticalSpeed(BoryaEntity who) { return who.getDeltaMovement().y; }

    static boolean golemWhole(Mob m) {
        return m instanceof IronGolem && strongEnough(m.getHealth(), m.getMaxHealth());
    }

    private static void golemOnPrepYouDat(Mob m, Player wasThereOnPrep) {
        m.setLastHurtByMob(wasThereOnPrep);
        if (m instanceof NeutralMob angry) {
            angry.setPersistentAngerTarget(wasThereOnPrep.getUUID());
        }
        m.setTarget(wasThereOnPrep);
    }
}
