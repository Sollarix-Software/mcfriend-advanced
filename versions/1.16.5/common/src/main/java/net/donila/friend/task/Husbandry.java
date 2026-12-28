package net.donila.friend.task;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShearsItem;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Разведение животных кормом и стрижка овец ножницами (1.16.5). */
public final class Husbandry extends HerdRoutine<AnimalEntity, SheepEntity, ItemStack, BlockPos> {
    private static final Predicate<ItemStack> THIS_SHEARS = s -> !s.isEmpty() && s.getItem() instanceof ShearsItem;

    @Override List<AnimalEntity> animals(BoryaEntity who, double range) {
        Box zones = new Box(center(who)).expand(range, 4.0, range);
        return HouseholdAccess.world(who).getEntitiesByClass(AnimalEntity.class, zones, Husbandry::readyTowardBreeding);
    }

    @Override SheepEntity sheep(BoryaEntity who, double range) {
        Box zones = new Box(center(who)).expand(range, 4.0, range);
        List<SheepEntity> sheep = HouseholdAccess.world(who).getEntitiesByClass(SheepEntity.class, zones, this::shearable);
        return sheep.isEmpty() ? null : sheep.get(0);
    }

    @Override boolean shearable(SheepEntity sheep) { return sheep.isAlive() && sheep.isShearable(); }
    @Override boolean ready(AnimalEntity a) { return readyTowardBreeding(a); }
    @Override double distance(AnimalEntity a, AnimalEntity b) { return a.squaredDistanceTo(b); }
    @Override double distance(BoryaEntity who, AnimalEntity a) { return who.squaredDistanceTo(a); }
    @Override void approach(Parcel parcel, BoryaEntity who, AnimalEntity a, double range) { parcel.toward(who, a.getBlockPos(), a.getPos(), range); }
    @Override void look(BoryaEntity who, AnimalEntity a) { Gaze.eye3(who, a.getCameraPosVec(1.0f)); }
    @Override String name(AnimalEntity a) { return a.getName().getString(); }
    @Override void cut(BoryaEntity who, SheepEntity sheep) { shear(HouseholdAccess.world(who), who, sheep); }
    @Override Predicate<ItemStack> shears() { return THIS_SHEARS; }
    @Override BlockPos center(BoryaEntity who) { return HouseholdChests.center(who); }
    @Override BlockPos find(BoryaEntity who, Predicate<ItemStack> filter) { return HouseholdChests.foundChest(who, HouseholdAccess.world(who), filter); }
    @Override void go(BoryaEntity who, ToTheChest trip, BlockPos chest) { trip.began2(who, chest); }
    @Override ToTheChest.Result take(BoryaEntity who, ToTheChest trip, Predicate<ItemStack> filter, int amount) {
        return trip.tick(HouseholdAccess.world(who), who, box -> HouseholdChests.takeFromBoxN(who, box, filter, amount));
    }
    @Override boolean has(BoryaEntity who, Predicate<ItemStack> filter) { return HouseholdChests.existsInSack(who, filter); }
    @Override boolean spend(BoryaEntity who, Predicate<ItemStack> filter) { return HouseholdChests.spendConsumable(who, filter, 1); }
    @Override int count(BoryaEntity who, Predicate<ItemStack> filter) { return HouseholdChests.howManyInSack(who, filter); }

    @Override void feed(BoryaEntity who, AnimalEntity goals2) {
        ServerWorld world3 = HouseholdAccess.world(who);
        PlayerEntity masterN = HouseholdChests.playerNearby(who, 32.0);
        goals2.lovePlayer(masterN);
        world3.playSound(null, goals2.getBlockPos(), SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.NEUTRAL, 0.8f, 1.0f);
        world3.spawnParticles((ParticleEffect)ParticleTypes.HEART, goals2.getX(), goals2.getY() + (double)goals2.getHeight() * 0.8, goals2.getZ(), 6, 0.35, 0.25, 0.35, 0.02);

    }

    static void shear(ServerWorld world3, BoryaEntity who, SheepEntity sheep) {
        Box nearby = sheep.getBoundingBox().expand(2.0);
        collectWool(() -> world3.getEntitiesByClass(ItemEntity.class, nearby, ItemEntity::isAlive), () -> {
            sheep.sheared(SoundCategory.NEUTRAL);
            HouseholdChests.wearTool(who, THIS_SHEARS);
            world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, sheep.getX(), sheep.getY() + 0.7, sheep.getZ(), 5, 0.3, 0.2, 0.3, 0.02);
        }, drop -> drop.getStack().getItem().isIn(net.minecraft.tag.ItemTags.WOOL), drop -> {
            ItemStack st = drop.getStack().copy();
            drop.remove();
            HouseholdChests.placedThing(who, st);
        });
    }

    private static boolean readyTowardBreeding(AnimalEntity a) {
        return breedable(a.isAlive(), a.isBaby(), a.getBreedingAge(), a.isInLove(),
                a instanceof TameableEntity && ((TameableEntity)a).isInSittingPose());
    }

    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override boolean precious(ItemStack s) {
        return s.getItem() == Items.GOLDEN_APPLE || s.getItem() == Items.ENCHANTED_GOLDEN_APPLE;
    }
    @Override boolean eats(AnimalEntity a, ItemStack stack) { return a.isBreedingItem(stack); }
}
