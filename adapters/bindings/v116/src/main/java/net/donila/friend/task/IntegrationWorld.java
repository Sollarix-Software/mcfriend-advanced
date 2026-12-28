package net.donila.friend.task;

import net.minecraft.util.math.Box;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.SecurityCraftProtection;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.donila.friend.module.WildlifeModule;
import net.donila.friend.module.ZombieAwarenessModule;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.TameableEntity;

public final class IntegrationWorld extends IntegrationReactions<Entity, MobEntity> {
    private static final IntegrationWorld INSTANCE = new IntegrationWorld();
    private IntegrationWorld() {}

    public static boolean legacy() { return true; }
    public static Object level(BoryaEntity who) { return who.getEntityWorld(); }
    public static long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    public static boolean interval(BoryaEntity who, int ticks) { return who.age % ticks == 0; }
    public static boolean night(BoryaEntity who) { return who.getEntityWorld().isNight(); }

    /** Weather2 does not exist for 1.16.5, so there is no upstream position to measure. */
    public static double flatDistance(BoryaEntity who, Object point) {
        return Double.NaN;
    }

    public static boolean nearSecurityTrap(BoryaEntity who) {
        World world = who.getEntityWorld();
        BlockPos feet = who.getBlockPos();
        for (BlockPos cell : BlockPos.iterate(feet.add(-2, -1, -2), feet.add(2, 1, 2))) {
            if (world.isChunkLoaded(cell) && SecurityCraftProtection.trap(world.getBlockState(cell).getBlock())) return true;
        }
        return false;
    }

    static String vanillaType(MobEntity mob) {
        Identifier id = species(mob);
        return id != null && "minecraft".equals(id.getNamespace()) ? id.getPath() : "";
    }

    private static Identifier species(MobEntity mob) {
        return Registry.ENTITY_TYPE.getId(mob.getType());
    }

    private static boolean tamed(MobEntity mob) {
        return mob instanceof TameableEntity && ((TameableEntity) mob).isTamed();
    }

    MobEntity mob(Object source) { return source instanceof MobEntity ? (MobEntity)source : null; }
    Iterable<MobEntity> enemies(BoryaEntity who) { return who.enemy().angry2(); }
    Iterable<MobEntity> around(BoryaEntity who, double radius, Predicate<MobEntity> filter) {
        return who.getEntityWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(radius), filter);
    }
    Iterable<Entity> sounds(BoryaEntity who, double radius, Class<?> scent) {
        return who.getEntityWorld().getOtherEntities(who, who.getBoundingBox().expand(radius), scent::isInstance);
    }
    Iterable<BoryaEntity> inFire(MobEntity dragon, double x, double y, double z, double r, double h) {
        Box area = new Box(x - r, y - h, z - r, x + r, y + h, z + r);
        return dragon.getEntityWorld().getEntitiesByClass(BoryaEntity.class, area, who -> true);
    }
    boolean serverSide(MobEntity dragon) { return !dragon.getEntityWorld().isClient; }
    boolean sameWorld(BoryaEntity who, MobEntity other) { return who.getEntityWorld() == other.getEntityWorld(); }
    boolean alive(MobEntity target) { return target.isAlive(); }
    boolean invisible(MobEntity target) { return target.isInvisible(); }
    boolean domesticated(MobEntity target) { return tamed(target); }
    boolean visible(BoryaEntity who, MobEntity target) { return who.canSee(target); }
    boolean playerNearby(BoryaEntity who, double radius) {
        return who.getEntityWorld().getClosestPlayer(who, radius) != null;
    }
    double distance(BoryaEntity who, Entity target) { return target.distanceTo(who); }
    String namespace(MobEntity target) { return species(target).getNamespace(); }
    String kind(MobEntity target) { return species(target).getPath(); }
    String name(MobEntity target) { return target.getName().getString(); }

    static boolean dangerous(MobEntity other) { return INSTANCE.threat(other); }
    static MobEntity retreatFrom(BoryaEntity who) { return INSTANCE.retreat(who); }
    public static void dragonFire(Object source, double x, double y, double z) { INSTANCE.fire(source, x, y, z); }
    public static void observeWildlife(BoryaEntity who, WildlifeModule module) { INSTANCE.watch(who, module); }
    public static boolean crowd(BoryaEntity who, ZombieAwarenessModule.UpstreamPredicate enhanced)
            throws ReflectiveOperationException {
        return INSTANCE.crowded(who, enhanced);
    }
    public static boolean soundNearby(BoryaEntity who, Class<?> scent, ZombieAwarenessModule.UpstreamPredicate sound)
            throws ReflectiveOperationException {
        return INSTANCE.heard(who, scent, sound);
    }
}
