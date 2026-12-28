/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.inventory.CraftingInventory;
import net.donila.friend.shim.Stacks;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.task.Gear;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.recipe.RecipeType;
import net.minecraft.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class WoodenThings extends ToolOrders {
    private WoodenThings() {}

    public static boolean can(Thing in, Tier with) {
        return SUPPLIES.can(in, with);
    }

    public static boolean fit(Thing in, ItemStack s) {
        return SUPPLIES.fit(in, s);
    }

    private static final WorkshopStock<ServerWorld, BlockPos, Inventory, ItemStack> SUPPLIES =
        new WorkshopStock<ServerWorld, BlockPos, Inventory, ItemStack>() {
            Inventory bag(BoryaEntity who) { return who.bag(); }
            Inventory box(ServerWorld level, HomeMemory.Home home, BlockPos pos) { return net.donila.friend.box.Box.at(level, home, pos); }
            List<BlockPos> storage(BoryaEntity who, ServerWorld level) { return chestHome(who, level); }
            ItemStack main(BoryaEntity who) { return who.getMainHandStack(); }
            ItemStack off(BoryaEntity who) { return who.getOffHandStack(); }
            int size(Inventory box) { return box.size(); }
            ItemStack get(Inventory box, int i) { return box.getStack(i); }
            int count(ItemStack item) { return item.getCount(); }
            int limit(ItemStack item) { return item.getMaxCount(); }
            boolean valid(Inventory box, int slot, ItemStack item) { return box.isValid(slot, item); }
            boolean same(ItemStack a, ItemStack b) { return net.donila.friend.box.HomeStorage.same(a, b); }
            boolean stone(ItemStack item) { return stone2(item); }
            ItemStack empty() { return ItemStack.EMPTY; }
            boolean matches(Thing tool, ItemStack item) { return tool.thisShe(item); }
            boolean hidden(ItemStack item) { return FormerOwnerPickaxe.hid(item); }
            boolean sword(ItemStack item) { return Gear.canSword2(item); }
            boolean strong(ItemStack item) { return BoryaSack.alongStrength(item); }
            int swordWeight(ItemStack item) { return Gear.tierSword(item); }
            int toolWeight(ItemStack item) { return BoryaSack.weightTool(item); }
            boolean damageable(ItemStack item) { return item.isDamageable(); }
            int durability(ItemStack item) { return item.getMaxDamage() - item.getDamage(); }
            boolean is(ItemStack item, Thing tool, Tier tier) { return item.getItem() == tool.object(tier); }
            boolean log(ItemStack item) { return WoodenThings.log(item); }
            boolean plank(ItemStack item) { return WoodenThings.plank(item); }
            boolean stick(ItemStack item) { return WoodenThings.stick(item); }
            boolean craftingTable(ItemStack item) { return item.getItem() == Items.CRAFTING_TABLE; }
            ItemStack prototype(Thing tool, Tier tier) { return new ItemStack(tool.object(tier)); }
            void spend(ItemStack item, int count) { item.decrement(count); }
            void clear(Inventory box, int slot) { box.setStack(slot, ItemStack.EMPTY); }
            int available(Inventory box, Predicate<ItemStack> what) { return net.donila.friend.box.Box.count(box, what); }
            ItemStack planks(ServerWorld level, ItemStack log) { return plankFrom(level, log); }
            void store(BoryaEntity who, ItemStack result) { WoodenThings.store(who, result); }
        };

    public static List<ItemStack> my(BoryaEntity who, Thing in) {
        return SUPPLIES.mine(who, in);
    }

    static int weight(Thing in, ItemStack s) {
        return SUPPLIES.weight(in, s);
    }

    public static boolean worseWooden(Thing in, List<ItemStack> my) {
        return WoodenThings.worse(in, my, Tier.TREE);
    }

    public static boolean worse(Thing in, List<ItemStack> my, Tier with) {
        return SUPPLIES.worse(in, my, with);
    }

    public static boolean almostBroke(ItemStack s) {
        return SUPPLIES.worn(s);
    }

    static boolean needsReplacement(BoryaEntity who, Thing in, Tier best) {
        return SUPPLIES.replace(who, in, best);
    }

    public static boolean stone2(ItemStack s) {
        return s.getItem().isIn(ItemTags.STONE_TOOL_MATERIALS);
    }

    public static int stoneByHim(BoryaEntity who) {
        return SUPPLIES.stoneInBag(who);
    }

    public static int stoneIntoChest(BoryaEntity who, ServerWorld world3) {
        return SUPPLIES.stoneAtHome(who, world3);
    }

    public static boolean willGetSelf(BoryaEntity who, ServerWorld world3, Tier with) {
        return selfSupply(who, new HouseholdAccess.Area(world3), with);
    }

    public static Order now2(BoryaEntity who, ServerWorld world, Order target, int stone) {
        return makeNow(who, new HouseholdAccess.Area(world), target, stone);
    }

    public static List<Order> madeFrom(BoryaEntity who, ServerWorld world, List<Order> orders, int stone) {
        return affordable(who, new HouseholdAccess.Area(world), orders, stone);
    }

    public static Order axeNow(BoryaEntity who, ServerWorld world3) {
        return axe(who, new HouseholdAccess.Area(world3));
    }

    public static List<Order> onPrepTree(BoryaEntity who, ServerWorld world) {
        return prepare(who, new HouseholdAccess.Area(world));
    }

    static boolean takeOutStone(BoryaEntity who, int howMany) {
        return SUPPLIES.takeStone(who, howMany);
    }

    public static boolean withTakeSet(BoryaEntity who, ServerWorld world3) {
        return WorkshopMaterials.pack(who, new HouseholdAccess.Area(world3));
    }

    public static boolean log(ItemStack s) {
        return s.getItem().isIn(ItemTags.LOGS);
    }

    public static boolean plank(ItemStack s) {
        return s.getItem().isIn(ItemTags.PLANKS);
    }

    public static boolean stick(ItemStack s) {
        return s.getItem() == Items.STICK;
    }

    public static boolean tree(ItemStack s) {
        return SUPPLIES.tree(s);
    }

    public static boolean ownTree(ItemStack s) {
        return SUPPLIES.ownTree(s);
    }

    public static Tree inBoxN(Inventory boxN) {
        return SUPPLIES.wood(boxN);
    }

    public static Tree inSack(BoryaEntity who) {
        return WoodenThings.inBoxN(who.bag());
    }

    public static Tree own(BoryaEntity who, ServerWorld world3, int notHIS) {
        return SUPPLIES.owned(who, world3, notHIS);
    }

    public static boolean craftingTableExists(BoryaEntity who, ServerWorld world3) {
        return TABLE.craftingTableExists(who, world3);
    }

    public static int logOneself(BoryaEntity who, ServerWorld world3, List<Order> need2, int notHIS) {
        return WorkshopMaterials.logs(who, new HouseholdAccess.Area(world3), need2, notHIS);
    }

    private static final Workbench<ServerWorld,BlockPos,BlockState,ItemStack,PlayerEntity,Box> TABLE =
        new Workbench<ServerWorld,BlockPos,BlockState,ItemStack,PlayerEntity,Box>() {
            BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
            BlockPos at(double x, int y, double z) { return new BlockPos(x, y, z); }
            BlockPos above(BlockPos p) { return p.up(); }
            boolean nearby(ServerWorld world, BlockPos p) { return craftingTableNearby(world, p) != null; }
            boolean packed(BoryaEntity who) { return craftingTableInSack(who); }
            BlockState state(ServerWorld world, BlockPos p) { return world.getBlockState(p); }
            boolean replaceable(BlockState s) { return s.getMaterial().isReplaceable(); }
            boolean empty(ServerWorld world, BlockPos p, BlockState s) { return s.getCollisionShape(world, p).isEmpty(); }
            boolean dry(BlockState s) { return s.getFluidState().isEmpty(); }
            boolean sturdy(ServerWorld world, BlockPos p) { return world.getBlockState(p.down()).isSideSolidFullSquare(world, p.down(), Direction.UP); }
            Box bounds(BlockPos p) { return new Box(p); }
            boolean intersects(BoryaEntity who, Box cell) { return who.getBoundingBox().intersects(cell); }
            boolean touches(PlayerEntity player, Box cell) { return player.getBoundingBox().intersects(cell); }
            Iterable<? extends PlayerEntity> players(ServerWorld world) { return world.getPlayers(); }
            ItemStack reserve(BoryaEntity who) { return Toss.take(who.bag(), new ItemStack(Items.CRAFTING_TABLE), 1); }
            boolean missing(ItemStack stack) { return stack.isEmpty(); }
            BlockState table() { return Blocks.CRAFTING_TABLE.getDefaultState(); }
            boolean tableAt(ServerWorld world, BlockPos p) { return world.getBlockState(p).isOf(Blocks.CRAFTING_TABLE); }
            boolean set(ServerWorld world, BlockPos p, BlockState s) { return world.setBlockState(p, s, 3); }
            void placed(ServerWorld world, BoryaEntity who, BlockPos p, BlockState s) {
                world.playSound(null, p, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.8F);
            }
            void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }
            boolean remove(ServerWorld world, BoryaEntity who, BlockPos p) { return world.breakBlock(p, false, who); }
            ItemStack tableItem() { return new ItemStack(Items.CRAFTING_TABLE); }
            ItemStack stow(BoryaEntity who, ItemStack stack) { return who.stow(stack); }
            void drop(BoryaEntity who, ItemStack remainder) {
                who.dropStack(remainder);
            }
            PlayerEntity player(BoryaEntity who, double range) { return who.getEntityWorld().getClosestPlayer(who, range); }
            boolean spectator(PlayerEntity player) { return player.isSpectator(); }
            boolean alive(PlayerEntity player) { return player.isAlive(); }
        };

    private static final WorkshopSearch<ServerWorld, WorldChunk, ChunkSection, BlockEntity, BlockPos, Direction> SEARCH =
        new WorkshopSearch<ServerWorld, WorldChunk, ChunkSection, BlockEntity, BlockPos, Direction>() {
            WorldChunk chunk(ServerWorld world, int x, int z) { return world.getChunkManager().getWorldChunk(x, z); }
            Iterable<BlockEntity> entities(WorldChunk chunk) { return chunk.getBlockEntities().values(); }
            ChunkSection[] sections(WorldChunk chunk) { return chunk.getSectionArray(); }
            BlockPos pos(BlockEntity entity) { return entity.getPos(); }
            boolean chest(BlockEntity entity) {
                return entity instanceof ChestBlockEntity || entity instanceof net.minecraft.block.entity.BarrelBlockEntity;
            }
            boolean allowed(ServerWorld world, BlockPos p, HomeMemory.Home home) {
                return BoryaBed.inHome(home, p) && !net.donila.friend.box.Box.trapped(world, p)
                    && net.donila.friend.box.HomeStorage.allowed(world, p, home);
            }
            int lower(WorldChunk chunk, int i) { return i << 4; }
            boolean candidate(ChunkSection section) {
                return !section.isEmpty() && section.hasAny(s -> s.isOf(Blocks.CRAFTING_TABLE));
            }
            boolean table(ChunkSection section, int x, int y, int z) {
                return section.getBlockState(x, y, z).isOf(Blocks.CRAFTING_TABLE);
            }
            int x(BlockPos p) { return p.getX(); }
            int y(BlockPos p) { return p.getY(); }
            int z(BlockPos p) { return p.getZ(); }
            BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
            BlockPos freeze(BlockPos p) { return p.toImmutable(); }
            double distance(BoryaEntity who, BlockPos p) { return who.squaredDistanceTo(ErrandWorld.center(p)); }
            boolean place(ServerWorld world, BoryaEntity who, BlockPos p) { return maySetDown(world, who, p); }
            Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
            BlockPos beside(BlockPos p, Direction side, int dy) { return p.offset(side).up(dy); }
            boolean stands(ServerWorld world, BlockPos p) { return TABLE.stands(world, p); }
        };

    public static List<BlockPos> chestHome(BoryaEntity who, ServerWorld world3) {
        return SEARCH.storage(who, world3);
    }

    public static Tree inChest(BoryaEntity who, ServerWorld world3) {
        return SUPPLIES.woodAtHome(who, world3);
    }

    public static BlockPos chestWith(BoryaEntity who, ServerWorld world3, Predicate<ItemStack> what) {
        return SUPPLIES.chest(who, world3, what, false);
    }

    public static BlockPos chestWhereTo(BoryaEntity who, ServerWorld world3, Predicate<ItemStack> what) {
        return SUPPLIES.chest(who, world3, what, true);
    }

    public static ItemStack readyIn(Inventory boxN, Thing in, List<ItemStack> my, Tier need) {
        return SUPPLIES.ready(boxN, in, my, need);
    }

    public static ItemStack readyIn(Inventory boxN, Thing in, List<ItemStack> my) {
        return SUPPLIES.ready(boxN, in, my, null);
    }

    public static BlockPos craftingTableNearby(ServerWorld world3, BlockPos where) {
        return SEARCH.nearby(world3, where);
    }

    public static boolean craftingTableInSack(BoryaEntity who) {
        return net.donila.friend.box.Box.has(who.bag(), s -> s.getItem() == Items.CRAFTING_TABLE);
    }

    public static BlockPos whereSetDown(ServerWorld world3, BoryaEntity who, BlockPos near) {
        return SEARCH.site(world3, who, near);
    }

    public static boolean maySetDown(ServerWorld world3, BoryaEntity who, BlockPos p) {
        return TABLE.maySetDown(world3, who, p);
    }

    public static BlockPos whereGettingUp(ServerWorld world3, BoryaEntity who, BlockPos craftingTable) {
        return SEARCH.approach(world3, who, craftingTable);
    }

    public static boolean setDownCraftingTable(BoryaEntity who, ServerWorld world3, BlockPos where) {
        return TABLE.setDownCraftingTable(who, world3, where);
    }

    public static boolean tookAwayCraftingTable(BoryaEntity who, ServerWorld world3, BlockPos where) {
        return TABLE.tookAwayCraftingTable(who, world3, where);
    }

    static ItemStack plankFrom(ServerWorld world3, ItemStack log) {
        CraftingInventory entrance = RecipeGrid.square(1);
        entrance.setStack(0, Stacks.copyWithCount(log, 1));
        return world3.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, entrance, (World)world3).map(r2 -> r2.craft(entrance)).filter(WoodenThings::plank).orElse(ItemStack.EMPTY);
    }

    static int inPlank(BoryaEntity who, ServerWorld world, int must) {
        return WorkshopMaterials.planks(who, new HouseholdAccess.Area(world), must);
    }

    static boolean convert(BoryaEntity who, ServerWorld world, int slot) {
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

    static boolean inStick(BoryaEntity who, ServerWorld world, int must, int plankLeftBehind) {
        return WorkshopMaterials.sticks(who, new HouseholdAccess.Area(world), must, plankLeftBehind);
    }

    public static ItemStack withDoes(BoryaEntity who, ServerWorld world, WoodenThings.Order order) {
        return WorkshopMaterials.craft(who, new HouseholdAccess.Area(world), order) ? new ItemStack(order.object()) : ItemStack.EMPTY;
    }

    public static boolean withDoesCraftingTable(BoryaEntity who, ServerWorld world3) {
        return WorkshopMaterials.table(who, new HouseholdAccess.Area(world3));
    }

    public static int logInSack(BoryaEntity who) {
        return net.donila.friend.box.Box.count(who.bag(), WoodenThings::log);
    }

    public static PlayerEntity youNearby(BoryaEntity who) {
        return TABLE.youNearby(who);
    }

    public static enum Tier {
        TREE(null),
        STONE(Thing.PICKAXE),
        IRON(Thing.PICKAXE);

        public final Thing means;

        private Tier(Thing means) {
            this.means = means;
        }
    }

    public static enum Thing {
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
            return switch (this.ordinal()) {
                default -> throw new IllegalStateException(null, null);
                case 0 -> s.getItem() instanceof SwordItem;
                case 1 -> s.getItem() instanceof PickaxeItem;
                case 2 -> s.getItem() instanceof AxeItem;
                case 3 -> s.getItem() instanceof ShovelItem;
                case 4 -> s.getItem() instanceof HoeItem;
            };
        }

        public int bit() {
            return 1 << this.ordinal();
        }

        public static Thing from(ItemStack s) {
            return SUPPLIES.from(s);
        }
    }

    public record Order(Thing thing2, Tier tier) implements Recipe {
        public static Order tree(Thing in) { return new Order(in, Tier.TREE); }
        @Override public Item object() { return thing2.object(tier); }
        @Override public String toString() { return displayName(); }
    }

    public record Tree(int log, int plank2, int stick) implements WoodSupply {
    }

    public static interface Product {
        public Item object();

        public String displayName();

        public String task2();

        public Tier tier();

        public int iron();

        public int plankWithTop();
    }
}
