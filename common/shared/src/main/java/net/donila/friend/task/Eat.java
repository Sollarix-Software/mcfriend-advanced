package net.donila.friend.task;

import net.donila.friend.food.FoodSafety;
import net.donila.friend.platform.GameCompat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.wood.Axes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Eat extends MealSelection<ServerLevel, ServerPlayer, Animal, BlockPos, ItemStack, Container, ItemEntity, Item> {
    private Vec3 whereKilled;
    public Eat() { super(ItemStack.EMPTY); }
    private Vec3 orderWhereYou;
    static final class Speech { ResourceLocation kind; }
    private static final Set<Item> RAW = Set.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT, Items.COD, Items.SALMON);

    ServerLevel server(BoryaEntity who) { return who.level() instanceof ServerLevel ? (ServerLevel) who.level() : null; }
    long time(ServerLevel world) { return world.getGameTime(); }
    double distance(BoryaEntity who, ServerPlayer you) { return who.distanceTo(you); }
    boolean visible(BoryaEntity who, ServerPlayer you) { return Sights.sawYouDat(who, you); }
    boolean eitherUnderground(BoryaEntity who, ServerPlayer you) {
        return Cramped.underGround(who.level(), who.blockPosition()) || Cramped.underGround(who.level(), you.blockPosition());
    }
    boolean surface(BoryaEntity who, ServerLevel world) { return WalkerEntity.choice(world, who.blockPosition()); }
    boolean skipSearch(BoryaEntity who) { return who.getTags().contains("голод_без_обхода"); }
    ItemStack selectFood(BoryaEntity who, double sated) { return choice(who, sated); }
    String description(ItemStack stack) { return stack.getHoverName().getString(); }
    boolean empty(ItemStack stack) { return stack.isEmpty(); }
    boolean berryPatch(BoryaEntity who, ServerLevel world) { return Berries.hungerTowardBerries(who, world); }
    String chestLocation() { return chest.toShortString(); }
    BlockPos foreignChest() { return foreign.where(); }
    void resetHunt() {
        whereKilled = null;
        clearLoot();
    }
    void clearActive(BoryaEntity who) { who.stopUsingItem(); }
    void closeChest(ServerLevel world) { net.donila.friend.box.Box.close(world, opens); }

    ServerPlayer closePlayer(BoryaEntity who, ServerLevel world) { return nearby(who, world); }
    ServerPlayer anyPlayer(BoryaEntity who, ServerLevel world) { return whoSome(who, world); }

    boolean angryNearby(BoryaEntity who, ServerLevel world) { return VillagerHome.angryNearby(world, who.position()); }
    boolean night(ServerLevel world) { return Sleep.nights(world); }

    boolean raw(ItemStack what) { return RAW.contains(what.getItem()); }
    float randomFloat(BoryaEntity who) { return who.getRandom().nextFloat(); }
    int duration(ItemStack what) { return Food.chewTicks(what); }
    void startUsing(BoryaEntity who) { who.startUsingItem(InteractionHand.MAIN_HAND); }
    void burp(BoryaEntity who) {
        who.level().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.4F, 1.0F);
    }
    BlockPos homePos(HomeMemory.Home home) { return BlockPos.containing(home.x(), home.lower() + 1, home.z()); }
    BlockPos playerPos(ServerPlayer you) { return you.blockPosition(); }
    double distanceSquared(BlockPos left, BlockPos right) { return left.distSqr(right); }
    boolean walk(BoryaEntity who, BlockPos destination) { return who.sendTo(destination); }
    String preyName(Animal animal) { return animal.getName().getString(); }
    String preyLocation(Animal animal) { return animal.blockPosition().toShortString(); }
    boolean seePrey(BoryaEntity who, Animal animal) { return who.hasLineOfSight(animal); }
    int size(BoryaEntity who) { return who.bag().getContainerSize(); }
    ItemStack stack(BoryaEntity who, int i) { return who.bag().getItem(i); }
    int count(ItemStack stack) { return stack.getCount(); }
    void drop(BoryaEntity who, ItemStack stack, int howMany, ServerPlayer you) { Toss.underFeet(who, stack.split(howMany), you.position()); }
    ServerPlayer player(ServerLevel world, UUID id) { return world.getServer().getPlayerList().getPlayer(id); }
    boolean sameWorld(ServerPlayer you, ServerLevel world) { return you.level() == world; }
    void remember(ServerPlayer you) { orderWhereYou = you.position(); }
    int randomGoal(BoryaEntity who) { return who.getRandom().nextInt(4); }
    String location(BoryaEntity who) { return who.blockPosition().toShortString(); }
    ItemStack handStack(BoryaEntity who) { return BerryAccess.held(who); }
    void handStack(BoryaEntity who, ItemStack value) { BerryAccess.hold(who, value); }
    ItemStack stowHand(BoryaEntity who, ItemStack held) { return who.stow(held); }
    ItemStack oneMeal(ItemStack what) { return what.copyWithCount(1); }
    void clearSlot(BoryaEntity who, int i) { who.bag().setItem(i, ItemStack.EMPTY); }
    double consume(BoryaEntity who) {
        // Normally the animation stops one tick early. Some items finish on the visual
        // copy anyway and have already produced their container.
        boolean finishedInHand = inHand && (costume.isEmpty() || handStack(who) != costume);
        return consume(who.bag(), food, finishedInHand,
            portion -> net.donila.friend.module.delight.DelightModule.ate(who, portion),
            rest -> HouseholdChests.placedThing(who, rest));
    }

    static double consume(Container bag, ItemStack food, boolean finishedInHand,
                          Consumer<ItemStack> reaction, Consumer<ItemStack> store) {
        ItemStack portion = food.copyWithCount(1);
        double give = Food.eat(bag, food);
        if (give <= 0) return give;
        if (!finishedInHand) {
            ItemStack rest = Meal.bowlFood(portion) ? new ItemStack(Items.BOWL) : Meal.remainder(portion);
            // Never mutate a component's own stack or manufacture another portion of the food.
            if (!rest.isEmpty() && !rest.is(portion.getItem())) store.accept(rest.copyWithCount(1));
        }
        reaction.accept(portion);
        return give;
    }

    void openChest(ServerLevel world) { net.donila.friend.box.Box.open(world, chest); }
    Object chestCenter() { return Vec3.atCenterOf(chest); }
    long chestId() { return chest.asLong(); }
    void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }
    Container storage(BoryaEntity who, ServerLevel world) { return net.donila.friend.box.Box.at(world, who.home().home(), chest); }
    int slots(Container box) { return box.getContainerSize(); }
    ItemStack contents(Container box, int i) { return box.getItem(i); }
    boolean maySelfServe(ItemStack stack) { return maySelf(stack); }
    double restores(ItemStack stack) { return Food.restores(stack); }
    ItemStack splitOne(ItemStack stack) { return stack.split(1); }
    boolean store(BoryaEntity who, ItemStack stack) { return who.stow(stack).isEmpty(); }
    void refund(ItemStack stack) { stack.grow(1); }
    void rememberFood(BoryaEntity who, ItemStack stack) { net.donila.friend.box.HomeStorage.remember(who, chest, stack); }
    void update(Container box, int i, ItemStack stack) { box.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack); }
    void changed(Container box) { box.setChanged(); }
    List<Animal> candidates(BoryaEntity who, ServerLevel world, int far) {
        return world.getEntitiesOfClass(Animal.class, who.getBoundingBox().inflate(far, 8.0, far), Eat::fit);
    }
    double preyDistanceSquared(BoryaEntity who, Animal animal) { return who.distanceToSqr(animal); }
    UUID preyId(Animal animal) { return animal.getUUID(); }
    boolean swimming(Animal animal) { return animal.isInWater(); }
    boolean alive(Animal animal) { return animal.isAlive(); }
    boolean killedBy(BoryaEntity who, Animal animal) { return animal.getLastHurtByMob() == who; }
    void markKill(BoryaEntity who, Animal animal, long until) {
        Vec3 where = animal.position();
        whereKilled = where;
        who.wanted(WANTED, e -> e.position().distanceToSqr(where) < 64.0 && withHunt(e.getItem()), until);
    }
    double preyDistance(BoryaEntity who, Animal animal) { return who.distanceTo(animal); }
    BlockPos preyPos(Animal animal) { return animal.blockPosition(); }
    boolean inWater(BoryaEntity who) { return who.isInWater(); }
    double preyHeight(Animal animal) { return animal.getY(); }
    ItemStack gift(BoryaEntity.PickedUp piece) { return piece.what(); }
    boolean golden(ItemStack s) { return s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE); }
    boolean teleport(BoryaEntity who, ServerPlayer you, String why) { return Teleport.towardYouDatNoRoad(who, you, why); }
    BlockPos sightPoint(BoryaEntity who, ServerPlayer you) { return Sights.fromWhereSaw(who, you); }
    UUID playerId(ServerPlayer you) { return you.getUUID(); }
    void pout(BoryaEntity who, ServerPlayer you, long until) { who.pouts(you, until); }

    boolean brew(ItemStack stack) { return Food.brew(stack); }
    boolean accepted(ItemStack stack) { return mayFromHand(stack); }
    ItemStack takeBack(BoryaEntity who, ItemStack stack) { return Toss.take(who.bag(), stack, stack.getCount()); }
    int blockX(BlockPos pos) { return pos.getX(); }
    int blockY(BlockPos pos) { return pos.getY(); }
    int blockZ(BlockPos pos) { return pos.getZ(); }
    BlockPos fixed(BlockPos pos) { return pos.immutable(); }
    int age(BoryaEntity who) { return who.tickCount; }
    void eatApple(BoryaEntity who, ServerLevel world, ItemStack s) {
        Meal.finish(who, world, s.copyWithCount(1));
        s.shrink(1);
    }
    int random(BoryaEntity who, int bound) { return who.getRandom().nextInt(bound); }
    ServerPlayer ownerInRange(BoryaEntity who, double range) {
        Entity owner = who.nearbyOwner(range);
        return owner instanceof ServerPlayer ? (ServerPlayer)owner : null;
    }
    int hunger(ServerPlayer you) { return you.getFoodData().getFoodLevel(); }
    boolean eating(ServerPlayer you) { return youFood(you); }
    boolean playerAlive(ServerPlayer you) { return you.isAlive(); }
    double moved(ServerPlayer you) { return orderWhereYou == null ? 0.0 : you.position().distanceTo(orderWhereYou); }
    boolean seePlayer(BoryaEntity who, ServerPlayer you) { return who.hasLineOfSight(you); }
    boolean lookingAtPrey() { return gaze instanceof Animal; }
    boolean inventoryFull(ServerPlayer you) { return you.getInventory().getFreeSlot() < 0; }

    List<ItemEntity> nearbyDrops(BoryaEntity who, ServerLevel world, double range, java.util.function.Predicate<ItemEntity> include) {
        return world.getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(range), include);
    }
    boolean fromPlayer(ItemEntity drop) { return drop.getOwner() instanceof ServerPlayer; }
    boolean from(ItemEntity drop, ServerPlayer player) { return drop.getOwner() == player; }
    boolean onGround(ItemEntity drop) { return Pickup.lying(drop); }
    boolean trash(BoryaEntity who, ItemEntity drop) { return who.flowerTrash(drop); }
    ItemStack droppedFood(ItemEntity drop) { return drop.getItem(); }
    boolean samePortion(ItemStack stack, ItemStack expected) { return GameCompat.same(stack, expected); }
    List<ItemEntity> loot(ServerLevel world) {
        return world.getEntitiesOfClass(ItemEntity.class,
            new net.minecraft.world.phys.AABB(BlockPos.containing(whereKilled)).inflate(8.0),
            e -> e.isAlive() && withHunt(e.getItem()));
    }
    String dropName(ItemEntity item) { return description(item.getItem()); }
    boolean reachable(BoryaEntity who, ItemEntity item) { return Pickup.tookOut2(who, item); }
    void clearDelay(ItemEntity item) {
        if (item.hasPickUpDelay()) item.setNoPickUpDelay();
    }
    boolean pull(BoryaEntity who, ItemEntity item) { return who.pull(item); }
    BlockPos dropPos(ItemEntity item) { return item.blockPosition(); }
    boolean dropAlive(ItemEntity item) { return item.isAlive(); }
    boolean wet(ItemEntity item) { return item.isInWater(); }
    double dropDistance(BoryaEntity who, ItemEntity item) { return item.distanceTo(who); }
    double dropDistanceSquared(BoryaEntity who, ItemEntity item) { return item.distanceToSqr(who); }
    boolean canSeeDrop(BoryaEntity who, ItemEntity item) { return who.hasLineOfSight(item); }
    String shortPos(BlockPos pos) { return pos.toShortString(); }
    double playerX(ServerPlayer player) { return player.getX(); }
    double playerZ(ServerPlayer player) { return player.getZ(); }
    double angleSeed(BoryaEntity who) { return who.getRandom().nextDouble(); }
    double pointDistance(BoryaEntity who, BlockPos pos) { return who.position().distanceTo(Vec3.atBottomCenterOf(pos)); }
    BlockPos ground(ServerLevel world, int x, int z) { return onPrepGround(world, x, z); }

    @Override
    boolean inVillage(BoryaEntity who, ServerLevel world3, boolean button, long now2) {
        this.foreign = VillagerHome.found(who, world3, button, this.foreignCannotReach, now2);
        return this.foreign != null;
    }

    static ServerPlayer nearby(BoryaEntity who, ServerLevel world3) {
        return playerNear(who, world3.players(), true,
            p -> p.isAlive() && !p.isSpectator(), p -> p.distanceToSqr(who));
    }

    private static ServerPlayer whoSome(BoryaEntity who, ServerLevel world3) {
        return playerNear(who, world3.players(), false,
            p -> p.isAlive() && !p.isSpectator(), p -> p.distanceToSqr(who));
    }

    static boolean bad(ItemStack s) {
        // The raw chicken exception applies only to Borya, not to the storage filter.
        return !s.is(Items.CHICKEN) && FoodSafety.poisons(s);
    }

    static boolean special(ItemStack s) {
        return s.is(Items.GOLDEN_APPLE)
            || s.is(Items.ENCHANTED_GOLDEN_APPLE)
            || s.is(Items.GOLDEN_CARROT)
            || s.is(Items.CHORUS_FRUIT)
            || s.is(Items.SUSPICIOUS_STEW);
    }

    public static boolean maySelf(ItemStack s) {
        return suitable(s, Food::edible, Eat::bad, Eat::special);
    }

    static boolean mayFromHand(ItemStack s) {
        return giftAllowed(s, Eat::maySelf, item -> item.getItem() == Items.GOLDEN_CARROT);
    }

    public static ItemStack choice(BoryaEntity who, double sated) {
        return Food.modest(who.bag(), roomForMeal(who, sated), Eat::maySelf);
    }

    static double stock(BoryaEntity who) {
        return Food.stock(who.bag(), Eat::maySelf);
    }

    boolean edible(ItemStack stack) { return Food.edible(stack); }

    // Еда дома - в сундуке или в бочке: разгружается Боря и в бочки (Excess.storage), значит и еду там ищет.

    static boolean fit(Animal a) {
        EntityType<?> type = a.getType();
        return huntable(type == EntityType.COW || type == EntityType.PIG || type == EntityType.CHICKEN || type == EntityType.SHEEP,
            a.isAlive(), a.isBaby(), a.hasCustomName(), a.isLeashed());
    }

    private static final Search FOOD = new Search();

    Search foodSearch() { return FOOD; }
    boolean makeRoom(BoryaEntity who, ServerLevel world, long now) {
        return who.inventory().roomForFood(who, world, now);
    }
    ItemStack bestAxe(BoryaEntity who) { return Axes.best2(who); }
    ItemStack hand(BoryaEntity who) { return who.getMainHandItem(); }
    void equipAxe(BoryaEntity who, int slot, ItemStack axe) {
        who.bag().setItem(slot, hand(who));
        who.setItemInHand(InteractionHand.MAIN_HAND, axe);
    }

    private static final class Search extends MealSelection.Search<ServerLevel, BlockPos, Direction> {
        Iterable<BlockPos> positions(int x1, int y1, int z1, int x2, int y2, int z2) {
            return BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2);
        }

        boolean loaded(ServerLevel world, BlockPos pos) { return world.isLoaded(pos); }
        boolean container(ServerLevel world, BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock;
        }
        boolean trapped(ServerLevel world, BlockPos pos) { return Box.trapped(world, pos); }
        boolean atHome(HomeMemory.Home home, BlockPos pos) { return BoryaBed.inHome(home, pos); }
        boolean foodIn(ServerLevel world, HomeMemory.Home home, BlockPos pos) {
            Container box = Box.at(world, home, pos);
            return box != null && Box.has(box, Eat::maySelf);
        }

        double distanceSquared(BoryaEntity who, BlockPos pos) { return who.distanceToSqr(Vec3.atCenterOf(pos)); }
        BlockPos copy(BlockPos pos) { return pos.immutable(); }
        Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
        BlockPos offset(BlockPos pos, Direction dir) { return pos.relative(dir); }
        int x(BlockPos pos) { return pos.getX(); }
        int z(BlockPos pos) { return pos.getZ(); }
        int manhattan(BlockPos a, BlockPos b) { return a.distManhattan(b); }

        boolean fenced(ServerLevel world, BlockPos pos) {
            return fence(world.getBlockState(pos)) || fence(world.getBlockState(pos.above()));
        }
        boolean clear(ServerLevel world, BlockPos pos) {
            return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
        }
    }

    private static boolean fence(BlockState s) {
        return s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS) || s.is(BlockTags.FENCE_GATES);
    }

    Iterable<ServerPlayer> witnesses(ServerLevel world) { return world.players(); }
    Item droppedItem(ItemEntity drop) { return drop.getItem().getItem(); }
    boolean spectator(ServerPlayer player) { return player.isSpectator(); }
    double pickupDistance(ServerPlayer player, ItemEntity drop) { return player.position().distanceTo(drop.position()); }
    double witnessDistance(ServerPlayer player, ItemEntity drop) { return player.distanceTo(drop); }
    int inventoryCount(ServerPlayer player, Item item) { return player.getInventory().countItem(item); }

    boolean axe(ItemStack hand) { return Axes.tier(hand) > 0; }
    boolean sword(ItemStack hand) { return Gear.tierSword(hand) > 0; }
    float damage(ItemStack hand, Animal z2) { return Gear.damage(hand, z2); }
    boolean attack(BoryaEntity who, Animal z2, float STRENGTH) {
        return z2.hurt(who.damageSources().mobAttack(who), STRENGTH);
    }
    void recordAttack(BoryaEntity who, Animal z2, boolean weapon) {
        who.setLastHurtMob(z2);
        who.playSound(weapon ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
    }
    void wearWeapon(BoryaEntity who, ItemStack hand) { GameCompat.wearMainHand(hand, who); }

    static boolean withHunt(ItemStack s) {
        return Food.edible(s) || s.is(Items.LEATHER) || s.is(Items.FEATHER) || s.is(ItemTags.WOOL);
    }

    private static BlockPos onPrepGround(ServerLevel world3, int x, int z) {
        BlockPos lower = new BlockPos(x, world3.getMinBuildHeight(), z);
        if (!world3.hasChunkAt(lower)) {
            return null;
        }

        BlockPos feet = new BlockPos(x, world3.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return safeLanding(!world3.getFluidState(feet).isEmpty(), !world3.getFluidState(feet.below()).isEmpty(),
            () -> Terrain.burning(world3, feet.below())) ? feet : null;
    }

    static String phrase(BoryaEntity who, ResourceLocation kind) {
        Lines.Phrase f = Lines.aboutIt(kind, who, who.met(), who.getRandom());
        return phraseText(f, Lines.FOOD_REMINDED.equals(kind));
    }

    UUID dropId(ItemEntity item) { return item.getUUID(); }
    int itemAge(ItemEntity item) { return item.getAge(); }

    ItemStack offHand(BoryaEntity who) { return who.getOffhandItem(); }
    ItemStack emptyStack() { return ItemStack.EMPTY; }
    void setOffHand(BoryaEntity who, ItemStack what) { who.setItemInHand(InteractionHand.OFF_HAND, what); }
    void tossBack(BoryaEntity who, ItemStack what, ServerPlayer player) {
        Toss.toss(who, what, player != null ? player.getEyePosition() : who.getEyePosition());
    }
    void watchOffHand(BoryaEntity who) {
        Vec3 hand = who.position().add(0.0, 1.0, 0.0).add(Vec3.directionFromRotation(0.0F, who.yBodyRot).scale(0.6));
        Gaze.eye3(who, hand);
    }

    static boolean youFood(Player you) {
        return you.isUsingItem() && Food.edible(you.getUseItem());
    }

    @Override void identifyPrey(Animal z2, Speech line) {
        line.kind = z2 instanceof Cow
            ? Lines.FOOD_NOT_TOOK_OUT_COW
            : (
                z2 instanceof Pig
                    ? Lines.FOOD_NOT_TOOK_OUT_PIG
                    : (z2 instanceof Sheep ? Lines.FOOD_NOT_TOOK_OUT_SHEEP : (z2 instanceof Chicken ? Lines.FOOD_NOT_TOOK_OUT_CHICKEN : null))
            );
    }

    @Override void aim(BoryaEntity who, Object onPrep) {
        if (onPrep instanceof Entity who2) {
            Gaze.eye3(who, who2);
        } else if (onPrep instanceof Vec3 point) {
            Gaze.eye3(who, point);
        }
    }
}
