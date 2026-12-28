package net.donila.friend.task;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.phys.AABB;

/** Разведение животных кормом и стрижка овец ножницами. */
public final class Husbandry extends HerdRoutine<Animal, Sheep, ItemStack, BlockPos> {
    private static final Predicate<ItemStack> THIS_SHEARS = s -> !s.isEmpty() && s.getItem() instanceof ShearsItem;

    @Override List<Animal> animals(BoryaEntity who, double range) {
        AABB zones = new AABB(center(who)).inflate(range, 4.0, range);
        return HouseholdAccess.world(who).getEntitiesOfClass(Animal.class, zones, Husbandry::readyTowardBreeding);
    }

    @Override Sheep sheep(BoryaEntity who, double range) {
        AABB zones = new AABB(center(who)).inflate(range, 4.0, range);
        List<Sheep> sheep = HouseholdAccess.world(who).getEntitiesOfClass(Sheep.class, zones, this::shearable);
        return sheep.isEmpty() ? null : sheep.get(0);
    }

    @Override boolean shearable(Sheep sheep) { return sheep.isAlive() && sheep.readyForShearing(); }
    @Override boolean ready(Animal a) { return readyTowardBreeding(a); }
    @Override double distance(Animal a, Animal b) { return a.distanceToSqr(b); }
    @Override double distance(BoryaEntity who, Animal a) { return who.distanceToSqr(a); }
    @Override void approach(Parcel parcel, BoryaEntity who, Animal a, double range) { parcel.toward(who, a.blockPosition(), a.position(), range); }
    @Override void look(BoryaEntity who, Animal a) { Gaze.eye3(who, a.getEyePosition()); }
    @Override String name(Animal a) { return a.getName().getString(); }
    @Override void cut(BoryaEntity who, Sheep sheep) { shear(HouseholdAccess.world(who), who, sheep); }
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

    @Override void feed(BoryaEntity who, Animal goals2) {
        ServerLevel world3 = HouseholdAccess.world(who);
        Player masterN = HouseholdChests.playerNearby(who, 32.0);
        goals2.setInLove(masterN);
        world3.playSound(null, goals2.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.0F);
        world3.sendParticles(ParticleTypes.HEART, goals2.getX(), goals2.getY() + goals2.getBbHeight() * 0.8, goals2.getZ(), 6, 0.35, 0.25, 0.35, 0.02);

    }

    static void shear(ServerLevel world3, BoryaEntity who, Sheep sheep) {
        AABB nearby = sheep.getBoundingBox().inflate(2.0);
        collectWool(() -> world3.getEntitiesOfClass(ItemEntity.class, nearby, ItemEntity::isAlive), () -> {
            sheep.shear(SoundSource.NEUTRAL);
            HouseholdChests.wearTool(who, THIS_SHEARS);
            world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, sheep.getX(), sheep.getY() + 0.7, sheep.getZ(), 5, 0.3, 0.2, 0.3, 0.02);
        }, drop -> drop.getItem().is(net.minecraft.tags.ItemTags.WOOL), drop -> {
            ItemStack st = drop.getItem().copy();
            drop.discard();
            HouseholdChests.placedThing(who, st);
        });
    }

    private static boolean readyTowardBreeding(Animal a) {
        return breedable(a.isAlive(), a.isBaby(), a.getAge(), a.isInLove(),
                a instanceof TamableAnimal t && t.isOrderedToSit());
    }

    @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override boolean precious(ItemStack s) {
        return s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE);
    }
    @Override boolean eats(Animal a, ItemStack stack) { return a.isFood(stack); }
}
