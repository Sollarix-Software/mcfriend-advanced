package net.donila.friend.task;
import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Vecs;
import net.donila.friend.shim.ServerValues;
import net.minecraft.entity.damage.DamageSource;
import net.donila.friend.shim.ItemOwner;
import net.donila.friend.shim.Stacks;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.wood.Axes;
import net.minecraft.block.BlockState;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.item.FoodComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

public final class Eat extends MealSelection<ServerWorld, ServerPlayerEntity, AnimalEntity, BlockPos, ItemStack, Inventory, ItemEntity, Item> {
    private Vec3d whereKilled;
    public Eat() { super(ItemStack.EMPTY); }
    private Vec3d orderWhereYou;
    static final class Speech { Identifier kind; }
    private static final Set<Item> RAW = Set.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT, Items.COD, Items.SALMON);

    ServerWorld server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld) who.getEntityWorld() : null; }
    long time(ServerWorld world) { return world.getTime(); }
    double distance(BoryaEntity who, ServerPlayerEntity you) { return who.distanceTo(you); }
    boolean visible(BoryaEntity who, ServerPlayerEntity you) { return Sights.sawYouDat(who, you); }
    boolean eitherUnderground(BoryaEntity who, ServerPlayerEntity you) {
        return Cramped.underGround(who.getEntityWorld(), who.getBlockPos()) || Cramped.underGround(who.getEntityWorld(), you.getBlockPos());
    }
    boolean surface(BoryaEntity who, ServerWorld world) { return WalkerEntity.choice(world, who.getBlockPos()); }
    boolean skipSearch(BoryaEntity who) { return who.getScoreboardTags().contains("голод_без_обхода"); }
    ItemStack selectFood(BoryaEntity who, double sated) { return choice(who, sated); }
    String description(ItemStack stack) { return stack.getName().getString(); }
    boolean empty(ItemStack stack) { return stack.isEmpty(); }
    boolean berryPatch(BoryaEntity who, ServerWorld world) { return Berries.hungerTowardBerries(who, world); }
    String chestLocation() { return PositionText.format(chest); }
    BlockPos foreignChest() { return foreign.where(); }
    void resetHunt() {
        whereKilled = null;
        clearLoot();
    }
    void clearActive(BoryaEntity who) { who.clearActiveItem(); }
    void closeChest(ServerWorld world) { net.donila.friend.box.Box.close(world, opens); }

    ServerPlayerEntity closePlayer(BoryaEntity who, ServerWorld world) { return nearby(who, world); }
    ServerPlayerEntity anyPlayer(BoryaEntity who, ServerWorld world) { return whoSome(who, world); }

    boolean angryNearby(BoryaEntity who, ServerWorld world) { return VillagerHome.angryNearby(world, who.getPos()); }
    boolean night(ServerWorld world) { return Sleep.nights(world); }

    boolean raw(ItemStack what) { return RAW.contains(what.getItem()); }
    float randomFloat(BoryaEntity who) { return who.getEntityWorld().random.nextFloat(); }
    int duration(ItemStack what) { return Food.chewTicks(what); }
    void startUsing(BoryaEntity who) { who.setCurrentHand(Hand.MAIN_HAND); }
    void burp(BoryaEntity who) {
        who.getEntityWorld().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.NEUTRAL, 0.4F, 1.0F);
    }
    BlockPos homePos(HomeMemory.Home home) { return new BlockPos(home.x(), home.lower() + 1, home.z()); }
    BlockPos playerPos(ServerPlayerEntity you) { return you.getBlockPos(); }
    double distanceSquared(BlockPos left, BlockPos right) { return left.getSquaredDistance(right); }
    boolean walk(BoryaEntity who, BlockPos destination) { return who.WalkTo(destination); }
    String preyName(AnimalEntity animal) { return animal.getName().getString(); }
    String preyLocation(AnimalEntity animal) { return PositionText.format(animal.getBlockPos()); }
    boolean seePrey(BoryaEntity who, AnimalEntity animal) { return who.canSee(animal); }
    int size(BoryaEntity who) { return who.bag().size(); }
    ItemStack stack(BoryaEntity who, int i) { return who.bag().getStack(i); }
    int count(ItemStack stack) { return stack.getCount(); }
    void drop(BoryaEntity who, ItemStack stack, int howMany, ServerPlayerEntity you) { Toss.underFeet(who, stack.split(howMany), you.getPos()); }
    ServerPlayerEntity player(ServerWorld world, UUID id) { return world.getServer().getPlayerManager().getPlayer(id); }
    boolean sameWorld(ServerPlayerEntity you, ServerWorld world) { return you.getEntityWorld() == world; }
    void remember(ServerPlayerEntity you) { orderWhereYou = you.getPos(); }
    int randomGoal(BoryaEntity who) { return who.getEntityWorld().random.nextInt(4); }
    String location(BoryaEntity who) { return PositionText.format(who.getBlockPos()); }
    ItemStack handStack(BoryaEntity who) { return BerryAccess.held(who); }
    void handStack(BoryaEntity who, ItemStack value) { BerryAccess.hold(who, value); }
    ItemStack stowHand(BoryaEntity who, ItemStack held) { return who.stow(held); }
    ItemStack oneMeal(ItemStack what) { return Stacks.copyWithCount(what, 1); }
    void clearSlot(BoryaEntity who, int i) { who.bag().setStack(i, ItemStack.EMPTY); }
    double consume(BoryaEntity who) {
        return Food.eat(who.bag(), this.food);
    }

    void openChest(ServerWorld world) { net.donila.friend.box.Box.open(world, chest); }
    Object chestCenter() { return Vec3d.ofCenter(chest); }
    long chestId() { return chest.asLong(); }
    void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }
    Inventory storage(BoryaEntity who, ServerWorld world) { return net.donila.friend.box.Box.at(world, who.home().home(), chest); }
    int slots(Inventory box) { return box.size(); }
    ItemStack contents(Inventory box, int i) { return box.getStack(i); }
    boolean maySelfServe(ItemStack stack) { return maySelf(stack); }
    double restores(ItemStack stack) { return Food.restores(stack); }
    ItemStack splitOne(ItemStack stack) { return stack.split(1); }
    boolean store(BoryaEntity who, ItemStack stack) { return who.stow(stack).isEmpty(); }
    void refund(ItemStack stack) { stack.increment(1); }
    void rememberFood(BoryaEntity who, ItemStack stack) { net.donila.friend.box.HomeStorage.remember(who, chest, stack); }
    void update(Inventory box, int i, ItemStack stack) { box.setStack(i, stack.isEmpty() ? ItemStack.EMPTY : stack); }
    void changed(Inventory box) { box.markDirty(); }
    List<AnimalEntity> candidates(BoryaEntity who, ServerWorld world, int far) {
        return world.getEntitiesByClass(AnimalEntity.class, who.getBoundingBox().expand(far, 8.0, far), Eat::fit);
    }
    double preyDistanceSquared(BoryaEntity who, AnimalEntity animal) { return who.squaredDistanceTo(animal); }
    UUID preyId(AnimalEntity animal) { return animal.getUuid(); }
    boolean swimming(AnimalEntity animal) { return animal.isTouchingWater(); }
    boolean alive(AnimalEntity animal) { return animal.isAlive(); }
    boolean killedBy(BoryaEntity who, AnimalEntity animal) { return animal.getAttacker() == who; }
    void markKill(BoryaEntity who, AnimalEntity animal, long until) {
        Vec3d where = animal.getPos();
        whereKilled = where;
        who.wanted(WANTED, e -> e.getPos().squaredDistanceTo(where) < 64.0 && withHunt(e.getStack()), until);
    }
    double preyDistance(BoryaEntity who, AnimalEntity animal) { return who.distanceTo(animal); }
    BlockPos preyPos(AnimalEntity animal) { return animal.getBlockPos(); }
    boolean inWater(BoryaEntity who) { return who.isTouchingWater(); }
    double preyHeight(AnimalEntity animal) { return animal.getY(); }
    ItemStack gift(BoryaEntity.PickedUp piece) { return piece.what(); }
    boolean golden(ItemStack s) { return s.getItem() == Items.GOLDEN_APPLE || s.getItem() == Items.ENCHANTED_GOLDEN_APPLE; }
    boolean teleport(BoryaEntity who, ServerPlayerEntity you, String why) { return Teleport.towardYouDatNoRoad(who, you, why); }
    BlockPos sightPoint(BoryaEntity who, ServerPlayerEntity you) { return Sights.fromWhereSaw(who, you); }
    UUID playerId(ServerPlayerEntity you) { return you.getUuid(); }
    void pout(BoryaEntity who, ServerPlayerEntity you, long until) { who.pouts(you, until); }

    boolean brew(ItemStack stack) { return Food.brew(stack); }
    boolean accepted(ItemStack stack) { return mayFromHand(stack); }
    ItemStack takeBack(BoryaEntity who, ItemStack stack) { return Toss.take(who.bag(), stack, stack.getCount()); }
    int blockX(BlockPos pos) { return pos.getX(); }
    int blockY(BlockPos pos) { return pos.getY(); }
    int blockZ(BlockPos pos) { return pos.getZ(); }
    BlockPos fixed(BlockPos pos) { return pos.toImmutable(); }
    int age(BoryaEntity who) { return who.age; }
    void eatApple(BoryaEntity who, ServerWorld world, ItemStack s) {
        who.eatFood(world, Stacks.copyWithCount(s, 1));
        s.decrement(1);
    }
    int random(BoryaEntity who, int bound) { return who.getEntityWorld().random.nextInt(bound); }
    ServerPlayerEntity ownerInRange(BoryaEntity who, double range) {
        Entity owner = who.nearbyOwner(range);
        return owner instanceof ServerPlayerEntity ? (ServerPlayerEntity)owner : null;
    }
    int hunger(ServerPlayerEntity you) { return you.getHungerManager().getFoodLevel(); }
    boolean eating(ServerPlayerEntity you) { return youFood(you); }
    boolean playerAlive(ServerPlayerEntity you) { return you.isAlive(); }
    double moved(ServerPlayerEntity you) { return orderWhereYou == null ? 0.0 : you.getPos().distanceTo(orderWhereYou); }
    boolean seePlayer(BoryaEntity who, ServerPlayerEntity you) { return who.canSee(you); }
    boolean lookingAtPrey() { return gaze instanceof AnimalEntity; }
    boolean inventoryFull(ServerPlayerEntity you) { return you.inventory.getEmptySlot() < 0; }

    List<ItemEntity> nearbyDrops(BoryaEntity who, ServerWorld world, double range, java.util.function.Predicate<ItemEntity> include) {
        return world.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(range), include);
    }
    boolean fromPlayer(ItemEntity drop) { return ItemOwner.of(drop) instanceof ServerPlayerEntity; }
    boolean from(ItemEntity drop, ServerPlayerEntity player) { return ItemOwner.of(drop) == player; }
    boolean onGround(ItemEntity drop) { return Pickup.lying(drop); }
    boolean trash(BoryaEntity who, ItemEntity drop) { return who.flowerTrash(drop); }
    ItemStack droppedFood(ItemEntity drop) { return drop.getStack(); }
    boolean samePortion(ItemStack stack, ItemStack expected) { return ItemStack.areEqual(stack, expected); }
    List<ItemEntity> loot(ServerWorld world) {
        return world.getEntitiesByClass(ItemEntity.class,
            new Box(new BlockPos(whereKilled)).expand(8.0),
            e -> e.isAlive() && withHunt(e.getStack()));
    }
    String dropName(ItemEntity item) { return description(item.getStack()); }
    boolean reachable(BoryaEntity who, ItemEntity item) { return Pickup.tookOut2(who, item); }
    void clearDelay(ItemEntity item) {
        if (item.cannotPickup()) item.resetPickupDelay();
    }
    boolean pull(BoryaEntity who, ItemEntity item) { return who.pull(item); }
    BlockPos dropPos(ItemEntity item) { return item.getBlockPos(); }
    boolean dropAlive(ItemEntity item) { return item.isAlive(); }
    boolean wet(ItemEntity item) { return item.isTouchingWater(); }
    double dropDistance(BoryaEntity who, ItemEntity item) { return item.distanceTo(who); }
    double dropDistanceSquared(BoryaEntity who, ItemEntity item) { return item.squaredDistanceTo(who); }
    boolean canSeeDrop(BoryaEntity who, ItemEntity item) { return who.canSee(item); }
    String shortPos(BlockPos pos) { return PositionText.format(pos); }
    double playerX(ServerPlayerEntity player) { return player.getX(); }
    double playerZ(ServerPlayerEntity player) { return player.getZ(); }
    double angleSeed(BoryaEntity who) { return who.getEntityWorld().random.nextDouble(); }
    double pointDistance(BoryaEntity who, BlockPos pos) { return who.getPos().distanceTo(Vec3d.ofBottomCenter(pos)); }
    BlockPos ground(ServerWorld world, int x, int z) { return onPrepGround(world, x, z); }

    @Override
    boolean inVillage(BoryaEntity who, ServerWorld world3, boolean button, long now2) {
        this.foreign = VillagerHome.found(who, world3, button, this.foreignCannotReach, now2);
        return this.foreign != null;
    }

    static ServerPlayerEntity nearby(BoryaEntity who, ServerWorld world3) {
        return playerNear(who, world3.getPlayers(), true,
            p -> p.isAlive() && !p.isSpectator(), p -> p.squaredDistanceTo(who));
    }

    private static ServerPlayerEntity whoSome(BoryaEntity who, ServerWorld world3) {
        return playerNear(who, world3.getPlayers(), false,
            p -> p.isAlive() && !p.isSpectator(), p -> p.squaredDistanceTo(who));
    }

    static boolean bad(ItemStack s) {
        FoodComponent food = s.getItem().getFoodComponent();
        return harmful(s.getItem() == Items.CHICKEN, food == null ? null : food.getStatusEffects(),
            effect -> ServerValues.beneficial(effect.getFirst().getEffectType()));
    }

    static boolean special(ItemStack s) {
        return s.getItem() == Items.GOLDEN_APPLE || s.getItem() == Items.ENCHANTED_GOLDEN_APPLE || s.getItem() == Items.GOLDEN_CARROT || s.getItem() == Items.CHORUS_FRUIT || s.getItem() == Items.SUSPICIOUS_STEW;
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

    static boolean fit(AnimalEntity a) {
        EntityType<?> type = a.getType();
        return huntable(type == EntityType.COW || type == EntityType.PIG || type == EntityType.CHICKEN || type == EntityType.SHEEP,
            a.isAlive(), a.isBaby(), a.hasCustomName(), a.isLeashed());
    }

    private static final Search FOOD = new Search();

    Search foodSearch() { return FOOD; }
    boolean makeRoom(BoryaEntity who, ServerWorld world, long now) {
        return who.inventory().roomForFood(who, world, now);
    }
    ItemStack bestAxe(BoryaEntity who) { return Axes.best2(who); }
    ItemStack hand(BoryaEntity who) { return who.getMainHandStack(); }
    void equipAxe(BoryaEntity who, int slot, ItemStack axe) {
        who.bag().setStack(slot, hand(who));
        who.setStackInHand(Hand.MAIN_HAND, axe);
    }

    private static final class Search extends MealSelection.Search<ServerWorld, BlockPos, Direction> {
        Iterable<BlockPos> positions(int x1, int y1, int z1, int x2, int y2, int z2) {
            return BlockPos.iterate(x1, y1, z1, x2, y2, z2);
        }

        boolean loaded(ServerWorld world, BlockPos pos) { return world.canSetBlock(pos); }
        boolean container(ServerWorld world, BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock;
        }
        boolean trapped(ServerWorld world, BlockPos pos) { return net.donila.friend.box.Box.trapped(world, pos); }
        boolean atHome(HomeMemory.Home home, BlockPos pos) { return BoryaBed.inHome(home, pos); }
        boolean foodIn(ServerWorld world, HomeMemory.Home home, BlockPos pos) {
            Inventory box = net.donila.friend.box.Box.at(world, home, pos);
            return box != null && net.donila.friend.box.Box.has(box, Eat::maySelf);
        }

        double distanceSquared(BoryaEntity who, BlockPos pos) { return who.squaredDistanceTo(Vec3d.ofCenter(pos)); }
        BlockPos copy(BlockPos pos) { return pos.toImmutable(); }
        Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        BlockPos offset(BlockPos pos, Direction dir) { return pos.offset(dir); }
        int x(BlockPos pos) { return pos.getX(); }
        int z(BlockPos pos) { return pos.getZ(); }
        int manhattan(BlockPos a, BlockPos b) { return a.getManhattanDistance(b); }

        boolean fenced(ServerWorld world, BlockPos pos) {
            return fence(world.getBlockState(pos)) || fence(world.getBlockState(pos.up()));
        }
        boolean clear(ServerWorld world, BlockPos pos) {
            return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
        }
    }

    private static boolean fence(BlockState s) {
        return s.getBlock().isIn(BlockTags.FENCES) || s.getBlock().isIn(BlockTags.WALLS) || s.getBlock().isIn(BlockTags.FENCE_GATES);
    }

    Iterable<ServerPlayerEntity> witnesses(ServerWorld world) { return world.getPlayers(); }
    Item droppedItem(ItemEntity drop) { return drop.getStack().getItem(); }
    boolean spectator(ServerPlayerEntity player) { return player.isSpectator(); }
    double pickupDistance(ServerPlayerEntity player, ItemEntity drop) { return player.getPos().distanceTo(drop.getPos()); }
    double witnessDistance(ServerPlayerEntity player, ItemEntity drop) { return player.distanceTo(drop); }
    int inventoryCount(ServerPlayerEntity player, Item item) { return player.inventory.count(item); }

    boolean axe(ItemStack hand) { return Axes.tier(hand) > 0; }
    boolean sword(ItemStack hand) { return Gear.tierSword(hand) > 0; }
    float damage(ItemStack hand, AnimalEntity z2) { return Gear.damage(hand, z2); }
    boolean attack(BoryaEntity who, AnimalEntity z2, float STRENGTH) {
        return z2.damage(DamageSource.mob((LivingEntity)who), STRENGTH);
    }
    void recordAttack(BoryaEntity who, AnimalEntity z2, boolean weapon) {
        who.onAttacking((Entity)z2);
        who.playSound(weapon ? SoundEvents.ENTITY_PLAYER_ATTACK_STRONG : SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0f, 1.0f);
    }
    void wearWeapon(BoryaEntity who, ItemStack hand) { hand.damage(1, who.getEntityWorld().random, null); }

    static boolean withHunt(ItemStack s) {
        return Food.edible(s) || s.getItem() == Items.LEATHER || s.getItem() == Items.FEATHER || s.getItem().isIn(ItemTags.WOOL);
    }

    private static BlockPos onPrepGround(ServerWorld world3, int x, int z) {
        BlockPos lower = new BlockPos(x, 0, z);
        if (!world3.isChunkLoaded(lower)) {
            return null;
        }
        BlockPos feet = new BlockPos(x, world3.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return safeLanding(!world3.getFluidState(feet).isEmpty(), !world3.getFluidState(feet.down()).isEmpty(),
            () -> Terrain.burning(world3, feet.down())) ? feet : null;
    }

    static String phrase(BoryaEntity who, Identifier kind) {
        Lines.Phrase f = Lines.aboutIt(kind, (Entity)who, who.met(), who.getEntityWorld().random);
        return phraseText(f, Lines.FOOD_REMINDED.equals(kind));
    }

    UUID dropId(ItemEntity item) { return item.getUuid(); }
    int itemAge(ItemEntity item) { return ServerValues.age(item); }

    ItemStack offHand(BoryaEntity who) { return who.getOffHandStack(); }
    ItemStack emptyStack() { return ItemStack.EMPTY; }
    void setOffHand(BoryaEntity who, ItemStack what) { who.setStackInHand(Hand.OFF_HAND, what); }
    void tossBack(BoryaEntity who, ItemStack what, ServerPlayerEntity player) {
        Toss.toss(who, what, player != null ? new Vec3d(player.getX(), player.getEyeY(), player.getZ()) : new Vec3d(who.getX(), who.getEyeY(), who.getZ()));
    }
    void watchOffHand(BoryaEntity who) {
        Vec3d hand = who.getPos().add(0.0, 1.0, 0.0).add(Vecs.fromPolar((float)0.0f, (float)who.bodyYaw).multiply(0.6));
        Gaze.eye3(who, hand);
    }

    static boolean youFood(PlayerEntity you) {
        return you.isUsingItem() && Food.edible(you.getActiveItem());
    }

    @Override void identifyPrey(AnimalEntity z2, Speech line) {
        line.kind = z2 instanceof CowEntity ? Lines.FOOD_NOT_TOOK_OUT_COW : (z2 instanceof PigEntity ? Lines.FOOD_NOT_TOOK_OUT_PIG : (z2 instanceof SheepEntity ? Lines.FOOD_NOT_TOOK_OUT_SHEEP : (z2 instanceof ChickenEntity ? Lines.FOOD_NOT_TOOK_OUT_CHICKEN : null)));
    }

    @Override void aim(BoryaEntity who, Object onPrep) {
        if (onPrep instanceof Entity) {
            Entity who2 = (Entity)onPrep;
            Gaze.eye3(who, who2);
        } else if (onPrep instanceof Vec3d) {
            Vec3d point = (Vec3d)onPrep;
            Gaze.eye3(who, point);
        }
    }
}
