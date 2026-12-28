package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

final class Confidence extends CombatRating<Mob> {
    static final Confidence RULES = new Confidence();
    private Confidence() {}

    @Override String vanillaType(Mob mob) { return IntegrationWorld.vanillaType(mob); }
    @Override int slimeSize(Mob mob) {
        return mob instanceof Slime && !(mob instanceof MagmaCube) ? ((Slime)mob).getSize() : -1;
    }
    @Override boolean babyZombie(Mob mob) { return mob instanceof Zombie && ((Zombie)mob).isBaby(); }

    @Override boolean trident(Mob mob) {
        return mob.getType() == EntityType.DROWNED && mob.getMainHandItem().is(Items.TRIDENT);
    }

    @Override boolean arrows(Mob mob) { return Enemies.arrow2(mob); }
    @Override boolean targetingPlayer(Mob mob) { return Threat.onPrepWhomGen(mob) instanceof Player; }
    @Override boolean nearby(BoryaEntity who, Mob mob) {
        return mob.isAlive() && mob.distanceTo(who) <= 16.0 && who.enemy().know(mob);
    }
    @Override boolean sameType(Mob a, Mob b) { return a.getType() == b.getType(); }
    @Override boolean dangerous(Mob mob) { return IntegrationWorld.dangerous(mob); }
    @Override java.util.List<Mob> enemies(BoryaEntity who) { return who.enemy().angry2(); }
    @Override Set<String> tags(Mob mob) { return Enemies.aboutIt(mob); }
    @Override double bonus(BoryaEntity who, boolean arrows, Mob goal) { return Gear.bonus(who, arrows, goal); }
    @Override boolean drowned(Mob mob) { return mob instanceof Drowned; }
    @Override boolean wet(Mob mob) { return mob.isInWater(); }
    @Override boolean village(BoryaEntity who) {
        return who.level() instanceof ServerLevel && ((ServerLevel)who.level()).isVillage(who.blockPosition());
    }
    @Override boolean creeper(Mob mob) { return mob instanceof Creeper; }
    @Override double distanceHome(Mob mob, HomeMemory.Home home) {
        return Math.hypot(mob.getX() - home.x(), mob.getZ() - home.z());
    }
    @Override boolean unarmed(BoryaEntity who) { return who.getMainHandItem().isEmpty(); }
    @Override boolean disabled(BoryaEntity who) { return who.getTags().contains("mcfriend.без_драки"); }
}
