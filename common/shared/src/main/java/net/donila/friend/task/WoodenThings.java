package net.donila.friend.task;
import net.donila.friend.platform.GameCompat;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;

public final class WoodenThings extends ToolOrders {
    private WoodenThings() {}

    public static boolean can(WoodenThings.Thing in, WoodenThings.Tier with) {
        return SUPPLIES.can(in, with);
    }

    public static boolean fit(WoodenThings.Thing in, ItemStack s) {
        return SUPPLIES.fit(in, s);
    }

    private static final WorkshopStock<ServerLevel, BlockPos, Container, ItemStack> SUPPLIES =
        new WorkshopStock<ServerLevel, BlockPos, Container, ItemStack>() {
            Container bag(BoryaEntity who) { return who.bag(); }
            Container box(ServerLevel level, HomeMemory.Home home, BlockPos pos) { return net.donila.friend.box.Box.at(level, home, pos); }
            List<BlockPos> storage(BoryaEntity who, ServerLevel level) { return chestHome(who, level); }
            ItemStack main(BoryaEntity who) { return who.getMainHandItem(); }
            ItemStack off(BoryaEntity who) { return who.getOffhandItem(); }
            int size(Container box) { return box.getContainerSize(); }
            ItemStack get(Container box, int i) { return box.getItem(i); }
            int count(ItemStack item) { return item.getCount(); }
            int limit(ItemStack item) { return item.getMaxStackSize(); }
            boolean valid(Container box, int slot, ItemStack item) { return box.canPlaceItem(slot, item); }
            boolean same(ItemStack a, ItemStack b) { return GameCompat.same(a, b); }
            boolean stone(ItemStack item) { return stone2(item); }
            ItemStack empty() { return ItemStack.EMPTY; }
            boolean matches(Thing tool, ItemStack item) { return tool.thisShe(item); }
            boolean hidden(ItemStack item) { return FormerOwnerPickaxe.hid(item); }
            boolean sword(ItemStack item) { return Gear.canSword2(item); }
            boolean strong(ItemStack item) { return BoryaSack.alongStrength(item); }
            int swordWeight(ItemStack item) { return Gear.tierSword(item); }
            int toolWeight(ItemStack item) { return BoryaSack.weightTool(item); }
            boolean damageable(ItemStack item) { return item.isDamageableItem(); }
            int durability(ItemStack item) { return item.getMaxDamage() - item.getDamageValue(); }
            boolean is(ItemStack item, Thing tool, Tier tier) { return item.is(tool.object(tier)); }
            boolean log(ItemStack item) { return WoodenThings.log(item); }
            boolean plank(ItemStack item) { return WoodenThings.plank(item); }
            boolean stick(ItemStack item) { return WoodenThings.stick(item); }
            boolean craftingTable(ItemStack item) { return item.is(Items.CRAFTING_TABLE); }
            ItemStack prototype(Thing tool, Tier tier) { return new ItemStack(tool.object(tier)); }
            void spend(ItemStack item, int count) { item.shrink(count); }
            void clear(Container box, int slot) { box.setItem(slot, ItemStack.EMPTY); }
            int available(Container box, Predicate<ItemStack> what) { return net.donila.friend.box.Box.count(box, what); }
            ItemStack planks(ServerLevel level, ItemStack log) { return plankFrom(level, log); }
            void store(BoryaEntity who, ItemStack result) { WoodenThings.store(who, result); }
        };

    public static List<ItemStack> my(BoryaEntity who, WoodenThings.Thing in) {
        return SUPPLIES.mine(who, in);
    }

    static int weight(WoodenThings.Thing in, ItemStack s) {
        return SUPPLIES.weight(in, s);
    }

    public static boolean worseWooden(WoodenThings.Thing in, List<ItemStack> my) {
        return worse(in, my, WoodenThings.Tier.TREE);
    }

    public static boolean worse(WoodenThings.Thing in, List<ItemStack> my, WoodenThings.Tier with) {
        return SUPPLIES.worse(in, my, with);
    }

    public static boolean almostBroke(ItemStack s) {
        return SUPPLIES.worn(s);
    }

    static boolean needsReplacement(BoryaEntity who, WoodenThings.Thing in, WoodenThings.Tier best) {
        return SUPPLIES.replace(who, in, best);
    }

    public static boolean stone2(ItemStack s) {
        return s.is(ItemTags.STONE_TOOL_MATERIALS);
    }

    public static int stoneByHim(BoryaEntity who) {
        return SUPPLIES.stoneInBag(who);
    }

    public static int stoneIntoChest(BoryaEntity who, ServerLevel world3) {
        return SUPPLIES.stoneAtHome(who, world3);
    }

    public static boolean willGetSelf(BoryaEntity who, ServerLevel world3, WoodenThings.Tier with) {
        return selfSupply(who, new HouseholdAccess.Area(world3), with);
    }

