package net.donila.friend.task;

import net.minecraft.world.phys.AABB;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.SecurityCraftProtection;
import net.minecraft.core.BlockPos;
import net.donila.friend.module.WildlifeModule;
import net.donila.friend.module.ZombieAwarenessModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

public final class IntegrationWorld extends IntegrationReactions<Entity, Mob> {
    private static final IntegrationWorld INSTANCE = new IntegrationWorld();
    private IntegrationWorld() {}

    public static boolean legacy() { return false; }
    public static Object level(BoryaEntity who) { return who.level(); }
    public static long time(BoryaEntity who) { return who.level().getGameTime(); }
    public static boolean interval(BoryaEntity who, int ticks) { return who.tickCount % ticks == 0; }
    public static boolean night(BoryaEntity who) { return who.level().isNight(); }

    /** Horizontal distance from Borya to an upstream Vec3, or NaN when it is not one. */
    public static double flatDistance(BoryaEntity who, Object point) {
        return point instanceof Vec3 at ? Math.hypot(at.x - who.getX(), at.z - who.getZ()) : Double.NaN;
    }

    public static boolean nearSecurityTrap(BoryaEntity who) {
        var world = who.level();
        var feet = who.blockPosition();
        for (BlockPos cell : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 1, 2))) {
            if (world.hasChunkAt(cell) && SecurityCraftProtection.trap(world.getBlockState(cell).getBlock())) return true;
        }
        return false;
    }

    static String vanillaType(Mob mob) {
        ResourceLocation id = species(mob);
        return id != null && "minecraft".equals(id.getNamespace()) ? id.getPath() : "";
    }

    private static ResourceLocation species(Mob mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
    }

    private static boolean tamed(Mob mob) {
        return mob instanceof TamableAnimal && ((TamableAnimal) mob).isTame();
    }

    Mob mob(Object source) { return source instanceof Mob ? (Mob)source : null; }
    Iterable<Mob> enemies(BoryaEntity who) { return who.enemy().angry2(); }
    Iterable<Mob> around(BoryaEntity who, double radius, Predicate<Mob> filter) {
        return who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(radius), filter);
    }
    Iterable<Entity> sounds(BoryaEntity who, double radius, Class<?> scent) {
        return who.level().getEntities(who, who.getBoundingBox().inflate(radius), scent::isInstance);
    }
    Iterable<BoryaEntity> inFire(Mob dragon, double x, double y, double z, double r, double h) {
        AABB area = new AABB(x - r, y - h, z - r, x + r, y + h, z + r);
        return dragon.level().getEntitiesOfClass(BoryaEntity.class, area, who -> true);
    }
    boolean serverSide(Mob dragon) { return !dragon.level().isClientSide; }
    boolean sameWorld(BoryaEntity who, Mob other) { return who.level() == other.level(); }
    boolean alive(Mob target) { return target.isAlive(); }
    boolean invisible(Mob target) { return target.isInvisible(); }
    boolean domesticated(Mob target) { return tamed(target); }
    boolean visible(BoryaEntity who, Mob target) { return who.hasLineOfSight(target); }
    boolean playerNearby(BoryaEntity who, double radius) {
        return who.level().getNearestPlayer(who, radius) != null;
    }
    double distance(BoryaEntity who, Entity target) { return target.distanceTo(who); }
    String namespace(Mob target) { return species(target).getNamespace(); }
    String kind(Mob target) { return species(target).getPath(); }
    String name(Mob target) { return target.getName().getString(); }

    static boolean dangerous(Mob other) { return INSTANCE.threat(other); }
    static Mob retreatFrom(BoryaEntity who) { return INSTANCE.retreat(who); }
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
