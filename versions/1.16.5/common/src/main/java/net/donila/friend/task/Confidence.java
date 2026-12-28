package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

final class Confidence extends CombatRating<MobEntity> {
    static final Confidence RULES = new Confidence();
    private Confidence() {}

    @Override String vanillaType(MobEntity mob) { return IntegrationWorld.vanillaType(mob); }
    @Override int slimeSize(MobEntity mob) {
        return mob instanceof SlimeEntity && !(mob instanceof MagmaCubeEntity) ? ((SlimeEntity)mob).getSize() : -1;
    }
    @Override boolean babyZombie(MobEntity mob) { return mob instanceof ZombieEntity && ((ZombieEntity)mob).isBaby(); }

    @Override boolean trident(MobEntity mob) {
        return mob.getType() == EntityType.DROWNED && mob.getMainHandStack().getItem() == Items.TRIDENT;
    }

    @Override boolean arrows(MobEntity mob) { return Enemies.arrow2(mob); }
    @Override boolean targetingPlayer(MobEntity mob) { return Threat.onPrepWhomGen(mob) instanceof PlayerEntity; }
    @Override boolean nearby(BoryaEntity who, MobEntity mob) {
        return mob.isAlive() && mob.distanceTo(who) <= 16.0 && who.enemy().know(mob);
    }
    @Override boolean sameType(MobEntity a, MobEntity b) { return a.getType() == b.getType(); }
    @Override boolean dangerous(MobEntity mob) { return IntegrationWorld.dangerous(mob); }
    @Override java.util.List<MobEntity> enemies(BoryaEntity who) { return who.enemy().angry2(); }
    @Override Set<String> tags(MobEntity mob) { return Enemies.aboutIt(mob); }
    @Override double bonus(BoryaEntity who, boolean arrows, MobEntity goal) { return Gear.bonus(who, arrows, goal); }
    @Override boolean drowned(MobEntity mob) { return mob instanceof DrownedEntity; }
    @Override boolean wet(MobEntity mob) { return mob.isTouchingWater(); }
    @Override boolean village(BoryaEntity who) {
        return who.getEntityWorld() instanceof ServerWorld && ((ServerWorld)who.getEntityWorld()).isNearOccupiedPointOfInterest(who.getBlockPos());
    }
    @Override boolean creeper(MobEntity mob) { return mob instanceof CreeperEntity; }
    @Override double distanceHome(MobEntity mob, HomeMemory.Home home) {
        return Math.hypot(mob.getX() - home.x(), mob.getZ() - home.z());
    }
    @Override boolean unarmed(BoryaEntity who) { return who.getMainHandStack().isEmpty(); }
    @Override boolean disabled(BoryaEntity who) { return who.getScoreboardTags().contains("mcfriend.без_драки"); }
}