    public static WoodenThings.Order now2(BoryaEntity who, ServerLevel world, WoodenThings.Order target, int stone) {
        return makeNow(who, new HouseholdAccess.Area(world), target, stone);
    }

    public static List<WoodenThings.Order> madeFrom(BoryaEntity who, ServerLevel world, List<WoodenThings.Order> orders, int stone) {
        return affordable(who, new HouseholdAccess.Area(world), orders, stone);
    }

    public static WoodenThings.Order axeNow(BoryaEntity who, ServerLevel world3) {
        return axe(who, new HouseholdAccess.Area(world3));
    }

    public static List<WoodenThings.Order> onPrepTree(BoryaEntity who, ServerLevel world) {
        return prepare(who, new HouseholdAccess.Area(world));
    }

    static boolean takeOutStone(BoryaEntity who, int howMany) {
        return SUPPLIES.takeStone(who, howMany);
    }

    public static boolean withTakeSet(BoryaEntity who, ServerLevel world3) {
        return WorkshopMaterials.pack(who, new HouseholdAccess.Area(world3));
    }

    public static boolean log(ItemStack s) {
        return s.is(ItemTags.LOGS);
    }

    public static boolean plank(ItemStack s) {
        return s.is(ItemTags.PLANKS);
    }

    public static boolean stick(ItemStack s) {
        return s.is(Items.STICK);
    }

    public static boolean tree(ItemStack s) {
        return SUPPLIES.tree(s);
    }

    public static boolean ownTree(ItemStack s) {
        return SUPPLIES.ownTree(s);
    }

    public static WoodenThings.Tree inBoxN(Container boxN) {
        return SUPPLIES.wood(boxN);
    }

    public static WoodenThings.Tree inSack(BoryaEntity who) {
        return inBoxN(who.bag());
    }

    public static WoodenThings.Tree own(BoryaEntity who, ServerLevel world3, int notHIS) {
        return SUPPLIES.owned(who, world3, notHIS);
    }

    public static boolean craftingTableExists(BoryaEntity who, ServerLevel world3) {
        return TABLE.craftingTableExists(who, world3);
    }

    public static int logOneself(BoryaEntity who, ServerLevel world3, List<WoodenThings.Order> need2, int notHIS) {
        return WorkshopMaterials.logs(who, new HouseholdAccess.Area(world3), need2, notHIS);
    }

    private static final Workbench<ServerLevel,BlockPos,BlockState,ItemStack,Player,net.minecraft.world.phys.AABB> TABLE =
        new Workbench<ServerLevel,BlockPos,BlockState,ItemStack,Player,net.minecraft.world.phys.AABB>() {
            BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
            BlockPos at(double x, int y, double z) { return BlockPos.containing(x, y, z); }
            BlockPos above(BlockPos p) { return p.above(); }
            boolean nearby(ServerLevel world, BlockPos p) { return craftingTableNearby(world, p) != null; }
            boolean packed(BoryaEntity who) { return craftingTableInSack(who); }
            BlockState state(ServerLevel world, BlockPos p) { return world.getBlockState(p); }
            boolean replaceable(BlockState s) { return s.canBeReplaced(); }
            boolean empty(ServerLevel world, BlockPos p, BlockState s) { return s.getCollisionShape(world, p).isEmpty(); }
            boolean dry(BlockState s) { return s.getFluidState().isEmpty(); }
            boolean sturdy(ServerLevel world, BlockPos p) { return world.getBlockState(p.below()).isFaceSturdy(world, p.below(), Direction.UP); }
            net.minecraft.world.phys.AABB bounds(BlockPos p) { return new net.minecraft.world.phys.AABB(p); }
            boolean intersects(BoryaEntity who, net.minecraft.world.phys.AABB cell) { return who.getBoundingBox().intersects(cell); }
            boolean touches(Player player, net.minecraft.world.phys.AABB cell) { return player.getBoundingBox().intersects(cell); }
            Iterable<? extends Player> players(ServerLevel world) { return world.players(); }
            ItemStack reserve(BoryaEntity who) { return Toss.take(who.bag(), new ItemStack(Items.CRAFTING_TABLE), 1); }
            boolean missing(ItemStack stack) { return stack.isEmpty(); }
            BlockState table() { return Blocks.CRAFTING_TABLE.defaultBlockState(); }
            boolean tableAt(ServerLevel world, BlockPos p) { return world.getBlockState(p).is(Blocks.CRAFTING_TABLE); }
            boolean set(ServerLevel world, BlockPos p, BlockState s) { return world.setBlock(p, s, 3); }
            void placed(ServerLevel world, BoryaEntity who, BlockPos p, BlockState s) {
                world.playSound(null, p, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
                world.gameEvent(GameEvent.BLOCK_PLACE, p, Context.of(who, s));
            }
            void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }
            boolean remove(ServerLevel world, BoryaEntity who, BlockPos p) { return world.destroyBlock(p, false, who); }
            ItemStack tableItem() { return new ItemStack(Items.CRAFTING_TABLE); }
            ItemStack stow(BoryaEntity who, ItemStack stack) { return who.stow(stack); }
            void drop(BoryaEntity who, ItemStack remainder) {
                who.spawnAtLocation(remainder);
            }
            Player player(BoryaEntity who, double range) { return who.level().getNearestPlayer(who, range); }
            boolean spectator(Player player) { return player.isSpectator(); }
            boolean alive(Player player) { return player.isAlive(); }
        };

