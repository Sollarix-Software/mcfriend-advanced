package net.donila.friend.task;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.platform.NbtCompat;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.donila.friend.home.BoryaBed;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.ParticleTypes;

/** Restores a confirmed blast site from a bounded pre-explosion snapshot. */
public final class HomeRepair extends RepairRoutine<ServerLevel, Player, ServerPlayer, CompoundTag, BlockPos, Item, Container, BlockState> {
    @Override ServerLevel world(BoryaEntity who) { return HouseholdAccess.world(who); }
    @Override ServerPlayer nearby(BoryaEntity who, double range) {
        Player player = HouseholdChests.playerNearby(who, range);
        return player instanceof ServerPlayer ? (ServerPlayer) player : null;
    }
    @Override UUID id(Player player) { return player.getUUID(); }
    @Override boolean sneaking(Player player) { return player.isShiftKeyDown(); }
    @Override boolean propose(BoryaEntity who, ServerPlayer player) { return who.answer2(McFriend.id("repair_offer"), player); }
    @Override void tell(Player player, String key, boolean overlay, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), overlay);
    }
    @Override boolean loaded(ServerLevel world, Cell cell) { return world.isLoaded(cell.pos); }
    @Override boolean air(ServerLevel world, Cell cell) { return world.getBlockState(cell.pos).isAir(); }
    static boolean intersects(BoryaEntity who, Cell next) { return who.getBoundingBox().intersects(new AABB(next.pos)); }
    static boolean occupied(BoryaEntity who, Cell next) {
        return !HouseholdAccess.world(who).getEntities((net.minecraft.world.entity.Entity) null, new AABB(next.pos), entity -> entity instanceof LivingEntity).isEmpty();
    }

    public void save(CompoundTag tag) { writeRepair(new CompanionTag(tag)); }
    public void load(CompoundTag tag) { readRepair(new CompanionTag(tag)); }
    @Override CompanionTag wrap(CompoundTag tag) { return new CompanionTag(tag); }
    @Override CompoundTag unwrap(CompanionTag tag) { return tag.value(); }

    static final class Entries {
        private final ListTag list;
        Entries(CompanionTag repair, String key) { list = NbtCompat.list(repair.value(), key, 10); }
        int size() { return list.size(); }
        CompanionTag at(int i) {
            CompoundTag cell = list.getCompound(i);
            return NbtCompat.contains(cell, "P", 4) ? new CompanionTag(cell) : null;
        }
    }

    public void recordBlast(BoryaEntity who, ServerLevel world, Map<BlockPos, BlockState> before) {
        blast(who, world, before);
    }

    boolean inZone(HomeMemory.Home home, BlockPos pos) { return inRepairZone(home, pos); }
    boolean empty(ServerLevel world, BlockPos pos) { return world.getBlockState(pos).isAir(); }
    long key(BlockPos pos) { return pos.asLong(); }
    boolean permitted(ServerLevel world, BlockPos pos, BlockState state) { return allowed(world, pos, state); }
    CompoundTag encode(BlockState state) { return NbtUtils.writeBlockState(state); }
    Cell repairCell(BlockPos pos, CompoundTag state) { return new Cell(pos, state); }
    Iterable<BlockPos> positions(int[] box) {
        return BlockPos.betweenClosed(box[0], box[1], box[2], box[3], box[4], box[5]);
    }
    BlockState inspect(ServerLevel world, BlockPos pos) { return world.getBlockState(pos); }
    boolean sidestep(BoryaEntity who, ServerLevel world, Cell cell, int dx, int dy, int dz, int height) {
        BlockPos feet = cell.pos.offset(dx, dy, dz);
        if (!world.isLoaded(feet) || !Wood.mayStands(world, feet, height)) return false;
        walk.alongWillReach(who, feet, 0.4);
        return true;
    }
    BlockState replacement(ServerLevel world, Cell cell) {
        BlockState state = readState(world, cell.state);
        return state.getBlock() == null || state.getBlock() == Blocks.AIR ? null : state;
    }
    int slot(BoryaEntity who, BlockState state) { return BuildingRoutine.materialSlot(who, itemOf(state.getBlock())); }
    boolean install(ServerLevel world, Cell cell, BlockState state) {
        return !state.isAir() && state.canSurvive(world, cell.pos) && world.setBlockAndUpdate(cell.pos, state);
    }
    void use(BoryaEntity who, int slot) {
        who.bag().removeItem(slot, 1);
        who.swing(InteractionHand.MAIN_HAND);
    }
    String stateId(BlockState state) { return id(state); }

    @Override BlockPos unpack(long key) { return BlockPos.of(key); }

    @Override boolean loadedKey(ServerLevel world, long key) {
        return world.isLoaded(BlockPos.of(key));
    }

    @Override boolean ground(Cell cell, HomeMemory.Home home) {
        return craterCell(blockOf(cell.state), cell.pos, home);
    }

    @Override boolean accessible(ServerLevel world, HomeMemory.Home home, Player player, Cell cell) {
        return insideZone(world, home, cell.pos, player);
    }
    @Override boolean accessibleAt(ServerLevel world, HomeMemory.Home home, Player player, BlockPos pos) {
        return insideZone(world, home, pos, player);
    }
    @Override boolean nearChest(BoryaEntity who) { return walk.alongWillReach(who, chestTarget, 1.8); }
    @Override Item material(Cell cell) { return itemOf(blockOf(cell.state)); }
    @Override Item carried(BoryaEntity who, int slot) { return HouseholdAccess.stack(who, slot).getItem(); }
    @Override boolean haveMaterial(BoryaEntity who, Item item) { return BuildingRoutine.materialSlot(who, item) >= 0; }
    @Override BlockPos findMaterials(BoryaEntity who, ServerLevel world) {
        return HouseholdChests.foundChest(who, world, stack -> missing.contains(stack.getItem()));
    }
    @Override boolean insideHome(HomeMemory.Home home, BlockPos pos) { return BoryaBed.inHome(home, pos); }
    @Override boolean trapped(ServerLevel world, BlockPos pos) { return Box.trapped(world, pos); }
    @Override boolean storage(ServerLevel world, BlockPos pos) {
        Block block = world.getBlockState(pos).getBlock();
        return block instanceof ChestBlock || block instanceof BarrelBlock;
    }
    @Override Container container(ServerLevel world, HomeMemory.Home home, BlockPos pos) { return Box.at(world, home, pos); }
    @Override int take(BoryaEntity who, Container box, Item item, int amount) {
        return HouseholdChests.takeFromBoxN(who, box, stack -> stack.getItem() == item, amount);
    }

    void corners(ServerLevel world, ServerPlayer player) {
        world.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false, minX, minY + 0.2, minZ, 3, 0.1, 0.1, 0.1, 0);
        world.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false, maxX + 1, maxY + 0.2, maxZ + 1, 3, 0.1, 0.1, 0.1, 0);
    }

    void show(ServerLevel world, ServerPlayer player, Cell cell) {
        world.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false,
            cell.pos.getX() + 0.5, cell.pos.getY() + 0.65, cell.pos.getZ() + 0.5, 4, 0.2, 0.22, 0.2, 0);
    }

    @Override ServerPlayer requester(ServerLevel world) {
        if (requester == null) return null;
        Player player = world.getPlayerByUUID(requester);
        return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    @Override boolean canBuild(BoryaEntity who, Player player) {
        return builderAllowed(who, player);
    }

    static boolean builderAllowed(BoryaEntity who, Player player) {
        return BuildingRoutine.builder(player != null && player.isAlive() && !player.isSpectator() && !who.refusesHelp(player),
            () -> who.distanceToSqr(player), () -> who.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING));
    }

    static boolean allowed(ServerLevel world, BlockPos pos, BlockState state) {
        return rebuildable(state.isAir(), () -> !state.getFluidState().isEmpty(), () -> itemOf(state.getBlock()) != null,
            state.getProperties(), property -> property.getName(), property -> state.getValue(property).toString(),
            () -> state.hasBlockEntity() || world.getBlockEntity(pos) != null
                || state.getBlock() instanceof FarmBlock || state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock
                || state.is(Blocks.FARMLAND) || state.is(Blocks.CHEST) || state.is(Blocks.BARREL) || state.is(Blocks.TRAPPED_CHEST),
            () -> !state.getCollisionShape(world, pos).isEmpty() || state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK));
    }

    static boolean craterCell(Block block, BlockPos pos, HomeMemory.Home home) {
        return craterMaterial(terrain(block), pos.getY(), home);
    }

    static boolean terrain(Block block) {
        return block == Blocks.DIRT || block == Blocks.GRASS_BLOCK || block == Blocks.COARSE_DIRT || block == Blocks.PODZOL
            || block == Blocks.ROOTED_DIRT || block == Blocks.MUD || block == Blocks.CLAY || block == Blocks.SAND
            || block == Blocks.RED_SAND || block == Blocks.GRAVEL || block == Blocks.STONE || block == Blocks.DEEPSLATE
            || block == Blocks.ANDESITE || block == Blocks.DIORITE || block == Blocks.GRANITE || block == Blocks.TUFF;
    }

    private static boolean insideZone(ServerLevel world, HomeMemory.Home home, BlockPos pos, Player player) {
        if (!world.isLoaded(pos) || !world.getWorldBorder().isWithinBounds(pos) || !inRepairZone(home, pos)) return false;
        return player == null || world.mayInteract(player, pos);
    }

    private static Item itemOf(Block block) {
        if (block == null) return null;
        Item item = block.asItem();
        if (item == null || (item == Blocks.AIR.asItem() && block != Blocks.AIR)) return null;
        return item;
    }

    public static boolean inRepairZone(HomeMemory.Home home, BlockPos p) {
        return repairable(home, p.getX(), p.getY(), p.getZ());
    }

    private static String id(BlockState state) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key == null ? "minecraft:air" : key.toString();
    }

    private static Block blockOf(CompoundTag state) {
        if (state == null) return null;
        String name = state.getString("Name");
        if (name.isEmpty()) name = state.getString("B");
        ResourceLocation key = ResourceLocation.tryParse(name);
        return key == null ? null : BuiltInRegistries.BLOCK.get(key);
    }

    private static BlockState readState(ServerLevel world, CompoundTag state) {
        if (state != null && state.contains("Name")) {
            BlockState restored = RepairState.read(world, state);
            if (!restored.isAir()) return restored;
        }
        Block block = blockOf(state);
        return block == null ? Blocks.AIR.defaultBlockState() : block.defaultBlockState();
    }

    static final class Cell {
        final BlockPos pos;
        final CompoundTag state;
        boolean done;
        boolean skip;

        Cell(BlockPos pos, CompoundTag state) {
            this.pos = pos;
            this.state = state;
        }
    }
}