    private static final WorkshopSearch<ServerLevel, LevelChunk, LevelChunkSection, BlockEntity, BlockPos, Direction> SEARCH =
        new WorkshopSearch<ServerLevel, LevelChunk, LevelChunkSection, BlockEntity, BlockPos, Direction>() {
            LevelChunk chunk(ServerLevel world, int x, int z) { return world.getChunkSource().getChunkNow(x, z); }
            Iterable<BlockEntity> entities(LevelChunk chunk) { return chunk.getBlockEntities().values(); }
            LevelChunkSection[] sections(LevelChunk chunk) { return chunk.getSections(); }
            BlockPos pos(BlockEntity entity) { return entity.getBlockPos(); }
            boolean chest(BlockEntity entity) {
                return entity instanceof ChestBlockEntity || entity instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity;
            }
            boolean allowed(ServerLevel world, BlockPos p, HomeMemory.Home home) {
                return BoryaBed.inHome(home, p) && !net.donila.friend.box.Box.trapped(world, p)
                    && net.donila.friend.box.HomeStorage.allowed(world, p, home);
            }
            int lower(LevelChunk chunk, int i) { return (chunk.getMinSection() + i) << 4; }
            boolean candidate(LevelChunkSection section) {
                return !section.hasOnlyAir() && section.maybeHas(s -> s.is(Blocks.CRAFTING_TABLE));
            }
            boolean table(LevelChunkSection section, int x, int y, int z) {
                return section.getBlockState(x, y, z).is(Blocks.CRAFTING_TABLE);
            }
            int x(BlockPos p) { return p.getX(); }
            int y(BlockPos p) { return p.getY(); }
            int z(BlockPos p) { return p.getZ(); }
            BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
            BlockPos freeze(BlockPos p) { return p.immutable(); }
            double distance(BoryaEntity who, BlockPos p) { return p.distToCenterSqr(who.position()); }
            boolean place(ServerLevel world, BoryaEntity who, BlockPos p) { return maySetDown(world, who, p); }
            Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
            BlockPos beside(BlockPos p, Direction side, int dy) { return p.relative(side).above(dy); }
            boolean stands(ServerLevel world, BlockPos p) { return TABLE.stands(world, p); }
        };

    public static List<BlockPos> chestHome(BoryaEntity who, ServerLevel world3) {
        return SEARCH.storage(who, world3);
    }

    public static WoodenThings.Tree inChest(BoryaEntity who, ServerLevel world3) {
        return SUPPLIES.woodAtHome(who, world3);
    }

    public static BlockPos chestWith(BoryaEntity who, ServerLevel world3, Predicate<ItemStack> what) {
        return SUPPLIES.chest(who, world3, what, false);
    }

    public static BlockPos chestWhereTo(BoryaEntity who, ServerLevel world3, Predicate<ItemStack> what) {
        return SUPPLIES.chest(who, world3, what, true);
    }

    public static ItemStack readyIn(Container boxN, WoodenThings.Thing in, List<ItemStack> my, WoodenThings.Tier need) {
        return SUPPLIES.ready(boxN, in, my, need);
    }

    public static ItemStack readyIn(Container boxN, WoodenThings.Thing in, List<ItemStack> my) {
        return SUPPLIES.ready(boxN, in, my, null);
    }

    public static BlockPos craftingTableNearby(ServerLevel world3, BlockPos where) {
        return SEARCH.nearby(world3, where);
    }

    public static boolean craftingTableInSack(BoryaEntity who) {
        return Box.has(who.bag(), s -> s.is(Items.CRAFTING_TABLE));
    }

    public static BlockPos whereSetDown(ServerLevel world3, BoryaEntity who, BlockPos near) {
        return SEARCH.site(world3, who, near);
    }

    public static boolean maySetDown(ServerLevel world3, BoryaEntity who, BlockPos p) {
        return TABLE.maySetDown(world3, who, p);
    }

    public static BlockPos whereGettingUp(ServerLevel world3, BoryaEntity who, BlockPos craftingTable) {
        return SEARCH.approach(world3, who, craftingTable);
    }

    public static boolean setDownCraftingTable(BoryaEntity who, ServerLevel world3, BlockPos where) {
        return TABLE.setDownCraftingTable(who, world3, where);
    }

    public static boolean tookAwayCraftingTable(BoryaEntity who, ServerLevel world3, BlockPos where) {
        return TABLE.tookAwayCraftingTable(who, world3, where);
    }

    static ItemStack plankFrom(ServerLevel world3, ItemStack log) {
        ItemStack result = PlankRecipe.craftSingle(world3, log.copyWithCount(1));
        return !result.isEmpty() && plank(result) ? result : ItemStack.EMPTY;
    }

    static int inPlank(BoryaEntity who, ServerLevel world, int must) {
        return WorkshopMaterials.planks(who, new HouseholdAccess.Area(world), must);
    }

    static boolean convert(BoryaEntity who, ServerLevel world, int slot) {
        return SUPPLIES.convert(who, world, slot);
    }

    static void giveTable(BoryaEntity who) {
        store(who, new ItemStack(Items.CRAFTING_TABLE));
    }

    static void giveSticks(BoryaEntity who, int count) {
        store(who, new ItemStack(Items.STICK, count));
    }

    private static void store(BoryaEntity who, ItemStack value) {
        TABLE.store(who, value);
    }

    static boolean takeOut(BoryaEntity who, Predicate<ItemStack> what, int howMany) {
        return SUPPLIES.take(who, what, howMany, false);
    }

    static boolean inStick(BoryaEntity who, ServerLevel world, int must, int plankLeftBehind) {
        return WorkshopMaterials.sticks(who, new HouseholdAccess.Area(world), must, plankLeftBehind);
    }

    public static ItemStack withDoes(BoryaEntity who, ServerLevel world, WoodenThings.Order order) {
        return WorkshopMaterials.craft(who, new HouseholdAccess.Area(world), order) ? new ItemStack(order.object()) : ItemStack.EMPTY;
    }

    public static boolean withDoesCraftingTable(BoryaEntity who, ServerLevel world3) {
        return WorkshopMaterials.table(who, new HouseholdAccess.Area(world3));
    }

    public static int logInSack(BoryaEntity who) {
        return Box.count(who.bag(), WoodenThings::log);
    }

    public static Player youNearby(BoryaEntity who) {
        return TABLE.youNearby(who);
    }

    public enum Thing {
        SWORD(Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Pattern.SWORD),
        PICKAXE(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Pattern.PICKAXE),
        AXE(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Pattern.AXE),
        SHOVEL(Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Pattern.SHOVEL),
        HOE(Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, Pattern.HOE);

        public final Item wooden;
        public final Item stone;
        public final Item iron;
        public final int cellN;
        public final int plank2;
        public final int stick;
        public final String name;
        public final String nameStone;
        public final String nameIron;
        public final String task2;

        Thing(Item wooden, Item stone, Item iron, Pattern plan) {
            this.wooden = wooden;
            this.stone = stone;
            this.iron = iron;
            this.cellN = plan.cell;
            this.plank2 = plan.planks;
            this.stick = plan.sticks;
            this.name = plan.wood;
            this.nameStone = plan.stone;
            this.nameIron = plan.iron;
            this.task2 = plan.action;
        }

        public Item object(Tier with) {
            return material(with, wooden, stone, iron);
        }

        public String name(Tier with) {
            return material(with, name, nameStone, nameIron);
        }

        public int stone2() {
            return this.plank2;
        }

        public boolean thisShe(ItemStack s) {
            if (s.isEmpty()) {
                return false;
            }

            return switch (this) {
                case SWORD -> s.getItem() instanceof SwordItem;
                case PICKAXE -> s.is(ItemTags.PICKAXES);
                case AXE -> s.is(ItemTags.AXES);
                case SHOVEL -> s.is(ItemTags.SHOVELS);
                case HOE -> s.is(ItemTags.HOES);
            };
        }

        public int bit() {
            return 1 << this.ordinal();
        }

        public static Thing from(ItemStack s) {
            return SUPPLIES.from(s);
        }
    }

    public record Tree(int log, int plank2, int stick) implements WoodSupply {
    }

    public record Order(Thing thing2, Tier tier) implements Recipe {
        public static Order tree(Thing in) { return new Order(in, Tier.TREE); }
        @Override public Item object() { return thing2.object(tier); }
        @Override public String toString() { return displayName(); }
    }

    public interface Product {
        Item object();

        String displayName();

        String task2();

        WoodenThings.Tier tier();

        int iron();

        int plankWithTop();
    }

    public enum Tier {
        TREE(null),
        STONE(WoodenThings.Thing.PICKAXE),
        IRON(WoodenThings.Thing.PICKAXE);

        public final WoodenThings.Thing means;

        Tier(WoodenThings.Thing means) {
            this.means = means;
        }
    }
}
